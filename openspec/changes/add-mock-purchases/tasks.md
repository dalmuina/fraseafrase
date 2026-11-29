# Tasks: add-mock-purchases

Specs: `specs/pack-purchases/spec.md` (PP) y `specs/data-backup/spec.md` (DB). Diseño: `design.md` (D1–D8).

## 1. Dominio: tipos y puertos (`:core:domain`)

- [x] 1.1 Test rojo: `PackId` rechaza un valor en blanco y acepta uno no vacío (D1). Verifica: `./gradlew :core:domain:test` falla por no existir `PackId`.
- [x] 1.2 Implementar `PackId` en `core/domain/.../purchases/`. Verifica: 1.1 en verde.
- [x] 1.3 Test rojo: `Entitlements` rechaza un paquete a la vez en `unlocked` y `pending`, y `Entitlements.NONE` no tiene paquetes (PP "Un paquete no está desbloqueado y pendiente a la vez", "Sin datos de compras solo está desbloqueada la base"). Verifica: falla por no existir `Entitlements`.
- [x] 1.4 Implementar `Entitlements`, `Price`, `PackOffer`, `OffersResult`, `PurchaseResult`, `EntitlementRepository` y `PurchaseRepository` según D1. Verifica: `./gradlew :core:domain:check` en verde.

## 2. Fakes (`:core:testing`)

- [x] 2.1 Test rojo: `FakeEntitlementRepository` emite el estado inicial, emite el fijado con `setEntitlements` y cuenta las llamadas a `refresh()` (D6). Verifica: falla por no existir el fake.
- [x] 2.2 Implementar `FakeEntitlementRepository`. Verifica: 2.1 en verde.
- [x] 2.3 Test rojo: `FakePurchaseRepository` devuelve por defecto `Available(emptyList())` y `Completed` con los ids pedidos, devuelve los resultados configurados y registra cada conjunto comprado (D6). Verifica: falla por no existir el fake.
- [x] 2.4 Implementar `FakePurchaseRepository`. Verifica: `./gradlew :core:testing:check` en verde.

## 3. Implementación de publicación hasta B4 (`:core:data`, `src/main`)

- [x] 3.1 Test rojo en `core/data/src/test/.../purchases/UnavailablePurchaseDataSourceTest.kt`: derechos vacíos antes y después de `refresh()`, oferta y compra `PurchasesUnavailable` (PP "Derechos en publicación", "Oferta y compra en publicación"). Verifica: falla por no existir la clase.
- [x] 3.2 Implementar `UnavailablePurchaseDataSource` (D3), sin `@Singleton`. Verifica: `./gradlew :core:data:check` en verde.

## 4. Sistema simulado: derechos, oferta y compra (`:core:data`, `src/debug`)

Tests en `core/data/src/testDebug/.../purchases/SimulatedPurchaseDataSourceTest.kt` (D8), con DataStore real en `@TempDir`.

- [ ] 4.1 Test rojo: derechos vacíos sin datos; derechos vacíos y sin excepción con un almacén que lanza `IOException`; datos persistidos con una cadena en blanco o un paquete a la vez desbloqueado y pendiente se leen sin excepción (PP "Primera ejecución", "Almacén de compras ilegible", "Datos de compras inconsistentes"). Verifica: falla por no existir la clase.
- [ ] 4.2 Implementar `SimulatedPurchaseDataSource` con su DataStore `simulated_purchases`, la lectura robusta y saneada de D2 y `entitlements`. Verifica: 4.1 en verde.
- [ ] 4.3 Test rojo: oferta de dos paquetes a 990000 micros `EUR` y oferta sin compras disponibles; compra completada de dos paquetes, pendiente, cancelada, fallida, con un paquete ya desbloqueado, con uno pendiente, vacía, sin compras disponibles y con el almacén ilegible; valores iniciales del simulado y resultado configurado en dos compras; el observador recibe vacío y después `p1` desbloqueado (PP "Oferta de dos paquetes", "Oferta sin compras disponibles", "Compra completada de dos paquetes", "Compra pendiente", "Compra cancelada", "Compra fallida", "Compra con un paquete ya desbloqueado", "Compra con un paquete pendiente", "Compra vacía", "Compra sin compras disponibles", "Compra con el almacén ilegible", "Emisión tras una compra", "Valores iniciales del simulado", "Resultado configurado en dos compras"). Configura el simulado con `setNextOutcome` y `setPurchasesAvailable` de `SimulatedPurchaseControls`. Verifica: falla por no existir los métodos o por resultados incorrectos.
- [ ] 4.4 Implementar `offers`, `purchase` (orden de reglas de D2), `SimulatedOutcome`, y `setNextOutcome` y `setPurchasesAvailable` de `SimulatedPurchaseControls`. Verifica: 4.1 y 4.3 en verde y `./gradlew :core:data:check` en verde; comprueba si `ArchitectureTest` ve `src/debug` y anótalo en el commit (riesgo de design.md).

## 5. Sistema simulado: controles, reconciliación y persistencia (`:core:data`, `src/debug`)

- [ ] 5.1 Test rojo: completar una pendiente; reembolso antes y después de reconciliar; caché borrada y restauración al reconciliar; reconciliar sin cambios, sin compras disponibles y con el almacén ilegible; recompra tras borrar la caché con `p1` pendiente: `AlreadyOwned`, y al reconciliar `p1` sigue pendiente sin excepción (PP "Pendiente que se completa", "Completar una compra pendiente", "Reembolso antes de reconciliar", "Reembolso tras reconciliar", "Caché borrada", "Restauración al reconciliar", "Reconciliar sin cambios en la tienda", "Reconciliar sin compras disponibles", "Reconciliar con el almacén ilegible", "Recompra tras borrar la caché"). Verifica: falla por no existir los métodos.
- [ ] 5.2 Implementar `completePendingPurchases`, `refund`, `clearCache` y `refresh` (D2), cada uno en un único `edit`, con `refresh` capturando `IOException`. Verifica: 5.1 en verde.
- [ ] 5.3 Test: reinicio tras comprar con una segunda instancia sobre el mismo fichero de DataStore (PP "Reinicio tras comprar"). Debe pasar sin cambios de producción si 4.4 persiste los controles; si falla, corrige la persistencia. Verifica: `./gradlew :core:data:check` en verde.

## 6. Copia de seguridad (`:app`)

- [ ] 6.1 Test rojo en `BackupRulesTest`: tres tests, uno por sección, que exigen la exclusión `file` / `datastore/simulated_purchases.preferences_pb` (DB "Copia en la nube excluye las compras simuladas", "Transferencia entre dispositivos excluye las compras simuladas", "Copia completa excluye las compras simuladas"). Ajusta los tests del catálogo para comprobar inclusión y el de "Ninguna regla excluye los ajustes" al filtro de D7. Verifica: fallan solo los tres nuevos.
- [ ] 6.2 Añadir la exclusión a las tres secciones de `backup_rules.xml` y `data_extraction_rules.xml`, actualizando sus comentarios. Verifica: `./gradlew :app:testDebugUnitTest --tests '*BackupRulesTest'` en verde.

## 7. Conexión y reconciliación en primer plano (`:app`)

Nota: incluye el módulo de Hilt de `release`, que no tiene test propio; se verifica compilando (D4).

- [ ] 7.1 Añadir `androidx-lifecycle-runtime-testing` (versión `lifecycle`) al catálogo y como `testImplementation` de `:app`, con `:core:testing` si no está. Test rojo de `RefreshEntitlementsOnStart` con `TestLifecycleOwner` y `FakeEntitlementRepository` (PP "Arranque", "Vuelta desde segundo plano"). Verifica: falla por no existir la clase.
- [ ] 7.2 Implementar `RefreshEntitlementsOnStart` (D5) e inyectarlo y registrarlo en `MainActivity`. Verifica: 7.1 en verde.
- [ ] 7.3 Test instrumentado rojo `PurchaseWiringTest` (`givenX_whenY_thenZ`): en debug, `EntitlementRepository`, `PurchaseRepository` y `SimulatedPurchaseControls` son `SimulatedPurchaseDataSource` y una compra por un puerto, con un `PackId` único por ejecución, se ve en los derechos (PP "Variante debug"). Verifica: falla en el emulador por falta de binding (filtrar por clase).
- [ ] 7.4 Crear `PurchaseModule` en `app/src/debug` y `app/src/release` (D4). Verifica: 7.3 en verde en el emulador y `./gradlew :app:compileReleaseJavaWithJavac` en verde (PP "Variante release").
- [ ] 7.5 `./gradlew :app:check` en verde.

## 8. Verificación final (sesión principal)

- [ ] 8.1 `./gradlew check` en verde (tests de debug, detekt, ktlint y lint).
- [ ] 8.2 `./gradlew koverVerify` en verde.

## Workflow follow-up

- code-reviewer, `/opsx:verify` y `/opsx:archive` en la rama `1.0.0/add-mock-purchases`, antes de la PR.
- B4 sustituye `UnavailablePurchaseDataSource` por Play Billing y modifica el requisito "La build de publicación no
  ofrece compras hasta integrar Play Billing".
