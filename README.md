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

| Módulo | Tipo | Contenido |
|---|---|---|
| `:app` | Aplicación Android con flavors | Pantallas, componentes, sesión, recordatorio |
| `:data` | Librería Android sin flavors | Cliente Supabase, modelos, `Repo` y datos guardados en el dispositivo |
| `:domain` | Kotlin puro (JVM) | Cálculos: informes, división de gastos y recurrentes |

`:app` depende de `:data` y `:domain`; `:data` depende de `:domain`.

| Edición (flavor) | `applicationId` | Nombre | Deep links |
|---|---|---|---|
| `personal` (por defecto) | `com.savefinancial.saveio` | SaveIO | `saveio://` |
| `negocios` | `com.savefinancial.saveio.negocios` | SaveIO Negocios | `saveionegocios://` |

Lo propio de cada edición está en `app/src/personal` y `app/src/negocios`; sus pruebas, en `app/src/testPersonal` y `app/src/testNegocios`.

En CI, los PR y los push usan `personal`. Para `negocios`, ejecuta `pr` o `dev` a mano y elige la edición. Release y prod publican solo `personal`: cada versión certificada corresponde a una edición. Para distribuir `negocios` desde `dev` hace falta su app en Firebase, con el ID en la variable `FIREBASE_APP_ID_ANDROID_NEGOCIOS`.

Los tasks permitidos están en `platform-actions/shared/build-task/allowlist.yml`.

## Desarrollo local

Requisitos: JDK 17+ y Android SDK (la plataforma 37.1 se descarga sola si las licencias están aceptadas).

```bash
# lo mismo que corre el PR
./gradlew :app:lintPersonalDebug :app:testPersonalDebugUnitTest :jacocoPersonalReport :app:assemblePersonalDebug
# las dos ediciones
./gradlew jacocoTestReport assembleDebug
# AAB release
./gradlew :app:bundlePersonalRelease
```

Estructura de `:app`: `ui/components/` (componentes compartidos, íconos, realtime), `ui/screens/` (una pantalla por archivo), `ui/AppViewModel.kt` (sesión, carteras y navegación).

## Pruebas

| Tipo | Ubicación |
|------|-----------|
| Unitarias de cálculos | `domain/src/test` |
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
