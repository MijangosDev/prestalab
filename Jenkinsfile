// Pipeline de PrestaLab para el Jenkins de la EC2 (instalado con apt). El agente solo necesita
// Docker con el plugin compose: las pruebas corren dentro de contenedores y el código entra
// con docker cp (Jenkins no tiene Maven, Java 21 ni Node instalados).
//
// develop: pruebas del back (perfil test con H2, sin MySQL) + lint y build del front. No despliega.
// test:    lo mismo y despliegue: parar servicios, eliminar imágenes, construir sin caché,
//          levantar y prueba de humo.
// prod:    solo despliegue: es el mismo código que ya pasó las pruebas en test, y así la
//          instancia (3.8 GB compartidos) no carga con Maven y Node en producción.
// main ya no se despliega. Cualquier otra rama, o una rama que no se pueda saber, hace fallar el build.
//
// En la EC2 existe la red Docker "proxy" del nginx compartido: ahí el despliegue suma
// docker-compose.proxy.yml, que quita los puertos del host, usa mysql-compartido y deja el
// front en esa red con el alias prestalab-<rama>-front.
//
// La rama sale de BRANCH_NAME (job multibranch) o de GIT_BRANCH (job de Pipeline "from SCM",
// como en la EC2: llega como "origin/test").
//
// Credenciales requeridas (Secret file), una por ambiente: "prestalab-env-test" y "prestalab-env-prod".
// Nunca "docker compose down -v": borraría el volumen de fotos.

pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '10'))
        timeout(time: 60, unit: 'MINUTES')
    }

    stages {
        stage('Preparar') {
            steps {
                script {
                    def rama = (env.BRANCH_NAME ?: env.GIT_BRANCH ?: '').replaceFirst('^origin/', '')
                    if (!(rama in ['develop', 'test', 'prod'])) {
                        error("Rama no soportada: '${rama}'. El pipeline solo corre en develop, test y prod.")
                    }
                    env.RAMA = rama
                    env.CORRER_PRUEBAS = rama == 'prod' ? 'false' : 'true'
                    // Nombre de los contenedores de pruebas de este build.
                    env.CI_ID = "prestalab-ci-${rama}-${env.BUILD_NUMBER}"
                    echo "Rama ${env.RAMA}; pruebas: ${env.CORRER_PRUEBAS}"
                }
            }
        }

        stage('Back: pruebas') {
            when {
                expression { env.CORRER_PRUEBAS == 'true' }
            }
            steps {
                sh '''
                    # Contenedor con el JDK; el repositorio de Maven queda en un volumen entre builds.
                    # Las pruebas usan el perfil test (H2 en memoria), no necesitan MySQL.
                    docker run -d --name "$CI_ID-back" -w /app \
                        -v prestalab-ci-maven:/root/.m2 \
                        eclipse-temurin:21-jdk-jammy tail -f /dev/null
                    tar -C back --exclude=./target --exclude=./datos -cf - . | docker cp - "$CI_ID-back:/app"
                    docker exec "$CI_ID-back" sh -c 'chmod +x mvnw && ./mvnw -B -ntp test'
                '''
            }
            post {
                always {
                    sh '''
                        rm -rf back/target/surefire-reports && mkdir -p back/target
                        docker cp "$CI_ID-back:/app/target/surefire-reports" back/target/ || true
                    '''
                    junit allowEmptyResults: true, testResults: 'back/target/surefire-reports/*.xml'
                }
            }
        }

        stage('Front: lint y build') {
            when {
                expression { env.CORRER_PRUEBAS == 'true' }
            }
            steps {
                sh '''
                    docker run -d --name "$CI_ID-front" -w /app -v prestalab-ci-npm:/root/.npm \
                        node:24-alpine tail -f /dev/null
                    tar -C front --exclude=./node_modules --exclude=./dist -cf - . | docker cp - "$CI_ID-front:/app"
                    docker exec "$CI_ID-front" sh -c 'npm ci --no-audit --no-fund && npm run lint && npm run build'
                '''
            }
        }

        stage('Desplegar') {
            when {
                expression { env.RAMA == 'test' || env.RAMA == 'prod' }
            }
            environment {
                // El .env del ambiente (Secret file). Las variables de abajo le ganan al archivo.
                ENV_FILE = credentials("prestalab-env-${env.RAMA}")
                PROYECTO = "prestalab-${env.RAMA}"
                TAG = "${env.RAMA}"
            }
            stages {
                stage('Elegir red') {
                    steps {
                        script {
                            // docker compose lee COMPOSE_FILE en todas las etapas que siguen.
                            // En la EC2 tiene que existir la red proxy: sin ella no hay a dónde publicar.
                            def hayProxy = sh(script: 'docker network inspect proxy > /dev/null 2>&1', returnStatus: true) == 0
                            if (!hayProxy) {
                                error('No existe la red Docker "proxy": se necesita el nginx compartido de ~/environment.')
                            }
                            env.COMPOSE_FILE = 'docker-compose.yml:docker-compose.proxy.yml'
                            echo "Red proxy: sin puertos en el host, alias ${env.PROYECTO}-front"
                        }
                    }
                }

                stage('Parar servicios') {
                    steps {
                        echo 'Deteniendo contenedores (el volumen de fotos se queda)'
                        sh 'docker compose -p "$PROYECTO" --env-file "$ENV_FILE" down || true'
                    }
                }

                stage('Eliminar imágenes') {
                    steps {
                        echo 'Eliminando imágenes anteriores del proyecto'
                        sh '''
                            IMAGENES=$(docker compose -p "$PROYECTO" --env-file "$ENV_FILE" config --images | grep '^prestalab/' | sort -u)
                            for IMAGEN in $IMAGENES; do
                                echo "Eliminando imagen $IMAGEN"
                                docker rmi "$IMAGEN" || true
                            done
                            # En la EC2 el disco es chico: fuera capas sueltas y caché de construcción.
                            # Nunca "system prune -a" ni "volume prune": hay otros proyectos en la instancia.
                            docker image prune -f
                            docker builder prune -f
                        '''
                    }
                }

                stage('Construir imágenes') {
                    steps {
                        echo 'Construyendo imágenes nuevas'
                        sh 'docker compose -p "$PROYECTO" --env-file "$ENV_FILE" build --no-cache'
                    }
                }

                stage('Levantar servicios') {
                    steps {
                        echo 'Levantando contenedores y esperando a que estén sanos'
                        sh 'docker compose -p "$PROYECTO" --env-file "$ENV_FILE" up -d --force-recreate --wait --wait-timeout 300'
                    }
                }

                stage('Prueba de humo') {
                    steps {
                        // Desde dentro del front (no hay puertos en el host): la salud responde a
                        // través de nginx y el back. Con reintentos por si Spring tarda.
                        sh '''
                            for i in $(seq 1 12); do
                                if docker compose -p "$PROYECTO" --env-file "$ENV_FILE" exec -T front \
                                    wget -qO- http://127.0.0.1/api/salud | grep -q '"ok"'; then
                                    echo "Salud OK"
                                    exit 0
                                fi
                                sleep 5
                            done
                            echo "La prueba de humo falló: /api/salud no respondió"
                            exit 1
                        '''
                        echo "Desplegado ${env.RAMA} (${env.COMPOSE_FILE})"
                    }
                }
            }
        }
    }

    post {
        always {
            sh '''
                if [ -n "$CI_ID" ]; then
                    docker rm -f "$CI_ID-back" "$CI_ID-front" > /dev/null 2>&1 || true
                fi
            '''
        }
        success { echo "Pipeline en verde (${env.RAMA} #${env.BUILD_NUMBER})" }
        failure { echo "Pipeline en rojo: revisa la etapa marcada (${env.RAMA} #${env.BUILD_NUMBER})" }
    }
}
