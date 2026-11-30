## ADDED Requirements

### Requirement: Registro de paquetes

El catálogo MUST incluir un registro ordenado de paquetes, cada uno con id, bloques, `productId`, clave de nombre y
clave de descripción, todos no vacíos. Un registro de depuración, si existe, MUST añadirse detrás del principal. Un
registro ilegible MUST tratarse como vacío, sin error, y la base MUST cargarse igualmente.

#### Scenario: Un registro vacío deja solo la base

- **GIVEN** el registro de paquetes `[]` y los documentos de la base `pt-PT` y `es-ES`
- **WHEN** se consultan las frases de `pt-PT` con origen `es-ES`
- **THEN** se devuelven solo las frases de la base

#### Scenario: Un paquete del registro aporta sus frases

- **GIVEN** el registro con el paquete `p1` de bloque `1000`, documentos de la base `pt-PT` y `es-ES` con la frase
  `0000-a1-saludos-001` y documentos de `p1` en `pt-PT` y `es-ES` con la frase `1000-a1-saludos-001`
- **WHEN** se consultan las frases de `pt-PT` con origen `es-ES`
- **THEN** se devuelven `0000-a1-saludos-001` y `1000-a1-saludos-001`

#### Scenario: El registro de depuración se añade detrás del principal

- **GIVEN** el registro principal con el paquete `p1` y un registro de depuración con el paquete `d1`
- **WHEN** se carga el registro de paquetes
- **THEN** el registro contiene `p1` y después `d1`

#### Scenario: Sin registro de depuración solo cuenta el principal

- **GIVEN** el registro principal con el paquete `p1` y ningún registro de depuración
- **WHEN** se carga el registro de paquetes
- **THEN** el registro contiene solo `p1`

#### Scenario: Un registro malformado no impide cargar la base

- **GIVEN** un registro de paquetes cuyo contenido no es JSON válido y los documentos de la base `pt-PT` y `es-ES`
- **WHEN** se consultan las frases de `pt-PT` con origen `es-ES`
- **THEN** se devuelven las frases de la base, sin error

#### Scenario: Un paquete sin documento en un idioma no afecta a los demás

- **GIVEN** el registro con el paquete `p1`, documentos de la base `pt-PT` y `es-ES` y un documento de `p1` solo en
  `es-ES`
- **WHEN** se consultan las frases de `es-ES` con origen `pt-PT`
- **THEN** se devuelven las frases de la base, y la consulta de `pt-PT` con origen `es-ES` devuelve solo las frases de la
  base

#### Scenario: El registro empaquetado de la app está vacío

- **GIVEN** los assets de catálogo empaquetados con la app en la build de publicación
- **WHEN** se lee el registro de paquetes
- **THEN** es una lista vacía

### Requirement: Contrato del registro de paquetes

Un test de contrato MUST comprobar el registro de paquetes empaquetado y MUST fallar e indicar el paquete y el motivo si:
un bloque del registro no figura en el registro de bloques; un bloque pertenece a dos paquetes; un paquete usa el bloque
`0000` de la base; dos paquetes comparten id; dos paquetes comparten `productId`; el registro empaquetado no se puede
interpretar; o existe un directorio de documentos de paquete cuyo id no está en el registro.

#### Scenario: Un registro que no se puede interpretar incumple el contrato

- **GIVEN** un registro de paquetes cuyo contenido no es JSON válido
- **WHEN** se ejecuta el contrato del registro
- **THEN** la comprobación indica que el registro no se puede interpretar

#### Scenario: Un directorio de paquete sin registrar incumple el contrato

- **GIVEN** un registro con el paquete `p1` y directorios de documentos de paquete `p1` y `p9`
- **WHEN** se ejecuta el contrato del registro
- **THEN** la comprobación devuelve `p9` como paquete sin registrar

#### Scenario: Un registro correcto cumple el contrato

- **GIVEN** el registro de bloques `0000`, `1000` y `2000` y un registro con el paquete `p1` de bloque `1000` y el paquete
  `p2` de bloque `2000`, con `productId` distintos
- **WHEN** se ejecuta el contrato del registro
- **THEN** la comprobación no devuelve ninguna violación

#### Scenario: Un bloque sin registrar incumple el contrato

- **GIVEN** el registro de bloques `0000` y `1000` y un registro con el paquete `p1` de bloques `1000` y `1001`
- **WHEN** se ejecuta el contrato del registro
- **THEN** la comprobación devuelve `p1` con el bloque `1001` no registrado

#### Scenario: Un bloque en dos paquetes incumple el contrato

- **GIVEN** el registro de bloques `0000` y `1000` y un registro con los paquetes `p1` y `p2`, ambos con el bloque `1000`
- **WHEN** se ejecuta el contrato del registro
- **THEN** la comprobación devuelve el bloque `1000` como compartido por `p1` y `p2`

#### Scenario: Un paquete con el bloque de la base incumple el contrato

- **GIVEN** el registro de bloques `0000` y un registro con el paquete `p1` de bloque `0000`
- **WHEN** se ejecuta el contrato del registro
- **THEN** la comprobación devuelve `p1` con el bloque de la base

#### Scenario: Un id de paquete repetido incumple el contrato

- **GIVEN** el registro de bloques `0000`, `1000` y `2000` y un registro con dos paquetes de id `p1`, de bloques `1000` y
  `2000`
- **WHEN** se ejecuta el contrato del registro
- **THEN** la comprobación devuelve el id de paquete `p1` como repetido

#### Scenario: Un productId repetido incumple el contrato

- **GIVEN** el registro de bloques `0000`, `1000` y `2000` y un registro con los paquetes `p1` y `p2`, ambos con el
  `productId` `pack_one`
- **WHEN** se ejecuta el contrato del registro
- **THEN** la comprobación devuelve el `productId` `pack_one` como repetido

#### Scenario: El registro empaquetado cumple el contrato

- **GIVEN** el registro de paquetes empaquetado y el registro de bloques del repositorio
- **WHEN** se ejecuta el contrato del registro
- **THEN** la comprobación no devuelve ninguna violación

### Requirement: Cada documento contiene solo bloques de su fuente

Un test de contrato MUST comprobar que todas las frases de un documento de la base son del bloque `0000` y que todas las
frases de un documento de un paquete son de los bloques de ese paquete en el registro. MUST devolver los ids que no
cumplen la regla.

#### Scenario: Un documento de paquete con solo sus bloques cumple el contrato

- **GIVEN** el paquete `p1` de bloques `1000` y `1001` y un documento de `p1` con los ids `1000-a1-saludos-001` y
  `1001-a1-saludos-001`
- **WHEN** se ejecuta el contrato de bloques del documento
- **THEN** la comprobación no devuelve ningún id

#### Scenario: Un documento de paquete con un bloque ajeno incumple el contrato

- **GIVEN** el paquete `p1` de bloque `1000` y un documento de `p1` con los ids `1000-a1-saludos-001` y
  `2000-a1-saludos-001`
- **WHEN** se ejecuta el contrato de bloques del documento
- **THEN** la comprobación devuelve `2000-a1-saludos-001`

#### Scenario: Un documento de la base con un bloque de paquete incumple el contrato

- **GIVEN** un documento de la base con los ids `0000-a1-saludos-001` y `1000-a1-saludos-001`
- **WHEN** se ejecuta el contrato de bloques del documento
- **THEN** la comprobación devuelve `1000-a1-saludos-001`

#### Scenario: Los documentos empaquetados contienen solo bloques de su fuente

- **GIVEN** los documentos de frases empaquetados de todas las fuentes y el registro de paquetes empaquetado
- **WHEN** se ejecuta el contrato de bloques en cada documento
- **THEN** ninguna comprobación devuelve ids

### Requirement: Un documento de cada paquete por cada idioma de la base

Cada paquete del registro MUST tener exactamente un documento por cada idioma que tiene documento en la base, y ninguno
de un idioma sin documento en la base. Un test de contrato MUST fallar e indicar el paquete y los idiomas que le faltan o
le sobran.

#### Scenario: Un paquete con los idiomas de la base cumple el contrato

- **GIVEN** la base con documentos `pt-PT` y `es-ES` y el paquete `p1` con documentos `pt-PT` y `es-ES`
- **WHEN** se ejecuta el contrato de idiomas de los paquetes
- **THEN** la comprobación no devuelve ninguna diferencia

#### Scenario: Un paquete al que le falta un idioma incumple el contrato

- **GIVEN** la base con documentos `pt-PT` y `es-ES` y el paquete `p1` con documento solo en `pt-PT`
- **WHEN** se ejecuta el contrato de idiomas de los paquetes
- **THEN** la comprobación indica que a `p1` le falta `es-ES`

#### Scenario: Un paquete con un idioma de más incumple el contrato

- **GIVEN** la base con documento `pt-PT` y el paquete `p1` con documentos `pt-PT` e `it-IT`
- **WHEN** se ejecuta el contrato de idiomas de los paquetes
- **THEN** la comprobación indica que `p1` tiene `it-IT`, que no está en la base

#### Scenario: Los paquetes empaquetados tienen los idiomas de la base

- **GIVEN** el registro de paquetes empaquetado y los documentos empaquetados de todas las fuentes
- **WHEN** se ejecuta el contrato de idiomas de los paquetes
- **THEN** la comprobación no devuelve ninguna diferencia

### Requirement: Orden de catálogo entre documentos

Las frases de un idioma destino MUST devolverse en orden de catálogo: primero las de la base y después las de cada paquete
en el orden del registro. Dentro de cada documento MUST mantenerse el orden de su lista `phrases`. Si cambia el orden del
registro, el orden de catálogo MUST seguir al nuevo registro aunque no cambie ningún documento.

#### Scenario: La base va antes que los paquetes y los paquetes siguen el registro

- **GIVEN** el registro con los paquetes `p2` y `p1`, en ese orden, y en `pt-PT` y `es-ES` la base con las frases B1 y B2,
  `p1` con la frase P1 y `p2` con la frase Q1
- **WHEN** se consultan las frases de `pt-PT` con origen `es-ES`
- **THEN** el orden es B1, B2, Q1, P1

#### Scenario: Reordenar el registro reordena el catálogo sin volver a sembrar

- **GIVEN** una instalación ya sembrada con el registro `p1`, `p2` y sus documentos
- **WHEN** la app arranca con el registro `p2`, `p1` y los mismos documentos
- **THEN** las frases de `p2` van antes que las de `p1` y ningún documento se vuelve a sembrar

### Requirement: Bloque reservado para depuración

El registro de bloques MUST contener el bloque `9000` marcado como de depuración. Un test de contrato MUST fallar si un
bloque de depuración aparece en el registro de paquetes principal o en algún id de los documentos de frases de la build
de publicación.

#### Scenario: El registro de bloques reserva 9000 para depuración

- **GIVEN** el registro de bloques del repositorio
- **WHEN** se leen sus bloques de depuración
- **THEN** contiene `9000`

#### Scenario: Un paquete del registro principal con bloque de depuración incumple el contrato

- **GIVEN** el bloque de depuración `9000` y un registro principal con el paquete `d1` de bloque `9000`
- **WHEN** se ejecuta el contrato del bloque de depuración
- **THEN** la comprobación devuelve `d1`

#### Scenario: Un id de publicación con bloque de depuración incumple el contrato

- **GIVEN** el bloque de depuración `9000` y un documento de la base de publicación con el id `9000-a1-saludos-001`
- **WHEN** se ejecuta el contrato del bloque de depuración
- **THEN** la comprobación devuelve `9000-a1-saludos-001`

#### Scenario: El catálogo de publicación no usa bloques de depuración

- **GIVEN** el registro de paquetes principal y los documentos de frases de la build de publicación
- **WHEN** se ejecuta el contrato del bloque de depuración
- **THEN** la comprobación no devuelve nada

## MODIFIED Requirements

### Requirement: Existe una única instancia de `CatalogRepository` en el grafo de la aplicación

En el grafo de la aplicación, toda obtención de `CatalogRepository` MUST devolver la misma
instancia.

#### Scenario: Dos obtenciones del catálogo desde el grafo de producción devuelven la misma instancia

- **GIVEN** la aplicación con su grafo de Hilt de producción (`PersistenceModule`)
- **WHEN** se obtiene `CatalogRepository` dos veces
- **THEN** ambas referencias son la misma instancia

### Requirement: Idiomas destino disponibles

El sistema MUST ofrecer la lista de idiomas disponibles a partir de los documentos de frases de la base que se cargaron
correctamente. Esa misma lista MUST usarse para elegir el idioma destino y el idioma de origen. Un idioma cuyo
documento de la base falló al cargar MUST NOT aparecer en esa lista, aunque tenga documentos de paquetes válidos.

#### Scenario: Dos idiomas destino cargados correctamente están disponibles

- **GIVEN** los documentos de frases destino de la base `pt-PT` e `it-IT`, ambos válidos
- **WHEN** se consultan los idiomas destino disponibles
- **THEN** la lista contiene `pt-PT` e `it-IT`

#### Scenario: Un idioma destino con catálogo inválido no está disponible

- **GIVEN** el documento de frases destino de la base `pt-PT` válido y el documento de frases destino de la base `it-IT`
  con un error de validación
- **WHEN** se consultan los idiomas destino disponibles
- **THEN** la lista contiene solo `pt-PT`

#### Scenario: Un idioma que solo tiene documento de paquete no está disponible

- **GIVEN** el documento de la base `pt-PT` válido, el documento de la base `it-IT` con un error de validación y un
  documento válido `it-IT` del paquete `p1`
- **WHEN** se consultan los idiomas destino disponibles
- **THEN** la lista contiene solo `pt-PT`

### Requirement: Ids paralelos entre idiomas

Dentro de cada fuente (la base o un paquete), todos los documentos de frases empaquetados MUST contener exactamente el
mismo conjunto de ids. Un test de contrato sobre los assets empaquetados MUST fallar e indicar la fuente, el idioma y los
ids que faltan o sobran si algún documento no cumple esta regla. Los ids de una fuente MUST NOT compararse con los de otra.

#### Scenario: Documentos con los mismos ids cumplen el contrato

- **GIVEN** los documentos de frases `pt-PT` y `es-ES` de una fuente, ambos con los ids A, B y C
- **WHEN** se ejecuta el contrato de ids paralelos
- **THEN** el contrato pasa

#### Scenario: Un documento al que le falta un id incumple el contrato

- **GIVEN** el documento de frases `pt-PT` de una fuente con los ids A, B y C y el documento de frases `es-ES` de la misma
  fuente con los ids A y B
- **WHEN** se ejecuta el contrato de ids paralelos
- **THEN** el contrato falla e indica que a `es-ES` le falta el id C

#### Scenario: Un documento con un id de más incumple el contrato

- **GIVEN** el documento de frases `pt-PT` de una fuente con los ids A y B y el documento de frases `es-ES` de la misma
  fuente con los ids A, B y D
- **WHEN** se ejecuta el contrato de ids paralelos
- **THEN** el contrato falla e indica que `es-ES` tiene el id D que no está en `pt-PT`

#### Scenario: Cada fuente se compara solo consigo misma

- **GIVEN** la base con documentos `pt-PT` y `es-ES` con los ids A y B, y el paquete `p1` con documentos `pt-PT` y
  `es-ES` con el id P
- **WHEN** se ejecuta el contrato de ids paralelos de cada fuente
- **THEN** el contrato pasa en la base y en `p1`

### Requirement: Formato del catálogo de frases

El catálogo MUST almacenarse como documentos JSON de frases empaquetados con la app, uno por cada (fuente, idioma),
donde una fuente es la base o un paquete del registro. La raíz de cada documento MUST contener `schemaVersion` con
valor `1`, `targetLocale` como etiqueta BCP-47 del idioma del documento, y `phrases` como lista en orden de catálogo.
No hay documentos de traducción: el texto de origen de un idioma es el `target` de su propio documento. Documentos de
idiomas o fuentes distintos MUST poder convivir sin que uno afecte la carga de otro.

#### Scenario: Versión del esquema

- **GIVEN** el catálogo empaquetado con `schemaVersion` igual a 1
- **WHEN** se carga el catálogo
- **THEN** se acepta sin error

#### Scenario: Esquema desconocido se rechaza

- **GIVEN** un documento de frases con `schemaVersion` igual a 2
- **WHEN** se carga el catálogo
- **THEN** la carga de ese documento falla con un error que indica la versión no soportada

#### Scenario: Dos idiomas destino conviven de forma independiente

- **GIVEN** un documento de frases destino `pt-PT` válido y un documento de frases destino `en-GB`
  con un error de validación
- **WHEN** se cargan ambos
- **THEN** el catálogo `pt-PT` se carga correctamente y el error de `en-GB` no afecta a su carga

#### Scenario: Un documento de paquete inválido no afecta a la base

- **GIVEN** los documentos de la base `pt-PT` y `es-ES` válidos y un documento `pt-PT` del paquete `p1` con un error de
  validación
- **WHEN** se consultan las frases de `pt-PT` con origen `es-ES`
- **THEN** se devuelven las frases de la base

#### Scenario: El catálogo empaquetado no contiene documentos de traducción

- **GIVEN** los assets de catálogo empaquetados con la app
- **WHEN** se enumeran sus documentos de frases de todas las fuentes
- **THEN** todos son documentos de frases y ninguno tiene `sourceLocale` en la raíz

### Requirement: Permanencia de los ids por idioma

Un `id` de frase destino MUST NOT reutilizarse para otra frase ni borrarse en una versión
posterior de la app, **dentro de la misma fuente y el mismo idioma destino**. Las frases destino nuevas MUST añadirse
al final de la lista `phrases` de su documento. La permanencia de ids de un (fuente, idioma) MUST verificarse con su
propio fichero de ids publicados, de forma independiente de la de cualquier otro (fuente, idioma).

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

### Requirement: Portugués europeo como única variante de portugués

Cada fuente del catálogo empaquetado MUST contener un único documento de portugués, con `targetLocale` igual a `pt-PT`.
El catálogo empaquetado MUST NOT contener ningún documento con `targetLocale` igual a `pt-BR` en ninguna fuente.

#### Scenario: El catálogo empaquetado solo tiene portugués europeo

- **GIVEN** los assets de catálogo empaquetados con la app
- **WHEN** se enumeran los `targetLocale` de los documentos de cada fuente
- **THEN** en cada fuente `pt-PT` aparece una vez y `pt-BR` no aparece

### Requirement: Persistencia y resembrado del catálogo en Room

El contenido de catálogo validado MUST persistirse en tablas de consulta locales, sembradas desde los documentos de
frases empaquetados. Cada documento, identificado por su (fuente, idioma), MUST sembrarse de forma independiente y volver
a sembrarse cuando cambie su contenido, aunque no cambie `schemaVersion`. Los documentos de un paquete MUST sembrarse
tenga o no el usuario el derecho de ese paquete. El sembrado MUST NOT modificar el progreso de ningún idioma destino ni
las frases sembradas de otro (fuente, idioma).

#### Scenario: Primer arranque siembra el catálogo

- **GIVEN** una instalación nueva sin catálogo sembrado y los documentos de frases de `pt-PT`, `it-IT` y `es-ES`
- **WHEN** la app arranca
- **THEN** las frases de los tres idiomas quedan disponibles para consulta, cada una con el texto de origen de
  cualquiera de los otros dos

#### Scenario: Una frase añadida llega a una instalación ya sembrada

- **GIVEN** los idiomas `pt-PT` y `es-ES` ya sembrados con una frase cada uno
- **WHEN** la app arranca con documentos de ambos idiomas que añaden una segunda frase al final y mantienen
  `schemaVersion` igual a `1`
- **THEN** la consulta de `pt-PT` con origen `es-ES` devuelve las dos frases, en el orden del documento

#### Scenario: Un texto corregido sustituye al anterior sin afectar a otros idiomas

- **GIVEN** los idiomas `pt-PT`, `it-IT` y `es-ES` ya sembrados
- **WHEN** la app arranca con un documento de `pt-PT` que cambia el texto de una frase, y los otros documentos iguales
- **THEN** `pt-PT` devuelve el texto corregido e `it-IT` conserva sus frases sin volver a sembrarse

#### Scenario: Sin cambio de contenido no se vuelve a sembrar

- **GIVEN** un idioma ya sembrado cuyo documento de frases es idéntico al del último arranque
- **WHEN** la app arranca
- **THEN** ese documento no se vuelve a sembrar

#### Scenario: Un documento nuevo inválido conserva lo sembrado

- **GIVEN** un idioma ya sembrado
- **WHEN** la app arranca con un documento de ese idioma cuyo contenido cambió y no supera la validación
- **THEN** las frases sembradas de ese idioma siguen disponibles sin cambios

#### Scenario: Resembrar un idioma no cambia el progreso guardado

- **GIVEN** `pt-PT` ya sembrado con la frase `0000-a1-saludos-001` y progreso guardado para ella con nivel 2 y 1
  acierto
- **WHEN** la app arranca con un documento de `pt-PT` que añade una segunda frase al final
- **THEN** el progreso guardado de `0000-a1-saludos-001` sigue con nivel 2 y 1 acierto

#### Scenario: Cambiar un paquete no vuelve a sembrar la base

- **GIVEN** la base y el paquete `p1` ya sembrados en `pt-PT` y `es-ES`
- **WHEN** la app arranca con el documento `pt-PT` de `p1` cambiado y los demás documentos iguales
- **THEN** (`p1`, `pt-PT`) devuelve su contenido nuevo y ni la base ni (`p1`, `es-ES`) se vuelven a sembrar

#### Scenario: Cambiar la base no vuelve a sembrar los paquetes

- **GIVEN** la base y el paquete `p1` ya sembrados en `pt-PT`
- **WHEN** la app arranca con el documento `pt-PT` de la base cambiado y el de `p1` igual
- **THEN** la base `pt-PT` devuelve su contenido nuevo y (`p1`, `pt-PT`) no se vuelve a sembrar ni pierde sus frases

#### Scenario: Un paquete sin derecho se siembra

- **GIVEN** una instalación nueva sin ningún paquete desbloqueado, el registro con el paquete `p1` y documentos de `p1`
  en `pt-PT` y `es-ES`
- **WHEN** la app arranca
- **THEN** las frases de `p1` quedan sembradas en `pt-PT` y `es-ES`

### Requirement: Formato de los ids

Cada `id` de frase destino MUST tener la forma `<bloque>-<nivel>-<tema>-<nnn>`: un bloque de 4 dígitos, un nivel
CEFR en minúsculas (`a1`, `a2`, `b1`, `b2` o `c1`), un tema de letras minúsculas con palabras separadas por `_`, y
un número de 3 dígitos entre `001` y `999`. El bloque MUST figurar en el registro de bloques y el tema MUST figurar
en la lista cerrada de temas. El test de contrato MUST comprobarlo en todos los documentos de frases empaquetados de
todas las fuentes.

#### Scenario: Un id con formato válido cumple el contrato

- **GIVEN** el registro de bloques `0000`, la lista de temas `saludos` y un documento con el id `0000-a1-saludos-001`
- **WHEN** se ejecuta el test de contrato del formato
- **THEN** la comprobación no devuelve ningún id

#### Scenario: Un id sin bloque incumple el contrato

- **GIVEN** el registro de bloques `0000`, la lista de temas `saludos` y un documento con el id `a1-saludos-001`
- **WHEN** se ejecuta el test de contrato del formato
- **THEN** la comprobación devuelve `a1-saludos-001` como id con formato inválido

#### Scenario: Un id con número 000 incumple el contrato

- **GIVEN** el registro de bloques `0000`, la lista de temas `saludos` y un documento con el id `0000-a1-saludos-000`
- **WHEN** se ejecuta el test de contrato del formato
- **THEN** la comprobación devuelve `0000-a1-saludos-000` como id con formato inválido

#### Scenario: Un bloque fuera del registro incumple el contrato

- **GIVEN** el registro de bloques `0000`, la lista de temas `saludos` y un documento con el id `1000-a1-saludos-001`
- **WHEN** se ejecuta el test de contrato del formato
- **THEN** la comprobación devuelve `1000-a1-saludos-001` como id con bloque no registrado

#### Scenario: Un tema fuera de la lista incumple el contrato

- **GIVEN** el registro de bloques `0000`, la lista de temas `saludos` y un documento con el id `0000-a1-viajes-001`
- **WHEN** se ejecuta el test de contrato del formato
- **THEN** la comprobación devuelve `0000-a1-viajes-001` como id con tema no registrado

#### Scenario: Los documentos empaquetados cumplen el formato

- **GIVEN** los documentos de frases empaquetados de todas las fuentes y los 7 idiomas, el registro de bloques y la
  lista de temas del repositorio
- **WHEN** se ejecuta el test de contrato del formato en cada documento
- **THEN** ninguna comprobación devuelve ids

### Requirement: Nivel y tema del id en las frases no publicadas

En una frase destino cuyo `id` no figura en el fichero de ids publicados de su (fuente, idioma), el nivel y el tema del
`id` MUST coincidir con sus campos `level` y `topic`. En una frase publicada, el `id` MUST NOT cambiar aunque cambien
`level` o `topic`: el nivel y el tema del id indican dónde nació la frase, y no se comprueban.

#### Scenario: Una frase nueva cuyo nivel no coincide con su id incumple el contrato

- **GIVEN** un documento con la frase `0000-a1-saludos-003`, de nivel A2 y tema `saludos`, que no está en los ids
  publicados
- **WHEN** se ejecuta el test de contrato de la etiqueta de nacimiento
- **THEN** la comprobación devuelve `0000-a1-saludos-003`

#### Scenario: Una frase nueva cuyo tema no coincide con su id incumple el contrato

- **GIVEN** un documento con la frase `0000-a1-saludos-003`, de nivel A1 y tema `comida`, que no está en los ids
  publicados
- **WHEN** se ejecuta el test de contrato de la etiqueta de nacimiento
- **THEN** la comprobación devuelve `0000-a1-saludos-003`

#### Scenario: Una frase publicada reclasificada conserva su id

- **GIVEN** un documento con la frase `0000-a1-saludos-001`, de nivel A2 y tema `comida`, que está en los ids
  publicados
- **WHEN** se ejecuta el test de contrato de la etiqueta de nacimiento
- **THEN** la comprobación no devuelve ningún id

#### Scenario: Las frases empaquetadas no publicadas coinciden con su id

- **GIVEN** los documentos de frases empaquetados de todas las fuentes y los 7 idiomas, y sus ficheros de ids publicados
- **WHEN** se ejecuta el test de contrato de la etiqueta de nacimiento en cada documento
- **THEN** ninguna comprobación devuelve ids
