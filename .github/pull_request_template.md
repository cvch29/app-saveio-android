<!--
Título obligatorio:  tipo(scope opcional): asunto en minúscula [PROJ-123]
  tipos: feat | fix | docs | style | refactor | perf | test | build | ci | chore | revert
  ej.:   feat(carteras): permite archivar una cartera [SAVE-42]
Flujos permitidos (TBD):
  feature/SAVE-42-x  -> main
  fix/SAVE-52-x      -> main          (label cherry-pick o cherry-pick/X.Y.Z para llevarlo a release/*)
  fix/SAVE-53-x      -> release/*     (solo si el fix no aplica a main)
-->
## Descripción
<!-- Qué cambia y por qué. -->

## Tipo de cambio
- [ ] feat · nueva funcionalidad
- [ ] fix · corrección
- [ ] refactor / perf / chore
- [ ] Breaking change (requiere versión MAJOR en CHANGELOG)

## Impacto
<!-- Pantallas, datos en Supabase (esquema / RLS), configuración. -->

## Evidencia
<!-- Pruebas locales, capturas, enlace a run. -->

## Checklist
- [ ] Entrada en `CHANGELOG.md` bajo `[Unreleased]` (obligatorio)
- [ ] Pruebas unitarias agregadas/actualizadas (obligatorio)
- [ ] Sin secretos ni datos sensibles en el código (obligatorio)
- [ ] Mismo cambio en la otra plataforma (app-saveio-android / app-saveio-ios) si aplica
