# ADR 0003: Nomenclatura de Ramas y Commits del Frontend Android

**Fecha:** 2026-12-24
**Estado:** Propuesto
**Extiende:** ADR 0002 (no lo reemplaza)

## Contexto
El ADR 0002 define la topologia de ramas y el formato `tipo/modulo-descripcion-corta`, con ejemplos solo del backend. Al comenzar el frontend, los slugs de ambos modulos pueden coincidir o ser ambiguos (por ejemplo `crud-inventario` podria ser servidor o pantalla), lo que confunde los worktrees locales, las ramas remotas y los titulos de PR. Los commits y los titulos de PR siguen el patron de `lefthook.yml` y del CI, que no admite scope ni caracteres fuera de ASCII.

## Decision
### 1. Formato
`tipo/frontend/<area>-<descripcion>`

* **tipo:** el mismo conjunto de los commits: `feat`, `fix`, `docs`, `style`, `refactor`, `test`, `chore`, `ci`, `perf`.
* **modulo:** siempre `frontend` para trabajo del cliente Android. El trabajo del servidor sigue usando `backend` (ADR 0002).
* **area:** primera palabra del slug; identifica la parte del cliente que se toca.
* **descripcion:** que se hace, en pocas palabras.

### 2. Areas permitidas
| Area | Alcance |
|---|---|
| `base` | Configuracion del proyecto Gradle, dependencias, estructura de paquetes |
| `core` | Red, sesion, inyeccion de dependencias, utilidades transversales |
| `ui` | Tema, componentes compartidos, navegacion |
| `auth` | Registro y login |
| `hogar` | Crear, unirse, salir, miembros, expulsion |
| `inventario` | Listado, alta, edicion y resta de articulos |
| `alertas` | Listado, contador y marcado de lectura |
| `recetas` | Sugerencias y detalle de receta |
| `cuenta` | Perfil, logout, eliminar cuenta |
| `notificaciones` | WorkManager y, a futuro, FCM |

Para `ci` y `docs` no se usa area: `ci/frontend/pipeline-android`, `docs/frontend/adr-0003-0004`.
Una area nueva requiere actualizar este ADR en el mismo PR que la introduce.

### 3. Reglas del slug
* Solo minusculas ASCII, digitos y guiones. Sin acentos, tildes ni guiones bajos.
* Maximo 50 caracteres despues de `frontend/`.
* Debe empezar por un area de la tabla y describir un cambio concreto.
* Prohibidos los nombres genericos: `pantalla`, `arreglos`, `varios`, `nuevo`, `wip`, `test`.
* Un cambio que toque cliente y servidor se divide en dos PR: primero el backend y despues el frontend que lo consume.

### 4. Ejemplos
| Valido | Invalido | Motivo |
|---|---|---|
| `feat/frontend/inventario-listado` | `feat/inventario` | Falta el modulo |
| `fix/frontend/core-refresco-401` | `fix/frontend/arreglos` | Slug generico |
| `chore/frontend/base-proyecto` | `chore/frontend/Base_Proyecto` | Mayusculas y guion bajo |
| `ci/frontend/pipeline-android` | `ci/frontend/pipeline-android-y-lint-y-tests-y-release` | Demasiado largo y mezcla temas |
| `docs/frontend/adr-0003-0004` | `docs/adr` | Falta el modulo |

### 5. Commits y titulos de PR
Se mantiene el patron vigente (sin scope, solo ASCII). Para distinguir el modulo, el titulo del PR y el primer commit comienzan la descripcion con la palabra `frontend`:

* `feat: frontend inventario listado de articulos`
* `fix: frontend core cierre de sesion por 401`

Es una convencion de equipo; el CI valida el patron general, no esta palabra.

### 6. Worktrees locales
El directorio de cada worktree se nombra como la rama con `/` reemplazado por `-` (por ejemplo `.worktrees/feat-frontend-inventario-listado`), para evitar colisiones entre slugs de backend y frontend.

## Consecuencias
* **Positivas:** las ramas se leen sin ambiguedad y se filtran por modulo; ya no hay choques entre slugs de backend y frontend; las areas coinciden con las features del cliente, lo que ordena el historial.
* **Negativas / Riesgos Aceptados:** `lefthook.yml` no valida nombres de rama, por lo que la regla es manual; la lista de areas exige mantenimiento.
