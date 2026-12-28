# ADR 0004: Arquitectura Base del Cliente Android

**Fecha:** 2026-12-24
**Estado:** Aceptado
**Extiende:** ADR 0001 (seccion Frontend)

## Contexto
El ADR 0001 fija Android nativo con Jetpack Compose, MVVM, Hilt y Retrofit, pero no define la estructura del proyecto ni las decisiones transversales (red, sesion, errores, fechas, notificaciones). El backend esta funcionalmente cerrado y su contrato vive en `docs/API_CONTRACT.md`. El cliente se desarrolla por una sola persona con tiempo acotado, y la logica de dominio reside en el servidor.

## Decision
### 1. Proyecto
* Proyecto Gradle (Kotlin DSL) en `frontend/`, con catalogo de versiones en `gradle/libs.versions.toml`. Las versiones concretas se fijan alli y no en este ADR.
* Un unico modulo `:app`, paquete raiz `com.foodhelp.app`. La modularizacion se reevaluara si el tiempo de compilacion o el tamano lo justifican.
* Las fuentes permanecen en `app/src/main/java/` para coincidir con el glob de `lefthook.yml`.

### 2. Organizacion de paquetes

```text
com.foodhelp.app
  navigation/
  core/ di, network, session, ui, util
  feature/ auth, hogar, inventario, alertas, recetas, cuenta
           (cada una con data/, domain/, presentation/)
```

Los nombres de feature coinciden con las areas del ADR 0003.

### 3. Capas (MVVM)
* **presentation:** pantallas Compose sin logica; `ViewModel` con un `StateFlow` de estado de UI y eventos de una sola vez.
* **domain:** modelos y casos de uso solo cuando haya reglas del cliente; si no, el `ViewModel` usa el repositorio directamente.
* **data:** repositorios, servicios Retrofit y DTOs. Los DTOs se mapean a modelos de dominio.
* Corrutinas y Flow para asincronia; Hilt para inyeccion; Navigation Compose para la navegacion; Coil para imagenes.

### 4. Red y errores
* Retrofit con OkHttp y `kotlinx.serialization`. IDs UUID como `String`; fechas `YYYY-MM-DD` como `java.time.LocalDate` (disponible desde API 26; `minSdk` 26 sin desugaring).
* La URL base depende de la variante de build: debug usa el emulador (`10.0.2.2`) y release exige HTTPS. El trafico en claro solo se permite en debug mediante la configuracion de seguridad de red.
* Un interceptor agrega `Authorization: Bearer`. Un 401 limpia la sesion y lleva a Login; un 403 no la limpia; 429 se muestra como "demasiados intentos".
* Un parser unico del cuerpo `{error, codigo, campos?}` produce errores tipados por `codigo`; la UI nunca interpreta el texto.
* Las listas se paginan con `page` y `size` (defecto 50, maximo 100).

### 5. Sesion
* El JWT se guarda cifrado con una clave del Android Keystore dentro de DataStore. Se evita `EncryptedSharedPreferences`, marcada como obsoleta.
* Al iniciar, `GET /api/usuarios/me` decide el destino: sin hogar va a crear o unirse; con hogar, a la pantalla principal.

### 6. Principio de cliente ligero
El cliente no calcula caducidad ni consulta APIs de terceros. Muestra `diasRestantes` y `vencido` tal como los entrega el servidor. El MVP no usa base de datos local; el autocompletado (RF-07) y los filtros (RF-04) siguen como deuda tecnica.

**Excepcion:** en el inventario la urgencia se deriva de `fechaVencimiento` con un `Clock` en America/Santiago, solo para mostrar, porque `ArticuloDTO` no trae `diasRestantes`. No decide nada del negocio: el servidor sigue siendo la fuente de verdad de las alertas.

### 7. Notificaciones
Hasta que exista FCM (RNF-03), un `Worker` periodico consulta el contador de alertas no leidas y lanza notificaciones locales.

### 8. Pruebas y calidad
JUnit con corrutinas de prueba para `ViewModel` y repositorios, y pruebas de UI de Compose para flujos clave. ktlint se ejecuta en `pre-commit` y los tests unitarios en `pre-push` (activacion en el PR de CI del frontend).

## Fuera del alcance de este ADR
Diseno visual, sistema de componentes (ver `docs/DISENO_ANDROID.md`), FCM y modelo offline.

## Consecuencias
* **Positivas:** estructura clara y proporcional al tamano del equipo; el contrato de errores del backend se consume con un solo punto de parseo; las features se corresponden con las areas de rama.
* **Negativas / Riesgos Aceptados:** un solo modulo puede alargar la compilacion a futuro; sin base local, la app no funciona sin conexion; Hilt y Retrofit exigen configuracion inicial antes de ver pantallas.
