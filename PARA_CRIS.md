# PrestaLab: lo que hay que configurar en la EC2

Lista para Cris. PrestaLab se despliega igual que GC-Confort: Jenkins (apt) corre el
`Jenkinsfile`, que levanta `docker-compose.yml` + `docker-compose.proxy.yml` con el nombre de
proyecto `prestalab-test` o `prestalab-prod`. Aquí no hay contraseñas: esas se pasan por separado.

| Ambiente | Rama | URL |
|---|---|---|
| test | `test` | `https://leocrisvi-test.duckdns.org/prestalab/` |
| prod | `prod` | `https://leocrisvi.duckdns.org/prestalab/` |

## 1. Usuario de MySQL en `mysql-compartido`

Un solo usuario `prestalab` con permisos sobre las dos bases (el back las crea si no existen):

```sql
CREATE USER 'prestalab'@'%' IDENTIFIED BY '<contraseña>';
GRANT ALL PRIVILEGES ON prestalab_test.* TO 'prestalab'@'%';
GRANT ALL PRIVILEGES ON prestalab_prod.* TO 'prestalab'@'%';
FLUSH PRIVILEGES;
```

## 2. Credenciales en Jenkins

Dos credenciales tipo **Secret file** (un `.env` cada una):

| ID | Contenido |
|---|---|
| `prestalab-env-test` | `.env` de test |
| `prestalab-env-prod` | `.env` de prod |

Variables de cada `.env` (la plantilla completa está en `.env.example`):

| Variable | test | prod |
|---|---|---|
| `DB_NAME` | `prestalab_test` | `prestalab_prod` |
| `DB_USERNAME` | `prestalab` | `prestalab` |
| `DB_PASSWORD` | la del paso 1 | la del paso 1 |
| `JWT_SECRET` | `openssl rand -hex 32` | **otro distinto** |
| `JWT_EXPIRACION_MINUTOS` | `480` | `480` |
| `SUPERADMIN_NOMBRE` | `Administrador` | `Administrador` |
| `SUPERADMIN_CORREO` | lo da Leo | lo da Leo |
| `SUPERADMIN_PASSWORD` | lo da Leo | **otra distinta** |
| `JAVA_OPTS` | `-Xmx256m -XX:+UseSerialGC` | `-Xmx256m -XX:+UseSerialGC` |

`DB_HOST` no va en el `.env`: lo pone `docker-compose.proxy.yml` (`mysql-compartido`).
`PROYECTO`, `TAG` y `COMPOSE_FILE` los pone el `Jenkinsfile`.

## 3. Jobs en Jenkins

| Job | Tipo | Rama | Script |
|---|---|---|---|
| `prestalab-test` | Pipeline from SCM | `*/test` | `Jenkinsfile` |
| `prestalab-prod` | Pipeline from SCM | `*/prod` | `Jenkinsfile` |

- Repositorio: `https://github.com/MijangosDev/prestalab.git`.
- Trigger: **GitHub hook trigger for GITScm polling**.
- La rama `develop` no tiene job en la EC2 (solo corre pruebas, no despliega).

## 4. Webhook del repo

Lo crea Leo (es el dueño del repo; Cris no tiene permisos de admin en él):

- Payload URL: `http://34.202.187.146:8080/github-webhook/` (con la `/` final).
- Content type: `application/json`.
- Eventos: solo **push**. Revisar que el ping responda 200.

## 5. Proxy compartido (`~/environment`)

Agregar en los **dos** `server` de 443, cada uno con su contenedor, y probar con `nginx -t` antes
de recargar:

```nginx
# server de leocrisvi.duckdns.org (prod)
location /prestalab/ {
    set $app prestalab-prod-front;
    rewrite ^/prestalab/(.*)$ /$1 break;
    proxy_pass http://$app:80;
    client_max_body_size 10m;
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_set_header X-Forwarded-Proto $scheme;
}
```

En el `server` de `leocrisvi-test.duckdns.org` es igual, con `prestalab-test-front`.

## 6. Qué deja PrestaLab en la instancia

| Recurso | Nombre |
|---|---|
| Contenedores | `prestalab-test-back-1`, `prestalab-test-front-1` (y los de `prestalab-prod`) |
| Imágenes | `prestalab/back:test`, `prestalab/front:test`, `prestalab/back:prod`, `prestalab/front:prod` |
| Volúmenes | `prestalab-test_fotos`, `prestalab-prod_fotos` (fotos de equipos: no borrar) |
| Volúmenes de CI | `prestalab-ci-maven`, `prestalab-ci-npm` (caché, se pueden borrar) |
| Redes | Usa las externas `proxy` y `db`; no publica puertos en el host |

El pipeline nunca corre `docker compose down -v`, `docker system prune -a` ni `docker volume prune`,
y no toca nada de `gc-` ni `mysql-compartido`.
