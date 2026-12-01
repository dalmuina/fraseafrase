# Tasks: add-pack-composition

- Specs: `specs/phrase-sources/spec.md` (PS), `specs/practice-batch/spec.md` (PB), `specs/practice-persistence/spec.md`
  (PP), `specs/user-settings/spec.md` (US), `specs/progress-overview/spec.md` (PO), `specs/settings-screen/spec.md`
  (SS), `specs/phrase-catalog/spec.md` (PC), `specs/pack-purchases/spec.md` (PU). Diseño: `design.md` (D1–D11).
- Paquete base del dominio: `com.dalmuina.fraseafrase.core.domain`.

## 1. Fuentes desbloqueadas y progreso (`:core:domain`)

> Nota: `aCatalogPhrase` (`:core:testing`) recibe el parámetro opcional `catalogSource` en 1.2, y 1.6 adapta también
> `ProgressFixtures.kt` de `:feature:progress` con `anObtainUnlockedCatalogPhrases(...)`.

- [x] 1.1 Test rojo `catalog/ObtainUnlockedSourcesTest.kt` con `FakeEntitlementRepository`. Escenarios: PS "Sin derechos
  solo está desbloqueada la base", "Un paquete desbloqueado se suma a la base". Verifica: no compila porque no existen
  `PhraseSource` ni `ObtainUnlockedSources`.
- [x] 1.2 Implementar `PhraseSource`, `CatalogPhrase.catalogSource` (por defecto `Base`) y `ObtainUnlockedSources` (D1,
  D2). Verifica: 1.1 en verde.
- [x] 1.3 Test rojo `catalog/ObtainUnlockedCatalogPhrasesTest.kt` con `FakeCatalogRepository` y
  `FakeEntitlementRepository`. Escenarios: PS "Las frases de un paquete bloqueado no están disponibles", "Las frases de
  un paquete desbloqueado están disponibles después de la base", "Perder y recuperar el derecho no lanza ningún error";
  y un `Failed` del catálogo pasa sin cambios. Verifica: no compila porque no existe el caso de uso.
- [x] 1.4 Implementar `ObtainUnlockedCatalogPhrases` (D2) y el constructor `anObtainUnlockedCatalogPhrases(...)` en
  `:core:testing`. Verifica: 1.3 en verde.
- [x] 1.5 Test rojo en `progress/ObtainProgressOverviewTest.kt`. Escenarios: PO "Un paquete bloqueado no cuenta", "Un
  paquete desbloqueado cuenta". Verifica: falla porque cuenta las frases de `p1` sin derecho.
- [x] 1.6 `ObtainProgressOverview` usa `ObtainUnlockedCatalogPhrases` (D2). Adapta su construcción en tests y fixtures,
  incluido `ProgressFixtures.kt` de `:feature:progress`. Verifica: `./gradlew :core:domain:check :feature:progress:check`
  en verde.

## 2. Fuente de las frases y persistencia del filtro y de los ajustes aplicados (`:core:data`)

> Nota: 2.4 y 2.6 declaran o cambian puertos de `:core:domain`, sus fakes de `:core:testing` y el binding de `:app`
> porque la implementación de DataStore no compila sin ellos; se hacen juntos para que cada commit compile.

- [x] 2.1 Test rojo en `catalog/RoomCatalogDataSourceTest.kt` (o `CatalogMappingTest.kt`): una frase sembrada desde un
  documento de la base tiene `catalogSource = Base` y una del paquete `p1`, `Pack(PackId("p1"))`. Escenarios: PS "Una
  frase de la base tiene la base como fuente", "Una frase de un paquete tiene ese paquete como fuente". Verifica: falla
  porque todas salen como `Base`.
- [x] 2.2 Implementar `PhraseSourceMapping.kt` y usarlo en `CatalogMapping` (D1). Verifica: 2.1 en verde.
- [x] 2.3 Test rojo en `settings/DataStoreSettingsDataSourceTest.kt` para las fuentes excluidas. Escenarios: US "Sin
  filtro guardado no hay exclusiones", "El filtro sobrevive al reinicio", "El filtro es el mismo para todos los idiomas
  destino", "Guardar sustituye el filtro anterior", "Un almacén ilegible no excluye ninguna fuente". Verifica: no compila
  porque no existe `SourceFilterRepository`.
- [x] 2.4 Declarar `SourceFilterRepository` (D3) en `:core:domain`, implementarlo en `DataStoreSettingsDataSource`
  (clave `excluded_sources`), añadir `FakeSourceFilterRepository` a `:core:testing` y el binding en
  `PersistenceModule`. Verifica: 2.3 en verde.
- [x] 2.5 Test rojo en `DataStoreSettingsDataSourceTest.kt` para las fuentes de los ajustes aplicados. Escenarios: US
  "Registrar y leer las fuentes de los ajustes aplicados", "Unos ajustes aplicados sin fuentes se leen con solo la
  base"; adapta los escenarios existentes de "Ajustes aplicados a la tanda activa" al tipo `AppliedSettings`.
  Verifica: no compila porque no existe `AppliedSettings`.
- [x] 2.6 Implementar `AppliedSettings` y la nueva firma de `SettingsRepository` (D5) en dominio, DataStore (clave
  `applied_sources_<locale>`) y `FakeSettingsRepository`. En `ObtainActiveBatch` y `GenerateSession`, solo el cambio
  mínimo para compilar: registran `AppliedSettings(settings, setOf(PhraseSource.Base))` y comparan `applied.settings`
  (el grupo 3 pone las fuentes efectivas). Adapta los tests afectados de `:core:domain`, `:core:data` y
  `:feature:session`, y los `androidTest` que implementan `SettingsRepository` (`SettingsRouteTest.kt`,
  `PracticeSessionRouteTest.kt`). Verifica: 2.5 en verde, `./gradlew :core:domain:check :core:data:check
  :feature:session:check` en verde y `./gradlew :feature:settings:compileDebugAndroidTestKotlin
  :feature:session:compileDebugAndroidTestKotlin` sin errores.

## 3. Composición con fuentes efectivas (`:core:domain`)

> Nota: cambia constructores de casos de uso usados por tests de `:core:data` y fixtures de `:feature:session`; se
> adaptan con los constructores `aGenerateSession(...)` y `anObtainActiveBatch(...)` de `:core:testing` (D6).

- [x] 3.1 Test rojo `settings/ObtainEffectiveSourcesTest.kt` con `FakeEntitlementRepository` y
  `FakeSourceFilterRepository`. Escenarios: PS "Sin exclusiones son todas las desbloqueadas", "Una fuente excluida queda
  fuera", "Excluirlas todas equivale a no excluir ninguna", "Un paquete excluido sin derecho se ignora", "Un paquete
  recién desbloqueado entra activo". Verifica: no compila porque no existe el caso de uso.
- [x] 3.2 Implementar `ObtainEffectiveSources` (D4). Verifica: 3.1 en verde.
- [x] 3.3 Tests rojos en `GenerateSessionTest.kt` y `RegenerateActiveBatchForLevelTest.kt`. Escenarios: PB "Una frase de
  un paquete bloqueado no entra", "Una pendiente de un paquete bloqueado no entra", "Una frase de una fuente excluida no
  entra", "Las nuevas de un paquete desbloqueado entran después de las de la base", "El progreso de un paquete
  reembolsado no se borra", "Al recuperar el derecho la frase vuelve con su progreso"; PP "Generar sesión registra sus
  fuentes efectivas". Verifica: fallan porque entran frases de `p1` o lanza `requireConsistentInputs` con progreso de
  un paquete bloqueado.
- [x] 3.4 Implementar D6: `GenerateSession` y `RegenerateActiveBatchForLevel` (parámetro `sources`) usan
  `ObtainUnlockedCatalogPhrases` filtrado por fuentes; `composeNextBatchInto` filtra el progreso de entrada; añadir
  `aGenerateSession(...)` y `anObtainActiveBatch(...)` a `:core:testing` y adaptar los tests de `:core:data` y
  `:feature:session`, incluido `PracticeSessionRouteTest.kt` (`androidTest`), que construye los casos de uso a mano.
  Verifica: 3.3 en verde y `./gradlew :feature:session:compileDebugAndroidTestKotlin` sin errores.
- [x] 3.5 Tests rojos en `ObtainActiveBatchTest.kt`. Escenarios: PP "Desbloquear un paquete recompone la tanda", "Perder
  el derecho de un paquete recompone la tanda sin sus frases", "Cambiar el filtro de fuentes recompone la tanda", "Un
  filtro que no cambia las fuentes efectivas no recompone"; y "Sin ajustes aplicados registrados todavía no se
  recompone" y "El primer uso registra sus ajustes aplicados" registran también las fuentes efectivas. Verifica: fallan porque solo compara CEFR y N.
- [x] 3.6 `ObtainActiveBatch` compara `AppliedSettings(settings, obtainEffectiveSources())` y pasa las fuentes a
  `RegenerateActiveBatchForLevel` (D5). Verifica: `./gradlew :core:domain:check :core:data:check
  :feature:session:check` en verde.

## 4. Paquetes del registro con nombre (`:core:data`)

> Nota: 4.1 declara el puerto en `:core:domain` y su fake en `:core:testing`; 4.3 añade el binding en `:app`.

- [x] 4.1 Declarar `Pack` y `PackRepository` (D7) en `:core:domain` y `FakePackRepository` en `:core:testing` (grupo
  mecánico, sin comportamiento). Verifica: `./gradlew :core:domain:check :core:testing:check` en verde.
- [x] 4.2 Test rojo `catalog/AssetPackDataSourceTest.kt` con lectores de assets y resolvedor de nombres falsos: devuelve
  los paquetes del registro principal y después los de depuración, con el nombre resuelto de `nameKey`; con una clave
  sin cadena usa el id como nombre; con un registro ilegible devuelve una lista vacía. Prepara PS "Opciones del filtro
  de fuentes" (orden y nombre). Verifica: no compila porque no existe `AssetPackDataSource`.
- [x] 4.3 Implementar `AssetPackDataSource` (D7, resolvedor con `Resources.getIdentifier`) y su binding en `:app`.
  Verifica: `./gradlew :core:data:check :app:check` en verde.

## 5. Opciones y cambios del filtro (`:core:domain`)

- [x] 5.1 Test rojo `settings/ObtainSourceFilterTest.kt` con `FakePackRepository`, `FakeEntitlementRepository` y
  `FakeSourceFilterRepository`. Escenarios: PS "Opciones con un paquete desbloqueado", "La única fuente efectiva no se
  puede desactivar", "Sin paquetes desbloqueados solo está la base". Verifica: no compila porque no existe el caso de
  uso.
- [x] 5.2 Implementar `SourceFilterOption` y `ObtainSourceFilter` (D7). Verifica: 5.1 en verde.
- [x] 5.3 Test rojo `settings/SetSourceActiveTest.kt`. Escenarios: PS "Desactivar una fuente la excluye", "Activar una
  fuente la vuelve a incluir", "Desactivar la única fuente efectiva se rechaza". Verifica: no compila porque no existe
  el caso de uso.
- [x] 5.4 Implementar `SetSourceResult` y `SetSourceActive` (D7). Verifica: 5.3 en verde.
- [x] 5.5 Test en `progress/ObtainProgressOverviewTest.kt`. Escenario: PO "El filtro de fuentes no cambia el progreso"
  (`p1` desbloqueado y la base excluida en `FakeSourceFilterRepository`; comprueba a la vez que `ObtainEffectiveSources`
  devuelve solo `p1` y que el resumen da `totalAvailable = 10`). Nace en verde porque `ObtainProgressOverview` no depende
  del filtro: es una guarda de regresión; la evidencia de que falla por el motivo esperado es una mutación (que
  `ObtainProgressOverview` filtre por fuentes efectivas), anotada aquí. Verifica: `./gradlew :core:domain:check` en verde.
  Evidencia: con `ObtainProgressOverview` filtrando temporalmente por `ObtainEffectiveSources` (y la base excluida en el
  `FakeSourceFilterRepository` cableado), el test falla en la aserción `totalAvailable shouldBe 10`; mutación revertida.

## 5b. Desactivar con todas las fuentes excluidas (`:core:domain`)

- [x] 5.6 Test rojo en `settings/SetSourceActiveTest.kt`. Escenario: PS "Desactivar cuando estaban todas excluidas".
  Verifica: falla porque el filtro sigue excluyendo la base y `p1`.
- [x] 5.7 Guardar `(excluded − effective) + source` al desactivar en `SetSourceActive` (D7). Verifica: 5.6 en verde y
  `./gradlew :core:domain:check` en verde.

## 6. Contenido: paquete de depuración (sesión principal, sin `tdd-implementer`)

> Sin TDD: es contenido. No se leen enteros los assets de la base; se generan con un script desde los ids.

- [x] 6.1 Crear `core/data/src/debug/assets/catalog/packs-debug.json` con el paquete `debug` (D9).
- [x] 6.2 Crear `core/data/src/debug/assets/catalog/packs/debug/phrases-<locale>.json` para los 7 idiomas: 25 frases
  (5 por nivel A1–C1), ids `9000-<nivel>-<tema>-<nnn>` con temas de `topics.txt`, paralelos entre idiomas.
- [x] 6.3 Crear `core/data/src/test/resources/catalog/packs/debug/released-ids-<locale>.txt` con los 25 ids por idioma.
- [x] 6.4 Crear `core/data/src/debug/res/values/strings.xml` con `pack_debug_name` y `pack_debug_description`
  (`translatable="false"`). Verifica: `./gradlew :core:data:check` en verde.

## 7. Contrato del catálogo de depuración (`:core:data`, tests)

> Nota: el contenido ya existe (grupo 6), así que los tests nacen en verde. La prueba de que fallan por el motivo
> esperado es una mutación (quitar una frase de un documento de `debug` y un id de su `released-ids`), que se anota
> como evidencia.

- [x] 7.1 Ampliar `CatalogTree` con la carga del árbol de depuración (base de `src/main/assets`, registro
  `packs-debug.json` y documentos de `src/debug/assets`) (D9).
- [x] 7.2 Tests en `RealCatalogContractTest.kt` sobre el árbol de depuración. Escenarios: PC "El catálogo de depuración
  incluye el paquete debug", "Cada documento del paquete debug tiene 5 frases por nivel CEFR", "La build de publicación
  no incluye el paquete debug", "El contrato se ejecuta sobre el catálogo de depuración".
- [x] 7.3 Test en `CatalogContractTest.kt`: PC "Un id publicado del paquete debug que desaparece incumple el contrato".
  Evidencia de la mutación de 7.2 y 7.3. Verifica: `./gradlew :core:data:check` en verde.

  Evidencia (mutación, revertida por completo): se quitó `9000-c1-urbanismo-001` del documento `pt-PT` de `debug` y
  `9000-a1-saludos-001` de su `released-ids`. Fallaron 4 tests por aserción: 5 frases por nivel, ids paralelos en el
  árbol `debug`, ids publicados de `debug`/`pt-PT` (`9000-c1-urbanismo-001` retirado) y el test de permanencia de
  `CatalogContractTest` (falta `9000-a1-saludos-001`).

## 8. Sección de fuentes en Ajustes (`:feature:settings`)

> Nota: 8.3 (cadenas) va en este grupo y no en uno de contenido porque 8.5 no compila sin ellas y unas cadenas sin
> uso harían saltar `UnusedResources` en un grupo aparte.

- [x] 8.1 Tests rojos en `SettingsViewModelTest.kt` con fakes: `sourceOptions` refleja `ObtainSourceFilter` al cargar;
  `ToggleSource` desactiva y vuelve a activar la base y relee las opciones. Escenarios: SS "Desactivar la base",
  "Volver a activar la base" (parte de estado). Verifica: no compila porque no existen `sourceOptions` ni
  `ToggleSource`.
- [x] 8.2 Implementar `sourceOptions` en `SettingsUiState.Loaded`, `SettingsAction.ToggleSource` y su manejo en
  `SettingsViewModel` (D8). Verifica: 8.1 en verde.
- [x] 8.3 Añadir `settings_sources_title` y `settings_sources_base` a `values/` y `values-{es,pt,fr,de,it,ru}`.
- [x] 8.4 Tests rojos de Compose en `SettingsScreenTest.kt` (`androidTest`). Escenarios: SS "Sin paquetes desbloqueados
  no hay sección", "Con un paquete desbloqueado aparece la sección", "Un paquete pendiente no aparece" (con opciones ya
  calculadas), el interruptor de la única fuente activa deshabilitado, y pulsar `source_switch_base` emite
  `ToggleSource(PhraseSource.Base, false)` (SS "Desactivar la base"). Verifica: fallan porque la sección no existe.
- [x] 8.5 Implementar la sección en `SettingsScreen` (D8) con `@PreviewLightDark` de la sección con un paquete.
  Verifica: 8.4 en verde (por clase) y `./gradlew :feature:settings:check` en verde.

## 9. Receptor de depuración (`:app`, `src/debug`)

- [x] 9.1 Test rojo `app/src/testDebug/.../debug/DebugPackCommandsTest.kt` con fakes de `SimulatedPurchaseControls`,
  `PurchaseRepository` y `EntitlementRepository`. Escenarios: PU "Desbloquear por broadcast", "Reembolsar por
  broadcast", "Un broadcast sin paquete se ignora". Verifica: no compila porque no existe `DebugPackCommands`.
- [x] 9.2 Implementar `DebugPackCommands`, `DebugPackReceiver` y su declaración en `app/src/debug/AndroidManifest.xml`
  (D10). Verifica: 9.1 en verde y `./gradlew :app:check` en verde.
- [x] 9.3 Evidencia de PU "La build de publicación no declara el receptor": el manifiesto fusionado de `release`
  (`processReleaseMainManifest`) no contiene `DebugPackReceiver`.
  Evidencia: tras `:app:processReleaseMainManifest`, `merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml`
  tiene 0 coincidencias de `DebugPackReceiver` y de `UNLOCK_PACK|REFUND_PACK`; como control, el de `debug`
  (`processDebugMainManifest`) tiene 1 del receptor y 2 de las acciones.

## 10. Verificación final (sesión principal)

- [x] 10.1 `./gradlew check` en verde.
- [x] 10.2 `./gradlew koverVerify` en verde.
- [x] 10.3 Prueba en el emulador: con el broadcast `UNLOCK_PACK --es pack debug` aparece la sección de fuentes, la tanda
  A1 incluye frases `9000-` tras las de la base al desactivar la base, y con `REFUND_PACK` desaparecen de la tanda y del
  progreso sin error. La sección muestra el nombre de `pack_debug_name`, no el id `debug` (comprueba que
  `getIdentifier` resuelve con el `applicationIdSuffix` de depuración).

  Resultado (2026-12-01, Pixel_7a): **falla un punto**. Tras `UNLOCK_PACK` la sección no aparece al volver a entrar en
  Ajustes si ya se había abierto antes; solo tras reiniciar la app (y tras `REFUND_PACK` sigue visible). Causa:
  `SettingsViewModel` carga solo en `init` y, sin `NavHost`, sobrevive al cambio de pestaña. Correcto: tras reiniciar se
  ve «Debug pack» (no `debug`); sin la base la tanda A1 es de 5 frases del paquete; el progreso pasa de 200 a 205
  disponibles y vuelve a 200 con `REFUND_PACK`; la tanda se recompone a 20 sin errores.

  Repetición tras el grupo 11 (2026-12-01, Pixel_7a): **pasa** el punto que fallaba. En el mismo proceso, con Ajustes ya
  abierto sin derechos, la sección aparece al volver a la pestaña tras `UNLOCK_PACK` y desaparece tras `REFUND_PACK`; el
  búfer de fallos no tiene entradas de la app. El resto de puntos queda cubierto por el resultado anterior.

## 11. Releer las fuentes al entrar en Ajustes (`:feature:settings`)

> Arreglo del fallo de 10.3 (decisión A del usuario, 2026-12-01; design D8). Después se repiten 10.1-10.3.

- [x] 11.1 Tests rojos en `SettingsViewModelTest.kt`: tras cargar sin paquetes y desbloquear uno, `Resume` añade sus
  opciones; tras reembolsarlo, `Resume` las retira; `Resume` conserva un texto de N no válido en edición. Escenarios: SS
  "Con un paquete desbloqueado aparece la sección", "Sin paquetes desbloqueados no hay sección". Verifica: no compila
  porque no existe `SettingsAction.Resume`.
- [x] 11.2 Implementar `SettingsAction.Resume` y su manejo en `SettingsViewModel`. Verifica: 11.1 en verde.
- [x] 11.3 Test rojo en `SettingsRouteTest.kt` (`androidTest`): con el `ViewModel` ya cargado sin paquetes, desbloquear
  uno y montar `SettingsRoute` muestra la sección. Verifica: falla porque la ruta no lanza `Resume`.
- [x] 11.4 Lanzar `Resume` desde `SettingsRoute` con `LaunchedEffect(Unit)`. Verifica: `SettingsRouteTest` en verde (por
  clase) y `./gradlew :feature:settings:check` en verde.

## 12. No revertir tras una recomposición (`:feature:session`)

> Bloqueante B1 de la ronda 1 de code-reviewer (design D2). Escenario: `specs/practice-session/spec.md` → "Cambian los
> derechos y el usuario autoevalúa".

- [ ] 12.1 Test rojo en `:feature:session`: con la práctica cargada, cambian los derechos y se autoevalúa; la pantalla
  muestra la tanda recompuesta con `canRevertLastAnswer = false` y `RevertLastAnswer` no hace nada. Cubre también el
  avance por `ConsumeBadgeChange`. Verifica: falla porque se sigue ofreciendo revertir.
- [ ] 12.2 En `PracticeSessionViewModel.reload`, conservar `pendingUndo` solo si la tanda leída es la continuación de la
  cargada. Verifica: 12.1 en verde, sin cambios en los tests de revertir existentes, y `./gradlew :feature:session:check`
  en verde.

## Workflow follow-up

- code-reviewer, `/opsx:verify`, `/opsx:archive` y commit de archive (abre la PR).
