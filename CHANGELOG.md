# Changelog

Formato [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) y [SemVer](https://semver.org/lang/es/).
El pipeline toma la versión del **primer encabezado versionado** de este archivo.

## [Unreleased]

### Added

- Ediciones `personal` (la app actual, mismo `applicationId`) y `negocios` (`com.savefinancial.saveio.negocios`, deep links `saveionegocios://`).
- Presupuestos por categoría con proyección, tendencias y gastos inusuales, calendario de gastos y búsqueda con filtros.
- Pagos por vencer con aviso al abrir la app, bloqueo con PIN, importación de CSV y conversor de monedas.
- Movimientos guardados sin conexión, que se envían solos al volver la red.
- Ajustes: día de inicio del período, moneda, días de aviso y activación de funciones por dispositivo.

### Changed

- Código separado en 36 módulos (`:app`, `:data`, `:domain`, 13 de `core` y 20 de funcionalidades) con plugins de convención en `build-logic`; `jacocoPersonalReport`, `jacocoNegociosReport` y `jacocoTestReport` reúnen la cobertura de todos.
- Proyecto separado del repo `saveio` (carpeta `android/`) e integrado a los pipelines de plataforma (`workflow-mobile-android-*`).
- Versión y firma de release las inyecta el pipeline (`-PversionName`, `-PversionCode`, `android.injected.signing.*`); se quitó el keystore de debug del repo y el respaldo de firma con él.
- Cobertura JaCoCo (`jacocoTestReport`) y reporte de Android Lint en `build/reports/lint-results-debug.xml` para Sonar.
- Pruebas unitarias de `Repo` (cliente Supabase con servidor simulado) y de los datos guardados en el dispositivo. `Repo` recibe el cliente por constructor (`Consultas`) para poder probarlo; su uso no cambia.
- `testTagsAsResourceId` en la raíz e identificadores `auth-title` y `auth-switch` en la pantalla de acceso, para la suite E2E `saveio` y los experimentos de chaos CE-301 a CE-306 (release).

### Security

- `allowBackup="false"`: los datos guardados en el dispositivo (presupuestos, recurrentes, preferencias) ya no entran en las copias de seguridad de Android; `dataExtractionRules` los excluye también de la transferencia entre dispositivos.

### Fixed

- El recordatorio diario maneja explícitamente la `SecurityException` si se revoca el permiso de notificaciones (Android Lint `MissingPermission`).

## [2.0.0] - 2026-12-20

### Added

- App nativa Android (Kotlin, Jetpack Compose) con carteras propias y compartidas, gastos, ingresos, categorías, informes, exportación CSV/PDF, recordatorio diario y login con correo o Google (Supabase).
