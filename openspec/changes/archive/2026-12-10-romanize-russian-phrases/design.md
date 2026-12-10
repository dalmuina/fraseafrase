# Design

## Context

Hoy el `target` de cada frase cumple tres papeles a la vez: es el texto que se muestra al revelar (y en las muestras de
la tienda), el que lee el TTS (`PracticeSessionViewModel` → `PlayPhraseAudio(target, targetLocale)`) y el texto de
origen cuando ese idioma es el de origen (self-JOIN de `CatalogDao.phrasesFor`, ADR-0023). Para el ruso hace falta
separar el primer papel de los otros dos (ver proposal.md, Why).

Flujo actual del texto: asset JSON → `CatalogJson.parsePhrases` → `TargetPhrase` → `CatalogPhraseEntity`
(`catalog.db`, v3) → `CatalogPhraseWithSource.toDomain()` → `CatalogPhrase` → `PracticeItem` (`ObtainPracticeSession`)
o `PackSample` (`ObtainStoreCatalog`) → UI.

## Goals / Non-Goals

**Goals:**
- Un único campo opcional, genérico y sin idioma fijo, que viaja por todo el flujo anterior.
- La decisión "qué texto se muestra" vive en el dominio, para que las dos features no la repitan.
- El audio y el texto de origen no cambian.

**Non-Goals:**
- Transliterar en tiempo de ejecución (la transliteración es contenido, generado antes de empaquetar).
- Cambiar `PackSample` ni la feature de la tienda.

## Decisions

### D1. Campo `romanization` opcional por frase, en el documento del idioma destino

`romanization: String?` en el JSON de la frase destino, junto a `target`. Ausente = sin transliteración. Vacío o en
blanco = error `InvalidPhrase(id, "romanization")`, igual que `target`. No toca `schemaVersion` (como `revision`,
ADR-0035), porque un lector antiguo lo ignora (`ignoreUnknownKeys`).

- *Alternativa descartada:* un documento aparte `romanization-ru-RU.json`. Duplicaría ids y exigiría otro contrato de ids
  paralelos para un campo 1:1 con la frase.
- *Alternativa descartada:* transliterar en la app. Es lógica dependiente de un idioma concreto (ADR-0003) y no deja
  corregir a mano casos especiales.
- *Nombre:* `romanization` en lugar de `transliteration`, porque siempre es hacia el alfabeto latino.

### D2. El dominio expone el texto a mostrar

- `CatalogPhrase` añade `romanization: String? = null` (el `init` rechaza un valor en blanco) y la propiedad calculada
  `displayedTarget = romanization ?: target`.
- `PracticeItem` añade `romanization: String? = null` y la misma propiedad `displayedTarget`. `ObtainPracticeSession`
  copia la transliteración desde `CatalogPhrase`.
- `ObtainStoreCatalog` construye `PackSample(level, phrase.displayedTarget, phrase.source)`. `PackSample` y
  `:feature:store` no cambian: la muestra ya recibe el texto a mostrar.
- `PracticeItem.target` sigue existiendo y es lo que el ViewModel pasa a `PlayPhraseAudio`.
- *Alternativa descartada:* decidir en cada feature con `romanization ?: target`. Repite la regla en dos módulos.

### D3. Datos: columna nullable y `catalog.db` v4

- `TargetPhrase` y `CatalogPhraseEntity` añaden `romanization: String?` (columna `romanization`, nullable). Los mapeos
  de `CatalogMapping.kt` la copian en los dos sentidos.
- La consulta `phrasesFor` no cambia: `p.*` ya trae la columna del idioma destino y el origen sigue siendo
  `s.target AS source`. El escenario "El texto de origen nunca es la transliteración" queda como test de regresión.
- `CatalogDatabase` pasa a `version = 4` y exporta `core/data/schemas/.../CatalogDatabase/4.json`. Mantiene
  `fallbackToDestructiveMigration()` (ADR-0030): se recrea y se vuelve a sembrar.
- Además, cambiar el contenido de un asset ya cambia su huella y provoca el resembrado de ese documento (ADR-0033).
- Un único data source por puerto, como hasta ahora (`RoomCatalogDataSource : CatalogRepository`). Sin puertos
  nuevos.

### D4. Contratos del catálogo empaquetado (`CatalogContract`, tests de `:core:data`)

- `romanizationPresenceViolations(documents)`: documentos donde algunas frases declaran `romanization` y otras no.
  Devuelve fuente, idioma e ids sin transliteración.
- `romanizationScriptViolations(documents)`: por frase, el primer carácter que no sea letra ASCII (A-Z, a-z), cifra
  ASCII (0-9), espacio U+0020 o signo de puntuación Unicode (categorías `P*`; incluye `'`, `"`, `«`, `»` y `—`). No se
  usan `Char.isDigit()` ni `isWhitespace()`, que admiten cifras y espacios no ASCII.
- `RealCatalogContractTest` aplica los dos contratos en release y debug, y comprueba que cada documento `ru-RU`
  empaquetado declara `romanization` en todas sus frases. Esta última comprobación usa el locale como dato de test, no
  de producción (ADR-0003 aplica al código de la app).
- Contratos que no cambian: textos únicos (se siguen comparando los `target`), revisiones e ids paralelos.

### D5. Contenido: script determinista `scripts/romanize_ru.py`

- Python 3 sin dependencias, fuera del build de Gradle. Recibe las rutas de los documentos y reescribe cada frase
  insertando `romanization` justo después de `target`. Conserva el orden de las claves, la sangría de 2 espacios y
  UTF-8 sin escapar, y sobrescribe una `romanization` que ya exista (es idempotente).
- Norma: BGN/PCGN simplificada sin diacríticos (decisión del usuario, 2026-12-10):
  а a, б b, в v, г g, д d, е e/ye, ё yo, ж zh, з z, и i, й y, к k, л l, м m, н n, о o, п p, р r, с s, т t, у u, ф f,
  х kh, ц ts, ч ch, ш sh, щ shch, ъ ", ы y, ь ', э e, ю yu, я ya.
  `е` se escribe `ye` al principio de palabra y después de vocal, `й`, `ь` o `ъ`; en el resto de casos, `e`.
  `ё` siempre `yo` (el BGN usa `ë`; se descarta el diacrítico). Mayúsculas: una letra mayúscula pone en mayúscula solo
  la primera letra de su dígrafo (`Ж` → `Zh`, `Я` → `Ya`). La excepción es una palabra de dos o más letras cirílicas
  todas en mayúsculas (`ЖКХ` → `ZHKKH`), en la que va en mayúsculas el dígrafo entero. Los caracteres no cirílicos se
  copian igual.
- Documentos: `catalog/phrases-ru-RU.json` (1000), `catalog/packs/travel/phrases-ru-RU.json` (500) y
  `src/debug/assets/catalog/packs/debug/phrases-ru-RU.json` (25). No se leen enteros: el script los procesa y se
  comprueba con el contrato y con `git diff --numstat` (cada `target` gana una coma y se añade una línea `romanization`).
- Añadir la transliteración no cambia el sentido de la frase: no sube `revision` (ADR-0035) ni cambia ids, orden ni
  `released-ids-ru-RU.txt`.
- El script queda en el repositorio para regenerar la transliteración cuando se corrija un `target` ruso.

### D6. Presentación

- `PracticeSessionPhraseCard` pasa `item.displayedTarget` a `TranslationCard`. El ViewModel sigue llamando a
  `playPhraseAudio(state.current.target, …)`, cubierto por un test que fija el escenario de audio.
- Sin cambios de design system ni textos de interfaz.

### D7. ADR-0036 "Transliteración opcional del texto destino"

Registra D1, D2 (texto mostrado ≠ texto leído ≠ texto de origen) y la norma de D5. Completa ADR-0003 y ADR-0023 sin
sustituirlos. Se añade al índice `docs/adr/README.md`.

### Módulos y dependencias (ADR-0010)

| Clase o fichero | Módulo | Cambio |
|---|---|---|
| `CatalogPhrase`, `PracticeItem`, `ObtainPracticeSession`, `ObtainStoreCatalog` | `:core:domain` | campo y `displayedTarget` |
| `CatalogJson`, `TargetPhrase`, `CatalogPhraseEntity`, `CatalogMapping`, `CatalogDatabase` | `:core:data` | campo, columna y v4 |
| `CatalogContract`, `RealCatalogContractTest` | `:core:data` (test) | contratos |
| `PracticeSessionPhraseCard` | `:feature:session` | texto mostrado |
| `scripts/romanize_ru.py` | raíz, fuera de Gradle | generación de contenido |

No aparecen dependencias nuevas entre módulos ni librerías nuevas.

### Estrategia de test

- Dominio (unitarios, JUnit 6 + Kotest): `CatalogPhrase` (rechaza un valor en blanco, `displayedTarget`),
  `ObtainPracticeSession` (copia la transliteración) y `ObtainStoreCatalog` (muestra transliterada o sin ella), con los
  fakes de catálogo existentes de `:core:testing`.
- Datos: `CatalogJsonTest` (ausente, presente, en blanco), `RoomCatalogDataSourceTest` (llega tras la siembra, el
  resembrado conserva la revisión, el origen sigue siendo `target`) y `CatalogContractTest` con fixtures en memoria
  para los dos contratos nuevos.
- Presentación: `PracticeSessionScreenTest` (androidTest) para revelar con y sin transliteración y para el estado sin
  revelar; `PracticeSessionViewModelTest` para el audio con `target`.
- Contenido: `RealCatalogContractTest` sobre los assets empaquetados.

## Risks / Trade-offs

- [La transliteración se desincroniza si alguien corrige un `target` ruso a mano] → el script es idempotente y queda en
  `scripts/`; la regla de regenerar se apunta en el ADR-0036. El contrato de alfabeto no detecta el desfase (fuera de
  alcance en proposal.md).
- [`ь` → `'` y `ъ` → `"` añaden comillas que pueden parecer puntuación] → es la norma elegida; `ъ` aparece 31 veces.
- [El TTS lee cirílico y el usuario ve latino] → es intencionado: la voz rusa pronuncia bien y el texto mostrado es la
  ayuda de lectura.
- [Un test de UI que ya busque el `target` de una frase con transliteración] → los fixtures de UI actuales no usan
  transliteración, así que no cambian.

## Migration Plan

Al actualizar la app, `catalog.db` v3 → v4 se recrea y se vuelve a sembrar en el siguiente arranque. `practice.db` no
cambia y el progreso se conserva. Para dar marcha atrás basta con revertir el cambio: el campo se ignora y la base del
catálogo se recrea otra vez.
