# app-saveio-android

SaveIO para **Android nativo**: finanzas personales con carteras compartidas (gastos, ingresos, informes y exportación). Kotlin 2.4 · Jetpack Compose · AGP 9.5 · compileSdk 37.1 · minSdk 26 · supabase-kt 3.9. Estrategia **TBD** (trunk-based). La versión iOS está en `app-saveio-ios`.

## Workflows

| Archivo | Disparador | Hace | Orquestador |
|---|---|---|---|
| `workflow-pr.yml` | PR a `main` o `release/*`, nocturno y manual | Gobierno, secretos, lint CI y, si cambió la app, Android Lint, pruebas unitarias + JaCoCo, Sonar, CodeQL, SCA y mobsfscan | `workflow-mobile-android-pr` |
| `workflow-dev.yml` | push a `main`; fixes con label `cherry-pick` se llevan a `release/*` | AAB/APK firmados (`X.Y.Z-dev.N`) → Firebase App Distribution | `workflow-mobile-android-dev` |
| `workflow-qa.yml` | push a `release/X.Y.Z` | rc → Firebase QA → E2E en Kobiton (suite `saveio`) → gates | `workflow-mobile-android-qa` |
| `workflow-prod.yml` | manual con `release-tag: vX.Y.Z` (o desde el tag) | Versión certificada por QA → Google Play (`production`, rollout por fases) | `workflow-mobile-android-prod` |
| `workflow-rollback.yml` | manual | `halt` del rollout en Google Play | `workflow-mobile-android-rollback` |

El pipeline exporta la versión en `VERSION_NAME` y `VERSION_CODE` (`version.name` y `version.code` de `env.properties`). La firma y la configuración salen de [`env.properties`](env.properties): cada propiedad nombra la variable de entorno de la que se lee (`firebase.proyect=FIREBASE_PROYECT`) y `<propiedad>.default` es el valor si la variable no existe. `store.file` es la ruta del keystore (`config/signedkey.jks`, lo escribe el pipeline desde Key Vault) y `ci.store`, `ci.keyAlias` y `ci.keyPwd` sus passwords y alias; el resto se publica como campos de `BuildConfig` (`dynatrace.beaconUrl` → `BuildConfig.DYNATRACE_BEACON_URL`). Sin keystore, `assembleRelease` genera un APK sin firmar; para firmar localmente copia el keystore a `config/signedkey.jks` y define `ANDROID_STORE_PWD`, `ANDROID_KEY_ALIAS` y `ANDROID_KEY_PWD`.

## Módulos y ediciones

36 módulos. La configuración común está en los plugins de `build-logic` (`saveio.jvm.library`, `saveio.android.library`, `saveio.android.compose`, `saveio.feature.ui`).

| Grupo | Módulos | Contenido |
|---|---|---|
| App | `:app` | Navegación, menú, sesión y conexión de las funcionalidades |
| Datos | `:data`, `:domain` | Supabase y cálculos existentes (informes, división, recurrentes) |
| Core (Kotlin puro) | `common`, `money`, `datetime`, `validation`, `logging`, `network`, `security`, `featureflags`, `analytics`, `testing` | Resultado y errores, dinero en céntimos, períodos, validaciones, registro sin datos personales, reintentos con backoff, PIN con PBKDF2, banderas por plan, eventos de uso, fakes para pruebas |
| Core (Android) | `storage`, `designsystem`, `ui` | Datos en el dispositivo, tema y componentes, piezas comunes de pantalla |
| Funcionalidades | `:feature:<nombre>:domain` (lógica, con pruebas) y `:feature:<nombre>:ui` (pantalla) | Ver tabla siguiente |

| Funcionalidad | Qué hace |
|---|---|
| `presupuestos` | Límite por categoría con proyección al fin del período y gasto disponible por día |
| `tendencias` | Comparación con los mismos días del período anterior, gastos inusuales y dónde más se gasta |
| `calendario` | Gasto por día del mes con intensidad y detalle del día |
| `busqueda` | Búsqueda sin tildes con filtros de tipo, categoría, montos y orden |
| `vencimientos` | Pagos fijos con aviso antes del vencimiento |
| `seguridad` | Bloqueo con PIN, espera creciente tras intentos fallidos |
| `importar` | Importación de CSV (el de Exportar o extractos con cargo y abono), con duplicados y errores por fila |
| `conversor` | Conversión entre PEN, USD y EUR con tipo de cambio propio |
| `sincronizacion` | Movimientos guardados sin conexión y enviados al volver la red |
| `ajustes` | Día de inicio del período, moneda, días de aviso y activación de funciones |

Una sola app (`com.savefinancial.saveio`, sin flavors) con funciones premium. Las funciones se activan en `core/featureflags`:

- **Gratis:** todas menos `importar` y `conversor`.
- **Premium:** todas. En Ajustes, las funciones premium aparecen como *Disponible con Premium* y no se pueden activar sin el plan.
- En Ajustes cada usuario puede desactivar en su dispositivo las funciones que tiene disponibles.

El plan sale de `plan` en el `app_metadata` del usuario de Supabase (`premium`; cualquier otro valor o ninguno = gratis). El usuario no puede modificar `app_metadata`: solo la cambian el panel o la service role.

```sql
update auth.users set raw_app_meta_data = raw_app_meta_data || '{"plan": "premium"}' where email = '<correo>';
```

La app lo lee de la sesión: el cambio se ve al refrescarse la sesión (como máximo, lo que dura el token) o al volver a iniciar sesión.

En CI, el PR (y su ejecución nocturna o manual) pasa lint, pruebas, cobertura y build debug; Sonar analiza la variante `debug`. Dev, release y prod compilan y distribuyen la misma app.

Los tasks permitidos están en `platform-actions/shared/build-task/allowlist.yml`.

## Desarrollo local

Requisitos: JDK 17+ y Android SDK (la plataforma 37.1 se descarga sola si las licencias están aceptadas).

```bash
# todas las pruebas unitarias y la cobertura de todos los módulos
./gradlew jacocoUnitTestReport
# lo mismo que corre el PR
./gradlew prCheck
# pruebas de un solo módulo
./gradlew :feature:importar:domain:test
# AAB release
./gradlew :app:bundleRelease
```

Estructura de `:app`: `ui/components/` (componentes compartidos, íconos, realtime), `ui/screens/` (una pantalla por archivo), `ui/AppViewModel.kt` (sesión, carteras y navegación).

## Pruebas

| Tipo | Ubicación |
|------|-----------|
| Unitarias de cálculos | `domain/src/test` y `feature/*/domain/src/test` |
| Unitarias de core | `core/*/src/test` |
| Unitarias de `Repo` y datos del dispositivo | `data/src/test` |
| Unitarias de categorías, formato, errores y CSV | `app/src/test` |
| UI: validaciones de login, registro y recuperación | `app/src/androidTest` |
| UI: recorrido completo contra el backend | `EndToEndTest` |

Las pruebas de recorrido usan una cuenta de prueba que se pasa al ejecutar; sin credenciales se omiten.

```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.qaEmail=<correo> \
  -Pandroid.testInstrumentationRunnerArguments.qaPassword=<contraseña>
```

## E2E y chaos

- **E2E (release):** suite `saveio` de `platform-testing-automation/mobile` en Kobiton.
  - Smoke de acceso sin cuenta.
  - Pruebas de sesión si el repo o la organización tienen los secretos `E2E_QA_EMAIL` y `E2E_QA_PASSWORD` (cuenta de prueba exclusiva, no personal).
- **Chaos (release):** experimentos blackbox CE-301 a CE-306 de `platform-chaos-engineering/mobile-experiments/saveio` sobre la pantalla de acceso. No bloquean el release.
- **Build chaos (release, `chaos-sdk: "true"`):** build type `chaos` (copia de `release`) con `mobile-chaos-sdk`, para experimentos whitebox. Se sube solo a Kobiton (`chaos-android`); el AAB y el APK de tienda no lo contienen (lo verifica *Chaos SDK guard*). Si falla, el release sigue.
  - El código del SDK se compila dentro del build type `chaos` desde `CHAOS_SDK_PATH` (por defecto `../mobile-chaos-sdk/android`), no como build compuesto: así no depende de la versión de AGP del SDK.
  - `ChaosHooks` existe en `src/standard` (vacío, debug y release) y en `src/chaos` (instala el SDK con `appId = saveio` y engancha las llamadas a Supabase con un interceptor de OkHttp).
  - Requiere el secreto `CHAOS_SDK_KEY` (hex, al menos 32 bytes; `openssl rand -hex 32`) en el repo o la organización.
  - En local: `CHAOS_SDK_KEY=<llave> ./gradlew :app:assembleChaos` con `mobile-chaos-sdk` clonado junto al repo.
- **Chaos whitebox (release, Android):** CE-311, red caída en el login con el build `chaos`. Usa `login-submit`, `alert-message` y `error-conexion` (este último solo en errores de conexión).
- **Identificadores que usan las suites:** `loginEmail`, `loginPassword`, `login-submit`, `auth-title`, `auth-switch`, `alert-message` y `error-conexion`, más los textos de los botones.
  En Android son `testTag`, expuestos a Appium como resource-id con `testTagsAsResourceId` en la raíz (`MainActivity`).

## Configuración

Los callers usan `secrets: inherit`; Sonar, tiendas y el resto de variables y secretos los resuelve el job `validation` (`platform-workflows/shared-validation.yml`) a nivel de organización. Este repo necesita los environments `dev`, `qa`, `release` y `prod`.

El backend es Supabase (esquema y migraciones en el repo `saveio`). La URL y la llave publicable tienen valores por defecto en el código; se pueden sobrescribir con `SUPABASE_URL` y `SUPABASE_ANON_KEY`.

## Deep links / OAuth

La app registra el esquema `saveio://`:

- `saveio://login`: retorno del login con Google.
- `saveio://reset-confirm`: enlace de recuperación de contraseña.

Estas URLs deben estar en **Supabase → Authentication → URL Configuration → Redirect URLs**.

## Versionado

La versión sale del primer encabezado `## [X.Y.Z]` de `CHANGELOG.md`; todo PR que cambie código agrega su entrada en `[Unreleased]`. Títulos de PR: `tipo(scope): asunto [TICKET-123]`.

Licencias de terceros (Lucide, Manrope): `THIRD_PARTY_NOTICES.md`.
