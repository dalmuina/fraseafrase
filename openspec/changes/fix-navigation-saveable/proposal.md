# Proposal

## Why

Al recrear la actividad (giro, cambio de tema claro/oscuro o de idioma de la app) la app vuelve siempre a Practicar y
cierra la tienda, porque `FraseAFraseApp` guarda la pestaña seleccionada y la tienda abierta con `remember`. Es el
hallazgo 2 de la revisión B6b (`docs/plan-mvp.md`) y se cierra antes de B7.

## What Changes

- La pestaña seleccionada de la barra inferior se conserva cuando se recrea la actividad.
- La tienda de paquetes, si estaba abierta sobre Ajustes, sigue abierta tras la recreación, y atrás la cierra como
  siempre.
- Se sustituye la decisión D8 de `add-pack-store` ("la tienda abierta se olvida junto con la pestaña al recrear la
  actividad") y su test instrumentado en `StoreNavigationTest`.
- `BottomDestination` pasa a poder guardarse en el estado restaurable (detalle en `design.md`).

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

- `app-navigation`: nuevo requisito, la pestaña seleccionada sobrevive a la recreación de la actividad.
- `pack-store`: nuevo requisito, la tienda abierta sobrevive a la recreación de la actividad.

## ADR y alcance

- ADR-0010: el cambio vive solo en `:app`, que es quien conoce la navegación; no toca dependencias entre módulos.
- ADR-0006: el estado de navegación sigue siendo estado de UI de `:app`, sin ViewModel nuevo.
- No contradice ningún ADR aceptado ni amplía el alcance del MVP (ADR-0018): es un defecto de la navegación existente.
- No requiere ADR nuevo.

## Fuera de alcance

- Conservar el estado interno de la tienda (paquetes seleccionados, muestras desplegadas) a través de la recreación:
  la tienda sigue abierta, pero su estado interno puede empezar de cero (ver `design.md`, Riesgos).
- Migrar a una librería de navegación (Navigation Compose o Navigation 3) o añadir pila de navegación.
- El resto de hallazgos de B6b (3 a 9), que van en cambios de vía rápida propios.

## Impact

- `app/src/main/kotlin/com/dalmuina/fraseafrase/ui/FraseAFraseApp.kt`
- `app/src/main/kotlin/com/dalmuina/fraseafrase/ui/navigation/BottomDestination.kt`
- Tests instrumentados: `FraseAFraseAppTest`, `StoreNavigationTest` (se reemplaza el test de D8).
- Sin librerías nuevas, sin cambios de persistencia.
