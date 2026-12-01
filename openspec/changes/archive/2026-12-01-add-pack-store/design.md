# Design: add-pack-store

## Context

Ver `proposal.md` (Why). Estado de partida:

- `:core:domain/purchases` ya tiene `PackId`, `Pack(id, name)`, `PackRepository.packs()`, `EntitlementRepository`
  (`Flow<Entitlements>` + `refresh()`), `PurchaseRepository` (`offers`, `purchase`), `OffersResult`, `PurchaseResult`,
  `PackOffer` y `Price(amountMicros, currencyCode)`.
- `:core:data`: `AssetPackDataSource : PackRepository` lee el registro (`PackRegistryJson`, `packs.json` +
  `packs-debug.json`) y resuelve el nombre por `getIdentifier`. El registro de publicación está vacío; el de depuración
  tiene el paquete `debug` (bloque `9000`, 5 frases por nivel × 6 idiomas). Sus textos están solo en
  `core/data/src/debug/res/values/strings.xml` con `translatable="false"`.
- `:core:testing` ya tiene `FakePackRepository`, `FakeEntitlementRepository` y `FakePurchaseRepository`.
- `CatalogRepository.phrases(target, source)` devuelve todas las frases, también las de paquetes bloqueados (el filtro
  de derechos está en `ObtainUnlockedCatalogPhrases`).
- `:app/FraseAFraseApp` cambia de pestaña con un `when` sobre `BottomDestination`, sin pila de navegación.
- `CatalogTree` (tests de `:core:data`) ya carga registro y documentos de publicación y de depuración para los contratos.

## Goals / Non-Goals

**Goals:**
- Tienda completa sobre los puertos existentes, probada con fakes y con el sistema simulado de `debug`.
- Ninguna dependencia de Play ni de `:core:data` desde la feature.

**Non-Goals:**
- Navigation 3 o una pila de navegación general: basta con una pantalla apilada en la pestaña de Ajustes.
- Promocionar componentes de la tienda a `Ds*` (lo hará B6 si los necesita otra feature).

## Decisions

### D1. `Pack` con descripción y muestras (`:core:domain`)

`Pack(id, name, description: String = "", sampleIds: List<PhraseId> = emptyList())`. Los valores por defecto evitan
tocar los usos actuales (filtro de fuentes, tests de Ajustes). `PackRegistryEntry` añade
`sampleIds: List<String> = emptyList()` (campo opcional para la deserialización: un registro sin él sigue siendo válido,
spec PC "Un paquete sin muestras"); `isComplete` no lo exige. `AssetPackDataSource` resuelve la descripción con el mismo
`stringNamed` que el nombre (`resolveText`), con descripción vacía si falta la clave.

Alternativa descartada: un puerto nuevo `PackSampleRepository` que lea las muestras de `catalog.db` por id. Las muestras
salen del catálogo ya cargado por `ObtainCatalogPhrasesForActiveLanguage`; un puerto más no aporta nada con 10 ids por
paquete.

### D2. Modelo de la tienda en el dominio (`:core:domain/store`)

Paquete nuevo `com.dalmuina.fraseafrase.core.domain.store`:

```kotlin
data class PackSample(val level: CefrLevel, val target: String, val source: String)

sealed interface StorePackStatus {
    data class ForSale(val price: Price) : StorePackStatus   // bloqueado a la venta
    data object NotForSale : StorePackStatus                 // bloqueado sin oferta o sin compras disponibles
    data object Pending : StorePackStatus
    data object Owned : StorePackStatus
}

data class StorePack(val id: PackId, val name: String, val description: String,
                     val samples: List<PackSample>, val status: StorePackStatus)

data class StoreCatalog(val packs: List<StorePack>, val purchasesAvailable: Boolean) {
    fun totalOf(selection: Set<PackId>): Price?   // null si no hay ningún paquete ForSale
}
```

Precedencia del estado: `Owned` (desbloqueado) > `Pending` > `ForSale` (con oferta y compras disponibles) >
`NotForSale`. `totalOf` suma los micros de los `ForSale` seleccionados; la moneda es la del primer `ForSale` del
catálogo, de modo que con la selección vacía el total es 0 en esa moneda (spec ST "Sin selección el botón está
deshabilitado"). Sin ningún `ForSale` devuelve `null` y la tienda no muestra total.

### D3. `ObtainStoreCatalog` (caso de uso, `Flow`)

```kotlin
class ObtainStoreCatalog @Inject constructor(
    packRepository: PackRepository, purchaseRepository: PurchaseRepository,
    entitlementRepository: EntitlementRepository,
    obtainActiveLanguage: ObtainActiveLanguage,
    obtainCatalogPhrases: ObtainCatalogPhrasesForActiveLanguage,
) { operator fun invoke(): Flow<StoreCatalog> }
```

Una vez por suscripción: lee el registro, pide las ofertas de todos sus paquetes (no se llama a `offers` con el
registro vacío) y carga el catálogo del idioma destino activo para resolver las muestras (en el orden de `sampleIds`,
omitiendo las que no estén; un `CatalogLoadResult.Failed` deja todas las muestras vacías). Después
`emitAll(entitlementRepository.entitlements.map { build(...) })`, de modo que cada cambio de derechos recalcula los
estados sin repetir la oferta ni la carga del catálogo (spec ST "La tienda refleja los derechos al momento").
`OffersResult.PurchasesUnavailable` → `purchasesAvailable = false` y ningún `ForSale`.

Alternativa descartada: pedir la oferta en cada emisión de derechos. Con Play (B4) sería una llamada de red por cada
reconciliación sin que el precio cambie.

### D4. `PurchasePacks` y `HasRegisteredPacks`

- `PurchasePacks(purchaseRepository, entitlementRepository)`: `suspend operator fun invoke(ids: Set<PackId>):
  PurchaseResult`. Si el resultado es `AlreadyOwned`, llama una vez a `entitlementRepository.refresh()` antes de
  devolverlo (spec ST "Compra de un paquete ya poseído"). Los demás resultados no reconcilian: el puerto ya actualiza
  los derechos.
- `HasRegisteredPacks(packRepository)`: `suspend operator fun invoke(): Boolean` para la fila de Ajustes.

### D5. `:feature:store` (módulo nuevo)

Plugin `fraseafrase.android.feature` (solo `:core:domain` y `:core:designsystem`), paquete
`com.dalmuina.fraseafrase.feature.store`. Ficheros:

- `StoreUiState`: `Loading` | `Loaded(packs: List<StorePack>, purchasesAvailable, selection: Set<PackId>,
  expanded: Set<PackId>, total: Price?, isPurchasing, message: StoreMessage?)` con propiedades derivadas
  `canSelectAll` (hay `ForSale` y compras disponibles) y `canPurchase` (selección no vacía y no `isPurchasing`).
- `StoreMessage`: `Unlocked`, `Pending`, `AlreadyOwned`, `Error` (enum).
- `StoreAction`: `ToggleSelection(id)`, `SelectAllLocked`, `ToggleSamples(id)`, `Purchase`, `MessageShown`.
- `StoreViewModel(obtainStoreCatalog, purchasePacks)`: combina el `Flow<StoreCatalog>` con un estado local
  (selección, desplegados, compra en curso, mensaje, `purchasesUnavailableByPurchase`). En cada emisión la selección se
  interseca con los `ForSale` (spec ST "Un paquete que se desbloquea sale de la selección"). `Purchase` ignora la
  acción si `!canPurchase` (una sola compra en curso). Mapa de resultados según la spec: `Completed`/`Pending` →
  mensaje + selección vacía; `Cancelled` → nada; `AlreadyOwned` → mensaje (la reconciliación la hace `PurchasePacks`);
  `Error` → mensaje; `PurchasesUnavailable` → `purchasesAvailable = false` desde ese momento (hasta cerrar la
  tienda, D8), selección vacía. `ToggleSelection` y `SelectAllLocked` se ignoran si el paquete no es `ForSale` o si
  `purchasesAvailable` es falso.
- `StoreRoute(onBack, modifier)` y `StoreScreen(uiState, onAction, onBack, modifier)`: barra superior con botón atrás,
  `LazyColumn` de tarjetas (`StorePackCard`), aviso con `DsInfoBanner` sin compras disponibles, barra inferior de
  resumen (total + botón) y `SnackbarHost`; un `LaunchedEffect(message)` muestra el mensaje y envía `MessageShown`.
- `PriceFormatting.kt`: `fun Price.formatted(locale: Locale): String` con `NumberFormat.getCurrencyInstance(locale)`
  y `Currency.getInstance(currencyCode)`, importe `amountMicros / 1_000_000` como `BigDecimal` (sin `Double`). El
  `Locale` sale de `LocalConfiguration.current.locales[0]` en la pantalla, que sigue el idioma de la interfaz
  (`InterfaceLocale`). Los tests normalizan el espacio duro (U+00A0) que usa el formato de `es`.
- Textos en `feature/store/src/main/res/values{,-es,-pt,-fr,-de,-it,-ru}/strings.xml` (spec
  `interface-localization`, lint `MissingTranslation`).

Estrategia de test: unitarios del ViewModel con `MainDispatcherExtension`, Turbine y los fakes de `:core:testing`
(ST: selección, total, resultados, reactividad, sin compras); unitarios de `PriceFormatting` (es y en-GB); un
`StoreScreenTest` instrumentado con `createComposeRule` para lo visual observable (casilla/precio por estado, muestras
plegadas y desplegadas, aviso, botón deshabilitado, mensaje), con `testTag` estables (`store-pack-<id>`,
`store-pack-<id>-checkbox`, `store-pack-<id>-price`, `store-pack-<id>-status`, `store-pack-<id>-status-icon`,
`store-pack-<id>-samples-toggle`,
`store-select-all`, `store-total`, `store-purchase`, `store-unavailable-banner`, `store-back`).

### D6. Iconos en `:core:designsystem`

Se añaden los vectores `ic_arrow_back.xml` y `ic_pending.xml` (reloj de arena); "Comprado" reutiliza `ic_check.xml`.
Sin dependencia de `material-icons` en la feature (el plugin no la añade y no hace falta una librería para dos
iconos). El color del estado sale de `MaterialTheme`; no se crea un componente `Ds` (B6).

### D7. Fila en Ajustes (`:feature:settings`)

`SettingsUiState.Loaded.showPackStore: Boolean = false`, calculado con `HasRegisteredPacks` en la carga inicial.
`SettingsRoute(onOpenPackStore: () -> Unit = {})` y `SettingsScreen` muestran la fila (`settings-pack-store`) solo si
`showPackStore`; tocarla llama a `onOpenPackStore`. La navegación es un callback, no una acción del ViewModel, como
`onNavigateToSettings`. `HasRegisteredPacks` se inyecta en `SourceFilterUseCases` para no alargar el constructor del
ViewModel (detekt `LongParameterList`).

### D8. Navegación apilada en `:app`

`FraseAFraseApp` añade `var isStoreOpen by remember { mutableStateOf(false) }`. Con `Settings` seleccionado y
`isStoreOpen`, compone `StoreRoute(onBack = { isStoreOpen = false })` en lugar de `SettingsRoute`; un
`BackHandler(enabled = isStoreOpen)` lo cierra con el atrás del sistema. Elegir cualquier pestaña pone
`isStoreOpen = false`. La barra inferior no cambia (`app-navigation` sin delta).

`isStoreOpen` usa `remember`, igual que la pestaña seleccionada: si Android recrea la Activity, los dos se pierden a la
vez y la app vuelve a Práctica con la tienda cerrada. Con `rememberSaveable` la tienda quedaba abierta sin verse (el
primer "atrás" no hacía nada visible y podía aparecer al ir a Ajustes con los botones
internos de Práctica o Progreso, que no la cierran). Conservar la pestaña queda fuera de este cambio.

**Un ViewModel por apertura.** Sin pila de navegación, `hiltViewModel()` usaría la Activity como
`ViewModelStoreOwner` y el `StoreViewModel` sobreviviría entre aperturas (selección, desplegados, idioma de las
muestras y `purchasesUnavailableByPurchase` antiguos). Mientras `isStoreOpen`, `:app` crea con `remember` un
`ViewModelStoreOwner` propio (un `ViewModelStore` nuevo), lo provee con
`CompositionLocalProvider(LocalViewModelStoreOwner provides ...)` alrededor de `StoreRoute` y llama a
`viewModelStore.clear()` en el `onDispose` de un `DisposableEffect`. Cada apertura crea un ViewModel nuevo, que vuelve
a cargar catálogo, ofertas y muestras en el idioma destino activo (spec ST "Reabrir la tienda empieza de cero"). Hilt
resuelve el `@HiltViewModel` con la factoría por defecto de la Activity (`HiltViewModelFactory` a partir de la
Activity actual), que se pasa explícitamente si el owner propio no la ofrece. `settings.gradle.kts` incluye
`:feature:store`; `app/build.gradle.kts` y el `kover(...)` del `build.gradle.kts` raíz lo añaden. Test instrumentado en
`app/src/androidTest/.../ui/StoreNavigationTest.kt` (build `debug`, con el paquete `debug` en el registro).

`:app` declara además `libs.androidx.hilt.lifecycle.viewmodel.compose` (entrada del catálogo que ya usan las features,
no una librería nueva) para disponer de `LocalViewModelStoreOwner`.

Alternativa descartada: Navigation 3 (ya en el catálogo de versiones). Introducirla para una sola pantalla apilada
cambia toda la navegación de pestañas, que no está en el alcance.

### D9. Contratos de muestras y textos (`:core:data`, tests)

En `CatalogContract` (test):

- `sampleViolations(packs, documents): List<SampleViolation>` con motivos `LEVEL_COUNT` (nivel + recuento),
  `FOREIGN_BLOCK`, `MISSING_IN_LOCALE` (id + idioma), `DUPLICATE`. El nivel es el del campo de la frase en cada
  documento (no el del id: una frase publicada puede reclasificarse).
- `textKeyViolations(packs, stringsByLocale: Map<String, Set<String>>): List<TextKeyViolation>`; un pequeño lector de
  `res/values*/strings.xml` (nombres de `<string>`) en `PackTextResources.kt`. Locales: `default`, `es`, `pt`, `fr`,
  `de`, `it`, `ru`.

`RealCatalogContractTest` los ejecuta sobre publicación (`src/main/assets` + `src/main/res`) y depuración
(`src/debug/assets` + `src/debug/res`); `FixtureCatalogContractTest`/`CatalogContractTest` cubren los casos de violación
con datos en memoria.

### D10. Contenido del paquete `debug`

`packs-debug.json` añade `sampleIds` con las dos primeras frases de cada nivel de su documento (`9000-a1-saludos-001`,
`9000-a1-familia-001`, `9000-a2-viajes-001`, `9000-a2-compras-001`, `9000-b1-trabajo-001`, `9000-b1-salud-001`,
`9000-b2-economia-001`, `9000-b2-sociedad-001`, `9000-c1-filosofia-001`, `9000-c1-linguistica-001`). Los textos
`pack_debug_name` y `pack_debug_description` dejan de ser `translatable="false"` y se traducen en
`core/data/src/debug/res/values-{es,pt,fr,de,it,ru}/strings.xml`. Grupo de contenido, sin TDD; lo verifica el contrato
de D9.

## Risks / Trade-offs

- [Ofertas en monedas distintas] → Play devuelve todas las ofertas en la moneda de la cuenta; el total usa la del primer
  `ForSale`. Si B4 encuentra lo contrario, se revisa allí.
- [Formato de moneda distinto según la versión de ICU/JDK] → los tests comparan con el espacio duro normalizado y solo
  en `es` y `en-GB`; no se prueban otros locales.
- [La tienda carga el catálogo completo del idioma para 10 muestras por paquete] → misma consulta que ya hace la tanda;
  se hace una vez por apertura, fuera del hilo principal (dispatcher del repositorio).
- [Estado de la tienda abierta tras recrear la actividad] → la tienda se cierra y la app vuelve a Práctica, como ya
  ocurre desde cualquier pestaña; se pierde la selección, aceptable.

## Migration Plan

Sin migraciones: `practice.db` y `catalog.db` no cambian (`sampleIds` vive en el registro, no en la base). El registro
de publicación sigue vacío, así que en publicación la fila de Ajustes no aparece hasta B7.
