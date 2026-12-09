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
| PUT | `/equipos/{id}/estado` | ENCARGADO, SUPERADMIN | `{estado}`. El encargado, solo en sus laboratorios y entre DISPONIBLE y MANTENIMIENTO |
| DELETE | `/equipos/{id}` | SUPERADMIN | 409 si aparece en préstamos (se da de baja) |
| PUT | `/equipos/{id}/foto` | SUPERADMIN | `multipart/form-data`, campo `archivo` (JPG, PNG o WEBP, máx. 5 MB) |
| DELETE | `/equipos/{id}/foto` | SUPERADMIN | Quita la foto |
| GET | `/equipos/{id}/foto?v={fotoVersion}` | pública | La imagen (para `<img>`) |

Estados de equipo: `DISPONIBLE`, `PRESTADO`, `MANTENIMIENTO`, `BAJA`. `PRESTADO` solo lo asigna
el flujo de préstamos.

## Préstamos

| Método | Ruta | Quién | Descripción |
|---|---|---|---|
| POST | `/prestamos` | SOLICITANTE | `{equipoIds[], fechaDevolucionLimite, motivo?}` |
| GET | `/prestamos/mios` | SOLICITANTE | Sus préstamos, del más reciente al más antiguo |
| PUT | `/prestamos/{id}/cancelar` | SOLICITANTE | Solo los suyos, mientras estén solicitados o aprobados |
| GET | `/prestamos/bandeja?estado=...` | ENCARGADO, SUPERADMIN | Por atender (sin `estado`: los abiertos). El encargado solo ve sus laboratorios |
| PUT | `/prestamos/{id}/aprobar` | ENCARGADO, SUPERADMIN | SOLICITADO → APROBADO |
| PUT | `/prestamos/{id}/rechazar` | ENCARGADO, SUPERADMIN | `{motivo}`: SOLICITADO o APROBADO → RECHAZADO |
| PUT | `/prestamos/{id}/entregar` | ENCARGADO, SUPERADMIN | APROBADO → ENTREGADO; los equipos pasan a PRESTADO |
| PUT | `/prestamos/{id}/devolver` | ENCARGADO, SUPERADMIN | `{equipos:[{equipoId, estado}], observaciones?}`: ENTREGADO o VENCIDO → DEVUELTO |
| GET | `/prestamos?estado&laboratorioId` | SUPERADMIN | Historial completo |
| GET | `/prestamos/{id}` | dueño, encargado del laboratorio o SUPERADMIN | Detalle |

Reglas:
- De 1 a 5 equipos, todos del mismo laboratorio, disponibles y sin apartar en otro préstamo aprobado.
- Devolución entre 30 minutos y 14 días después de pedir.
- Máximo 3 préstamos abiertos por persona. No se puede pedir con una sanción vigente ni con un
  préstamo vencido.
- Al devolver, cada equipo regresa `BUENO` (vuelve a DISPONIBLE), `DANADO` (pasa a MANTENIMIENTO)
  o `PERDIDO` (pasa a BAJA).
- `atrasado` en la respuesta indica que se pasó (o se está pasando) de la fecha límite.
- Cada 5 minutos, lo entregado que pasó su fecha límite pasa a VENCIDO, y lo solicitado o aprobado
  que nunca se entregó se cancela.

## Sanciones

| Método | Ruta | Quién | Descripción |
|---|---|---|---|
| POST | `/sanciones` | ENCARGADO, SUPERADMIN | `{prestamoId, tipo, motivo, dias}`: sanciona al solicitante del préstamo |
| PUT | `/sanciones/{id}/levantar` | ENCARGADO, SUPERADMIN | La termina antes de tiempo |
| GET | `/sanciones?vigentes=true` | ENCARGADO, SUPERADMIN | El encargado ve las de sus laboratorios |
| GET | `/sanciones/mias` | SOLICITANTE | Sus sanciones |

Tipos: `RETRASO`, `DANO`, `PERDIDA`. Duración de 1 a 90 días. Solo por préstamos entregados,
vencidos o devueltos, y una sola sanción activa por préstamo. `vigente` indica que está activa y no
ha terminado: mientras tanto, el usuario no puede pedir préstamos.

## Tablero

| Método | Ruta | Quién | Descripción |
|---|---|---|---|
| GET | `/tablero` | ENCARGADO, SUPERADMIN | Indicadores (el encargado, solo de sus laboratorios) |

```json
{ "prestamos": { "SOLICITADO": 2, "APROBADO": 0, "ENTREGADO": 1, "VENCIDO": 0, "...": 0 },
  "equipos": { "DISPONIBLE": 10, "PRESTADO": 1, "MANTENIMIENTO": 0, "BAJA": 0 },
  "sancionesVigentes": 0,
  "masPedidos": [ { "id": 1, "nombre": "Laptop Dell", "numeroInventario": "LAP-001", "veces": 4 } ],
  "porVencer": [ { "prestamoId": 7, "solicitante": "Alumno Demo", "laboratorio": "Lab Redes",
                   "fechaDevolucionLimite": "2026-12-10T18:00:00Z" } ] }
```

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
