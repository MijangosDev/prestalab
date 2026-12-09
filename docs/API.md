# API de PrestaLab

Todas las rutas empiezan con `/api`. Salvo las marcadas como **pública**, piden la cabecera
`Authorization: Bearer <token>` que entrega el inicio de sesión.

## Errores

Todos los errores responden con el mismo JSON:

```json
{ "estado": 400, "mensaje": "Revisa los datos del formulario",
  "campos": { "correo": "El correo no es válido" }, "hora": "2026-12-09T18:00:00Z" }
```

| Código | Cuándo |
|---|---|
| 400 | Datos inválidos (`campos` trae el error de cada campo) |
| 401 | Sin sesión, token vencido o credenciales incorrectas |
| 403 | El rol no tiene permiso |
| 404 | No existe |
| 409 | Duplicado o la operación choca con el estado actual |
| 413 | Archivo demasiado grande |
| 429 | Demasiados intentos de inicio de sesión |

## Salud y sesión

| Método | Ruta | Quién | Descripción |
|---|---|---|---|
| GET | `/salud` | pública | Estado del servicio |
| POST | `/auth/login` | pública | `{correo, password}` → `{token, expira, usuario}` |
| GET | `/auth/yo` | cualquiera | Usuario dueño del token |

## Categorías

| Método | Ruta | Quién | Descripción |
|---|---|---|---|
| GET | `/categorias` | cualquiera | Activas (el SuperAdmin ve también las inactivas) |
| GET | `/categorias/{id}` | cualquiera | Detalle |
| POST | `/categorias` | SUPERADMIN | `{nombre, descripcion?, activo?}` |
| PUT | `/categorias/{id}` | SUPERADMIN | Igual que POST |
| DELETE | `/categorias/{id}` | SUPERADMIN | 409 si tiene equipos |

## Laboratorios

| Método | Ruta | Quién | Descripción |
|---|---|---|---|
| GET | `/laboratorios` | cualquiera | Activos (el SuperAdmin ve también los inactivos) |
| GET | `/laboratorios/mios` | ENCARGADO | Laboratorios que atiende |
| GET | `/laboratorios/{id}` | cualquiera | Detalle con encargados |
| POST | `/laboratorios` | SUPERADMIN | `{nombre, edificio, ubicacion?, activo?, encargadoIds?}` |
| PUT | `/laboratorios/{id}` | SUPERADMIN | Igual que POST |
| DELETE | `/laboratorios/{id}` | SUPERADMIN | 409 si tiene equipos o préstamos |

## Equipos

| Método | Ruta | Quién | Descripción |
|---|---|---|---|
| GET | `/equipos?estado&laboratorioId&categoriaId&texto` | cualquiera | Búsqueda. El SOLICITANTE solo ve disponibles de catálogos activos |
| GET | `/equipos/{id}` | cualquiera | Detalle |
| POST | `/equipos` | SUPERADMIN | `{numeroInventario, nombre, descripcion?, categoriaId, laboratorioId, estado?}` |
| PUT | `/equipos/{id}` | SUPERADMIN | Igual que POST |
| DELETE | `/equipos/{id}` | SUPERADMIN | 409 si aparece en préstamos (se da de baja) |
| PUT | `/equipos/{id}/foto` | SUPERADMIN | `multipart/form-data`, campo `archivo` (JPG, PNG o WEBP, máx. 5 MB) |
| DELETE | `/equipos/{id}/foto` | SUPERADMIN | Quita la foto |
| GET | `/equipos/{id}/foto?v={fotoVersion}` | pública | La imagen (para `<img>`) |

Estados de equipo: `DISPONIBLE`, `PRESTADO`, `MANTENIMIENTO`, `BAJA`. `PRESTADO` solo lo asigna
el flujo de préstamos.

## Usuarios (solo SUPERADMIN)

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/usuarios?rol&activo&texto` | Búsqueda |
| GET | `/usuarios/{id}` | Detalle |
| POST | `/usuarios` | `{nombre, correo, matricula?, rol, password}` |
| PUT | `/usuarios/{id}` | `{nombre, correo, matricula?, rol, activo}` |
| PUT | `/usuarios/{id}/password` | `{password}`: restablecer contraseña |
| DELETE | `/usuarios/{id}` | 409 si tiene préstamos o sanciones (se desactiva) |

Contraseñas: de 8 a 72 caracteres, con letras y números. El SuperAdmin no puede quitarse el rol,
desactivarse ni eliminarse, y siempre debe quedar al menos un SuperAdmin activo.
