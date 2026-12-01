## Context

Ver `proposal.md` (Why). Estado actual relevante:

- `catalog.db` ya guarda en cada fila `catalog_source` (`base` o el id del paquete) y `catalog_source_order` (B2), y
  `phrasesFor` ya devuelve el orden de catálogo (base y después paquetes en orden del registro). Pero
  `CatalogPhrase` no expone la fuente.
- `ObtainCatalogPhrasesForActiveLanguage` lo usan `GenerateSession`, `RegenerateActiveBatchForLevel` (y, a través de
  este, `ObtainActiveBatch`), `ObtainProgressOverview` y `ObtainPracticeSession` (este último solo para poner texto a
  las entradas de la tanda, con `requireNotNull`).
- `ComposeNextBatch` exige que todo el progreso pertenezca al catálogo recibido (`requireConsistentInputs`): si el
  catálogo se filtra, el progreso que se le pasa también debe filtrarse.
- `PracticeSnapshot.storing` conserva el progreso que no está en la tanda: filtrar solo la entrada de
  `ComposeNextBatch` no borra nada en `practice.db`.
- `SettingsRepository.appliedSettings` devuelve `UserSettings?` (CEFR y N) por idioma destino, en DataStore
  (`applied_cefr_level_<locale>`, `applied_batch_size_<locale>`), y `ObtainActiveBatch` compara contra los ajustes
  guardados.
- Los derechos llegan por `EntitlementRepository.entitlements: Flow<Entitlements>` (B1c). En depuración los
  implementa `SimulatedPurchaseDataSource`, que también expone `SimulatedPurchaseControls`.
- El registro de paquetes (`packs.json` + `packs-debug.json`) solo lo lee `:core:data`; las claves `nameKey` apuntan a
  `strings.xml`. `blocks.txt` ya reserva `9000 debug`. `packs-debug.json` no existe todavía.

## Goals / Non-Goals

**Goals:**

- Una sola definición de "frases disponibles" (desbloqueadas) para la tanda y el progreso, y otra de "fuentes
  efectivas" para la tanda, ambas en `:core:domain` y probadas con fakes.
- Recomposición sin mecanismo nuevo: se reutiliza la comparación de ajustes aplicados de `ObtainActiveBatch`.
- Ningún cambio de esquema en `practice.db` ni en `catalog.db`.

**Non-Goals:**

- Observar derechos o filtro en vivo desde la pantalla de práctica (se recompone en la siguiente obtención).
- Descripción y muestras de los paquetes (B5).

## Decisions

### D1. `PhraseSource` y `CatalogPhrase.catalogSource` (`:core:domain`, paquete `catalog`)

```kotlin
sealed interface PhraseSource {
    data object Base : PhraseSource
    data class Pack(val id: PackId) : PhraseSource
}
data class CatalogPhrase(..., val source: String, val catalogSource: PhraseSource = PhraseSource.Base)
```

- El nombre `catalogSource` evita chocar con `source` (texto de origen), igual que la columna `catalog_source` en Room.
- Valor por defecto `Base` para no tocar los cientos de construcciones de tests; `aCatalogPhrase` (`:core:testing`)
  recibe el parámetro opcional.
- `:core:data` lo rellena en `CatalogMapping` desde la columna `catalog_source` que ya existe (`base` → `Base`, otro
  valor → `Pack(PackId(valor))`). No hace falta leer el registro ni los ids en tiempo de consulta: la columna ya se
  sembró desde el registro (B2). El mapeo `PhraseSource` ↔ `String` vive en un único fichero de `:core:data`
  (`PhraseSourceMapping.kt`) que usan el catálogo y los ajustes.
- Alternativa descartada: deducir la fuente del bloque del id en el dominio (ADR-0033 lo prohíbe: "el dominio no lee
  los ids") o con el registro al consultar (duplica lo que ya guarda la columna).

### D2. Desbloqueo: `ObtainUnlockedSources` y `ObtainUnlockedCatalogPhrases` (`:core:domain`)

- `ObtainUnlockedSources(entitlementRepository)`: `setOf(Base) + entitlements.first().unlocked.map(::Pack)`.
- `ObtainUnlockedCatalogPhrases(obtainCatalogPhrases, obtainUnlockedSources)`: el resultado de
  `ObtainCatalogPhrasesForActiveLanguage` filtrado por `catalogSource in unlocked`, conservando el orden y pasando
  `Failed` sin cambios.
- Lo usan `GenerateSession`, `RegenerateActiveBatchForLevel` y `ObtainProgressOverview`.
- **Desviación del explore** (que decía filtrar dentro de `ObtainCatalogPhrasesForActiveLanguage`):
  `ObtainPracticeSession` sigue usando el catálogo completo para poner texto a la tanda. Si el derecho se pierde entre
  la obtención de la tanda y la lectura de textos, la tanda vigente aún puede contener frases del paquete; con el
  catálogo filtrado, `requireNotNull` lanzaría, y ADR-0033 exige que perder un derecho no sea un error. Con el catálogo
  completo esa lectura muestra la tanda anterior una vez y la siguiente obtención la recompone. El comportamiento
  especificado es el mismo.
- La autoevaluación con la práctica en pantalla también puede ver la recomposición: la lectura posterior a
  `AnswerPhrase` devuelve una tanda nueva. `PracticeSessionViewModel` solo conserva `pendingUndo` si la tanda leída es
  la continuación de la cargada (la cargada sin la frase respondida, con esa frase al final, y con un resultado de la
  tanda que cuenta exactamente una respuesta más que el de pantalla); si no, la descarta, porque `RevertLastAnswer`
  lanzaría sobre una tanda que no termina en esa frase. Comparar solo el último id no basta, y tampoco solo el orden:
  una recomposición puede dejar el mismo, pero pone a cero el resultado de la tanda.

### D3. Filtro de fuentes: puerto `SourceFilterRepository` (`:core:domain`, paquete `settings`)

```kotlin
interface SourceFilterRepository {
    suspend fun excludedSources(): Set<PhraseSource>
    suspend fun saveExcludedSources(sources: Set<PhraseSource>)
}
```

- Puerto aparte de `SettingsRepository` porque es global y no por idioma destino. Una fuente: DataStore. La implementa
  `DataStoreSettingsDataSource` (mismo fichero `settings.preferences_pb`, ya incluido en la copia por ADR-0031: no
  hace falta delta de `data-backup`), con la clave `excluded_sources` (`stringSetPreferencesKey`). Ilegible (`IOException`)
  → conjunto vacío, igual que el resto de ajustes. Se lee del mapa (`asMap`) con `as? Set<*>`, descartando valores en
  blanco; un valor de otro tipo cuenta como ausente (evita la `ClassCastException` de una clave tipada, como el resto
  del fichero).
- Binding en `PersistenceModule` de `:app`, junto al de `SettingsRepository`.
- Alternativa descartada: guardar fuentes activas en vez de excluidas (un paquete recién desbloqueado quedaría
  inactivo hasta activarlo; contradice ADR-0033).

### D4. `ObtainEffectiveSources` (`:core:domain`)

`(unlocked − excluded).ifEmpty { unlocked }`. Una exclusión de un paquete sin derecho no afecta porque se resta de
`unlocked`. No limpia exclusiones obsoletas: si el derecho vuelve, la exclusión del usuario se respeta.

### D5. Ajustes aplicados con fuentes

```kotlin
data class AppliedSettings(val settings: UserSettings, val sources: Set<PhraseSource>)
// SettingsRepository
suspend fun appliedSettings(targetLocale: LanguageTag): AppliedSettings?
suspend fun recordAppliedSettings(targetLocale: LanguageTag, applied: AppliedSettings)
```

- DataStore: nueva clave por idioma `applied_sources_<locale>` (`stringSetPreferencesKey`). Si existen CEFR y N pero no
  la clave de fuentes (registrados antes de este cambio), se lee `setOf(Base)`: hasta hoy solo existía la base, así que
  la primera obtención tras actualizar no recompone sin motivo. Se lee igual que `excluded_sources` (D3): `asMap`,
  `as? Set<*>`, sin valores en blanco; otro tipo cuenta como ausente.
- `ObtainActiveBatch` calcula `current = AppliedSettings(settings, obtainEffectiveSources())` y compara con el
  registrado. Pasa `current.sources` a `RegenerateActiveBatchForLevel` para que la recomposición use exactamente las
  fuentes que va a registrar (sin una segunda lectura de derechos que pueda diferir).
- `GenerateSession` calcula sus fuentes efectivas al empezar y registra `AppliedSettings(settings, sources)`.
- Alternativa descartada: observar el flujo de derechos y recomponer al cambiar. Añade un proceso en segundo plano y
  no cubre el cambio de filtro con la app cerrada; la comparación por obtención ya resuelve ambos.

### D6. Composición con fuentes (`PracticeTransitions`, `GenerateSession`, `RegenerateActiveBatchForLevel`)

- `RegenerateActiveBatchForLevel(targetLocale, cefrLevel, batchSize, sources, expected)`: carga
  `ObtainUnlockedCatalogPhrases` y se queda con las frases de `sources`. `GenerateSession` hace lo mismo con sus
  fuentes efectivas.
- `composeNextBatchInto` pasa a `ComposeNextBatch` solo el progreso cuyo id está en el catálogo recibido;
  `snapshot.storing(batch)` sigue guardando sobre la instantánea completa, así que el progreso de fuentes no efectivas
  se conserva sin tocarlo. `ComposeNextBatch` no cambia (sigue siendo pura y con su precondición).
- Las frases de una fuente no efectiva tampoco entran por "pendientes": desaparecen del catálogo de entrada.
- Para que los tests de `:core:data` (`RoomPracticeCycleTest`, `ConcurrentObtainPracticeSessionTest`) y los fixtures
  de `:feature:session` no repitan el cableado, `:core:testing` añade constructores `aGenerateSession(...)`,
  `anObtainActiveBatch(...)` y `anObtainUnlockedCatalogPhrases(...)` con `FakeEntitlementRepository` y
  `FakeSourceFilterRepository` por defecto (sin paquetes, sin exclusiones).

### D7. Opciones del filtro: `ObtainSourceFilter` y `SetSourceActive` (`:core:domain`)

```kotlin
data class SourceFilterOption(val source: PhraseSource, val packName: String?, val isActive: Boolean, val canDeactivate: Boolean)
sealed interface SetSourceResult { data object Applied; data object RejectedLastActiveSource }
```

- `ObtainSourceFilter`: la base (`packName = null`) y los paquetes del registro (`PackRepository.packs()`, en su orden)
  que están desbloqueados. `isActive = source in effective`; `canDeactivate = !(isActive && effective.size == 1)`.
- `SetSourceActive(source, active)`: activar quita de `excluded`; desactivar comprueba antes que no deja vacías las
  fuentes efectivas (si las dejaría, `RejectedLastActiveSource` sin guardar) y guarda
  `(excluded − effective) + source`. La resta cubre el fallback de D4: con todas las desbloqueadas excluidas, añadir
  `source` sin más no cambiaría nada. Fuera del fallback `effective` no está en `excluded`, así que equivale a
  `excluded + source`. La interfaz ya deshabilita ese interruptor; el rechazo cubre la carrera.
- Puerto nuevo `PackRepository` (`:core:domain`, paquete `purchases`): `suspend fun packs(): List<Pack>` con
  `Pack(id: PackId, name: String)`. Una fuente: los assets del registro → `AssetPackDataSource` en `:core:data`
  (`catalog/`). Lee el registro con la misma `PackRegistryJson.merge` que la siembra y resuelve `nameKey` con un
  resolvedor inyectado `(String) -> String?`; en producción usa `Resources.getIdentifier(nameKey, "string",
  packageName)` (con `@SuppressLint("DiscouragedApi")` justificado: las claves vienen de un asset, no de `R`). Clave
  sin cadena → el id del paquete como nombre (el contrato de B5 comprobará las claves). B5 ampliará `Pack` con
  descripción y muestras.

### D8. Sección de fuentes en `:feature:settings`

- `SettingsUiState.Loaded.sourceOptions: List<SourceFilterOption>`; la sección se pinta si `sourceOptions.size > 1`
  (base + al menos un paquete desbloqueado).
- `SettingsAction.ToggleSource(source: PhraseSource, active: Boolean)` → `SetSourceActive` y relectura con
  `ObtainSourceFilter` (sin actualización optimista: el estado mostrado es siempre el guardado).
- Cada fila: `ListItem` + `Switch` de Material 3, `enabled = canDeactivate || !isActive`. Título con
  `stringResource`; la base usa la cadena de la interfaz y los paquetes su `packName`. Sin `dp`, colores ni
  tipografías literales; espaciado con `AppTheme.spacing`. No se crea componente `Ds`: solo lo usa una feature.
- Cadenas nuevas (`settings_sources_title`, `settings_sources_base`) en `values/` y `values-{es,pt,fr,de,it,ru}`.
- `testTag` por fila: `source_switch_base` y `source_switch_<packId>`.
- Por los umbrales de detekt, la tarjeta vive en `SettingsSources.kt` y el constructor de `SettingsViewModel` agrupa
  sus casos de uso en `UserSettingsUseCases` y `SourceFilterUseCases`.

- Al entrar en la pantalla, `SettingsRoute` lanza `SettingsAction.Resume` con `LaunchedEffect(Unit)` (mismo patrón que
  `ProgressRoute`) y el `ViewModel` relee **solo** `sourceOptions`, sin pisar el texto de N en edición. Sin `NavHost` el
  `ViewModel` sobrevive al cambio de pestaña, así que cargar solo en `init` dejaba la sección obsoleta tras comprar o
  reembolsar (detectado en 10.3). Descartado observar los derechos con un `Flow`: un cambio de derechos con Ajustes a la
  vista se refleja al volver a entrar.

### D9. Paquete de depuración (contenido)

- `core/data/src/debug/assets/catalog/packs-debug.json`: `[{"id":"debug","blocks":["9000"],"productId":"debug_pack",
  "nameKey":"pack_debug_name","descriptionKey":"pack_debug_description"}]`.
- `core/data/src/debug/assets/catalog/packs/debug/phrases-<locale>.json` para los 7 idiomas, 25 frases (5 por nivel
  A1–C1), ids `9000-<nivel>-<tema>-<nnn>` con temas de `topics.txt`, paralelos entre idiomas.
- `core/data/src/test/resources/catalog/packs/debug/released-ids-<locale>.txt` con los 25 ids.
- `core/data/src/debug/res/values/strings.xml` con `pack_debug_name` y `pack_debug_description`,
  `translatable="false"` (solo depuración; evita `MissingTranslation`).
- Contrato: `CatalogTree` gana una carga del árbol de depuración (base de `src/main/assets` + registro
  `packs-debug.json` y documentos de `src/debug/assets`), y `RealCatalogContractTest` ejecuta los mismos contratos
  sobre él, más el recuento de 5 por nivel. El contrato del bloque `9000` ya impide que se cuele en publicación.

### D10. Receptor de broadcast de depuración (`:app`, `src/debug`)

- `DebugPackCommands` (clase simple, `@Inject`, con `SimulatedPurchaseControls`, `PurchaseRepository` y
  `EntitlementRepository`): `suspend fun handle(action: String?, pack: String?)`.
  - `UNLOCK`: `setNextOutcome(COMPLETE)` y `purchase(setOf(PackId(pack)))` (COMPLETE es ya el resultado por defecto).
  - `REFUND`: `refund(PackId(pack))` y `entitlementRepository.refresh()`.
  - `pack` nulo o vacío, o acción desconocida: no hace nada.
- `DebugPackReceiver` (`@AndroidEntryPoint`, `BroadcastReceiver`): `goAsync()` y lanza `handle` en un ámbito con el
  dispatcher inyectado; `finish()` en `finally`. Acciones `com.dalmuina.fraseafrase.debug.UNLOCK_PACK` y
  `com.dalmuina.fraseafrase.debug.REFUND_PACK`, declaradas en `app/src/debug/AndroidManifest.xml` con
  `exported="true"` (necesario para `adb shell am broadcast`; solo existe en depuración).
- Uso: `adb shell am broadcast -a com.dalmuina.fraseafrase.debug.UNLOCK_PACK --es pack debug -p com.dalmuina.fraseafrase.debug`.
- Alternativa descartada: método nuevo `unlock` en `SimulatedPurchaseControls` (cambia la API de B1c sin necesidad).

### D11. Estrategia de test

| Componente | Tipo | Fakes |
|---|---|---|
| `ObtainUnlockedSources`, `ObtainUnlockedCatalogPhrases`, `ObtainEffectiveSources`, `ObtainSourceFilter`, `SetSourceActive` | Unitario JVM | `FakeEntitlementRepository`, `FakeCatalogRepository`, `FakeSourceFilterRepository` (nuevo), `FakePackRepository` (nuevo) |
| `GenerateSession`, `RegenerateActiveBatchForLevel`, `ObtainActiveBatch`, `ObtainProgressOverview` | Unitario JVM | anteriores + `FakePracticeRepository`, `FakeSettingsRepository` |
| `CatalogMapping` (fuente), `DataStoreSettingsDataSource` (filtro, fuentes aplicadas) | Unitario JVM en `:core:data` (DataStore en fichero temporal, como hoy) | – |
| `AssetPackDataSource` | Unitario JVM con lectores y resolvedor de nombres falsos | – |
| `SettingsViewModel` | Unitario con `MainDispatcherExtension` | fakes de `:core:testing` |
| `SettingsScreen` (sección) | Compose UI (`androidTest`, por clase) | – |
| `DebugPackCommands` | Unitario en `app/src/testDebug` | `FakeEntitlementRepository` y `FakePurchaseRepository` de `:core:testing`; fake local de `SimulatedPurchaseControls` en `app/src/testDebug` (solo existe en `core/data/src/debug`) |
| Contrato del catálogo de depuración | Unitario JVM sobre los assets | – |

## Risks / Trade-offs

- [Cambiar la firma de `SettingsRepository` y de los casos de uso rompe tests de `:core:data` y `:feature:session`] →
  constructores de `:core:testing` (D6) y grupos que cambian puerto, fake e implementación juntos (nota en `tasks.md`).
- [`Resources.getIdentifier` está desaconsejado y es lento] → solo se llama al abrir Ajustes, para unos pocos paquetes;
  queda aislado tras el resolvedor inyectado.
- [Carrera: el derecho cambia entre `ObtainActiveBatch` y la lectura de textos] → D2: los textos se leen del catálogo
  completo; la siguiente obtención recompone.
- [Un receptor exportado permite a cualquier app cambiar los derechos simulados] → solo en depuración, sobre el sistema
  simulado; la build de publicación no lo declara (comprobado sobre el manifiesto fusionado de `release`).
- [`release` recorta recursos y las `nameKey` solo aparecen en un asset] → `app/src/main/res/raw/keep.xml` conserva
  `@string/pack_*`; con el primer paquete real (B7) se comprueba sobre el APK de `release`.
- [El paquete `debug` aumenta el APK de depuración] → 175 frases; irrelevante.

## Migration Plan

- Sin migraciones: `practice.db` y `catalog.db` no cambian. Los ajustes aplicados antiguos se leen con la base como
  fuente (D5); el filtro ausente equivale a ninguna exclusión.
