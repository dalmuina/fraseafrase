# Tasks: add-pack-purchases

- Specs: `specs/pack-purchases/spec.md` (PP), `specs/pack-store/spec.md` (ST), `specs/data-backup/spec.md` (DB).
  Diseño: `design.md` (D1–D13).
- Paquete de las clases nuevas de datos: `com.dalmuina.fraseafrase.core.data.purchases` (rutas
  `core/data/src/main/kotlin/com/dalmuina/fraseafrase/core/data/purchases/` y su equivalente en `src/test`).
- Los tests de `:core:data` usan `runTest` con `backgroundScope` como ámbito de la app y `FakeBillingGateway` (grupo 2).

## 1. Dependencia, costura de Play y productos del registro (`:core:data`)

- [x] 1.1 Añadir `billing = "9.1.0"` y `play-billing-ktx` (`com.android.billingclient:billing-ktx`) a
  `gradle/libs.versions.toml` e `implementation(libs.play.billing.ktx)` a `core/data/build.gradle.kts` (D10). Sin TDD
  (configuración). Verifica: `./gradlew :core:data:compileDebugKotlin` en verde.
- [x] 1.2 Test rojo `BillingResponseTest.kt`: `billingResponseOf` con cada código de `BillingResponseCode` (OK,
  USER_CANCELED, ITEM_ALREADY_OWNED, los cinco de `Unavailable`, ERROR, DEVELOPER_ERROR, ITEM_UNAVAILABLE). Escenarios:
  PP "Oferta con Play no disponible", "Compra cancelada en Play", "Producto ya poseído en Play", "Error de Play al
  comprar". Verifica: no compila.
- [x] 1.3 Implementar `BillingGateway`, sus modelos, `billingResponseOf`, la interfaz `ForegroundActivityProvider` y el
  calificador `@ApplicationScope` (`core/data/.../di/`) (D1, D2), sin el adaptador real. Verifica: 1.2 en verde.
- [x] 1.4 Test rojo en `AssetPackDataSourceTest.kt`: `productIds()` devuelve `p1 → pack_p1` y `p2 → pack_p2` del
  registro en memoria; registro vacío → mapa vacío. Escenario: PP "Paquete fuera del registro". Verifica: no compila.
- [x] 1.5 Implementar `AssetPackDataSource.productIds()` sobre `PackRegistryJson.packaged` (D1). Verifica: 1.4 en
  verde y `./gradlew :core:data:check` en verde.

## 2. Caché de derechos y fake de la costura (`:core:data`)

- [x] 2.1 Crear `FakeBillingGateway` en `core/data/src/test/.../purchases/` (D13): respuestas por operación, productos
  y compras configurables, `emit(update)`, contador de lanzamientos con sus productos y de confirmaciones, y fallo de
  las `n` primeras confirmaciones. Sin TDD (doble de test). Verifica: `./gradlew :core:data:compileDebugUnitTestKotlin`.
- [x] 2.2 Test rojo `DataStoreEntitlementDataSourceTest.kt` con DataStore en fichero temporal: sin datos → `NONE`;
  `replace`, `unlock` (quita de pendientes) y `markPending` (no marca un desbloqueado); lectura saneada (id en blanco,
  id en ambos); DataStore que falla al leer → `NONE` sin excepción; un segundo data source sobre el mismo fichero lee
  lo guardado. Escenarios: PP "Reinicio sin Play", "Caché ilegible". Verifica: no compila.
- [x] 2.3 Implementar `DataStoreEntitlementDataSource` con `preferencesDataStore(name = "entitlements")` (D7).
  Verifica: 2.2 en verde y `./gradlew :core:data:check` en verde.

## 3. Operaciones de Play por paquete (`:core:data`)

- [x] 3.1 Test rojo `PlayBillingDataSourceTest.kt` para `offers`: precios de Play por paquete (`USD`, `JPY`); producto
  no devuelto → sin entrada; paquete fuera del registro → sin entrada; `connect` o `productDetails` `Unavailable` →
  `PurchasesUnavailable`; conjunto vacío → sin llamar a Play. Escenarios: PP "Oferta con los precios de Play",
  "Producto que Play no devuelve", "Paquete fuera del registro", "Oferta con Play no disponible". Verifica: no compila.
- [x] 3.2 Implementar `PlayBillingDataSource.offers` (D3). Verifica: 3.1 en verde.
- [x] 3.3 Test rojo en `PlayBillingDataSourceTest.kt` para `products`, `launch`, `queryPurchases` y `acknowledge`:
  faltan productos → motivo "falta alguno"; no disponible → motivo "no disponible"; `launch` pasa los productos de
  todos los paquetes; una `PlayPurchase` con `pack_p1`, `pack_p2` y un producto desconocido → paquetes `p1`, `p2`.
  Escenarios: PP "Un flujo para dos paquetes", "Compra de un paquete sin producto en Play", "Compra con un producto
  desconocido". Verifica: no compila.
- [x] 3.4 Implementar el resto de `PlayBillingDataSource` (D3). Verifica: 3.3 en verde y `./gradlew :core:data:check`
  en verde.

## 4. Entrega y confirmación (`:core:data`)

- [x] 4.1 Test rojo `PurchaseDeliveryTest.kt` (entrega): una actualización `PURCHASED` sin nadie esperando desbloquea
  sus paquetes en la caché; `PENDING` los deja pendientes; un pendiente que llega como `PURCHASED` pasa a desbloqueado;
  producto desconocido ignorado; `delivered` emite después de escribir la caché y con la guarda ya liberada (`tryStartFlow` vuelve a dar `true`);
  `tryStartFlow` da `false` con un flujo en curso. Escenarios: PP "Entrega tras abandonar
  la espera", "Compra pendiente que se completa con la app abierta", "Compra con un producto desconocido". Verifica:
  no compila.
- [x] 4.2 Implementar `PurchaseDelivery` con el colector en el ámbito de la app, `withCacheLock` y la guarda (D4), sin
  confirmación. Verifica: 4.1 en
  verde.
- [x] 4.3 Test rojo en `PurchaseDeliveryTest.kt` (confirmación) con tiempo virtual: una `PURCHASED` no confirmada se
  confirma una vez; con dos fallos, 3 intentos en `currentTime` 0, 1000 y 3000 ms y ninguno más; con fallo permanente,
  6 intentos en 60 s y el paquete sigue desbloqueado; ya confirmada o `PENDING` no se confirma; un mismo token no se
  reintenta dos veces a la vez. Escenarios: PP "Confirmación de una compra nueva", "Confirmación que falla dos veces",
  "Confirmación que siempre falla", "Compras que no se confirman". Verifica: falla porque no se confirma nada.
- [x] 4.4 Implementar `acknowledgeWithRetry` y su llamada desde la entrega (D4). Verifica: 4.3 en verde y
  `./gradlew :core:data:check` en verde.

## 5. Reconciliación y derechos (`:core:data`)

- [x] 5.1 Test rojo `OfflineFirstEntitlementRepositoryTest.kt`: `entitlements` refleja la caché; `refresh` con éxito
  sustituye la caché (restauración y reembolso) y confirma una vez cada `PURCHASED` no confirmada; `connect` o
  `queryPurchases` fallidos no cambian la caché ni lanzan; caché ilegible no lanza; con `queryPurchases` suspendido (sin `p1`), una entrega `PURCHASED` de `p1` y
  después la respuesta de la consulta → `p1` desbloqueado. Escenarios: PP "Restauración desde
  Play", "Reembolso detectado al reconciliar", "Entrega durante una reconciliación", "Consulta fallida", "Reconciliación con una compra sin confirmar",
  "Compras que no se confirman". Verifica: no compila.
- [x] 5.2 Implementar `OfflineFirstEntitlementRepository` (D5). Verifica: 5.1 en verde y `./gradlew :core:data:check`
  en verde.

## 6. Compra con Play (`:core:data`)

- [x] 6.1 Test rojo `OfflineFirstPurchaseRepositoryTest.kt` (antes de lanzar): vacío → `Error`; Play no disponible →
  `PurchasesUnavailable`; paquete desbloqueado o pendiente en la caché → `AlreadyOwned`; falta un producto → `Error`;
  sin actividad → `Error`; en todos, cero lanzamientos y la guarda libre; `offers` delega; con `productDetails` suspendido, cancelar la
  espera y volver a comprar lanza un flujo. Escenarios: PP "Compra con Play no
  disponible", "Compra sin pantalla en primer plano", "Compra de un paquete sin producto en Play", "Compra abandonada antes de lanzar el flujo". Verifica: no
  compila.
- [x] 6.2 Implementar `OfflineFirstPurchaseRepository` hasta el paso 3 de D6, con la guarda liberada en `finally`. Verifica: 6.1 en
  verde.
- [x] 6.3 Test rojo en `OfflineFirstPurchaseRepositoryTest.kt` (flujo): un único lanzamiento con `p1` y `p2`; resultado
  según la entrega (`PURCHASED` → `Completed` con los derechos ya desbloqueados, `PENDING`, `UserCanceled`,
  `ItemAlreadyOwned`, error); `launch` no `Ok` → resultado mapeado y guarda libre; segunda compra con la primera en
  curso → `Error`, también tras cancelar la espera de la primera; tras terminar el flujo se puede volver a comprar.
  Escenarios: PP "Un flujo para dos paquetes", "Compra completada con Play", "Compra pendiente con Play", "Compra
  cancelada en Play", "Producto ya poseído en Play", "Error de Play al comprar", "Segunda compra con la primera en
  curso", "Segunda compra tras abandonar la espera de la primera", "Compra tras terminar la anterior", "Entrega tras
  abandonar la espera". Verifica: falla porque no se lanza el flujo.
- [x] 6.4 Implementar los pasos 4 y 5 de D6 (tras `launch` `Ok` la guarda la libera la entrega). Verifica: 6.3 en
  verde y `./gradlew :core:data:check` en verde.

## 7. Adaptador real (`:core:data`) y piezas de la app (`:app`)

> Nota: 7.5 borra `UnavailablePurchaseDataSource` de `:core:data` en el mismo commit en que `release` deja de usarlo
> (si se separara, `:app:compileReleaseKotlin` fallaría); 7.1 va aquí porque solo lo consume el cableado de 7.4.

- [x] 7.1 Implementar `PlayBillingGateway` (D2) en `:core:data`. Sin TDD (adaptador sin lógica). Verifica: `./gradlew :core:data:check` en verde.
- [x] 7.2 Test rojo `ForegroundActivityTrackerTest.kt` (JVM, `mockk<Activity>()`): sin actividad → `null`; tras
  `onActivityResumed(a)` → `a`; `onActivityPaused(a)` → `null`; `onActivityPaused(b)` con `a` en primer plano → `a`.
  Escenario: PP "Compra sin pantalla en primer plano". Verifica: no compila.
- [x] 7.3 Implementar `ForegroundActivityTracker`, registrarlo en `FraseAFraseApplication.onCreate` y proveer
  `@ApplicationScope` en `PersistenceModule` (D8). Verifica: 7.2 en verde.
- [x] 7.4 Cambiar `app/src/release/.../di/PurchaseModule.kt` a la implementación de Play (D9). Verifica:
  `./gradlew :app:compileReleaseKotlin` en verde (PP "Variante release").
- [x] 7.5 Borrar `UnavailablePurchaseDataSource` y `UnavailablePurchaseDataSourceTest`. Verifica:
  `./gradlew :app:check :core:data:check :app:compileReleaseKotlin` en verde y
  `PurchaseWiringTest` instrumentado en verde (PP "Variante debug", sin cambios).

## 8. Copia de seguridad (`:app`)

- [x] 8.1 Test rojo en `BackupRulesTest.kt`: las tres reglas excluyen `datastore/entitlements.preferences_pb` en
  `file`. Escenarios: DB "Copia en la nube excluye la caché de derechos", "Transferencia entre dispositivos excluye la
  caché de derechos", "Copia completa excluye la caché de derechos". Verifica: falla porque falta la exclusión.
- [x] 8.2 Añadir la exclusión a `backup_rules.xml` y `data_extraction_rules.xml` (cloud-backup y device-transfer) y
  actualizar sus comentarios (D11). Verifica: 8.1 en verde y `./gradlew :app:check` en verde.

## 9. Precio en monedas sin decimales (`:feature:store`)

- [x] 9.1 Test rojo en `PriceFormattingTest.kt`: 120000000 micros `JPY` en `es` muestra "120" sin coma decimal ni
  decimales; los de `EUR` no cambian. Escenario: ST "Precio en una moneda sin decimales". Verifica: falla con "120,00".
- [x] 9.2 Ajustar `Price.formatted` a `Currency.defaultFractionDigits` (D12). Verifica: 9.1 en verde y
  `./gradlew :feature:store:check` en verde.

## 10. Verificación final (sesión principal)

- [x] 10.1 `./gradlew check -PwarningsAsErrors=true` y `./gradlew koverVerify` en verde (si `:core:data` baja del 80 %,
  aplicar el riesgo de design.md antes de seguir).
- [x] 10.2 Evidencia de PP "Manifiesto de publicación sin INTERNET": `./gradlew :app:processReleaseMainManifest` y
  buscar `android.permission.INTERNET` en el manifiesto fusionado de `release`; anotar aquí el resultado (única prueba
  del escenario).
  Evidencia (2026-12-01): `processReleaseMainManifest` -> 0 coincidencias de `android.permission.INTERNET` en el
  manifiesto fusionado de release (solo BILLING y ACCESS_NETWORK_STATE).

## Workflow follow-up

- Tras archivar, actualizar a mano la sección `## Purpose` de `openspec/specs/pack-purchases/spec.md` (ya no "mientras
  no hay Play Billing"), única edición manual permitida.
- Prueba real de compra con la build de publicación en la pista interna (A10).
