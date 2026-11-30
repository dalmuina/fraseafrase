# Design: add-phrase-packs-catalog

## Context

Estado actual del catálogo, todo en `:core:data`, paquete `core.data.catalog`:

- **`RoomCatalogDataSource : CatalogRepository`**, `@Singleton`. Recibe sus documentos como `() -> List<String>` y en
  producción los lee de `assets/catalog/*.json`. Siembra cada documento si su huella SHA-256 no coincide con
  `catalog_seed_version`, cuya PK es `target_locale`. Para volver a sembrar un idioma, borra sus filas por `target_locale` e
  inserta las nuevas en una transacción.
- **`catalog_phrase`**: PK (`id`, `target_locale`) y `position`.
  - `phrasesFor` hace un self-JOIN por `id` y ordena por `position`.
  - `targetLocales()` devuelve los `target_locale` distintos.
- **`CatalogDatabase`**: versión 1. `createCatalogDatabase` ya usa `fallbackToDestructiveMigration()`, que ADR-0030
  permite en `catalog.db`.
- **`CatalogJson`**: `headerOf(text)` y `parsePhrases(text)`, con kotlinx.serialization.
- **Contratos de CI**, en el source set de test:
  - `CatalogContract` es un objeto puro.
  - `RealCatalogContractTest` lee `src/main/assets/catalog/phrases-<loc>.json` y
    `src/test/resources/catalog/{released-ids-<loc>,blocks,topics}.txt`.

Motivación y alcance: ver `proposal.md`. Reglas de producto: ADR-0033 (entrega, identificación, idiomas y siembra por
documento) y ADR-0029 (bloques).

## Goals / Non-Goals

**Goals:**

- Que la maquinaria de fuentes (registro, siembra por documento, orden entre documentos y contratos) quede probada con
  documentos de test, sin frases reales de paquetes.
- Que con el registro vacío el comportamiento observable de la app no cambie.

**Non-Goals:**

- Tocar `:core:domain` o `:app`. `CatalogRepository`, `CatalogPhrase` y el grafo de Hilt no cambian.
- Validar en tiempo de ejecución reglas de autoría (bloques de cada documento, idiomas de cada paquete). Son reglas de
  CI, como el formato de ids en ADR-0029.

## Decisions

### D1. Formato y ubicación del registro

`assets/catalog/packs.json` es un array JSON:

```json
[
  {
    "id": "travel",
    "blocks": ["1000"],
    "productId": "pack_travel",
    "nameKey": "pack_travel_name",
    "descriptionKey": "pack_travel_description"
  }
]
```

- En `main` es `[]`.
- El registro de depuración es `src/debug/assets/catalog/packs-debug.json`, con el mismo formato. En B2 no existe.
  AGP fusiona los assets de `debug` con los de `main` en la build de depuración, así que el lector solo necesita
  comprobar si el fichero existe.
- **Sin `schemaVersion`**: decisión del explore. El registro es interno y se valida en CI. Si su formato cambia, el
  parseo tolerante (D2) lo tratará como vacío y el contrato de CI fallará.
- **Alternativa descartada**: un objeto `{ "schemaVersion": 1, "packs": [...] }`. Añade ceremonia sin consumidor.

**Documentos de los paquetes**: `assets/catalog/packs/<packId>/phrases-<loc>.json`.

- El id de paquete sale del registro, no del directorio. El lector solo abre directorios de paquetes registrados, así que
  un directorio huérfano se ignora.
- La lectura de la base filtra `phrases-*.json` en `catalog/`, para no confundir `packs.json` con un documento de frases.

### D2. Parseo del registro (`PackRegistryJson`, `src/main`)

- `PackRegistryJson.parse(text): List<PackRegistryEntry>`.
- `PackRegistryEntry(id: String, blocks: List<String>, productId: String, nameKey: String, descriptionKey: String)` es
  interno de `:core:data`. No usa tipos del dominio: el puerto del registro llega en B3/B5 (ver proposal). Así, ni
  `PackId` ni ninguna clase del dominio se adelanta sin consumidor.
- **Parseo tolerante**: si el JSON es inválido o le falta algún campo obligatorio, o tiene alguno vacío (`blocks: []`
  cuenta como vacío), el resultado es
  una lista vacía. No lanza ninguna excepción, y el resultado no es un tipo sellado de error: no hay consumidor que
  distinga los fallos, y el contrato de CI (D7) da el diagnóstico. Así cumple el requisito "Un registro malformado no
  impide cargar la base".
- **Combinar registros**: `PackRegistryJson.merge(main: String?, debug: String?)` devuelve las entradas del principal y
  después las del de depuración. Un texto ausente cuenta como vacío.

### D3. Fuente y orden en Room: `catalog.db` v2

**`CatalogPhraseEntity`** gana dos columnas:

- `catalog_source` (`catalogSource`): `"base"` o el id de paquete. Se usa `"base"` y no `"0000"` porque la fuente no es un bloque: un paquete puede
  tener varios.
- `catalog_source_order` (`catalogSourceOrder`): 0 para la base; 1, 2… para los paquetes, por su posición en el registro combinado.

La PK sigue siendo (`id`, `target_locale`): los bloques hacen los ids únicos entre fuentes, y el self-JOIN por `id` sigue
valiendo. Se añade un índice en (`catalog_source`, `target_locale`) para el borrado.

Las columnas nuevas llevan el prefijo `catalog_` para no chocar con el alias `source` de `CatalogPhraseWithSource`, que
es el texto de origen del self-JOIN y no cambia. "Source" ya significa "origen" en todo el catálogo (`sourceLocale`).

**`CatalogSeedVersionEntity`**: la PK pasa a (`catalog_source`, `target_locale`).

**`CatalogDao`**:

- `deletePhrasesFor(catalogSource, targetLocale)` sustituye a `deletePhrasesForTargetLocale`.
- `phrasesFor` ordena por `p.catalog_source_order, p.position`.
- `targetLocales()` filtra `WHERE catalog_source = 'base'`, porque los idiomas disponibles salen de la base.
- `seedVersionFor(catalogSource, targetLocale)`.
- `updateSourceOrder(catalogSource, catalogSourceOrder)` actualiza el `catalog_source_order` de todas las filas de una fuente.

`CatalogDatabase` pasa a `version = 2` y se exporta `core/data/schemas/.../CatalogDatabase/2.json`. No hay migración: se
recrea con `fallbackToDestructiveMigration()`, que ya está (ADR-0030), y el primer arranque tras actualizar vuelve a
sembrar.

**Alternativa descartada**: una tabla `catalog_sources(catalog_source, catalog_source_order)` unida en la consulta. Es más normalizada,
pero añade otro JOIN a la consulta más usada para un dato que cambia rarísima vez.

### D4. Reordenar el registro sin volver a sembrar

La huella cubre el texto del documento, no su posición en el registro. Por eso, en cada arranque y para cada documento,
la siembra ejecuta `updateSourceOrder(catalogSource, order)` aunque la huella no haya cambiado. Es un `UPDATE` por fuente y
arranque: con el registro vacío, solo el de la base.

**Alternativa descartada**: meter el orden en la huella. Funciona, pero un cambio de orden volvería a sembrar documentos
cuyo contenido no ha cambiado, y eso contradice el escenario "Reordenar el registro reordena el catálogo sin volver a
sembrar".

### D5. Documentos de catálogo con su fuente (`CatalogDocument`)

La dependencia interna de `RoomCatalogDataSource` pasa de `() -> List<String>` a `() -> List<CatalogDocument>`, con
`CatalogDocument(catalogSource: String, catalogSourceOrder: Int, text: String)`. La clase sigue siendo la única fuente del puerto, así que
conserva el nombre `RoomCatalogDataSource` (ADR-0010).

La lectura de assets sale a `PackagedCatalogDocuments`, en `src/main`, como clase pura con dos funciones inyectadas:
`list(dir): List<String>` y `read(path): String?` (`null` si no existe). Así, el orden de fuentes, el filtrado de
`phrases-*.json`, la combinación de registros y la ausencia del registro de depuración se prueban con JUnit sin
Robolectric. El `@Inject constructor` le pasa `context.assets`.

Algoritmo de `PackagedCatalogDocuments.load()`:

1. La base son los `catalog/phrases-*.json`, con `catalogSource = "base"` y `catalogSourceOrder = 0`.
2. El registro es `merge(read("catalog/packs.json"), read("catalog/packs-debug.json"))`.
3. Para cada entrada `i` del registro, se leen los `catalog/packs/<id>/phrases-*.json`, con `catalogSource = id` y
   `catalogSourceOrder = i + 1`.

**`seedDocument(doc)`**:

1. Con la cabecera válida, se ejecuta `updateSourceOrder` en todos los casos.
2. Si la huella guardada para (`catalogSource`, `targetLocale`) coincide, termina.
3. Si no coincide, parsea el documento y, si es válido, borra (`catalogSource`, `targetLocale`), inserta las filas con
   `catalogSource`/`catalogSourceOrder` y guarda la huella, todo en una transacción.

Un documento de paquete inválido no siembra y no bloquea a los demás, igual que hoy con la base.

**Derechos**: la siembra no consulta `EntitlementRepository`. Por eso no se inyecta, y el test lo garantiza al sembrar
sin ningún fake de derechos.

### D6. Bloques de depuración en `blocks.txt`

El formato de línea pasa a ser `<bloque>` o `<bloque> debug`. Se añade la línea `9000 debug`.

Los tests lo leen con `BlockRegistry.parse(lines)`, en el source set de test, que devuelve `BlockRegistry(blocks: Set<String>,
debugBlocks: Set<String>)`. `blocks` incluye los de depuración, porque son bloques válidos para el formato de id. Los
tests de `RealCatalogContractTest` que hoy leen `blocks.txt` como `Set` pasan a usar `BlockRegistry.parse(...).blocks`.

No hace falta ADR nuevo: ADR-0029 delega la lista de bloques válidos en este registro versionado. El atributo `debug`
solo lo usa el contrato de D7.

### D7. Contratos nuevos en `CatalogContract` (source set de test)

Son funciones puras y cada una devuelve las violaciones; una lista o un mapa vacío significa que el contrato se cumple:

- `registryViolations(packs: List<PackRegistryEntry>, blocks: Set<String>): List<RegistryViolation>`.
  - `RegistryViolation(subject: String, reason: RegistryViolationReason, related: List<String> = emptyList())`, donde
    `related` lleva la otra parte (el bloque desconocido o los paquetes en conflicto) y `subject` es el id de paquete, el bloque
    o el `productId` según el motivo.
  - Motivos: `UNKNOWN_BLOCK`, `SHARED_BLOCK`, `BASE_BLOCK`, `DUPLICATE_PACK_ID`, `DUPLICATE_PRODUCT_ID`.
- `unregisteredPackDirs(dirs: Set<String>, packs: List<PackRegistryEntry>): List<String>`: los directorios de
  `catalog/packs/` sin entrada en el registro.
- `isUnreadableRegistry(text: String, parsed: List<PackRegistryEntry>): Boolean`: es `true` si el parseo da una lista
  vacía y el texto, sin espacios, no es `[]`.
- `foreignBlockIds(ids: List<String>, allowedBlocks: Set<String>): List<String>`. Para la base, `allowedBlocks = {"0000"}`.
- `packLocaleMismatches(baseLocales: Set<String>, packLocales: Map<String, Set<String>>): Map<String, LocaleMismatch>`,
  con `LocaleMismatch(missing, extra)`.
- `debugBlockViolations(mainPacks, ids, debugBlocks): List<String>`: los ids de paquete del registro principal y los ids
  de frase que usan un bloque de depuración.

Las de ids paralelos, publicados, formato y etiqueta de nacimiento no cambian de firma: se aplican por fuente.

### D8. `RealCatalogContractTest` recorre todas las fuentes

**Árbol del catálogo**: una función de test, `CatalogTree.load(assetsRoot: File)`, construye el árbol a partir de
`catalog/` en el directorio dado: base, registro principal y documentos de cada paquete. `RealCatalogContractTest` lo
ejecuta sobre `src/main/assets`, que es el catálogo de publicación porque no incluye `src/debug/assets`.

**Ficheros publicados por fuente**:

- Base: `src/test/resources/catalog/released-ids-<loc>.txt`, que no se mueve para no tocar ficheros existentes.
- Paquetes: `src/test/resources/catalog/packs/<packId>/released-ids-<loc>.txt`. Si falta, cuenta como vacío, igual
  que hoy con los idiomas sin ids publicados.

**Pruebas con un árbol de muestra**: como `main` no tiene paquetes, los contratos sobre el árbol se prueban también con
un catálogo de muestra en `src/test/resources/catalog-fixture/catalog/`. Contiene:

- Base `pt-PT` y `es-ES`, con un id cada una.
- Un `packs.json` con el paquete `fixture` de bloque `9000`, con documentos `pt-PT` y `es-ES`.

Usa el bloque `9000` porque es el de depuración y no ocupa un bloque real. Un test comprueba que el árbol de muestra cumple
todos los contratos salvo el de depuración, que debe devolver `fixture`. Así se prueba en las dos direcciones.

Con esto, los tests parametrizados por idioma pasan a recorrer (fuente, idioma). Los siete tests "given <loc> with no
released ids yet" se sustituyen por uno parametrizado por (fuente, idioma), sin perder casos.

### D9. Estrategia de test

| Componente | Tipo | Dónde |
|---|---|---|
| `PackRegistryJson` | Unitario | `core/data/src/test/.../catalog/PackRegistryJsonTest.kt` |
| `PackagedCatalogDocuments` | Unitario con `list`/`read` falsos en memoria | `PackagedCatalogDocumentsTest.kt` |
| `CatalogDao` v2 | Integración con Room en memoria (`CatalogTestDatabase`) | `CatalogDaoTest.kt`, `CatalogDatabaseTest.kt` |
| `RoomCatalogDataSource` | Integración con Room en memoria y documentos en memoria | `RoomCatalogDataSourceTest.kt` |
| `CatalogContract` y `BlockRegistry` | Unitario | `CatalogContractTest.kt` |
| Contratos sobre el catálogo real y el de muestra | Contrato de CI | `RealCatalogContractTest.kt` y `FixtureCatalogContractTest.kt` |

No hacen falta fakes nuevos en `:core:testing`: el dominio no cambia.

## Risks / Trade-offs

- **[Riesgo] Hasta B3, `phrases()` devuelve las frases de todos los paquetes sembrados, también bloqueados.** →
  Mitigación: en `main` el registro está vacío y B2 no añade `packs-debug.json`. Ningún paquete real puede aparecer hasta
  que B3 filtre. Queda anotado en la proposal como fuera de alcance.
- **[Riesgo] La primera ejecución tras actualizar recrea `catalog.db` y vuelve a sembrar los 7 idiomas.** → Es lo mismo
  que ya hace cualquier cambio de contenido. `practice.db` no se toca (ADR-0030), así que no se pierde progreso.
- **[Riesgo] El registro malformado se trata como vacío en silencio.** → Si un error de autoría escondiera los paquetes en
  producción, sería grave. Mitigación: el contrato de CI parsea el registro empaquetado y falla si el parseo tolerante da
  vacío pero el texto no es `[]` (`isUnreadableRegistry`, D7).
- **[Trade-off] Un directorio de paquete sin registrar se ignora en tiempo de ejecución.** → Lo detecta el contrato de
  CI: todo directorio de `catalog/packs/` debe estar en el registro (`unregisteredPackDirs`, D7).
- **[Trade-off] Las filas de una fuente que sale del registro no se borran.** → Quedan hasta reinstalar o subir la versión
  de `catalog.db`. En publicación no ocurre: el registro es permanente y el contrato de CI garantiza que se puede
  interpretar. En depuración (p. ej., al quitar `packs-debug.json`) se acepta. B3 filtrará por derechos y fuentes registradas.
- **[Trade-off] `updateSourceOrder` en cada arranque.** → Un `UPDATE` por fuente. Su coste es despreciable frente a leer
  y calcular la huella de los documentos, que ya se hace.

## Migration Plan

`catalog.db` pasa de v1 a v2 por recreación (`fallbackToDestructiveMigration`, ADR-0030) y se vuelve a sembrar en el
primer arranque. No hay datos del usuario en `catalog.db`. No hay plan de vuelta atrás: Play no permite instalar una
versión anterior sobre una más nueva.
