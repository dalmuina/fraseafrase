# Tasks

## 1. Navegación restaurable en `:app`

Módulo: `:app`. Tests instrumentados (`androidTest`); ejecutar cada clase por separado con
`-Pandroid.testInstrumentationRunnerArguments.class=<clase>`.

- [x] 1.1 Test rojo en `FraseAFraseAppTest`: `givenProgressScreen_whenRecreatingTheActivity_thenProgressIsStillShownAndSelected`
  y `givenSettingsScreen_whenRecreatingTheActivity_thenSettingsIsStillShownAndSelected`, con
  `activityRule.scenario.recreate()` (escenarios `app-navigation` "Progreso se conserva al recrear la actividad" y
  "Ajustes se conserva al recrear la actividad"). Verificación: fallan porque la app vuelve a Practicar.
- [x] 1.2 Test rojo en `StoreNavigationTest`: sustituir
  `givenOpenStore_whenRecreatingTheActivityAndReturningToSettings_thenSettingsIsShownInsteadOfTheStore` por
  `givenOpenStore_whenRecreatingTheActivity_thenTheStoreIsStillShownWithSettingsSelected` y
  `givenOpenStoreAndRecreatedActivity_whenPressingSystemBack_thenSettingsIsShown` (escenarios `pack-store` "La tienda
  sigue abierta tras recrear la actividad" y "Atrás cierra la tienda tras recrear la actividad"). Verificación: fallan
  porque la tienda se cierra al recrear.
- [x] 1.3 Convertir `BottomDestination` en `enum class` (design D2) y guardar `selectedDestination` e `isStoreOpen`
  con `rememberSaveable` (design D1, D3); actualizar el KDoc de `FraseAFraseApp`/`StoreWithOwnViewModel` que cita D8.
  Verificación: los tests de 1.1 y 1.2 pasan, el resto de `FraseAFraseAppTest` y `StoreNavigationTest` sigue en verde
  (cubren el refactor del enum) y `./gradlew :app:check` en verde.

## 2. Verificación final (sesión principal)

- [ ] 2.1 `./gradlew check -PwarningsAsErrors=true` y `./gradlew koverVerify` en verde.
- [ ] 2.2 Comprobación manual en el emulador: abrir Progreso, Ajustes y la tienda, girar la pantalla y cambiar de tema;
  la pantalla se conserva y atrás cierra la tienda.

## Workflow follow-up

- Marcar el hallazgo 2 de "Hallazgos de la revisión B6b" como hecho en `docs/plan-mvp.md` antes del archive.
