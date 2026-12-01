# Tasks: add-pack-store

- Specs: `specs/pack-store/spec.md` (ST), `specs/phrase-catalog/spec.md` (PC), `specs/settings-screen/spec.md` (SS).
  Diseño: `design.md` (D1–D10).
- Paquete base del dominio: `com.dalmuina.fraseafrase.core.domain`.

## 1. Modelo y casos de uso de la tienda (`:core:domain`)

> Nota: los tests usan `FakePackRepository`, `FakePurchaseRepository`, `FakeEntitlementRepository` y
> `FakeCatalogRepository` de `:core:testing`, que ya bastan. "Compra en curso" (grupo 5) usa un repositorio propio del
> test con `CompletableDeferred`.

- [x] 1.1 Test rojo `store/ObtainStoreCatalogTest.kt`: estado de cada paquete con el registro `p1..p4` (`Owned`,
  `Pending`, `ForSale` con su precio, `NotForSale` sin oferta), orden del registro, nombre y descripción, y
  `purchasesAvailable = false` sin ningún `ForSale` cuando la oferta es `PurchasesUnavailable`. Escenarios: ST "Dos
  paquetes en orden del registro", "Paquete comprado", "Paquete pendiente", "Paquete sin oferta", "Oferta sin compras
  disponibles". Verifica: no compila porque no existen `Pack.description` ni el paquete `store`.
- [x] 1.2 Implementar `Pack.description`/`Pack.sampleIds` (D1), el modelo de D2 y `ObtainStoreCatalog` sin muestras
  (D3). Verifica: 1.1 en verde.
- [x] 1.3 Test rojo en `ObtainStoreCatalogTest.kt`: muestras en el orden de `sampleIds` con nivel, texto destino y
  origen; una muestra ausente se omite; un catálogo `Failed` deja las muestras vacías; un cambio de derechos emite un
  catálogo nuevo (reembolso → `ForSale`, pendiente completado → `Owned`). Escenarios: ST "Desplegar las muestras", "Una
  muestra que no está en el catálogo se omite", "Un catálogo que no se carga deja los paquetes sin muestras",
  "Reembolso con la tienda abierta", "Una compra pendiente que se completa". Verifica: falla porque no hay muestras ni
  nuevas emisiones.
- [x] 1.4 Completar `ObtainStoreCatalog` con las muestras y `emitAll` sobre los derechos (D3). Verifica: 1.3 en verde.
- [x] 1.5 Tests rojos `store/StoreCatalogTest.kt` (`totalOf`: dos `ForSale` de 990000 `EUR` suman 1980000; selección
  vacía → 0 `EUR`; sin `ForSale` → `null`), `store/PurchasePacksTest.kt` (`AlreadyOwned` reconcilia una vez; el resto
  no) y `store/HasRegisteredPacksTest.kt`. Escenarios: ST "Total de dos paquetes", "Sin selección el botón está
  deshabilitado", "Compra de un paquete ya poseído"; SS "Registro vacío", "Registro con paquetes". Verifica: no
  compila.
- [x] 1.6 Implementar `StoreCatalog.totalOf`, `PurchasePacks` y `HasRegisteredPacks` (D2, D4). Verifica: 1.5 en verde y
  `./gradlew :core:domain:check` en verde.

## 2. Registro con muestras y descripción, y contratos (`:core:data`)

- [x] 2.1 Tests rojos en `PackRegistryJsonTest.kt` (`sampleIds` leído en orden; registro sin `sampleIds` → sin
  muestras) y `AssetPackDataSourceTest.kt` (descripción resuelta; claves inexistentes → nombre = id, descripción
  vacía). Escenarios: PC "Un paquete con muestras", "Un paquete sin muestras", "Claves existentes", "Claves
  inexistentes". Verifica: no compila porque `PackRegistryEntry` no tiene `sampleIds`.
- [x] 2.2 Implementar `PackRegistryEntry.sampleIds` y la descripción y las muestras en `AssetPackDataSource` (D1).
  Verifica: 2.1 en verde.
- [x] 2.3 Test rojo en `CatalogContractTest.kt` para `sampleViolations` con datos en memoria. Escenarios: PC "Muestras
  correctas", "Un nivel con una sola muestra incumple el contrato", "Una muestra de otro bloque incumple el contrato",
  "Una muestra que falta en un idioma incumple el contrato", "Una muestra repetida incumple el contrato". Verifica: no
  compila porque no existe `sampleViolations`.
- [x] 2.4 Implementar `sampleViolations` y `SampleViolation` en `CatalogContract.kt` (D9). Verifica: 2.3 en verde.
- [x] 2.5 Test rojo en `CatalogContractTest.kt` para `textKeyViolations` y el lector de `strings.xml`
  (`PackTextResources.kt`) sobre ficheros temporales. Escenarios: PC "Textos completos", "Una clave que falta en un
  idioma incumple el contrato". Verifica: no compila.
- [x] 2.6 Implementar `textKeyViolations` y `PackTextResources` (D9). Verifica: 2.5 en verde y
  `./gradlew :core:data:check` en verde.

## 3. Contenido del paquete `debug` y contratos reales (sesión principal, sin TDD)

> Nota: grupo de contenido. No se leen los documentos enteros: los ids de las muestras están en D10. Las ejecuciones de
> los contratos sobre los assets reales van aquí porque solo pasan con el contenido nuevo. 3.3 solo conecta en
> `RealCatalogContractTest` las funciones probadas con TDD en 2.3–2.6, sin lógica nueva.

- [x] 3.1 Añadir `sampleIds` (D10) al paquete `debug` de `core/data/src/debug/assets/catalog/packs-debug.json` (con
  Python, no `jq`).
- [x] 3.2 Quitar `translatable="false"` de `pack_debug_name` y `pack_debug_description` y traducirlos en
  `core/data/src/debug/res/values-{es,pt,fr,de,it,ru}/strings.xml`.
- [x] 3.3 Ejecutar los contratos de muestras y de textos en `RealCatalogContractTest.kt` sobre publicación y depuración.
  Escenarios: PC "El registro de publicación cumple el contrato", "El registro de depuración cumple el contrato".
  Verifica: `./gradlew :core:data:check` en verde.

## 4. Iconos de la tienda (`:core:designsystem`)

- [x] 4.1 Añadir `ic_arrow_back.xml` e `ic_pending.xml` (D6). Cambio visual sin test rojo. Verifica:
  `./gradlew :core:designsystem:check` en verde.

## 5. Módulo y ViewModel de la tienda (`:feature:store`)

> Nota: 5.1 toca también `settings.gradle.kts` y el `build.gradle.kts` raíz (Kover) porque el módulo no existe sin
> ellos; `:app` lo conecta en el grupo 8.

- [x] 5.1 Crear `:feature:store` (plugin `fraseafrase.android.feature`, namespace
  `com.dalmuina.fraseafrase.feature.store`, Espresso 3.7.0 en `androidTest` como en `:feature:settings`), incluirlo en
  `settings.gradle.kts` y en `kover(...)` del `build.gradle.kts` raíz. Verifica: `./gradlew :feature:store:assembleDebug`.
- [x] 5.2 Test rojo `StoreViewModelTest.kt` (carga, selección, seleccionar todo, total, desplegar muestras, selección
  podada al cambiar los derechos). Escenarios: ST "Muestras plegadas al abrir", "Volver a plegar las muestras",
  "Marcar y desmarcar un paquete", "Un paquete que se desbloquea sale de la selección", "Seleccionar todo", "Sin
  paquetes bloqueados no se ofrece la acción", "Total de dos paquetes", "Sin selección el botón está deshabilitado".
  Verifica: no compila.
- [x] 5.3 Implementar `StoreUiState`, `StoreAction`, `StoreMessage` y esa parte de `StoreViewModel` (D5). Verifica: 5.2
  en verde.
- [x] 5.4 Test rojo en `StoreViewModelTest.kt` para la compra. Escenarios: ST "Comprar dos paquetes en una compra",
  "Compra en curso", "Compra completada", "Compra pendiente", "Compra cancelada", "Compra de un paquete ya poseído",
  "Compra fallida", "El mensaje se muestra una sola vez", "Compra sin compras disponibles", "Oferta sin compras
  disponibles". Verifica: falla porque `Purchase` no hace nada.
- [x] 5.5 Implementar la compra y los mensajes en `StoreViewModel` (D5). Verifica: 5.4 en verde y
  `./gradlew :feature:store:check` en verde.

## 6. Pantalla de la tienda (`:feature:store`)

- [x] 6.1 Test rojo `PriceFormattingTest.kt`. Escenarios: ST "Precio de un paquete bloqueado en español" ("0,99 €"),
  "Precio de un paquete bloqueado en inglés" ("€0.99"), y 1980000 `EUR` en `es` → "1,98 €". Verifica: no compila.
- [x] 6.2 Implementar `Price.formatted(locale)` (D5). Verifica: 6.1 en verde.
- [x] 6.3 Test rojo instrumentado `StoreScreenTest.kt` con `StoreScreen` y estados construidos a mano (tags de D5).
  El precio solo se comprueba como visible (`store-pack-<id>-price`) junto a la casilla: su texto exacto depende del
  idioma del dispositivo y lo cubre 6.1. Escenarios: ST "Precio de un paquete bloqueado en español", "Paquete comprado", "Paquete pendiente", "Paquete sin
  oferta", "Desplegar las muestras", "Oferta sin compras disponibles", "Las muestras se ven sin compras disponibles",
  "Sin selección el botón está deshabilitado", "Volver con el botón de la barra superior" (callback `onBack`). Verifica:
  no compila.
- [x] 6.4 Implementar `StoreScreen`, `StoreRoute`, `StorePackCard`, las previews `@PreviewLightDark` y los textos en
  los 7 `strings.xml` (D5, D6). Verifica: `./gradlew :feature:store:check` en verde y
  `./gradlew :feature:store:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.dalmuina.fraseafrase.feature.store.StoreScreenTest`
  en verde.

## 7. Fila de la tienda en Ajustes (`:feature:settings`)

- [x] 7.1 Test rojo en `SettingsViewModelTest.kt`: `showPackStore` falso con registro vacío y verdadero con `p1`.
  Escenarios: SS "Registro vacío", "Registro con paquetes". Verifica: no compila.
- [x] 7.2 Implementar `showPackStore` con `HasRegisteredPacks` en `SourceFilterUseCases` (D7); adaptar la construcción
  en `SettingsRouteTest.kt`. Verifica: 7.1 en verde.
- [x] 7.3 Test rojo en `SettingsScreenTest.kt`: la fila aparece solo con `showPackStore` y tocarla llama a
  `onOpenPackStore`. Escenarios: SS "Registro vacío", "Registro con paquetes", "Tocar la fila abre la tienda".
  Verifica: no compila.
- [x] 7.4 Implementar la fila, el parámetro `onOpenPackStore` de `SettingsRoute`/`SettingsScreen` y su texto en los 7
  `strings.xml` (D7). Verifica: `./gradlew :feature:settings:check` en verde y `SettingsScreenTest` instrumentado en
  verde.

## 8. Navegación apilada (`:app`)

- [x] 8.1 Añadir `implementation(projects.feature.store)` a `app/build.gradle.kts`. Verifica:
  `./gradlew :app:assembleDebug`.
- [x] 8.2 Test rojo instrumentado `ui/StoreNavigationTest.kt` (build `debug`, paquete `debug` en el registro).
  Escenarios: ST "Abrir la tienda desde Ajustes", "Volver con el botón de la barra superior", "Volver con el botón
  atrás del sistema", "Elegir otra pestaña cierra la tienda", "Reabrir la tienda empieza de cero"; SS "Tocar la fila
  abre la tienda". Verifica: falla porque la fila no abre nada.
- [x] 8.3 Implementar `isStoreOpen`, `StoreRoute` con un `ViewModelStoreOwner` propio por apertura y `BackHandler` en
  `FraseAFraseApp` (D8). Verifica:
  `./gradlew :app:check` en verde y `StoreNavigationTest` en verde.

- [x] 8.4 Test rojo instrumentado en `StoreNavigationTest.kt`: con la tienda abierta, tras recrear la Activity no queda
  ningún "atrás" activo y Ajustes no muestra la tienda (D8). Verifica: falla porque la tienda sigue abierta.
- [x] 8.5 Cambiar `isStoreOpen` a `remember` en `FraseAFraseApp` (D8). Verifica: `./gradlew :app:check` en verde y
  `StoreNavigationTest` en verde.

## 9. Verificación final (sesión principal)

- [x] 9.1 `./gradlew check -PwarningsAsErrors=true` en verde (tests, detekt/ktlint, lint sin `MissingTranslation`).
- [x] 9.2 `./gradlew koverVerify` en verde (dominio 90 %, presentación 80 %, global 70 %).
- [x] 9.3 Prueba manual en el emulador (build `debug`): abrir la tienda, ver muestras, comprar con los resultados
  "completar", "dejar pendiente" y "fallar", y reembolsar por broadcast con la tienda abierta.

## Workflow follow-up

- `/opsx:verify`, `/opsx:archive` y commit `docs(openspec): archive add-pack-store and sync specs` (abre la PR).
