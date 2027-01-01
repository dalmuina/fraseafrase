# Design

## Context

Motivación en `proposal.md`; reglas y valores en ADR-0037. Estado actual que condiciona la solución:

- `Level` (`:core:domain`) lanza `IllegalArgumentException` fuera de `0..MAX_LEVEL`. Con máximo 4, leer un 5 guardado
  cerraría la app: la migración es obligatoria.
- `practice.db` está en la versión 2. El rango del nivel lo guardan dos triggers (`phrase_progress_level_range_insert`
  y `_update`) que `PracticeSchema.callback` crea en `onOpen` con `CREATE TRIGGER IF NOT EXISTS`. En una base ya
  existente, cambiar la condición **no tiene efecto** mientras exista el trigger antiguo con el mismo nombre.
- `PracticeSessionViewModel` duplica el máximo en `MAX_CONSOLIDATION_LEVEL = 5`.
- `ProgressScreen` y `ObtainProgressOverview` ya recorren `0..Level.MAX_LEVEL`.

## Goals / Non-Goals

**Goals:**
- Un único sitio con el nivel máximo: `Level.MAX_LEVEL`.
- Migración probada con una base de la versión 2, incluidos sus triggers.

**Non-Goals:**
- Cambiar tablas o columnas: el esquema de la versión 3 es idéntico al de la 2.

## Decisions

### D1. El dominio cambia solo valores

`Level.MAX_LEVEL = 4` y `ReviewSchedule.COOLDOWN_SESSIONS = {1→1, 2→2, 3→4, 4→8}`. La espera intra-nivel se sigue
derivando (mitad, mínimo 1). `PhraseProgress` ya usa `MAX_LEVEL` y no cambia.

### D2. Migración manual 2 → 3

`PracticeDatabase` pasa a `version = 3` y se exporta `3.json`. Una constante `internal val MIGRATION_2_3` en el fichero
nuevo `PracticeMigrations.kt` (`:core:data`, paquete `practice`) extiende `androidx.room3.migration.Migration(2, 3)` y,
en su `override suspend fun migrate(connection: SQLiteConnection)`:

1. Ejecuta `UPDATE phrase_progress SET level = 4 WHERE level > 4`. El 4 guardado (Platino) ya vale como Diamante.
2. Borra `phrase_progress_level_range_insert` y `phrase_progress_level_range_update` con `DROP TRIGGER IF EXISTS`.

`onOpen` los recrea después con la condición nueva (`NEW.level > 4`, mensaje `level must be 0..4`). Los triggers de
capacidad no se tocan.

- *Alternativa: `@AutoMigration` con spec.* Room no tiene ninguna diferencia de esquema que deducir; todo el trabajo
  sería el `onPostMigrate`. ADR-0030 pide migración manual cuando Room no puede deducirla.
- *Alternativa: cambiar el nombre de los triggers.* El antiguo seguiría en las bases actualizadas.
- *Alternativa: recortar el nivel al leer (`min(level, 4)`).* Dejaría valores inválidos en la base para siempre.

### D3. Una sola configuración del builder

Una migración manual hay que registrarla en el builder y es fácil olvidarla en producción aunque los tests pasen. Se
extrae `internal fun RoomDatabase.Builder<PracticeDatabase>.withPracticeSetup()` en `PracticeSchema.kt`, que pone el
driver, el callback y `addMigrations(MIGRATION_2_3)`. La usan `createPracticeDatabase` y los builders de los tests
(`PracticeTestDatabase`, `PracticeTriggersTest`, `PracticeRestartTest`).

### D4. El ViewModel usa `Level.MAX_LEVEL`

Se elimina `MAX_CONSOLIDATION_LEVEL` de `PracticeSessionViewModel`. La feature ya depende de `:core:domain`.

### D5. Design system: Diamante ocupa el 4

En `DsLevelBadge.kt`, `LEVEL_DIAMANTE = 4` y se eliminan `LEVEL_PLATINO`, sus colores y su `LevelBadgeSpec`. En los 7
`strings.xml`, `ds_level_badge_4` toma el texto de Diamante y se elimina `ds_level_badge_5`. Se borran
`ic_rango_platino.xml` e `ic_rank_platino.xml`. El segundo lo usa `PracticeSessionPhraseCard`, así que se borra en el
grupo de las features, después de quitar ese uso.

### Estrategia de test

| Qué | Dónde | Tipo |
|---|---|---|
| Nivel, enfriamiento, espera, certificación y fallo | `LevelTest`, `ReviewScheduleTest`, `PhraseProgressTest`, `AnswerPhraseTest` | unitario |
| Migración con triggers antiguos y rechazo del 5 | `PracticeMigrationTest` (nuevo, JVM, base en fichero) | integración |
| Migración validada contra `3.json` | `PracticeDatabaseMigrationTest` | instrumentado |
| Insignias, textos y colores | `DsLevelBadgeTest` | unitario e instrumentado |
| Contador, insignia y filas | tests de `:feature:session` y `:feature:progress` | unitario e instrumentado |

`PracticeMigrationTest` prepara la base de la versión 2 aprovechando que el esquema es idéntico: la crea con Room, la
cierra y, con una conexión directa de `BundledSQLiteDriver`, sustituye los dos triggers de nivel por los antiguos
(límite 5), inserta las filas y ejecuta `PRAGMA user_version = 2`. Después la abre con `withPracticeSetup()`. No hacen
falta fakes nuevos.

## Risks / Trade-offs

- [La migración no se registra y la app no abre] → configuración única (D3); los tests usan la misma que producción.
- [El trigger antiguo sobrevive y admite un 5] → se borra en la migración y lo cubre un escenario propio.
- [La conversión no es reversible] → aceptado en ADR-0037. Android no permite instalar una versión anterior encima
  sin desinstalar.
- [Entre el commit del dominio y el de datos, una base de desarrollo con un nivel 5 cierra la app] → solo afecta a
  builds intermedios de la rama; no se publica hasta terminar el cambio.

## Migration Plan

Se publica en el siguiente AAB. La migración se ejecuta al abrir la base por primera vez, también con una copia de
seguridad restaurada de la versión 2. Antes de publicar se prueba la actualización en el emulador sobre una instalación
de la versión anterior con progreso.
