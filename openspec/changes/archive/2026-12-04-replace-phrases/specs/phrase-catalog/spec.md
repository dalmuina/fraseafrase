## MODIFIED Requirements

### Requirement: Permanencia de los ids por idioma

Un `id` de frase destino MUST NOT borrarse en una versión posterior de la app, **dentro de la misma fuente y el mismo
idioma destino**. Un `id` MUST NOT reutilizarse para otra frase, salvo por sustitución: el `id` conserva su posición en
la lista y su `revision` sube (requisito "Revisión de cada frase"). Corregir el texto de una frase sin cambiar su sentido
MUST NOT cambiar su `revision`. Las frases destino nuevas MUST añadirse al final de la lista `phrases` de su documento.
La permanencia de ids de un (fuente, idioma) MUST verificarse con su propio fichero de ids publicados, de forma
independiente de la de cualquier otro (fuente, idioma).

#### Scenario: Alta de frase nueva al final

- **GIVEN** un documento de frases destino de la versión anterior con las frases A y B
- **WHEN** una versión posterior añade la frase C
- **THEN** la lista queda A, B, C y los ids de A y B no cambian

#### Scenario: Ids publicados siguen presentes y en el mismo orden

- **GIVEN** un fichero de referencia versionado con los ids publicados en versiones anteriores, en
  orden: A, B
- **WHEN** se carga el catálogo actual, que contiene A, B, C
- **THEN** los ids publicados son un prefijo de la lista actual y ningún id publicado falta

#### Scenario: Catálogo que quita un id publicado devuelve el id retirado

- **GIVEN** el fichero de referencia con los ids A, B y un catálogo actual que solo contiene A
- **WHEN** se ejecuta el test de contrato
- **THEN** la comprobación de contrato devuelve el id B como retirado

#### Scenario: Un idioma destino nuevo sin ids publicados no bloquea su primera carga

- **GIVEN** un idioma destino `it-IT` que no tiene ningún id publicado todavía
- **WHEN** se ejecuta el test de contrato para `it-IT`
- **THEN** la comprobación de contrato pasa sin exigir ningún id previo

#### Scenario: Retirar un id de un idioma destino no afecta al contrato de otro

- **GIVEN** `pt-PT` con sus ids publicados intactos y `it-IT` que retira uno de los suyos
- **WHEN** se ejecuta el test de contrato de cada idioma destino
- **THEN** el contrato de `pt-PT` pasa y el de `it-IT` devuelve el id retirado, sin que uno influya
  en el otro

#### Scenario: Un paquete sin ids publicados no bloquea su primera carga

- **GIVEN** el paquete `p1` con un documento `pt-PT` y sin fichero de ids publicados para (`p1`, `pt-PT`)
- **WHEN** se ejecuta el test de contrato para (`p1`, `pt-PT`)
- **THEN** la comprobación de contrato pasa sin exigir ningún id previo

#### Scenario: Retirar un id de un paquete no afecta al contrato de la base

- **GIVEN** la base `pt-PT` con sus ids publicados intactos y el paquete `p1` en `pt-PT` que retira un id publicado
- **WHEN** se ejecuta el test de contrato de cada (fuente, idioma)
- **THEN** el contrato de la base pasa y el de (`p1`, `pt-PT`) devuelve el id retirado

#### Scenario: Sustituir una frase publicada conserva su id y su posición

- **GIVEN** el fichero de referencia con los ids A, B y un catálogo actual en el que B tiene otro texto y `revision`
  igual a 2
- **WHEN** se ejecuta el test de contrato
- **THEN** la comprobación de contrato pasa: A y B siguen presentes y en el mismo orden

## ADDED Requirements

### Requirement: Revisión de cada frase

Cada frase destino MAY declarar `revision`, un entero mayor o igual que 1. Una frase sin `revision` MUST tener
revisión 1. Añadir el campo MUST NOT exigir cambiar `schemaVersion`. Una `revision` menor que 1 MUST rechazar la carga de
ese documento e indicar la frase afectada; una `revision` que no sea un número entero MUST rechazar la carga de ese
documento. Cada frase devuelta por el catálogo MUST incluir su revisión, también tras sembrarse en las tablas locales.

#### Scenario: Frase sin revisión tiene revisión 1

- **GIVEN** un documento de frases con `schemaVersion` igual a 1 y una frase sin el campo `revision`
- **WHEN** se carga el catálogo
- **THEN** la frase se devuelve con revisión 1

#### Scenario: La revisión declarada llega a la frase

- **GIVEN** un documento de frases con `schemaVersion` igual a 1 y una frase con `revision` igual a 3
- **WHEN** se carga el catálogo y se consulta desde las tablas locales
- **THEN** la frase se devuelve con revisión 3

#### Scenario: Revisión cero rechaza la carga

- **GIVEN** una frase destino con `revision` igual a 0
- **WHEN** se carga el catálogo
- **THEN** la carga de ese documento falla e indica la frase afectada

#### Scenario: Revisión no entera rechaza la carga

- **GIVEN** una frase destino con `revision` igual a `"2"` (un texto)
- **WHEN** se carga el catálogo
- **THEN** la carga de ese documento falla

#### Scenario: Una revisión nueva vuelve a sembrar el documento

- **GIVEN** el idioma `pt-PT` ya sembrado con la frase B en revisión 1
- **WHEN** la app arranca con un documento de `pt-PT` en el que B tiene `revision` igual a 2
- **THEN** la consulta de `pt-PT` devuelve B con revisión 2

### Requirement: Revisión igual en todos los idiomas de una fuente

Dentro de cada fuente (la base o un paquete), un mismo `id` MUST tener la misma revisión en todos los documentos de
frases empaquetados. Un test de contrato MUST comprobarlo en el catálogo de publicación y en el de depuración, y MUST
fallar indicando la fuente, el `id` y la revisión de cada idioma cuando no coincidan. Una frase sin `revision` cuenta
como revisión 1.

#### Scenario: Revisiones iguales pasan el contrato

- **GIVEN** la base con el id B en revisión 2 en sus 7 documentos de frases
- **WHEN** se ejecuta el test de contrato de revisiones
- **THEN** el contrato pasa

#### Scenario: Una revisión distinta en un idioma falla el contrato

- **GIVEN** la base con el id B en revisión 2 en `pt-PT` y en revisión 1 en los otros 6 documentos
- **WHEN** se ejecuta el test de contrato de revisiones
- **THEN** el contrato falla e indica la base, el id B y la revisión de cada idioma

#### Scenario: Revisión ausente equivale a revisión 1

- **GIVEN** un paquete con el id P sin `revision` en `pt-PT` y con `revision` igual a 1 en los demás documentos
- **WHEN** se ejecuta el test de contrato de revisiones
- **THEN** el contrato pasa
