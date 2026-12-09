# PrestaLab: alcance del proyecto

## 1. Problemática

En los laboratorios de la universidad, el préstamo de equipo (laptops, proyectores, kits de
electrónica, cables, etc.) se registra en libretas o en hojas de Excel. Esto provoca que:

- Se pierdan o se dañen equipos sin saber quién los tenía.
- Los alumnos no sepan qué equipo está disponible hasta que llegan al laboratorio.
- El encargado no tenga control de los préstamos vencidos ni de quién incumple.
- No haya historial ni datos para decidir qué equipo comprar o reparar.

## 2. Objetivo

Desarrollar una aplicación web progresiva (PWA) que permita **solicitar, aprobar, entregar y
devolver** equipo de laboratorio, con control de disponibilidad, vencimientos y sanciones, y con
acceso diferenciado por rol.

## 3. Roles

| Rol | Descripción |
|---|---|
| **SUPERADMIN** | Administra los catálogos y los usuarios del sistema |
| **ENCARGADO** | Responsable de uno o más laboratorios; atiende los préstamos |
| **SOLICITANTE** | Alumno o docente que pide equipo prestado |

## 4. Módulos por rol

### SuperAdmin
- CRUD de **laboratorios** (nombre, edificio, ubicación, encargados asignados).
- CRUD de **categorías** de equipo (laptop, proyector, kit, cable...).
- CRUD de **equipos** (número de inventario, nombre, categoría, laboratorio, estado, foto).
- CRUD de **usuarios** (alta, rol, activar/desactivar, restablecer contraseña).
- Tablero general: préstamos activos, vencidos, equipos más pedidos, equipos en reparación.

### Encargado
- Bandeja de **solicitudes** de sus laboratorios: aprobar o rechazar (con motivo).
- Registrar **entrega** y **devolución** (con estado en que regresa el equipo).
- Ver préstamos **vencidos** y registrar **sanciones** (retraso, daño, pérdida).
- Cambiar el estado de un equipo (disponible, en mantenimiento, dado de baja).

### Solicitante
- **Catálogo** de equipo disponible, con filtro por laboratorio y categoría.
- **Solicitar** préstamo de uno o varios equipos con fecha y hora de devolución.
- **Mis préstamos**: estado, fecha límite, historial; cancelar una solicitud pendiente.
- Ver sus **sanciones** activas (con una sanción activa no puede solicitar).

## 5. Flujo del préstamo

```
SOLICITADO ──aprobar──> APROBADO ──entregar──> ENTREGADO ──devolver──> DEVUELTO
    │                      │                       │
    ├─rechazar─> RECHAZADO  └─cancelar─> CANCELADO  └─(pasa la fecha límite)─> VENCIDO ──devolver──> DEVUELTO
    └─cancelar─> CANCELADO
```

Estados del equipo: `DISPONIBLE`, `PRESTADO`, `MANTENIMIENTO`, `BAJA`.

## 6. Modelo de datos (inicial)

| Tabla | Campos principales |
|---|---|
| `usuario` | id, nombre, correo, matrícula, contraseña (hash), rol, activo |
| `laboratorio` | id, nombre, edificio, ubicación, activo |
| `laboratorio_encargado` | laboratorio_id, usuario_id |
| `categoria` | id, nombre, descripción, activo |
| `equipo` | id, numero_inventario, nombre, descripción, foto, estado, categoria_id, laboratorio_id |
| `prestamo` | id, solicitante_id, laboratorio_id, estado, fecha_solicitud, fecha_devolucion_limite, fecha_entrega, fecha_devolucion, atendido_por, motivo, observaciones |
| `prestamo_equipo` | id, prestamo_id, equipo_id, estado_devolucion (BUENO, DANADO, PERDIDO) |
| `sancion` | id, usuario_id, prestamo_id, tipo, motivo, fecha_inicio, fecha_fin, activa, registrada_por |

## 7. Seguridad (cláusula 1 de la rúbrica)

- Inicio de sesión con correo y contraseña; contraseñas con **BCrypt**.
- **JWT** en cada petición (firmado con HS256, con emisor y expiración).
- Bloqueo temporal (15 min) tras **5 intentos fallidos** de inicio de sesión.
- Mismo mensaje si el correo no existe o la contraseña es incorrecta.
- **SuperAdmin inicial** creado al arrancar desde variables de entorno.
- Errores en un formato JSON único, sin exponer detalles internos.
- Validación de **roles y permisos** en el back (`@PreAuthorize`) y rutas protegidas en el front.
- **Validación de datos** en el back (Bean Validation) y en los formularios del front.
- Secretos (`JWT_SECRET`, contraseñas) solo por variables de entorno.

## 8. PWA (puntos extra)

- Instalable (manifest + service worker).
- Sin conexión: el solicitante puede consultar sus préstamos y fechas límite guardados, y la
  interfaz muestra un aviso de **"Estás fuera de línea"**.

## 9. Tecnologías

| Capa | Tecnología |
|---|---|
| Back | Java 21, Spring Boot 3, Spring Security, Spring Data JPA |
| Front | React + Vite |
| Base de datos | MySQL 8.4 |
| Infraestructura | Docker, Docker Compose, Jenkins, nginx (AWS EC2) |

## 10. Plan de trabajo (por partes)

| # | Parte | Rama |
|---|---|---|
| 1 | Alcance y estructura del repositorio | `main` (subida inicial) |
| 2 | Back: proyecto base y configuración por variables de entorno | `feat/back-base` |
| 3 | Back: entidades y repositorios | `feat/back-modelo` |
| 4 | Back: seguridad (login, JWT, roles) y SuperAdmin inicial | `feat/back-seguridad` |
| 5 | Back: CRUD de catálogos | `feat/back-catalogos` |
| 6 | Back: préstamos y su flujo | `feat/back-prestamos` |
| 7 | Back: sanciones y tablero | `feat/back-sanciones` |
| 8 | Front: proyecto base, rutas y login | `feat/front-base` |
| 9 | Front: módulo SuperAdmin | `feat/front-admin` |
| 10 | Front: módulo Encargado | `feat/front-encargado` |
| 11 | Front: módulo Solicitante | `feat/front-solicitante` |
| 12 | PWA y modo sin conexión | `feat/pwa` |
| 13 | Docker y docker-compose | `feat/docker` |
| 14 | Jenkinsfile, `.env.example` y `PARA_CRIS.md` | `feat/ci` |

Cada parte sale de `develop` y regresa a `develop` por Pull Request.
Flujo de despliegue: `main` → `develop` → PR → `test` → PR → `prod`.
