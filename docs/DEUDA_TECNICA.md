# Deuda técnica — FoodHelp

## Cuentas
- Registro con verificación de correo (hoy se puede registrar un correo inexistente).
- Recuperación de contraseña (requiere proveedor de correo; sin verificación de correo, los usuarios con correos inexistentes no podrían recuperarla). Alternativa sin correo: códigos de recuperación de un solo uso.
- Cambio de contraseña autenticado (`PATCH /api/usuarios/me/password`, con token nuevo y cierre de las demás sesiones).
- Refresh tokens (hoy el JWT dura 7 días sin refresh).
- Límite de intentos del registro; los límites actuales viven en memoria (por instancia).

## Notificaciones push (FCM)
- Diseño previsto: tabla `dispositivos_fcm` (usuario, token único, plataforma, fechas), `PUT /api/usuarios/me/dispositivos` (idempotente, máx. 10 por usuario) y `POST /api/usuarios/me/dispositivos/baja`; interfaz `NotificadorPush` con implementación real (`firebase-admin`) y otra vacía si `app.fcm.enabled=false`; una notificación diaria resumen por hogar ("N por vencer, M vencidos") mientras existan artículos con alerta; los tokens inválidos se purgan; un fallo de FCM nunca aborta el monitoreo; logout y eliminación de cuenta borran los dispositivos. Credenciales de Firebase fuera del repo y de la imagen. Con más de una instancia hace falta ShedLock para no duplicar envíos.

## Inventario y recetas
- `ArticuloDTO` no incluye `diasRestantes` ni `vencido` (solo la alerta los trae). El cliente deriva la urgencia del inventario a partir de `fechaVencimiento` con un `Clock` en `America/Santiago`, solo para mostrar (ver `docs/ADR/0004-arquitectura-cliente-android.md` y `docs/DISENO_ANDROID.md`). Lo ideal es que el servidor los entregue en el artículo para que cliente y alertas compartan la misma fuente.
- Diccionario español→inglés en el servidor para artículos sin `nombreIngles` (Spoonacular solo entiende inglés).
- RF-04 filtros de inventario (categoría y búsqueda), RF-07 autocompletado de nombres.
- Renombrar un artículo no actualiza `nombreProducto` de su alerta: `InventarioService.actualizarArticulo` solo sincroniza la alerta cuando cambia `fechaVencimiento`, y `MonitorCaducidadService` tampoco corrige el nombre de las alertas existentes.
- `GET /api/recetas/sugerencias` responde 200 con `[]` cuando Spoonacular falla o falta la clave (`RecetaIntegrationService.obtenerRecetasPorIngredientes`), mientras que `GET /api/recetas/{id}` responde 502 (`SERVICIO_EXTERNO_NO_DISPONIBLE`); el cliente no puede distinguir «sin recetas» de «proveedor caído».
- Traducir al español el contenido de las recetas de Spoonacular: título, ingredientes y pasos llegan en inglés.

## Plataforma y operación
- ShedLock para el cron con varias instancias.
- `all-open` para las entidades (hoy son `final` y los `LAZY` no generan proxies).
- El `Dockerfile` fija `-Duser.timezone=America/Santiago`, pero un comentario de `MonitorCaducidadService` y `docs/API_CONTRACT.md` dicen que la JVM corre en UTC; alinear el comentario y la documentación con la zona real.
- Pruebas contra PostgreSQL con Testcontainers (hoy los tests usan H2 y las migraciones solo las valida la CI).
- Digest fijo de las imágenes Docker; TLS en el proxy inverso; CD (publicar imagen).
