# Design: replace-phrases

## Context

Los ids son permanentes y el progreso se guarda por `(phrase_id, target_locale)` en `practice.db` (versión 1, ADR-0030).
El catálogo se lee de JSON (`CatalogJson`) y se siembra en `catalog.db` por huella de cada documento (ADR-0033). La tanda
se compone con la función pura `ComposeNextBatch`, que recibe el progreso y el catálogo. `ObtainPracticeSession` une la
tanda con el texto del catálogo y marca como nueva la entrada sin registro de respuestas (`isNew = answerHistory == null`).
`ObtainProgressOverview` cuenta por nivel el progreso de las frases del catálogo.

Decisiones del explore (2026-12-03, confirmadas por el usuario): campo opcional `revision` sin cambiar `schemaVersion`;
la revisión practicada se guarda en `phrase_progress` (`practice.db` v2, `@AutoMigration`); el reinicio es perezoso y
puro en el dominio; en la tanda activa la frase sustituida se queda como nueva; ADR-0035; alcance mínimo.

## Goals / Non-Goals

**Goals:** sustituir una frase publicada en su mismo id y que quien la practicaba la empiece de cero; migrar
`practice.db` a la versión 2 sin perder nada.

**Non-Goals:** retirar frases, herramientas de sustitución, avisos al usuario, conservar el progreso anterior, impedir
por contrato que una revisión baje.

## Decisions

### D1. La revisión en el dominio

- `CatalogPhrase.revision: Int = 1` y `PhraseProgress.revision: Int = 1` en `:core:domain`, con `require(revision >= 1)`
  en el `init` (estado incoherente = error de programación, como el resto de invariantes). El valor por defecto mantiene
  compilando los builders de `:core:testing` y los tests existentes.
- `PhraseProgress.isCurrentAt(catalogRevision: Int): Boolean = revision >= catalogRevision`. Una revisión guardada mayor
  que la del catálogo (solo posible con una versión anterior de la app) cuenta como vigente: nunca se reinicia por bajar.
- `PhraseProgress.restartedAt(revision: Int): PhraseProgress`: nivel 0, racha 0, `dueAtSession = 0`, sin
  `answerHistory`, con la revisión dada; conserva `answeredInBatch`.
- `PhraseProgress.record` usa `copy`, así que la revisión se conserva al responder sin cambios en esa función.

Alternativa descartada: guardar una marca "sustituida" o reiniciar todo el progreso al arrancar. Exigiría una escritura
global fuera de cualquier caso de uso y no sería puro.

### D2. Composición: el progreso de una revisión anterior no cuenta

En `ComposeNextBatch` (puro, `spacedrepetition`), antes de calcular `inLevel` y `newCandidates`, el progreso se reduce al
vigente: `val current = progress.filter { it.isCurrentAt(catalogById.getValue(it.id).revision) }`; `progressIds`,
`inLevel` y `firstBatchOfLevel` se calculan sobre `current` (hoy `progressIds` se calcula antes, sobre `progress`). Así la frase sustituida es candidata
nueva y pasa por las mismas reglas (orden de catálogo, límite y reparto). Las nuevas se crean con
`revision = catalogPhrase.revision`. `PracticeSnapshot.storing` ya sustituye por id la fila anterior cuando la frase
entra; si no entra, su fila antigua se queda guardada sin contar (perezoso). `requireConsistentInputs` no cambia: los ids
sustituidos siguen en el catálogo.

Se elige `ComposeNextBatch` y no `composeNextBatchInto` porque es donde está el resto de reglas de candidatas y tiene ya
el catálogo por id; los escenarios de `practice-batch` se prueban en `ComposeNextBatchTest`.

### D3. Tanda activa: reinicio persistido al obtener la sesión

`ObtainPracticeSession` es el único camino por el que se muestra (y después se responde) una frase de la tanda, y ya carga
el catálogo. Tras `obtainActiveBatch` y la carga del catálogo:

1. Calcula `revisions = phrases.associate { it.id to it.revision }`.
2. Si alguna entrada de la tanda no es vigente, ejecuta `practiceRepository.transact(targetLocale) { snapshot ->
   val next = snapshot.restartingReplaced(revisions); PracticeChange(next, next.batch()) }` y construye los ítems con la
   tanda devuelta. Si ninguna lo es, no escribe nada (sin transacción extra en el caso normal).

`PracticeSnapshot.restartingReplaced(revisions: Map<PhraseId, Int>)` (puro, `practice`) aplica `restartedAt` solo a las
entradas de la tanda activa cuya revisión es menor; no toca el orden, `batchOutcome` ni `sessionCount`. Es idempotente,
así que dos obtenciones concurrentes dan el mismo resultado. Al ir dentro de `transact`, se aplica sobre la instantánea
leída en la transacción, no sobre la observada antes.

`AnswerPhrase` y `RevertLastAnswer` no cambian: cuando el usuario responde, la entrada ya está reiniciada y persistida.

### D4. Resumen de progreso

`ObtainProgressOverview.byLevel` solo usa el progreso vigente: una entrada con `isCurrentAt(phrase.revision) == false`
cuenta como nivel 0. Solo lee; no escribe (escenario "Leer el resumen no reinicia el progreso guardado").

### D5. Catálogo: parseo, contrato y `catalog.db`

- `TargetPhraseDocument.revision: Int? = null`; `TargetPhrase.revision: Int` (ausente = 1). `invalidTargetFieldOf`
  añade `revision != null && revision < 1 -> "revision"` → `CatalogLoadError.InvalidPhrase(id, "revision")`. kotlinx.serialization acepta un
  número entre comillas como `Int` también sin modo lenient, así que `revision` se lee como `JsonElement?` (o con un
  serializador propio) y se exige un `JsonPrimitive` con `!isString` e `intOrNull != null`; si no, `MalformedDocument`
  (decimal, texto u otro tipo).
- `CatalogPhraseEntity.revision: Int` (columna `revision`), `TargetPhrase.toEntity` y `CatalogPhraseWithSource.toDomain`
  la propagan. `CatalogDatabase` pasa a la **versión 3** con su `3.json` exportado; mantiene
  `fallbackToDestructiveMigration()` (ADR-0030), así que al recrearse vuelve a sembrar. Un cambio de revisión cambia el
  texto del documento y, por tanto, su huella: el resembrado no necesita lógica nueva.
- Contrato: `CatalogContract.revisionMismatches(...)` en `core/data/src/test/.../catalog/CatalogContract.kt`, que agrupa
  por fuente los documentos de los 7 idiomas y devuelve, por id con revisiones distintas, la fuente, el id y la revisión de
  cada idioma. Se prueba con fixtures en `FixtureCatalogContractTest` y se aplica al catálogo real (publicación y
  depuración) en `RealCatalogContractTest`, con el mismo recorrido de documentos que el contrato de textos únicos.

### D6. `practice.db` versión 2

- `PhraseProgressEntity.revision: Int = 1` con `@ColumnInfo(defaultValue = "1")`.
- `PracticeDatabase`: `version = 2`, `autoMigrations = [AutoMigration(from = 1, to = 2)]`. Añadir una columna `NOT NULL`
  con valor por defecto es deducible por Room: no hace falta `AutoMigrationSpec` ni `Migration` manual.
- Se exporta `2.json`; `1.json` no debe cambiar (comprobar el diff: nota del handoff).
- Los triggers de `PracticeSchema` no nombran la columna nueva y se recrean en `onOpen` con `IF NOT EXISTS`: no cambian.
- `PracticeMapping` mapea `revision` en los dos sentidos.
- `fallbackToDestructiveMigration` sigue prohibido en `practice.db`.

### D7. Test de migración (ADR-0030)

- **Librería nueva:** `androidx.room3:room3-testing` (versión `room3`, la misma del runtime), que ADR-0030 exige en la
  primera subida. Va en `gradle/libs.versions.toml` como `room3-testing` y en `core/data/build.gradle.kts` como
  `androidTestImplementation`, junto con `androidx-test-ext-junit` y `kotlinx-coroutines-test` (ya en el catálogo).
- La variante Android de `MigrationTestHelper` necesita `Instrumentation` (constructor `instrumentation, file, driver,
  databaseClass, databaseFactory`), así que el test es **instrumentado**: `PracticeDatabaseMigrationTest` en
  `core/data/src/androidTest/kotlin/com/dalmuina/fraseafrase/core/data/practice/`, JUnit 4 (ADR-0014), nombres
  `givenX_whenY_thenZ`, `BundledSQLiteDriver` y `databaseFactory = { PracticeDatabase_Impl() }`. El plugin de Room copia
  `core/data/schemas` a los assets de `androidTest`; si no lo hace, se añade el `srcDir` en `core/data/build.gradle.kts`.
- El test crea la base en la versión 1 con `createDatabase(1)`, inserta filas con SQL (progreso con registro de
  respuestas y posición, `active_batch` con aciertos y fallos, `session_counter`), ejecuta
  `runMigrationsAndValidate(2)` y comprueba con consultas SQL los valores de los dos escenarios de la migración.
- `./gradlew check` no ejecuta tests instrumentados: se ejecuta filtrado por clase en el emulador y su resultado se
  anota como evidencia en `tasks.md` (única prueba de esos escenarios).

### Módulos y dependencias (ADR-0010)

Todo vive en `:core:domain` (D1–D4) y `:core:data` (D5–D7). No cambian puertos (`PracticeRepository`,
`CatalogRepository`) ni features: la marca "Nueva" y el nivel 0 salen del progreso reiniciado. Sin dependencias nuevas
entre módulos.

### Estrategia de test

| Componente | Test | Escenarios |
|---|---|---|
| `PhraseProgress`, `CatalogPhrase` | unitario (`:core:domain`) | invariantes y `restartedAt` (apoyo) |
| `ComposeNextBatch` | unitario | `practice-batch` "vuelve a ser nueva al componer" (4) |
| `PracticeSnapshot.restartingReplaced` + `ObtainPracticeSession` | unitario con `FakePracticeRepository` | `practice-batch` "tanda activa" (presentación, ya respondida, responder) |
| `ObtainProgressOverview` | unitario con fakes | `progress-overview` (2) |
| `CatalogJson` | unitario (`:core:data`) | revisión ausente, 3, 0, texto |
| `RoomCatalogDataSource` | JVM con Room en memoria | revisión desde las tablas y resembrado |
| `CatalogContract` | fixtures + catálogo real | `phrase-catalog` contrato de revisiones y sustitución conserva id |
| `RoomPracticeDataSource` | JVM (`PracticeRestartTest`) | revisión sobrevive al reinicio; frase sustituida sigue como nueva tras reiniciar |
| Migración 1 → 2 | instrumentado | `practice-persistence` migración (2) |

## Risks / Trade-offs

- **Filas antiguas sin contar** → la fila de una frase sustituida que no vuelve a entrar sigue guardada con su nivel
  anterior. No se lee en ningún sitio sin pasar por `isCurrentAt`; se acepta por ser perezoso y mínimo.
- **Tests instrumentados fuera de `check`** → la migración no la vigila la CI. Mitigación: evidencia en `tasks.md` y el
  test queda en el repositorio para la siguiente subida de versión.
- **Revisión distinta entre idiomas** → la impide el contrato; si se escapara, cada idioma destino reiniciaría según su
  propio documento, sin corrupción.

## Migration Plan

`practice.db` 1 → 2 automática al abrir (D6). `catalog.db` 2 → 3 destructiva y resembrada (caché). Sin cambios de
contenido. Rollback: una versión anterior de la app no abre una base v2 (Room falla al bajar sin migración); es el
comportamiento elegido por ADR-0030.

## Documentación

- **ADR-0035** "Sustitución de frases con revisión" (`docs/adr/0035-...md`, estado `Propuesto` hasta el archive, en el
  que pasa a `Aceptado`): completa la regla de permanencia de ids del spec `phrase-catalog` (originada en ADR-0013 y citada
  como vigente por ADR-0029, ADR-0031 y ADR-0033): un id puede pasar a otra frase subiendo `revision`, y el progreso de
  una revisión anterior se reinicia de forma perezosa. Dice expresamente que la sustitución es la única excepción a
  "los ids no se reutilizan" y que un id nunca se borra, para que ADR-0031 siga siendo cierto. No sustituye a ningún
  ADR; se añade al índice.
- `docs/plan-mvp.md`: la fila C2 pasa a `replace-phrases`; el principio "La MVP1 se publica con las bases de datos en
  versión 1 y sin migraciones" se actualiza (`practice.db` sale en la versión 2 con su migración probada).

## Open Questions

Ninguna.
