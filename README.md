# PrestaLab

Sistema de préstamo de equipo de laboratorio. Los alumnos y docentes solicitan equipo, los
encargados aprueban, entregan y reciben las devoluciones, y el SuperAdmin administra los
catálogos. Incluye control de vencimientos, sanciones y modo sin conexión (PWA).

Proyecto integrador: 10º A, IDyGS, *Gestión del proceso de desarrollo de software*.

## Estructura

```
back/    API REST (Spring Boot)
front/   Aplicación web (React + Vite, PWA)
docs/    Documentación del proyecto
```

## Correr en local

Requisitos: Java 21, Node 22 y MySQL (o MariaDB) en el puerto 3306.

```bash
# 1. Back: copia back/.env.example a back/.env y llena tus datos
cd back
./mvnw spring-boot:run          # http://localhost:8080/api/salud

# 2. Front (en otra terminal)
cd front
npm install
npm run dev                     # http://localhost:5173
```

El back crea la base y el SuperAdmin inicial (datos de `SUPERADMIN_*` en `back/.env`) la
primera vez que arranca. Pruebas del back: `cd back && ./mvnw test`.

## Documentación

- [Alcance del proyecto](docs/ALCANCE.md)
- [API REST](docs/API.md)

## Ramas

| Rama | Uso |
|---|---|
| `main` | Subida inicial (no se modifica) |
| `develop` | Desarrollo; las ramas `feat/...` regresan aquí por Pull Request |
| `test` | Ambiente de pruebas (recibe PR desde `develop`) |
| `prod` | Producción (recibe PR desde `test`) |
