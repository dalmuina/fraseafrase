# Design: add-pack-purchases

## Context

ADR-0034 decide la integración; ver proposal.md (Why) y `specs/pack-purchases/spec.md`. Estado actual relevante:

- Los puertos `EntitlementRepository` y `PurchaseRepository` (`core/domain/.../purchases/`) no cambian. El caso de uso
  `PurchasePacks` ya reconcilia ante `AlreadyOwned` y la tienda ya deshabilita el botón con una compra en curso.
- `release` conecta `UnavailablePurchaseDataSource` en `app/src/release/.../di/PurchaseModule.kt`; `debug` conecta
  `SimulatedPurchaseDataSource` (no cambia).
- `RefreshEntitlementsOnStart` ya llama a `refresh()` en cada `onStart` de la actividad.
- El `productId` de cada paquete solo existe en `PackRegistryJson` (`:core:data`); `Pack` del dominio no lo tiene.
- No existe un puerto `Clock` en el proyecto. Los dispatchers se inyectan con `@IoDispatcher`, provisto en `:app`.
- `ArchitectureTest` exige `@Singleton` solo en las clases `*DataSource` con estado en memoria (lista auditada:
  `RoomCatalogDataSource`) y un único `preferencesDataStore` por nombre.
- `DataStoreSettingsDataSource` y `SimulatedPurchaseDataSource` son el patrón de DataStore: constructor `internal` con el
  `DataStore` inyectable para tests y lectura que nunca falla.
- Play Billing Library vigente: 9.1.0 (`billing-ktx`). Desde PBL 8: `enablePendingPurchases(PendingPurchasesParams
  .newBuilder().enableOneTimeProducts().build())` y `enableAutoServiceReconnection()`.

## Goals / Non-Goals

**Goals:**
- Toda la lógica de Play (mapeo, entrega, confirmación, reconciliación, guarda de compra en curso) probada en JVM con un
  fake de un adaptador fino.
- La entrega no depende de que el llamante siga esperando.

**Non-Goals:**
- Probar el adaptador real contra Play: se hace en la pista interna (A10).
- Cambiar el sistema simulado, la tienda (salvo el formato de precio) o los puertos.

## Decisions

### D1. Piezas y módulos

Todo en `:core:data`, paquete `com.dalmuina.fraseafrase.core.data.purchases`, salvo lo indicado. Ninguna feature ni el
dominio ven Play (ADR-0010).

| Clase | Rol | Ámbito |
|---|---|---|
| `BillingGateway` (interface) + modelos `PlayProduct`, `PlayPurchase`, `PurchaseState`, `BillingResponse`, `PurchasesUpdate` | Costura sobre `BillingClient`, sin lógica | – |
| `billingResponseOf(code: Int): BillingResponse` | Traducción pura de `BillingResponseCode` | – |
| `PlayBillingGateway : BillingGateway` | Adaptador real (único con tipos de PBL) | `@Singleton` |
| `AssetPackDataSource.productIds(): Map<PackId, String>` | `productId` de cada paquete desde el registro | (existente) |
| `DataStoreEntitlementDataSource` | Caché de derechos (`preferencesDataStore(name = "entitlements")`) | sin ámbito |
| `PlayBillingDataSource` | Operaciones de Play a nivel de paquete (oferta, lanzar, consultar, confirmar) | sin ámbito |
| `PurchaseDelivery` | Entrega con alcance de app, confirmación con reintentos, bloqueo de la caché y guarda de compra en curso | `@Singleton` |
| `OfflineFirstEntitlementRepository : EntitlementRepository` | Caché + reconciliación con Play | sin ámbito |
| `OfflineFirstPurchaseRepository : PurchaseRepository` | Oferta y compra | sin ámbito |
| `ForegroundActivityProvider` (interface) | `fun current(): Activity?` | – |
| `@ApplicationScope` (`core/data/.../di/`) | Calificador del `CoroutineScope` de la app | – |
| `ForegroundActivityTracker` (`:app`) | `ActivityLifecycleCallbacks` que implementa el proveedor | `@Singleton` |

Nomenclatura (ADR-0010): cada puerto se implementa con un `OfflineFirst...Repository` porque compone dos fuentes (Play y
la caché), como nombra ADR-0034. `PlayBillingDataSource` y `DataStoreEntitlementDataSource` no tienen estado en
memoria, así que la lista de `ArchitectureTest` no cambia. `PurchaseDelivery` sí lo tiene (flujo de entregas, `Mutex`
de la caché, guarda) y por eso es `@Singleton`; no termina en `DataSource`. Los dos repositorios no tienen estado propio.

Alternativa descartada: una sola clase que implemente los dos puertos. Mezcla la reconciliación con el flujo de compra
y se aparta del nombre de ADR-0034.

### D2. Costura `BillingGateway`

```kotlin
interface BillingGateway {
    val purchasesUpdates: Flow<PurchasesUpdate>                 // listener único de PurchasesUpdatedListener
    suspend fun connect(): BillingResponse                      // Ok si ya está listo
    suspend fun productDetails(productIds: List<String>): Pair<BillingResponse, List<PlayProduct>>
    suspend fun launchPurchaseFlow(activity: Activity, products: List<PlayProduct>): BillingResponse
    suspend fun queryPurchases(): Pair<BillingResponse, List<PlayPurchase>>   // ProductType.INAPP
    suspend fun acknowledge(purchaseToken: String): BillingResponse
}
data class PlayProduct(val productId: String, val priceMicros: Long, val currencyCode: String, val details: Any? = null)
data class PlayPurchase(val productIds: List<String>, val state: PurchaseState, val isAcknowledged: Boolean, val token: String)
enum class PurchaseState { PURCHASED, PENDING, OTHER }
sealed interface BillingResponse { Ok; UserCanceled; ItemAlreadyOwned; Unavailable; Error }
data class PurchasesUpdate(val response: BillingResponse, val purchases: List<PlayPurchase>)
```

- `PlayProduct.details` lleva el `ProductDetails` real que necesita `launchBillingFlow`; los fakes lo dejan a `null`.
  Precio: `oneTimePurchaseOfferDetails.priceAmountMicros` y `priceCurrencyCode`; un producto sin oferta de pago único
  no se devuelve.
- `billingResponseOf`: `OK`→`Ok`; `USER_CANCELED`→`UserCanceled`; `ITEM_ALREADY_OWNED`→`ItemAlreadyOwned`;
  `BILLING_UNAVAILABLE`, `SERVICE_UNAVAILABLE`, `SERVICE_DISCONNECTED`, `FEATURE_NOT_SUPPORTED`,
  `NETWORK_ERROR`→`Unavailable` ("sin Play, cuenta no válida, sin conexión al servicio", ADR-0034); el resto→`Error`.
- `PlayBillingGateway` construye el `BillingClient` con `setListener`, `enablePendingPurchases(...enableOneTimeProducts())`
  y `enableAutoServiceReconnection()`. El listener emite en un `MutableSharedFlow` con `extraBufferCapacity` para no
  bloquear el hilo principal. `connect()` envuelve `startConnection` con `suspendCancellableCoroutine`. Usa las
  extensiones de `billing-ktx` (`queryProductDetails`, `queryPurchasesAsync`, `acknowledgePurchase`).
- La actividad se pasa a `launchPurchaseFlow` (exigida por PBL); los tests usan `mockk<Activity>()` (MockK en frontera).
- PBL exige llamar a `launchBillingFlow` en el hilo principal: `PlayBillingGateway.launchPurchaseFlow` lo hace con
  `withContext(Dispatchers.Main.immediate)` (es `suspend` en la interfaz), de modo que el llamante no depende del
  contexto.

Alternativa descartada: probar con un `BillingClient` simulado. Su API es abstracta pero sus resultados (`Purchase`,
`ProductDetails`) no se construyen bien en JVM.

### D3. `PlayBillingDataSource` (lógica a nivel de paquete)

Recibe `BillingGateway` y `AssetPackDataSource`. Traduce paquete ↔ `productId` con `productIds()`; un producto que no
está en el registro se ignora.

- `offers(packIds)`: `connect()` no `Ok` → `OffersResult.PurchasesUnavailable`; `productDetails` con `Unavailable` →
  igual; otro error → `Available(emptyList())`; si no, una `PackOffer` por producto devuelto. Paquetes sin `productId`
  no se piden. Conjunto vacío → `Available(emptyList())` sin llamar a Play.
- `products(packIds)`: lo mismo pero devuelve los `PlayProduct` para lanzar el flujo, o el motivo (no disponible,
  falta alguno).
- `launch(activity, products)`, `queryPurchases()` y `acknowledge(token)` delegan y mapean `PlayPurchase` a
  `packs: Set<PackId>`.

### D4. Entrega con alcance de app: `PurchaseDelivery`

Recibe `BillingGateway`, `PlayBillingDataSource` (mapeo), `DataStoreEntitlementDataSource` y `@ApplicationScope
CoroutineScope`. Tiene dos piezas de estado:

- **Bloqueo de la caché:** un `Mutex` con `suspend fun <T> withCacheLock(block: suspend () -> T): T`. Toda escritura de
  la entrega y la secuencia completa de `refresh()` (consulta + `replace`, D5) pasan por él, así una reconciliación con
  una consulta anterior a la compra no puede sobrescribir una entrega.
- **Guarda de compra en curso:** `tryStartFlow(): Boolean` (`AtomicBoolean.compareAndSet(false, true)`) y
  `releaseFlow()`.

En `init` lanza en el ámbito de la app un único colector de `gateway.purchasesUpdates`, secuencial:

1. Dentro de `withCacheLock`, para cada `PlayPurchase` `PURCHASED`: añade sus paquetes a desbloqueados (y los quita de
   pendientes); `PENDING`: los añade a pendientes si no están desbloqueados. `OTHER` se ignora.
2. `releaseFlow()`, **antes** de emitir, para que quien recibe el resultado ya pueda volver a comprar.
3. Emite el resultado ya entregado en `delivered: SharedFlow<DeliveredUpdate>` (respuesta + paquetes de cada compra
   con su estado). Se emite **después** de escribir la caché, así una compra "completada" ya se ve en los derechos.
4. Para cada `PURCHASED` no confirmada lanza `acknowledgeWithRetry(token)` en el ámbito de la app (no bloquea el paso 3).

`acknowledgeWithRetry`: intento inmediato y, si falla, `delay` de 1, 2, 4, 8 y 16 s entre intentos (6 como máximo);
después lo recoge la siguiente reconciliación. Un mismo token no se reintenta dos veces a la vez (conjunto de tokens en
curso protegido por `Mutex`).

**Sin puerto `Clock`:** la espera usa `delay` en el ámbito inyectado; en los tests el ámbito es el `TestScope`, cuyo
tiempo virtual (`advanceTimeBy`, `currentTime`) comprueba los instantes 0, 1 y 3 s del escenario. No hace falta leer la
hora, así que no se introduce un `Clock`.

### D5. `OfflineFirstEntitlementRepository`

- `entitlements` = `DataStoreEntitlementDataSource.entitlements`.
- `refresh()`: todo dentro de `PurchaseDelivery.withCacheLock` (D4), incluida la consulta. `connect()` no `Ok` → nada. `queryPurchases()` no `Ok` → nada. Si no, `cache.replace(Entitlements(
  unlocked = paquetes PURCHASED, pending = paquetes PENDING − unlocked))` y `PurchaseDelivery.acknowledgeWithRetry` de
  cada `PURCHASED` no confirmada. Nunca lanza (las `IOException` las absorbe la caché).

### D6. `OfflineFirstPurchaseRepository`

`offers` delega en `PlayBillingDataSource`. `purchase(packIds)`, en este orden:

1. Vacío → `Error`.
2. Guarda: `PurchaseDelivery.tryStartFlow()` falla → `Error`.
3. `products(packIds)` no disponible → `PurchasesUnavailable` (requisito vigente "Sin compras disponibles no se
   compra", que va antes que "ya poseído" como en el simulado). Algún paquete desbloqueado o pendiente en la caché →
   `AlreadyOwned` (requisito vigente "No se compra un paquete ya desbloqueado o pendiente"). Falta algún producto →
   `Error`. Sin actividad en `ForegroundActivityProvider.current()` → `Error`.
4. Se suscribe a `PurchaseDelivery.delivered` (con `onSubscription`) **antes** de lanzar el flujo; `launch` no `Ok` →
   se mapea la respuesta.
5. Espera la primera entrega y la mapea: `PURCHASED` → `Completed(paquetes)`; `PENDING` → `Pending(paquetes)`;
   `UserCanceled` → `Cancelled`; `ItemAlreadyOwned` → `AlreadyOwned`; `Unavailable` → `PurchasesUnavailable`; el resto
   → `Error`.

Desde el paso 2 hasta que `launch` devuelve `Ok`, la guarda se libera en un `finally` (también si el llamante se
cancela o algo lanza, p. ej. al salir de la tienda mientras Play devuelve los productos). Solo tras un `launch` `Ok`
queda en manos de la entrega.

Tras un `launch` `Ok` la guarda **no** la libera el llamante, sino la entrega (D4, paso 2) antes de emitir. Así, si el
llamante se cancela (salir de la tienda, rotar), la guarda sigue puesta hasta que Play termina el flujo y la entrega
llega igualmente.

Alternativa descartada: `Mutex` en el llamante. Se liberaría al cancelarse la espera y permitiría una segunda compra en
vuelo (la anotación de B4 del handoff).

### D7. Caché `DataStoreEntitlementDataSource`

- `preferencesDataStore(name = "entitlements")` → `datastore/entitlements.preferences_pb`. Claves `unlocked` y
  `pending` (`Set<String>`). Lectura saneada como el simulado: `IOException` → `Entitlements.NONE`, ids en blanco fuera,
  un id en ambos → desbloqueado.
- Escrituras: `replace(entitlements)`, `unlock(packs)`, `markPending(packs)`; cada una con `edit` atómico y `IOException`
  absorbida.

### D8. Actividad en primer plano y ámbito de la app (`:app`)

- `ForegroundActivityTracker @Singleton @Inject constructor() : Application.ActivityLifecycleCallbacks,
  ForegroundActivityProvider`: guarda la actividad en `onActivityResumed` en una `WeakReference` y la borra en
  `onActivityPaused` solo si es la misma. `FraseAFraseApplication` la inyecta y la registra en `onCreate`.
- `@ApplicationScope CoroutineScope` = `CoroutineScope(SupervisorJob() + Dispatchers.Default)`, provisto en
  `PersistenceModule` junto al de `@IoDispatcher`.

### D9. Cableado de `release`

`app/src/release/.../di/PurchaseModule.kt`: `@Binds` de `EntitlementRepository` → `OfflineFirstEntitlementRepository`,
`PurchaseRepository` → `OfflineFirstPurchaseRepository`, `BillingGateway` → `PlayBillingGateway`,
`ForegroundActivityProvider` → `ForegroundActivityTracker`. Se borran `UnavailablePurchaseDataSource` y su test. `debug`
no cambia. La prueba del escenario "Variante release" es `:app:compileReleaseKotlin` en verde, como en add-mock-purchases.

### D10. Dependencia nueva

`billing-ktx` 9.1.0 en `gradle/libs.versions.toml` (`billing = "9.1.0"`, `play-billing-ktx`) y `implementation` en
`core/data/build.gradle.kts`. Justificación: ADR-0034 la exige; `-ktx` aporta las funciones `suspend` que evitan
envolver cada callback. Se comprueba el manifiesto fusionado de `release`: sin `android.permission.INTERNET` (si la
librería lo añadiera, se quitaría con `tools:node="remove"` y se anotaría).

### D11. Copia de seguridad

`backup_rules.xml` y `data_extraction_rules.xml` (cloud-backup y device-transfer) excluyen `datastore/entitlements
.preferences_pb` en el dominio `file`. `BackupRulesTest` añade la exclusión esperada; el escenario que comprueba que no
se excluye el almacén de ajustes ya existe y no cambia.

### D12. Formato del precio (`:feature:store`)

`Price.formatted` fija `minimumFractionDigits` y `maximumFractionDigits` a `Currency.defaultFractionDigits` de la moneda
(0 para JPY, 2 para EUR). Test nuevo en `PriceFormattingTest` con 120000000 micros `JPY`.

### D13. Estrategia de test

| Pieza | Test | Dobles |
|---|---|---|
| `billingResponseOf` | unitario | – |
| `AssetPackDataSource.productIds` | unitario | lector en memoria |
| `DataStoreEntitlementDataSource` | unitario con DataStore en fichero temporal | DataStore que falla |
| `PlayBillingDataSource`, `PurchaseDelivery`, ambos repositorios | unitario, `runTest` con `backgroundScope` como ámbito de la app | `FakeBillingGateway` (en `core/data/src/test`), `mockk<Activity>()`, proveedor de actividad de prueba |
| `ForegroundActivityTracker` | unitario JVM | `mockk<Activity>()` |
| `PlayBillingGateway` | sin test unitario (adaptador sin lógica); pista interna (A10) | – |
| Reglas de copia | `BackupRulesTest` | – |
| Precio JPY | `PriceFormattingTest` | – |

`FakeBillingGateway` vive en los tests de `:core:data`, no en `:core:testing`, porque `BillingGateway` es interna de la
capa de datos. Permite fijar respuestas por operación, emitir actualizaciones, contar lanzamientos y fallar las `n`
primeras confirmaciones.

## Risks / Trade-offs

- [El adaptador real no tiene test unitario y baja la cobertura de `:core:data`] → Es fino (sin ramas salvo la
  conexión); si `koverVerify` bajara del 80 % se añade un test con `BillingClient` simulado por MockK antes de cerrar,
  sin excluirlo de Kover.
- [Play no llama al listener tras un `launchBillingFlow` `Ok` y la guarda queda puesta] → PBL siempre comunica el fin
  del flujo; si ocurriera, la guarda vive solo hasta que muera el proceso.
- [Una actualización ajena al flujo (pendiente que se completa) libera la guarda durante otro flujo] → Caso muy raro;
  como mucho permite una segunda compra que Play rechaza con "ya poseído" si coincide el producto.
- [Si `launchBillingFlow` falla, PBL puede notificar también ese error al listener] → La entrega lo emite sin nadie
  esperando y libera una guarda ya libre; solo afectaría a una compra posterior que coincidiera en el tiempo.
  Comprobarlo en A10.
- [La biblioteca añade permisos al manifiesto] → Comprobación del manifiesto fusionado en la verificación final.
- [Precio con descuento o varias ofertas por producto] → Fuera de alcance (ADR-0034): se toma la oferta de pago único.

## Migration Plan

Sin migración de datos: la caché es nueva y la release anterior no tenía derechos. Rollback: volver a conectar la
implementación sin compras (no se publica ninguna release hasta A10).
