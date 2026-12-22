# app-saveio-android

SaveIO para **Android nativo**: finanzas personales con carteras compartidas (gastos, ingresos, informes y exportación). Kotlin 2.4 · Jetpack Compose · AGP 9.5 · compileSdk 37.1 · minSdk 26 · supabase-kt 3.9. Estrategia **TBD** (trunk-based). La versión iOS está en `app-saveio-ios`.

## Workflows

| Archivo | Disparador | Hace | Orquestador |
|---|---|---|---|
| `workflow-pr.yml` | PR a `main` o `release/*`, nocturno y manual | Gobierno, secretos, lint CI y, si cambió la app, Android Lint, pruebas unitarias + JaCoCo, Sonar, CodeQL, SCA y mobsfscan | `workflow-mobile-android-pr` |
| `workflow-dev.yml` | push a `main`; fixes con label `cherry-pick` se llevan a `release/*` | AAB/APK firmados (`X.Y.Z-dev.N`) → Firebase App Distribution | `workflow-mobile-android-dev` |
| `workflow-release.yml` | push a `release/X.Y.Z` | rc → Firebase QA → E2E en Kobiton (suite `saveio`) → gates | `workflow-mobile-android-release` |
| `workflow-prod.yml` | manual con `release-tag: vX.Y.Z` (o desde el tag) | Versión certificada por QA → Google Play (`production`, rollout por fases) | `workflow-mobile-android-prod` |
| `workflow-rollback.yml` | manual | `halt` del rollout en Google Play | `workflow-mobile-android-rollback` |
| `workflow-rollout-advance.yml` | lunes a viernes y manual | Avanza el rollout por fases | `mobile-android-rollout-advance` |

El pipeline inyecta la versión (`-PversionName`, `-PversionCode`) y la firma (`android.injected.signing.*`). Sin ellas, `assembleRelease` genera un APK sin firmar; para firmar localmente define `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEYSTORE_ALIAS` y `KEY_PASSWORD`.

## Módulos y ediciones

36 módulos. La configuración común está en los plugins de `build-logic` (`saveio.jvm.library`, `saveio.android.library`, `saveio.android.compose`, `saveio.feature.ui`).

| Grupo | Módulos | Contenido |
|---|---|---|
| App | `:app` | Navegación, menú, sesión y conexión de las funcionalidades |
| Datos | `:data`, `:domain` | Supabase y cálculos existentes (informes, división, recurrentes) |
| Core (Kotlin puro) | `common`, `money`, `datetime`, `validation`, `logging`, `network`, `security`, `featureflags`, `analytics`, `testing` | Resultado y errores, dinero en céntimos, períodos, validaciones, registro sin datos personales, reintentos con backoff, PIN con PBKDF2, banderas por edición, eventos de uso, fakes para pruebas |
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

Las funciones se activan por edición en `core/featureflags`: `importar` y `conversor` vienen activas solo en `negocios`; en Ajustes se pueden activar o desactivar en el dispositivo.

| Edición (flavor) | `applicationId` | Nombre | Deep links |
|---|---|---|---|
| `personal` (por defecto) | `com.savefinancial.saveio` | SaveIO | `saveio://` |
| `negocios` | `com.savefinancial.saveio.negocios` | SaveIO Negocios | `saveionegocios://` |

Lo propio de cada edición está en `app/src/personal` y `app/src/negocios`; sus pruebas, en `app/src/testPersonal` y `app/src/testNegocios`.

En CI, el PR (y su ejecución nocturna o manual) pasa lint, pruebas, cobertura y build debug de las dos ediciones; Sonar analiza con la variante `personalDebug` y recibe la cobertura de ambas. Dev, release y prod compilan y distribuyen solo `personal`: cada versión certificada corresponde a una edición. `negocios` se valida en cada PR, pero no se distribuye desde CI.

Los tasks permitidos están en `platform-actions/shared/build-task/allowlist.yml`.

## Desarrollo local

Requisitos: JDK 17+ y Android SDK (la plataforma 37.1 se descarga sola si las licencias están aceptadas).

```bash
# todas las pruebas unitarias y la cobertura (todos los módulos y las dos ediciones)
./gradlew jacocoUnitTestReport
# lo mismo que corre el PR
./gradlew prCheck
# una sola edición
./gradlew jacocoPersonalReport
# pruebas de un solo módulo
./gradlew :feature:importar:domain:test
# AAB release
./gradlew :app:bundlePersonalRelease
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
./gradlew :app:connectedPersonalDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.qaEmail=<correo> \
  -Pandroid.testInstrumentationRunnerArguments.qaPassword=<contraseña>
```

## E2E y chaos

- **E2E (release):** suite `saveio` de `platform-testing-automation/mobile` en Kobiton.
  - Smoke de acceso sin cuenta.
  - Pruebas de sesión si el repo o la organización tienen los secretos `E2E_QA_EMAIL` y `E2E_QA_PASSWORD` (cuenta de prueba exclusiva, no personal).
- **Chaos (release):** experimentos blackbox CE-301 a CE-306 de `platform-chaos-engineering/mobile-experiments/saveio` sobre la pantalla de acceso. No bloquean el release.
- **Identificadores que usan las suites:** `loginEmail`, `loginPassword`, `auth-title` y `auth-switch`, más los textos de los botones.
  En Android son `testTag`, expuestos a Appium como resource-id con `testTagsAsResourceId` en la raíz (`MainActivity`).

## Configuración

Los callers usan `secrets: inherit`; Sonar, tiendas y el resto de variables y secretos los resuelve el job `validation` (`platform-workflows/shared-validation.yml`) a nivel de organización. Este repo necesita los environments `dev`, `qa`, `release` y `prod`.

El backend es Supabase (esquema y migraciones en el repo `saveio`). La URL y la llave publicable tienen valores por defecto en el código; se pueden sobrescribir con `SUPABASE_URL` y `SUPABASE_ANON_KEY`.

## Deep links / OAuth

La edición `personal` registra el esquema `saveio://` y `negocios`, `saveionegocios://`:

- `saveio://login`: retorno del login con Google.
- `saveio://reset-confirm`: enlace de recuperación de contraseña.

Las URLs de cada edición que se use deben estar en **Supabase → Authentication → URL Configuration → Redirect URLs**.

## Versionado

La versión sale del primer encabezado `## [X.Y.Z]` de `CHANGELOG.md`; todo PR que cambie código agrega su entrada en `[Unreleased]`. Títulos de PR: `tipo(scope): asunto [TICKET-123]`.

Licencias de terceros (Lucide, Manrope): `THIRD_PARTY_NOTICES.md`.
