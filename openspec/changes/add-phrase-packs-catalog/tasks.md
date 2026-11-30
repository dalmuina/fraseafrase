# Tasks: add-phrase-packs-catalog

- Spec: `specs/phrase-catalog/spec.md` (PC). Diseño: `design.md` (D1–D9).
- Todo en `:core:data`, paquete `com.dalmuina.fraseafrase.core.data.catalog`, salvo el grupo 8.
- `:core:domain` no cambia.

## 1. Registro de paquetes (`:core:data`, `src/main`)

- [x] 1.1 Test rojo en `PackRegistryJsonTest.kt`: `parse`
  - devuelve las entradas de un registro con dos paquetes, en orden;
  - devuelve una lista vacía con `[]`, con JSON inválido o con una entrada a la que le falta un campo obligatorio o lo
    tiene vacío.

  Prepara (parte de parseo) PC "Un registro vacío deja solo la base" y "Un registro malformado no impide cargar la base",
  que se verifican de extremo a extremo en 4.1. Verifica: falla porque no existe `PackRegistryJson`.
- [x] 1.2 Implementar `PackRegistryEntry` y `PackRegistryJson.parse` (D2), sin excepciones. Verifica: 1.1 en verde.
- [x] 1.3 Test rojo: `merge(main, debug)` devuelve las entradas del principal y después las de depuración, y con
  `debug = null` solo las del principal. Escenarios: PC "El registro de depuración se añade detrás del principal" y "Sin
  registro de depuración solo cuenta el principal". Verifica: falla porque no existe `merge`.
- [x] 1.4 Implementar `PackRegistryJson.merge` (D2). Verifica: `./gradlew :core:data:check` en verde.

## 2. `catalog.db` v2: fuente y orden (`:core:data`)

- [x] 2.1 Test rojo en `CatalogDaoTest.kt` y `CatalogDatabaseTest.kt` (D3). Casos:
  - `deletePhrasesFor(catalogSource, locale)` borra solo esa fuente y conserva otra fuente del mismo idioma.
  - `phrasesFor` ordena por `catalog_source_order` y `position`.
  - `phrasesFor` sigue devolviendo como origen el `target` del otro idioma, no la fuente de catálogo.
  - `targetLocales()` devuelve solo idiomas con filas de `base`.
  - La huella de (`base`, `pt-PT`) y la de (`p1`, `pt-PT`) son independientes.
  - `updateSourceOrder` cambia el orden de todas las filas de una fuente.

  Adapta los tests existentes a las nuevas columnas. Verifica: no compila o falla porque faltan columnas o métodos.
- [x] 2.2 Implementar `catalog_source`/`catalog_source_order` (D3, prefijo `catalog_` para no chocar con el alias `source`), el
  índice, la PK (`catalog_source`, `target_locale`) de `catalog_seed_version`, los
  métodos del DAO y `version = 2`, y exportar `core/data/schemas/.../CatalogDatabase/2.json`. En `RoomCatalogDataSource`,
  solo el cambio mínimo para compilar: todos los documentos como `base`, orden 0. Verifica: 2.1 en verde y
  `./gradlew :core:data:check` en verde.

## 3. Lectura de los documentos empaquetados (`:core:data`, `src/main`)

- [x] 3.1 Test rojo en `PackagedCatalogDocumentsTest.kt`, con `list`/`read` en memoria (D5). Casos:
  - La base sale de `catalog/phrases-*.json` con `catalogSource = "base"` y orden 0, sin incluir `packs.json`.
  - Los documentos de cada paquete del registro combinado salen con su id y orden `i + 1`.
  - Un directorio sin registrar se ignora.
  - Sin `packs-debug.json` solo cuenta el principal.
  - Un `packs.json` malformado deja solo la base.

  Prepara (parte de lectura) PC "Un registro malformado no impide cargar la base", que se verifica de extremo a extremo
  en 4.1. Verifica: falla porque no existe la clase.
- [x] 3.2 Implementar `CatalogDocument` y `PackagedCatalogDocuments` (D5). Cambiar la dependencia interna de
  `RoomCatalogDataSource` a `() -> List<CatalogDocument>` y conectar el `@Inject constructor` con `context.assets`. Verifica:
  3.1 en verde y `./gradlew :core:data:check` en verde.

## 4. Siembra por documento (`:core:data`, `RoomCatalogDataSource`)

- [x] 4.1 Test rojo en `RoomCatalogDataSourceTest.kt`, sin ningún fake de derechos. Escenarios PC:
  - "Cambiar un paquete no vuelve a sembrar la base"
  - "Cambiar la base no vuelve a sembrar los paquetes"
  - "Un paquete sin derecho se siembra"
  - "Un documento de paquete inválido no afecta a la base"
  - "Un paquete del registro aporta sus frases"
  - "Un paquete sin documento en un idioma no afecta a los demás": base `pt-PT`/`es-ES` y `p1` solo en `es-ES`; se
    comprueban las dos consultas.
  - "Un registro vacío deja solo la base" y "Un registro malformado no impide cargar la base", de extremo a extremo:
    `RoomCatalogDataSource` con `catalogDocuments = { PackagedCatalogDocuments(list, read).load() }` y `list`/`read` en
    memoria; con `packs.json` = `[]` y con un `packs.json` que no es JSON, `phrases(pt-PT, es-ES)` devuelve solo la base.

  Verifica: falla porque la siembra aún es por idioma (borra la otra fuente o no la distingue).
- [x] 4.2 Implementar `seedDocument` por (`catalogSource`, `targetLocale`) con la huella y el borrado por documento (D5).
  Verifica: 4.1 en verde y los escenarios de "Persistencia y resembrado del catálogo en Room" que ya existían siguen en
  verde.
- [x] 4.3 Test rojo. Escenarios PC:
  - "La base va antes que los paquetes y los paquetes siguen el registro"
  - "Reordenar el registro reordena el catálogo sin volver a sembrar"
  - "Un idioma que solo tiene documento de paquete no está disponible"

  Verifica: falla en el reordenado (sin `updateSourceOrder`) o en los idiomas disponibles.
- [x] 4.4 Implementar `updateSourceOrder` en cada arranque (D4) y los idiomas disponibles desde la base (D3). Verifica:
  `./gradlew :core:data:check` en verde.

## 5. Contratos puros (`:core:data`, source set de test)

- [x] 5.1 Test rojo en `CatalogContractTest.kt` (D6): `BlockRegistry.parse` separa `blocks` (incluye los de depuración) y
  `debugBlocks` en líneas `0000` y `9000 debug`. Escenario: PC "El registro de bloques reserva 9000 para depuración" (parte
  de parseo). Verifica: falla porque no existe `BlockRegistry`.
- [x] 5.2 Implementar `BlockRegistry` y hacer que `RealCatalogContractTest` lea `blocks.txt` con
  `BlockRegistry.parse(...).blocks`. Verifica: 5.1 en verde y `RealCatalogContractTest` sigue en verde.
- [x] 5.3 Test rojo de `registryViolations`, `unregisteredPackDirs` e `isUnreadableRegistry` (D7). Cubre todos los
  escenarios de PC "Contrato del registro de paquetes" salvo "El registro empaquetado cumple el contrato". Verifica: falla
  porque no existen las funciones.
- [x] 5.4 Implementar las tres funciones en `CatalogContract`. Verifica: 5.3 en verde.
- [x] 5.5 Test rojo de `foreignBlockIds`, `packLocaleMismatches` y `debugBlockViolations` (D7), con los escenarios de
  muestra de estos requisitos PC:
  - "Cada documento contiene solo bloques de su fuente"
  - "Un documento de cada paquete por cada idioma de la base"
  - "Bloque reservado para depuración"

  También "Cada fuente se compara solo consigo misma" con `parallelIdMismatches` por fuente. Verifica: falla porque no
  existen las funciones.
- [x] 5.6 Implementar las tres funciones. Verifica: `./gradlew :core:data:check` en verde.

## 6. Contenido (sesión principal, sin TDD)

- [x] 6.1 Crear `core/data/src/main/assets/catalog/packs.json` con `[]` (D1) y añadir la línea `9000 debug` a
  `core/data/src/test/resources/catalog/blocks.txt` (D6). Verifica: `./gradlew :core:data:check` en verde.
- [x] 6.2 Crear el catálogo de muestra `core/data/src/test/resources/catalog-fixture/catalog/` (D8):
  - base `phrases-pt-PT.json` y `phrases-es-ES.json`, con el id `0000-a1-saludos-001`;
  - `packs.json` con el paquete `fixture` (bloque `9000`);
  - `packs/fixture/phrases-pt-PT.json` y `packs/fixture/phrases-es-ES.json`, con el id `9000-a1-saludos-001`.

  Verifica: los ficheros existen y son JSON válido (`jq . <fichero>`).

## 7. Contratos sobre los árboles de catálogo (`:core:data`, source set de test)

- [x] 7.1 Test rojo en `FixtureCatalogContractTest.kt` (D8): el árbol de muestra cumple los contratos de PC sobre:
  - ids paralelos por fuente, formato, etiqueta de nacimiento y portugués único por fuente;
  - registro, bloques por documento e idiomas de los paquetes.

  `debugBlockViolations` devuelve `fixture` y `9000-a1-saludos-001`. Además, escenarios PC de "Permanencia de los ids por
  idioma":
  - "Un paquete sin ids publicados no bloquea su primera carga": en el árbol de muestra, los ids publicados de
    (`fixture`, `pt-PT`), sin fichero, son vacíos y el contrato pasa.
  - "Retirar un id de un paquete no afecta al contrato de la base": con ids publicados en memoria por (fuente, idioma), la
    base `pt-PT` intacta no devuelve nada y (`p1`, `pt-PT`), con un id publicado que ya no está, devuelve ese id.

  Verifica: falla porque no existe `CatalogTree`.
- [x] 7.2 Implementar `CatalogTree.load(assetsRoot)` y los ficheros publicados por (fuente, idioma), donde un fichero de
  paquete ausente cuenta como vacío (D8). Verifica: 7.1 en verde.
- [x] 7.3 Hacer que `RealCatalogContractTest` recorra (fuente, idioma) con `CatalogTree` sobre `src/main/assets`.
  - Añade los contratos de registro, bloques por documento, idiomas de paquetes y bloque de depuración.
  - Añade el registro empaquetado vacío.
  - Sustituye los siete tests "with no released ids yet" por uno parametrizado por (fuente, idioma).

  Escenarios PC:
  - "El registro empaquetado de la app está vacío"
  - "El registro empaquetado cumple el contrato"
  - "Los documentos empaquetados contienen solo bloques de su fuente"
  - "Los paquetes empaquetados tienen los idiomas de la base"
  - "El catálogo de publicación no usa bloques de depuración"
  - "Los documentos empaquetados cumplen el formato"
  - "Las frases empaquetadas no publicadas coinciden con su id"
  - "El catálogo empaquetado solo tiene portugués europeo"
  - "El catálogo empaquetado no contiene documentos de traducción"
  - "El registro de bloques reserva 9000 para depuración": `BlockRegistry.parse(blocks.txt).debugBlocks` contiene `9000`.

  Es un contrato sobre el catálogo real: no hay fase roja, porque el catálogo ya cumple; las dos direcciones las prueba
  7.1 sobre el árbol de muestra. Verifica: `./gradlew :core:data:check` en verde, con el mismo número de casos de contrato de la base o más.

## 8. Documentación (sesión principal, sin TDD)

- [ ] 8.1 Actualizar `docs/plan-mvp.md`:
  - "temática por decidir" en las líneas de alcance de los paquetes;
  - B2 sin muestras (D10 pasa a B5);
  - la línea "Siguiente" al día (A6 y A8 ya hechos).

  Verifica: revisión del diff.

## 9. Verificación final (sesión principal)

- [ ] 9.1 Ejecutar `./gradlew check` (tests, ktlint, detekt y lint) y `./gradlew koverVerify`. Verifica: los dos en verde.

## Workflow follow-up

- Code review, `/opsx:verify` y `/opsx:archive` en la rama `1.0.0/add-phrase-packs-catalog`; el commit de archive abre la PR.
