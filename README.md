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
