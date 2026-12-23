# Design

## Context

Ver proposal.md para el motivo. Estado actual de `PracticeSessionViewModel` (`:feature:session`):

- `loadedBatch` es el apunte de la tanda en pantalla. Lo usan `reload(onlyIfChanged = true)` (acción `Resume`), que no
  toca nada si la tanda leída es igual, y `continues()`, que decide si se puede ofrecer revertir.
- `Resume` se lanza en cada entrada a la pantalla (`LaunchedEffect(Unit)` en `PracticeSessionRoute`), también al girar.
- `reload()` solo asigna `loadedBatch` con `Ready`: con `NothingToPractice` y `CatalogFailed` conserva la tanda anterior.
- `revertLast()` no lo asigna nunca. Además solo actualiza el estado con `Ready`; en otro caso queda `busy = true`.

## Goals / Non-Goals

**Goals:** que `loadedBatch` describa siempre lo que hay en pantalla.

**Non-Goals:** unificar `revertLast()` con `reload()` o cambiar casos de uso, puertos o la interfaz.

## Decisions

### D1. Regla única: `loadedBatch` es la tanda en pantalla, y está vacío si no hay ninguna

Se asigna cada vez que se sustituye el estado, en `reload()` y en `revertLast()`: con `Ready`, las frases leídas; con
cualquier otro resultado, `emptyList()`. En `reload()` se sigue comprobando `continues()` antes de asignarlo.

`CatalogFailed` se trata igual que `NothingToPractice`: el fallo es el mismo, y distinguirlos añadiría código.

Alternativa descartada: que `Resume` compruebe además si el estado es `Practicing`. Arregla los estados vacío y de error,
pero no `revertLast()`, y deja el apunte desfasado.

### D2. `revertLast()` cubre los tres resultados

El `if (session is Ready)` pasa a ser un `when` exhaustivo, con `NothingToPractice` y `CatalogError` como en `reload()`. No
hace falta deshacer nada: la reversión ya está guardada y `pendingUndo` ya es `null`.

Alternativa descartada: restaurar el estado anterior con `busy = false`. Mostraría una frase que ya no es la primera de la
tanda guardada.

### D3. Tests

Unitarios, en una clase nueva `PracticeSessionResumeTest` de `:feature:session`, porque `PracticeSessionRevertTest` y
`PracticeSessionViewModelTest` ya son largas. Usan los casos de uso reales sobre los fakes existentes:

| Caso | Cómo se provoca |
|---|---|
| Revertir y volver | `sessionViewModel` con A, B, C; `Resume` tras revertir B |
| Derechos entre autoevaluar y revertir | `FakeEntitlementRepository.setEntitlements` sobre un catálogo con A, B y una frase P del paquete `travel`, para que la tanda recompuesta difiera en sus frases (con solo A y B el test podría pasar hoy). `catalogWithPack` es privado en `PracticeSessionRecompositionTest`: moverlo a `PracticeSessionFixtures.kt` |
| Vacío y vuelta a la misma tanda | `SwitchableCatalogRepository` y `FakePracticeRepository.transact` para quitar y reponer la tanda |
| Error y vuelta a la misma tanda | `SwitchableCatalogRepository` |
| Revertir sin tanda | `SwitchableCatalogRepository`; para el estado vacío, también un cambio de derechos |

## Risks / Trade-offs

- [`continues()` compara con `loadedBatch`; vaciarlo podría ocultar el botón de revertir] → Solo se vacía cuando la
  pantalla deja de mostrar una tanda. `PracticeSessionRevertTest` y `PracticeSessionRecompositionTest` siguen en verde.
- [Si la tanda se recompone al revertir, se muestra revelada la primera frase de la nueva con la posición anterior] → Ya
  ocurre hoy. Queda fuera de alcance y anotado en `docs/plan-mvp.md`.
