# Proposal: replace-phrases

## Why

Desde la publicación, los ids de las frases son permanentes: no se borran ni se reutilizan (ADR-0013, ADR-0029,
spec `phrase-catalog`). Si una frase publicada resulta ser mala, hoy solo puede corregirse sin cambiar su sentido.
Si hay que cambiarla por otra distinta, no hay salida. Con este cambio, congelar los ids (A11 del plan) deja de ser
irreversible: una frase publicada puede **sustituirse** por otra en su mismo id, y quien la practicaba vuelve a
empezarla como nueva. Es un caso extremo: en producción se evitará publicar frases que haya que sustituir, así que el
alcance es mínimo y no incluye herramientas.

Sustituye al cambio "retirada de frases" (C2) de `docs/plan-mvp.md`: no se retiran frases, se sustituyen.

## What Changes

- Cada frase del catálogo admite un campo opcional `revision` (entero ≥ 1; ausente = 1), sin cambiar
  `schemaVersion`. Una revisión inválida rechaza el documento.
- Un test de contrato exige que cada id tenga la misma revisión en todos los documentos de su fuente (los 7 idiomas).
- **Corrección** (mismo sentido): se edita el texto sin tocar `revision`; el progreso se conserva (comportamiento
  actual).
- **Sustitución** (otra frase en el mismo id): se sube `revision`. El progreso guardado con una revisión menor que la
  del catálogo deja de contar: la frase vuelve a ser **nueva** en la composición de la tanda y en el resumen de
  progreso, y empieza desde el nivel 0. Si está en la tanda activa, se queda en su posición y pasa a presentarse como
  nueva.
- `phrase_progress` guarda la revisión practicada: `practice.db` sube a la **versión 2** con una `@AutoMigration` y su
  test con `MigrationTestHelper` (ADR-0030). Las filas existentes quedan con revisión 1 y conservan todo su progreso.
- `catalog.db` sube a la versión 3 para guardar la revisión (es una caché recreable, ADR-0030).
- La permanencia de ids cambia: un id sigue sin poder borrarse, pero puede pasar a otra frase si sube su revisión.
- Nuevo **ADR-0035** que completa la permanencia de los ids. Se actualizan en `docs/plan-mvp.md` la fila C2 y el
  principio "MVP1 en versión 1 sin migraciones".

## Capabilities

### New Capabilities
<!-- Ninguna. -->

### Modified Capabilities
- `phrase-catalog`: la permanencia de los ids admite la sustitución con revisión; nuevo campo `revision` y contrato de
  revisión igual en todos los idiomas de una fuente.
- `practice-persistence`: el progreso guarda la revisión practicada; migración de `practice.db` de la versión 1 a la 2
  sin pérdida.
- `practice-batch`: el progreso de una revisión anterior no cuenta al componer la tanda, y una frase sustituida de la
  tanda activa se presenta como nueva.
- `progress-overview`: una frase sustituida cuenta en el nivel 0 del resumen.

## Impact

- **ADR:** nuevo ADR-0035: completa la regla de permanencia de ids del spec `phrase-catalog` (originada en ADR-0013 y
  citada como vigente por ADR-0029, ADR-0031 y ADR-0033); no sustituye a ningún ADR. ADR-0030 se aplica por primera vez (primera subida de `practice.db`, con `room3-testing`).
  ADR-0029 (formato de ids) y ADR-0033 (paquetes) no cambian. Método de práctica (ADR-0012 y sucesores) sin cambios:
  una frase sustituida sigue las reglas de cualquier frase nueva.
- **Alcance del MVP (ADR-0018):** se respeta; no añade pantallas ni ajustes.
- **Código:** `:core:domain` (`CatalogPhrase`, `PhraseProgress`, `ComposeNextBatch`, `ObtainPracticeSession`,
  `ObtainProgressOverview`), `:core:data` (parseo del catálogo, `catalog_phrase`, `phrase_progress`, mapeos, versiones
  de las dos bases, esquemas exportados, test de contrato) y `gradle/libs.versions.toml` (`room3-testing`). Las
  features no cambian: la marca "Nueva" y el nivel 0 ya salen del progreso.
- **Contenido:** ninguno. Ninguna frase cambia de revisión en este cambio.

## Fuera de alcance

- Retirar frases (sacarlas de las tandas sin sustituirlas).
- Herramientas o scripts para sustituir frases, y ficheros de revisiones publicadas para impedir que una revisión baje.
- Avisar al usuario de que una frase ha sido sustituida.
- Cambiar `schemaVersion` del catálogo o el formato de los ids.
- Conservar o archivar el progreso de la revisión anterior.
