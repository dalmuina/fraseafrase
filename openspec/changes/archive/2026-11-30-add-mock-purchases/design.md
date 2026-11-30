# Design: add-mock-purchases

## Context

ADR-0034 fija los puertos y el sistema simulado; ver proposal.md (Why). Estado actual relevante:

- Los puertos del dominio son interfaces en `core/domain/.../<área>/` y cada fuente se conecta en
  `app/.../di/PersistenceModule.kt` con `@Binds`. No hay todavía módulos de Hilt ni código por variante.
- `DataStoreSettingsDataSource` usa `preferencesDataStore(name = "settings")`, un constructor `internal` con el
  `DataStore` inyectable para tests y `@Inject` con `@ApplicationContext`, y nunca falla al leer (IOException → valor
  por defecto). Es el patrón a seguir.
- `ArchitectureTest` (Konsist) exige un único `preferencesDataStore` por nombre y que solo los data sources con estado
  en memoria lleven `@Singleton` (lista auditada a mano: `RoomCatalogDataSource`).
- `./gradlew check` solo ejecuta `testDebugUnitTest` (comprobado con `--dry-run`), pero `testReleaseUnitTest` existe:
  un test en `src/test` que use una clase de `src/debug` no compilaría en release. Por eso esos tests van en
  `src/testDebug`.
- `BackupRulesTest` lee `app/src/main/res/xml/*` y su escenario "Ninguna regla excluye los ajustes" filtra hoy toda
  exclusión que empiece por `datastore`.

## Goals / Non-Goals

**Goals:**
- Puertos estables para B3, B4 y B5: B4 solo cambia la implementación de `release`.
- Simulado que reproduce el modelo de ADR-0034 (caché frente a lo que reconoce la tienda), para que reembolso y
  restauración se comporten como con Play.

**Non-Goals:**
- Validar `PackId` contra el registro de paquetes (B2). Formatear precios (B5). Pantalla de control (B5).

## Decisions

### D1. Tipos del dominio (`:core:domain`, paquete `com.dalmuina.fraseafrase.core.domain.purchases`)

```kotlin
@JvmInline value class PackId(val value: String)           // init: require(value.isNotBlank())

data class Entitlements(val unlocked: Set<PackId>, val pending: Set<PackId>) {
    init { require(unlocked.intersect(pending).isEmpty()) } // spec: "Un paquete no está desbloqueado y pendiente a la vez"
    companion object { val NONE = Entitlements(emptySet(), emptySet()) }
}

data class Price(val amountMicros: Long, val currencyCode: String)
data class PackOffer(val packId: PackId, val price: Price)

sealed interface OffersResult {
    data class Available(val offers: List<PackOffer>) : OffersResult
    data object PurchasesUnavailable : OffersResult
}

sealed interface PurchaseResult {
    data class Completed(val packIds: Set<PackId>) : PurchaseResult
    data class Pending(val packIds: Set<PackId>) : PurchaseResult
    data object Cancelled : PurchaseResult
    data object AlreadyOwned : PurchaseResult
    data object Error : PurchaseResult
    data object PurchasesUnavailable : PurchaseResult
}

interface EntitlementRepository {
    val entitlements: Flow<Entitlements>
    suspend fun refresh()
}

interface PurchaseRepository {
    suspend fun offers(packIds: Set<PackId>): OffersResult
    suspend fun purchase(packIds: Set<PackId>): PurchaseResult
}
```

- `Flow` es de `kotlinx-coroutines-core`, ya presente en `:core:domain`.
- Contrato: ninguna operación lanza ante errores esperables (almacén ilegible, tienda caída). `refresh()` los absorbe
  y deja la caché tal cual; `offers()` y `purchase()` los devuelven como resultado (`Error` o `PurchasesUnavailable`).
  B4 hereda este contrato: una excepción en `refresh()` cerraría la app en cada `onStart` (D5).
- `refresh()` no devuelve resultado: un fallo deja la caché tal cual (ADR-0034) y nadie actúa sobre él. Si B4 necesita
  distinguirlo, se añade un resultado sellado en ese cambio.
- Precio en micros + moneda, sin texto formateado: el formateo con el idioma de la interfaz es de B5 (ADR-0034) y así
  el precio por paquete y el total usan el mismo formateador.
- El dominio no incluye la base (`0000`) en `Entitlements`: siempre desbloqueada (ADR-0033).
- **Alternativa descartada:** un único puerto. ADR-0034 separa lo que leen composición y progreso (derechos) de lo que
  solo usa la tienda (compras).

### D2. Sistema simulado (`:core:data`, `src/debug`, paquete `com.dalmuina.fraseafrase.core.data.purchases`)

- `SimulatedPurchaseDataSource : EntitlementRepository, PurchaseRepository, SimulatedPurchaseControls`. Una sola
  fuente (DataStore `simulated_purchases`), así que es un `DataSource` según ADR-0010; implementa los dos puertos
  porque comparten estado.
- Estado persistido (todo en el DataStore, nada en memoria, así que no es `@Singleton` y no entra en la lista de
  `ArchitectureTest`):
  - caché: `cache_unlocked`, `cache_pending` (`Set<String>`), lo que emite `entitlements`;
  - tienda: `store_unlocked`, `store_pending`, lo que "reconoce Play";
  - controles: `next_outcome` (`COMPLETE`, `PENDING`, `CANCEL`, `FAIL`; ausente → `COMPLETE`), `purchases_available`
    (ausente → `true`).
- Constructor `internal` con `DataStore<Preferences>` (tests con `PreferenceDataStoreFactory` en un `@TempDir`) y
  constructor `@Inject` con `@ApplicationContext` y `@IoDispatcher`, como `DataStoreSettingsDataSource`.
- Lectura robusta: `entitlements` usa `dataStore.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }`
  y lee del mapa sin castear (`asMap()` + `as? Set<*>`), como los ajustes. Un valor de otro tipo cuenta como ausente.
  Antes de construir `Entitlements` se sanean los datos: se descartan las cadenas en blanco y `pending = pending −
  unlocked`, de modo que ni `PackId` ni `Entitlements` lanzan nunca con datos persistidos.
  `distinctUntilChanged()` para no emitir duplicados.
- Reglas de `purchase(packIds)`, en este orden (spec `pack-purchases`):
  1. compras no disponibles → `PurchasesUnavailable`;
  2. conjunto vacío → `Error`;
  3. algún paquete en `cache_unlocked ∪ cache_pending ∪ store_unlocked ∪ store_pending` → `AlreadyOwned` (como Play,
     que responde según lo que reconoce, no según la caché; evita una compra completada de un paquete aún pendiente en
     la tienda tras borrar la caché);
  4. según `next_outcome`: `COMPLETE` añade a caché y tienda desbloqueadas y los quita de las pendientes →
     `Completed`; `PENDING` añade a caché y tienda pendientes → `Pending`; `CANCEL` → `Cancelled`; `FAIL` → `Error`.
  Las comprobaciones 1 a 4 y la escritura se hacen dentro de la misma transformación de `edit`, y el resultado se
  calcula allí: dos compras seguidas (doble toque) no pueden ganar las dos. Una `IOException` del almacén → `Error`.
- `offers(packIds)`: no disponibles → `PurchasesUnavailable`; si no, `Available` con `Price(990_000, "EUR")` por id,
  en el orden de iteración del conjunto. Una `IOException` al leer la disponibilidad → `PurchasesUnavailable`.
- `refresh()`: si las compras están disponibles, copia `store_*` a `cache_*` (saneado como en la lectura); si no, nada.
  Captura `IOException` y deja la caché igual.
- `SimulatedPurchaseControls` (interfaz en `src/debug`). B5 decide cómo exponerla a la feature (adaptador en `:app` o
  puerto en el dominio, ADR-0010); aquí solo se conecta en `:app` debug:
  `setNextOutcome(SimulatedOutcome)`, `setPurchasesAvailable(Boolean)`, `completePendingPurchases()` (pendientes de
  tienda y caché pasan a desbloqueadas en ambas y salen de las pendientes, en un único `edit`), `refund(PackId)` (lo
  quita de `store_unlocked` y de `store_pending`; la caché no cambia) y `clearCache()` (vacía `cache_*`).
- **Simplificación aceptada:** el reembolso es por paquete, aunque en Play se reembolsa una `Purchase` entera. Basta
  para probar la pérdida de un derecho; B4 trata la `Purchase` real.
- **Alternativa descartada:** estado en un `MutableStateFlow` respaldado por DataStore. Añade estado en memoria
  (`@Singleton` obligatorio) y dos fuentes de verdad.

### D3. Implementación de publicación hasta B4 (`:core:data`, `src/main`)

- `UnavailablePurchaseDataSource : EntitlementRepository, PurchaseRepository`: `flowOf(Entitlements.NONE)`,
  `refresh()` vacío, ofertas y compras `PurchasesUnavailable`. Sin estado, sin `@Singleton`.
- Vive en `main` para poder probarlo en `src/test` con los tests de debug que ejecuta `check`. Decisión del usuario
  (2026-11-29). B4 lo sustituye por la implementación de Play y lo borra.

### D4. Conexión por variante (`:app`)

- `app/src/debug/kotlin/com/dalmuina/fraseafrase/di/PurchaseModule.kt`: `@Binds` de `SimulatedPurchaseDataSource` a
  `EntitlementRepository`, `PurchaseRepository` y `SimulatedPurchaseControls`.
- `app/src/release/kotlin/com/dalmuina/fraseafrase/di/PurchaseModule.kt`: `@Binds` de `UnavailablePurchaseDataSource`
  a los dos puertos. Mismo nombre de clase en las dos variantes: cada build solo ve uno.
- Sin `@Singleton`: el estado está en el DataStore, que ya es único por proceso (delegado a nivel de fichero), así que
  dos instancias ven lo mismo (escenario "Variante debug").
- **Verificación:** debug, test instrumentado `PurchaseWiringTest` (Hilt, grafo real) que inyecta los tres tipos y
  comprueba que son `SimulatedPurchaseDataSource` y que una compra hecha por un puerto se ve en el otro. Corre sobre el
  DataStore real del dispositivo, que conserva el estado entre ejecuciones: usa un `PackId` único por ejecución (UUID)
  y comprueba que aparece en `entitlements`. Release,
  `./gradlew :app:compileReleaseJavaWithJavac` (Hilt valida el grafo al compilar). Es una comprobación de compilación,
  no un test, igual que las de `build-variants`.

### D5. Reconciliación en primer plano (`:app`, `src/main`)

- `RefreshEntitlementsOnStart @Inject constructor(EntitlementRepository) : DefaultLifecycleObserver`; en `onStart`
  hace `owner.lifecycleScope.launch { repository.refresh() }`. `MainActivity` lo inyecta y lo registra con
  `lifecycle.addObserver` en `onCreate`.
- `onStart` de la actividad cubre arranque y vuelta desde segundo plano (spec). No se usa `ProcessLifecycleOwner`: hay
  una sola actividad y evitaría añadir `lifecycle-process`.
- Test unitario JVM con `TestLifecycleOwner` (`androidx.lifecycle:lifecycle-runtime-testing`, versión `lifecycle` del
  catálogo; nueva entrada `androidx-lifecycle-runtime-testing`, solo `testImplementation` de `:app`) y
  `FakeEntitlementRepository` (cuenta las llamadas a `refresh()`). `TestLifecycleOwner` recibe un
  `UnconfinedTestDispatcher`; `lifecycleScope` usa `Dispatchers.Main`, así que el test registra
  `MainDispatcherExtension` (`:core:testing` como `testImplementation` de `:app` si no está).
- **Alternativa descartada:** llamar a `refresh()` directamente en `MainActivity.onStart`: no se puede probar sin
  instrumentación.

### D6. Fakes (`:core:testing`)

- `FakeEntitlementRepository(initial: Entitlements = NONE)`: `MutableStateFlow`, `setEntitlements(...)` y
  `refreshCount`.
- `FakePurchaseRepository`: `offersResult` y `purchaseResult` configurables (por defecto `Available(emptyList())` y
  `Completed` con los ids pedidos) y `purchasedSets` con cada conjunto recibido.
- Sin escenarios de spec propios; sus tests (uno por comportamiento configurable) evitan que un fake roto haga pasar
  tests de B3 y B5.

### D7. Copia de seguridad

- Se añade `<exclude domain="file" path="datastore/simulated_purchases.preferences_pb" />` a las tres secciones de
  `app/src/main/res/xml/` (en `main`: en publicación el fichero no existe y la regla no tiene efecto, y así un único
  juego de reglas lo prueba `BackupRulesTest`).
- `BackupRulesTest`: tres tests nuevos (uno por sección) y el filtro de "Ninguna regla excluye los ajustes" pasa de
  `startsWith("datastore")` a lo que dice su escenario: dominio `file` y ruta `datastore/settings.preferences_pb` o
  la carpeta `datastore` entera (`datastore`, `datastore/`). El escenario no cambia. `expectedCatalogExclusions` deja de
  compararse con todas las exclusiones: se comprueba que las del catálogo están incluidas.

### D8. Tests y ubicación

| Componente | Test | Ubicación |
|---|---|---|
| `PackId`, `Entitlements` | unitario | `core/domain/src/test/.../purchases/` |
| Fakes | unitario | `core/testing/src/test/...` |
| `UnavailablePurchaseDataSource` | unitario | `core/data/src/test/.../purchases/` |
| `SimulatedPurchaseDataSource` | unitario con DataStore real en `@TempDir` y Turbine | `core/data/src/testDebug/.../purchases/` |
| `RefreshEntitlementsOnStart` | unitario JVM con `TestLifecycleOwner` | `app/src/test/...` |
| Conexión debug | instrumentado `PurchaseWiringTest` | `app/src/androidTest/...` |
| Reglas de copia | unitario (`BackupRulesTest`) | `app/src/test/...` |

El almacén ilegible se simula con un `DataStore<Preferences>` de test cuyo `data` lanza `IOException`.

## Risks / Trade-offs

- [Kover cuenta `src/debug` en el informe de debug] → los tests de `testDebug` lo cubren; `:core:data` exige 80 %.
- [Konsist puede no incluir `src/debug` en `scopeFromProject()`] → si no lo incluye, la regla de nombres de DataStore
  no vigila `simulated_purchases`; el nombre es único igualmente. Se comprueba en la tarea del simulado.
- [Dos implementaciones con el mismo nombre de módulo de Hilt por variante] → cada variante compila solo su
  `src/<variante>`; la compilación de release lo valida (D4).
- [La provisional de release se queda si B4 se retrasa] → la release 1.0.0 (A10) va después de B4 en el plan.
