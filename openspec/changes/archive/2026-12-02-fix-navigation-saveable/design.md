# Design

## Context

`FraseAFraseApp` (`:app`) no usa librería de navegación: guarda la pestaña (`selectedDestination: BottomDestination`)
y la tienda abierta (`isStoreOpen: Boolean`) con `remember { mutableStateOf(...) }`, así que ambos se pierden al
recrear la actividad. `BottomDestination` es una `sealed interface` con tres `data object`, que no se puede guardar en
un `Bundle` sin un `Saver`.

La tienda tiene su propio `ViewModelStore` (`StoreWithOwnViewModel`, add-pack-store D8), que se limpia en el
`onDispose` de su `DisposableEffect`. La D8 de add-pack-store decidió además que la tienda abierta se olvidara al
recrear la actividad, y `StoreNavigationTest` lo comprueba
(`givenOpenStore_whenRecreatingTheActivityAndReturningToSettings_thenSettingsIsShownInsteadOfTheStore`). Esa parte de
D8 queda sustituida por este cambio; el `ViewModelStore` propio de la tienda se mantiene.

## Goals / Non-Goals

**Goals:**
- Pestaña y tienda abierta restaurables tras recrear la actividad (y, de paso, tras la muerte del proceso, que usa el
  mismo mecanismo de estado guardado).

**Non-Goals:**
- Restaurar el estado interno de la tienda (selección, muestras desplegadas, compra en curso).
- Pila de navegación o librería de navegación.

## Decisions

### D1. `rememberSaveable` para la pestaña y la tienda abierta

`selectedDestination` e `isStoreOpen` pasan a `rememberSaveable { mutableStateOf(...) }`. Es el mecanismo estándar de
Compose para estado de UI que debe sobrevivir a la recreación y a la muerte del proceso, y no hace falta ViewModel:
es estado de navegación de `:app`, no estado de pantalla (ADR-0006).

Alternativa descartada: un `NavigationViewModel` en `:app`. Sobrevive al giro pero no a la muerte del proceso sin
`SavedStateHandle`, y añade una clase para dos valores.

### D2. `BottomDestination` pasa a `enum class`

Un `enum` de Kotlin es `Serializable`, así que `rememberSaveable` lo guarda en el `Bundle` sin `Saver`. Los usos
(`when` exhaustivo, comparaciones con `==`, `BottomDestination.Practice`) no cambian de sintaxis.

Alternativa descartada: mantener la `sealed interface` y escribir un `Saver` que traduzca a `String` y de vuelta. Añade
código y un mapeo que mantener sin aportar nada: los destinos no llevan datos.

### D3. La tienda restaurada empieza de cero por dentro

Al recrearse la actividad, la composición se desecha: el `onDispose` limpia el `ViewModelStore` de la tienda y la nueva
composición crea otro. La tienda se muestra abierta, pero su `StoreViewModel` es nuevo (selección vacía, muestras
plegadas). Esa tienda restaurada se compone igual que una apertura normal: la composición nueva crea su propio
`ViewModelStore`, el `onDispose` de la antigua limpia el anterior (sin fugas ni doble limpieza) y el `BackHandler` se
vuelve a registrar con `isStoreOpen = true`. No se intenta retener ese `ViewModelStore` a través de la recreación: complicaría D8 (limpiar al salir de
la tienda) para un caso raro, y el spec no exige conservar ese estado.

### D4. Tests

Instrumentados en `:app` (`androidTest`, Hilt con el grafo de producción), con `activityRule.scenario.recreate()` como
ya hace `StoreNavigationTest`:
- `FraseAFraseAppTest`: un test por escenario de `app-navigation` (Progreso y Ajustes se conservan).
- `StoreNavigationTest`: se sustituye el test de D8 por los dos escenarios de `pack-store` (la tienda sigue abierta con
  Ajustes seleccionado; atrás del sistema la cierra y deja la app abierta, comprobado con
  `onBackPressedDispatcher.hasEnabledCallbacks()` antes de pulsar atrás y la fila de Ajustes después).

No hay test unitario: `:app` no tiene Robolectric y el comportamiento solo es observable con una actividad real.
`StateRestorationTester` no sirve aquí porque `FraseAFraseApp` obtiene sus ViewModels de Hilt a través de la actividad.

## Risks / Trade-offs

- [Una compra en curso cuando se recrea la actividad pierde su mensaje de resultado, porque su `StoreViewModel` se
  limpia] → Ya ocurre hoy (la tienda se cierra entera), así que el cambio no lo empeora. Se anota como limitación; no
  entra en este cambio.
- [Cambiar `BottomDestination` a `enum` rompe algún uso como tipo sellado] → Solo se usa en `FraseAFraseApp.kt`; el
  compilador y los tests existentes de `FraseAFraseAppTest` lo cubren.
