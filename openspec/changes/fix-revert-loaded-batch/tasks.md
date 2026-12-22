# Tasks

Escenarios: `specs/practice-session/spec.md` de este cambio.

## 1. :feature:session: apunte de la tanda cargada (tdd-implementer)

Producción: `PracticeSessionViewModel.kt`. Tests: `PracticeSessionResumeTest.kt` (nuevo) y
`PracticeSessionFixtures.kt` (recibe `catalogWithPack`, design D3).

- [x] 1.1 Tests de "Revertir, salir y volver conserva la frase revelada y la posición" y "Cambian los derechos entre
  autoevaluar y revertir". Verificar que fallan: el primero, por la traducción oculta y la posición 1; el segundo, por
  `canRevertLastAnswer = false`.
- [x] 1.2 `revertLast()` asigna `loadedBatch` con la tanda leída (design D1). Verificar los tests de 1.1 en verde.
- [x] 1.3 Tests de "La misma tanda vuelve a estar disponible tras el estado vacío" y "El catálogo vuelve a leerse tras un
  error". Verificar que fallan porque la pantalla sigue en `NothingToPractice` y en `CatalogError`.
- [x] 1.4 `reload()` vacía `loadedBatch` si el resultado no es `Ready` (design D1). Verificar los tests de 1.3 en verde.
- [x] 1.5 Tests de "El catálogo deja de leerse al revertir" y "No quedan frases disponibles al revertir". Verificar que
  fallan porque el estado sigue en `Practicing` con `busy = true`.
- [x] 1.6 `revertLast()` cubre los tres resultados con un `when` exhaustivo y vacía `loadedBatch` si no hay tanda (design
  D1 y D2). Verificar los tests de 1.5 y `./gradlew :feature:session:check -q --console=plain` en verde.

## 2. Documentación (sesión principal)

- [ ] 2.1 `docs/plan-mvp.md`, "Posibles fallos": marcar como hechos los dos puntos de `loadedBatch` y anotar el caso de la
  tanda recompuesta al revertir (proposal, "Fuera de alcance").
- [ ] 2.2 `docs/release.md`, "Pruebas de compra": marcar las ocho casillas pendientes, confirmadas por el usuario el
  2026-12-16: varios paquetes en un solo pago, cancelación y pago rechazado, compra pendiente, activa pasados 3 minutos,
  precio en otro país, sin red, restauración y reembolso. En "Sin red", anotar que la hoja de Google se queda cargando y
  se sale con atrás.

## 3. Verificación (sesión principal)

- [ ] 3.1 `./gradlew koverVerify -q --console=plain` en verde (tests, ktlint, detekt y lint los ejecuta `check` en el hook
  de cada commit).
