# Diseño del cliente Android (FoodHelp)

Documento de referencia del cliente Android: pantallas, navegación, tema, componentes, urgencia, errores y textos. Complementa `docs/ADR/0004-arquitectura-cliente-android.md` y se apoya en el contrato HTTP de `docs/API_CONTRACT.md`.

## Principios
Cliente ligero: el servidor decide el negocio, el cliente muestra. Material 3, un solo `Scaffold` raíz, sin offline. No inventes pantallas, campos ni acciones que no estén aquí o en el contrato. Todo texto de interfaz va en `strings.xml` o `plurals.xml` (español de Chile, tuteo).

## Pantallas, rutas y endpoints
| Pantalla | Ubicación | Barra inferior | Endpoints | Fila |
|---|---|---|---|---|
| Apertura | raíz (decide destino) | no | `GET /api/usuarios/me` | FE-10 |
| Login | auth | no | `POST /api/auth/login` | FE-11 |
| Registro | auth | no | `POST /api/auth/registro` | FE-11 |
| BienvenidaHogar | hogar | no | (ninguno) | FE-13 |
| CrearHogar | hogar | no | `POST /api/hogares` | FE-13 |
| UnirseHogar | hogar | no | `POST /api/hogares/unirse` | FE-13 |
| CodigoCreado | hogar | no | (datos de la respuesta de crear) | FE-13 |
| Inventario | pestaña 1 | sí | `GET /api/inventario`, `PATCH /api/inventario/{id}/restar` | FE-14 |
| AgregarProducto | hoja sobre Inventario | — | `POST /api/inventario` | FE-14 |
| DetalleProducto | pila | no | `GET /api/inventario/{id}`, `PATCH .../restar`, `DELETE /api/inventario/{id}` | FE-15 |
| EditarProducto | pila | no | `PATCH /api/inventario/{id}` | FE-15 |
| Alertas | pila (desde la campana) | no | `GET /api/alertas?leida=`, `PATCH /api/alertas/{id}/leida`, `POST /api/alertas/marcar-todas-leidas` | FE-16 |
| Contador de la campana | barra superior | — | `GET /api/alertas/no-leidas/contador` → `{noLeidas}` | FE-16 |
| MiHogar | pestaña 3 | sí | `GET /api/hogares/{codigoHogar}`, `DELETE /api/hogares/miembros/{usuarioId}`, `POST /api/hogares/salir` | FE-17 |
| Recetas | pestaña 2 | sí | `GET /api/recetas/sugerencias` | FE-18 |
| DetalleReceta | pila | no | `GET /api/recetas/{id}` | FE-18 |
| Cuenta | pila (desde el avatar) | no | `POST /api/usuarios/me/logout`, `POST /api/usuarios/me/eliminar` | FE-12 |

## Navegación
- Barra inferior siempre en este orden: **Inventario** (inicio), **Recetas**, **Hogar**. Una sola `NavigationBar` en el `Scaffold` raíz, visible solo en las tres pestañas.
- Barra superior igual en las tres pestañas: título, campana con contador (`BadgedBox`, "99+") y avatar que abre Cuenta. Las demás pantallas llevan flecha atrás.
- Apertura valida sesión y `GET /api/usuarios/me`: sin sesión → Login; sin hogar → BienvenidaHogar; con hogar → Inventario. Sin red en la apertura: pantalla con Reintentar, sin cerrar sesión.
- 401 en ruta protegida → Login con la pila limpia. 403/409 `SIN_HOGAR` → BienvenidaHogar con la pila limpia y descarte de los datos en memoria del hogar anterior. Ambos se resuelven desde un único punto.

## Tema (`core/ui/theme`)
`dynamicColor` desactivado. Fondos planos, sin degradados. Sigue el modo del sistema.

| Rol | Claro | Oscuro |
|---|---|---|
| primary / onPrimary | #2E6B3F / #FFFFFF | #95D5A0 / #00391A |
| primaryContainer / onPrimaryContainer | #B0F1BA / #00210C | #13522A / #B0F1BA |
| background | #F8FAF4 | #101510 |
| surfaceContainer (tarjetas) | #ECEFE8 | #1C211C |
| onSurface | #191D18 | #E0E4DC |
| Vencido (fondo / texto) | #FFDAD6 / #410002 | #93000A / #FFDAD6 |
| 0 a 3 días | #FFDDB3 / #2A1800 | #653E00 / #FFDDB3 |
| 4 a 10 días | #F6E587 / #201C00 | #514700 / #F6E587 |
| Más de 10 días | surfaceContainer / onSurface | surfaceContainer / onSurface |

Los colores de urgencia van en un `CompositionLocal` propio. Roboto del sistema. Esquinas: 12 dp en tarjetas, 28 dp en hojas. Espaciado en múltiplos de 4 dp, margen 16 dp.

## Componentes (`core/ui/component`), sin estado propio y con `@Preview` claro y oscuro
| Componente | Base | Regla |
|---|---|---|
| `FoodTopBar` | `TopAppBar` | Variante de pestaña (campana y avatar) y de retorno |
| `FoodBottomBar` | `NavigationBar` | 3 destinos en orden fijo |
| `UrgencyChip` | `Surface` + `Row` | Ícono y texto; no clickeable; mismo en inventario y alertas |
| `FoodFilterChip` | `FilterChip` | Seleccionado: primaryContainer |
| `ProductRow` | `Card` + `Row` | Un solo ícono genérico de producto, nombre, "N unid. · Categoría", chip en la tercera línea, botón "−1" de 48 dp |
| `InfoTag` | `Surface` | Dato no interactivo (minutos, porciones, "Receta en inglés") |
| `PrimaryButton` | `Button` | Estado de carga y bloqueo de doble envío |
| `LoadingSkeleton`, `EmptyState`, `ErrorState` | Compose | `EmptyState` con acción opcional; `ErrorState` con Reintentar |

Sin `material-icons-extended`: usa vectores propios en `res/drawable` para los íconos que falten.

## Urgencia
- Niveles (función pura en `core/util`, sin textos): `VENCIDO` (dias < 0), `PRONTO` (0 a 3), `PROXIMO` (4 a 10), `HOLGADO` (> 10).
- **Fuente de `dias`:** en **Alertas** se usan `diasRestantes` y `vencido` del servidor. En **Inventario** el artículo no trae esos campos: se calcula `dias = fechaVencimiento − hoy` en días, con `hoy` tomado de un `Clock` inyectado con zona fija `America/Santiago` (la del servidor, nunca la del teléfono). Es solo para mostrar y no decide nada del negocio; `vencido` ⇔ `dias < 0`, igual que el servidor. Nunca uses `LocalDate.now()` sin `Clock`.
- El servidor recalcula las alertas una vez al día (08:00): antes de esa hora una alerta puede diferir un día del inventario. Está aceptado; no lo "corrijas" en el cliente.
- Textos con `plurals`: `vencido` → "Venció ayer" (−1) o "Venció hace N días"; 0 → "Vence hoy"; 1 → "Vence mañana"; N → "Vence en N días".

## Categorías (enum del servidor → texto)
LACTEOS "Lácteos" · CARNES "Carnes" · VEGETALES "Vegetales" · FRUTAS "Frutas" · BEBIDAS "Bebidas" · PANADERIA "Panadería" · DESPENSA "Despensa" · CONGELADOS "Congelados" · OTROS "Otros" (por defecto). Un valor desconocido se muestra como "Otros".

## Pantallas (detalle)
- **Login:** correo y contraseña. **Registro:** nombre (máx 100), correo (máx 254), contraseña (8 a 72). Sin recuperación de contraseña ni verificación de correo (deuda). Autofill de contraseñas con la API estable del BOM; si no hay, omítelo y anótalo.
- **BienvenidaHogar:** Crear, Unirme con código, acceso a Cuenta.
- **CrearHogar:** nombre (máx 100). **CodigoCreado:** código de 10 caracteres, Compartir (hoja de Android), Copiar, Continuar.
- **UnirseHogar:** 10 caracteres alfanuméricos, mayúsculas automáticas, contador (el servidor acepta hasta 32; la interfaz limita a 10, que es el largo real del código).
- **Inventario:** filtros Todos (por defecto, con secciones Vencidos / Próximos 10 días / Más adelante), Vencidos, Próx. 10 días, Más adelante, cada uno con contador. Orden del servidor (fecha ascendente, luego id). Botón flotante "Agregar". Se cargan todas las páginas: `size=100` y se sigue pidiendo hasta que una página traiga menos de 100. Restar la última unidad pide confirmación. Si la respuesta de restar trae `cantidad: 0`, la fila se quita.
- **AgregarProducto (`ModalBottomSheet`):** nombre (máx 120), cantidad (entero ≥ 1, parte en 1), vencimiento (Hoy, +3 días, +1 semana, +1 mes, Elegir fecha; nunca antes de `hoy` de Santiago). "Más opciones" plegado: categoría y nombre en inglés (máx 120). Botones Guardar y Guardar y agregar otro (limpia nombre y cantidad, conserva fecha y categoría). Si falla la red se conserva lo escrito.
- **DetalleProducto:** todos los campos, chip de urgencia, "Restar N" (el máximo es la cantidad actual; si N es todo, pide la misma confirmación), Editar y Eliminar con confirmación.
- **EditarProducto:** nombre, cantidad (mínimo 1: el 0 elimina en el servidor, usa Eliminar), vencimiento, categoría, nombre en inglés. **PATCH parcial: se envían solo los campos modificados; `fechaVencimiento` solo si el usuario la cambió** (un producto vencido no se puede editar reenviando su fecha). Borrar el nombre en inglés manda `""`. Aviso al salir con cambios sin guardar.
- **Alertas:** Todas / No leídas (N) / Leídas (parámetro `leida`); páginas de 50 al llegar al final. Cada alerta no leída tiene la acción "Marcar leída"; arriba "Marcar todas". Tocar una alerta abre `DetalleProducto(articuloId)` sin marcarla. No leídas con punto y fondo destacado. Texto fijo: "Las alertas desaparecen cuando el producto se acaba, se elimina o su fecha pasa de 10 días."
- **MiHogar:** nombre, código en fuente monoespaciada, Compartir, Copiar, integrantes (nombre y marca de propietario; no repetir el total en la tarjeta), menú de expulsar solo para el propietario y sobre otros integrantes, Salir del hogar. El diálogo de salida distingue integrante, propietario (pasa al más antiguo) y último integrante (`usuarios.size == 1`: se borra el hogar y su inventario).
- **Recetas:** tarjetas con imagen (`ContentScale.Crop`, 16:10, marcador si falta), título, "Tienes todo" (`missedIngredientCount == 0`) o "Te faltan N ingredientes". "Recetas en inglés" como `InfoTag`. Pull to refresh. Vacío por `INVENTARIO_VACIO`: "Agrega productos vigentes para ver qué puedes cocinar." Lista vacía con 200: "No encontramos sugerencias por ahora." con Reintentar (puede ser el proveedor caído).
- **DetalleReceta:** imagen con botón atrás, minutos y porciones (se ocultan si faltan), ingredientes (muestra `original`; si viene vacío, "cantidad unidad nombre"), pasos numerados; 502 con Reintentar.
- **Cuenta:** nombre, correo, permiso de avisos (FE-19), Cerrar sesión, Eliminar cuenta (pide contraseña y confirmación explícita). Cerrar sesión llama al servidor y luego `cerrar()`; si falla la red, el diálogo ofrece "Reintentar" y "Salir solo de este dispositivo".

## Errores por código (todos pasan por un único mapeo `ApiError` → mensaje y acción)
| Código (HTTP) | Dónde | Comportamiento y texto |
|---|---|---|
| `NO_AUTENTICADO` (401) | cualquier ruta protegida | Login con pila limpia: "Tu sesión expiró. Vuelve a entrar." Nunca por un 401 de `/api/auth/` |
| `CREDENCIALES_INVALIDAS` (401) | Login | Error en el formulario: "El correo o la contraseña no coinciden." |
| `SIN_HOGAR` (403 y 409) | cualquiera | BienvenidaHogar con pila limpia |
| `ACCESO_DENEGADO`, `HOGAR_AJENO` (403) | cualquiera | Snackbar "No tienes acceso a esto." (es un error del cliente: el cliente no usa rutas con `{hogarId}`) |
| `NO_PROPIETARIO` (403) | MiHogar | "Solo el propietario puede expulsar integrantes." y recargar el hogar |
| `EXPULSADO_DEL_HOGAR` (403) | UnirseHogar | "No puedes volver a unirte a ese hogar." |
| `CONTRASENA_INCORRECTA` (403) | Eliminar cuenta | Bajo el campo: "La contraseña no es correcta." Sin cerrar sesión |
| `VALIDACION` (400) | formularios | Mensaje bajo cada campo según `campos`; campo desconocido → snackbar genérico |
| `FECHA_VENCIMIENTO_PASADA` (400) | Agregar y Editar | Bajo la fecha: "La fecha no puede ser anterior a hoy." y recalcular "hoy" |
| `CANTIDAD_INSUFICIENTE` (400) | Restar | "Ya no queda esa cantidad." y recargar el producto |
| `INVENTARIO_VACIO` (400) | Recetas | Estado vacío de Recetas (también con solo productos vencidos) |
| `SOLICITUD_INVALIDA`, `JSON_MALFORMADO`, `PARAMETRO_INVALIDO`, `RUTA_NO_ENCONTRADA`, `METODO_NO_PERMITIDO`, `TIPO_CONTENIDO_NO_SOPORTADO` | cualquiera | Texto genérico (error del cliente; no registres datos del usuario) |
| `ARTICULO_NO_ENCONTRADO` (404) | detalle, edición, restar, eliminar | "Ese producto ya no está." Volver a Inventario y recargar |
| `ALERTA_NO_ENCONTRADA` (404) | Alertas | "Esa alerta ya no existe." y recargar |
| `HOGAR_NO_ENCONTRADO` (404) | UnirseHogar | "No encontramos un hogar con ese código." |
| `MIEMBRO_NO_ENCONTRADO` (404) | MiHogar | "Esa persona ya no está en el hogar." y recargar integrantes |
| `RECETA_NO_ENCONTRADA` (404) | DetalleReceta | "Esa receta ya no está disponible." Volver |
| `CORREO_YA_REGISTRADO` (409) | Registro | Bajo el correo: "Ese correo ya tiene una cuenta." |
| `USUARIO_YA_EN_HOGAR` (409) | CrearHogar, UnirseHogar | Recargar el perfil y abrir Inventario |
| `CONFLICTO` (409) | cualquiera | "Hubo un conflicto. Inténtalo otra vez." con reintento |
| `DEMASIADOS_INTENTOS` (429) | Login, UnirseHogar, Eliminar cuenta | "Fueron demasiados intentos. Espera un momento y prueba de nuevo." y botón bloqueado 30 s (el servidor no informa la espera) |
| `SERVICIO_EXTERNO_NO_DISPONIBLE` (502) | Recetas | "No pudimos cargar las recetas ahora." con Reintentar |
| `ERROR_INTERNO` (500), `DESCONOCIDO` | cualquiera | "Algo salió mal. Inténtalo otra vez." |
| sin conexión o timeout | cualquiera | "No hay conexión. Revisa tu internet y reintenta." |

## Estados comunes
Carga inicial con esqueleto; refrescar (al volver a la pestaña o con pull to refresh) conserva el contenido visible; error sin datos a pantalla completa y con datos en snackbar; botones con bloqueo de doble envío en todo formulario; las pestañas con listas se recargan al volver a ellas.

## Textos clave (en `strings.xml`)
- "Entra a tu cuenta" · "Tu sesión expiró. Vuelve a entrar."
- "Comparte la despensa con los de tu casa." · "Súmate a nuestro hogar en FoodHelp con el código %s."
- "Tu despensa está vacía. Agrega lo primero que tengas a mano." · "Es la última unidad. ¿Sacar %s del inventario?" · "¿Eliminar %s? No se puede deshacer."
- "Nada por vencer. ¡Buena!" · "¿Te avisamos cuando algo esté por vencer?"
- "Se cerrará tu sesión en todos tus dispositivos." · "Tus datos quedarán anonimizados. Esto no se puede deshacer."

