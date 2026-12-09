# Imagen del back (Spring Boot). Multietapa: compila con el JDK y corre con el JRE.
# Las pruebas no corren aquí: las corre ./mvnw test en local y en Jenkins (perfil test con H2).

# ---------- 1. Compilación ----------
FROM eclipse-temurin:21-jdk-jammy AS compilacion
WORKDIR /fuente

# Primero el wrapper y el pom: las dependencias quedan en caché mientras no cambie el pom.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -B dependency:go-offline

COPY src/ src/
RUN ./mvnw -q -B -DskipTests package \
    && cp target/prestalab-*.jar app.jar

# ---------- 2. Ejecución ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Usuario sin privilegios; la carpeta de fotos es suya (se monta como volumen).
RUN addgroup -S prestalab && adduser -S prestalab -G prestalab \
    && mkdir -p /app/datos/fotos && chown prestalab:prestalab /app/datos/fotos
USER prestalab

COPY --from=compilacion /fuente/app.jar app.jar

# Heap con límite fijo: la EC2 tiene 3.8 GB para todos (el compose lo cambia con JAVA_OPTS).
ENV FOTOS_DIR=/app/datos/fotos \
    JAVA_OPTS="-Xmx256m -XX:+UseSerialGC"
VOLUME /app/datos/fotos
EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=5 \
    CMD wget -qO- http://localhost:8080/api/salud | grep -q '"ok"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
