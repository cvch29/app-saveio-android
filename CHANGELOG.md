# Changelog

Formato [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) y [SemVer](https://semver.org/lang/es/).
El pipeline toma la versión del **primer encabezado versionado** de este archivo.

## [Unreleased]

### Added

- Plan premium desde el `app_metadata` del usuario en Supabase (`plan: premium`): habilita la importación de CSV y el conversor de monedas en la misma app.
- Presupuestos por categoría con proyección, tendencias y gastos inusuales, calendario de gastos y búsqueda con filtros.
- Pagos por vencer con aviso al abrir la app, bloqueo con PIN, importación de CSV y conversor de monedas.
- Movimientos guardados sin conexión, que se envían solos al volver la red.
- Ajustes: día de inicio del período, moneda, días de aviso y activación de funciones por dispositivo (las premium, solo con el plan).

- Build type `chaos` con `mobile-chaos-sdk` para experimentos whitebox en Kobiton (`chaos-sdk: "true"` en el release); no llega al build de tienda.
- Experimento whitebox CE-311 (red caída en el login): identificadores `login-submit`, `alert-message` y `error-conexion`; el aviso de error de conexión se titula "Sin conexión".

### Changed

- Código separado en 36 módulos (`:app`, `:data`, `:domain`, 13 de `core` y 20 de funcionalidades) con plugins de convención en `build-logic`; `jacocoUnitTestReport` reúne la cobertura de todos.
- Proyecto separado del repo `saveio` (carpeta `android/`) e integrado a los pipelines de plataforma (`workflow-mobile-android-*`).
- Versión y firma de release las inyecta el pipeline (`-PversionName`, `-PversionCode`, `android.injected.signing.*`); se quitó el keystore de debug del repo y el respaldo de firma con él.
- Cobertura JaCoCo (`jacocoTestReport`) y reporte de Android Lint en `build/reports/lint-results-debug.xml` para Sonar.
- Pruebas unitarias de `Repo` (cliente Supabase con servidor simulado) y de los datos guardados en el dispositivo. `Repo` recibe el cliente por constructor (`Consultas`) para poder probarlo; su uso no cambia.
- Login, Perfil y Ajustes divididos en composables pequeños (complejidad cognitiva bajo 15, Sonar kotlin:S3776); su lógica queda en funciones puras con pruebas (`LoginLogica`, `PerfilMenu`, `Preferencias.moverDiaCorte`). El perfil muestra "Plan Premium" cuando corresponde.
- Pruebas del interceptor de chaos y del plan en `:data`; las pruebas de categorías y errores pasan a `:core:ui`, donde está ese código.
- `testTagsAsResourceId` en la raíz e identificadores `auth-title` y `auth-switch` en la pantalla de acceso, para la suite E2E `saveio` y los experimentos de chaos CE-301 a CE-306 (release).

### Security

- Bouncy Castle 1.87 también en la herramienta de Android Lint (`androidLintTool`), que traía 1.80.2 (GHSA-9pwp-9qqc-pr26, GHSA-qp49-qgx5-5m26).
- Guava 33.7.2-jre en el classpath de plugins, `build-logic` y Android Lint, que traían 33.4.0-jre (GHSA-xxph-c9ww-hj94).
- `allowBackup="false"`: los datos guardados en el dispositivo (presupuestos, recurrentes, preferencias) ya no entran en las copias de seguridad de Android; `dataExtractionRules` los excluye también de la transferencia entre dispositivos.

### Fixed

- El recordatorio diario maneja explícitamente la `SecurityException` si se revoca el permiso de notificaciones (Android Lint `MissingPermission`).

## [2.0.0] - 2026-12-20

### Added

- App nativa Android (Kotlin, Jetpack Compose) con carteras propias y compartidas, gastos, ingresos, categorías, informes, exportación CSV/PDF, recordatorio diario y login con correo o Google (Supabase).
