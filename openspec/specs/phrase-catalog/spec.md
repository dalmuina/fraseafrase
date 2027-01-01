# phrase-catalog Specification

## Purpose

Define el contenido del catálogo de frases precargado en la app: su formato, sus locales BCP-47, los campos obligatorios de cada frase y las reglas de ampliación (ids permanentes, sin reutilización ni borrado, alta al final), según ADR-0003 y ADR-0013. El catálogo es inmutable en tiempo de ejecución y solo cambia con una nueva versión de la app.

## Requirements

### Requirement: Versión del esquema ausente

Un documento de frases sin `schemaVersion` MUST rechazar la carga de ese documento.

#### Scenario: Sin schemaVersion rechaza la carga

- **GIVEN** un documento de frases destino sin el campo `schemaVersion`
- **WHEN** se carga el catálogo
- **THEN** la carga de ese documento falla con un error de versión ausente

### Requirement: Documento malformado

Si el contenido de un documento de catálogo no es un documento JSON válido, la carga de ese
documento MUST fallar con `MalformedDocument`. Este error es distinto de `AssetUnreadable`: el
asset se leyó, pero su contenido no se puede interpretar.

#### Scenario: Texto que no es JSON rechaza la carga

- **GIVEN** un documento de frases destino cuyo contenido no es JSON válido
- **WHEN** se carga el catálogo
- **THEN** la carga de ese documento falla con `MalformedDocument` y no se devuelve ninguna frase
  de él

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

### Requirement: Texto de origen desde el documento de frases del idioma de origen

Para un idioma destino y un idioma de origen distintos, el texto de origen de cada frase MUST ser el `target` de
la frase con el mismo `id` en el documento de frases del idioma de origen. El nivel CEFR, el tema y el texto
destino MUST salir del documento del idioma destino. Cualquier idioma disponible MUST poder usarse como origen
de cualquier otro idioma disponible.

#### Scenario: El origen sale del texto destino del otro idioma

- **GIVEN** un documento de frases `pt-PT` con la frase `0000-a1-saludos-001` de texto "Bom dia" y nivel A1, y un
  documento de frases `es-ES` con la frase `0000-a1-saludos-001` de texto "Buenos días" y nivel A2
- **WHEN** se consultan las frases de `pt-PT` con origen `es-ES`
- **THEN** la frase `0000-a1-saludos-001` tiene texto destino "Bom dia", texto de origen "Buenos días", nivel A1,
  `targetLocale` `pt-PT` y `sourceLocale` `es-ES`

#### Scenario: Un par sin fichero propio está disponible

- **GIVEN** documentos de frases `fr-FR` y `de-DE` válidos con los mismos ids
- **WHEN** se consultan las frases de `de-DE` con origen `fr-FR`
- **THEN** se devuelven todas las frases de `de-DE`, cada una con el texto `fr-FR` de su mismo id como origen

#### Scenario: Un idioma de origen con documento inválido no devuelve frases

- **GIVEN** un documento de frases `pt-PT` válido y un documento de frases `it-IT` con un error de validación
- **WHEN** se consultan las frases de `pt-PT` con origen `it-IT`
- **THEN** la consulta devuelve una lista vacía de frases

### Requirement: Idioma de origen según el dispositivo

El idioma de origen MUST ser único para toda la app y MUST NOT elegirse ni guardarse. MUST resolverse con la lista
ordenada de idiomas del dispositivo: para cada idioma, en orden, el disponible idéntico y, si no, uno disponible con
el mismo idioma base (el primero por orden alfabético de etiqueta). Gana el primero que case; si ninguno, el idioma
de origen por defecto de la app, hoy `en-GB`, que MUST NOT fijarse en el dominio. Resolverlo MUST NOT lanzar error.

#### Scenario: El idioma del dispositivo está disponible

- **GIVEN** `pt-PT`, `fr-FR` y `es-ES` disponibles y un dispositivo con la lista de idiomas `[fr-FR]`
- **WHEN** se resuelve el idioma de origen
- **THEN** el idioma de origen es `fr-FR`

#### Scenario: El idioma del dispositivo no está disponible

- **GIVEN** `pt-PT` y `es-ES` disponibles, `es-ES` como idioma de origen por defecto y un dispositivo con la lista
  de idiomas `[ja-JP]`
- **WHEN** se resuelve el idioma de origen
- **THEN** el idioma de origen es `es-ES`

#### Scenario: Otra región del mismo idioma usa el idioma disponible

- **GIVEN** `pt-PT`, `en-GB` y `es-ES` disponibles, `es-ES` como idioma de origen por defecto y un dispositivo con
  la lista de idiomas `[en-US]`
- **WHEN** se resuelve el idioma de origen
- **THEN** el idioma de origen es `en-GB`

#### Scenario: Español de otra región usa es-ES

- **GIVEN** `pt-PT`, `en-GB` y `es-ES` disponibles y un dispositivo con la lista de idiomas `[es-MX]`
- **WHEN** se resuelve el idioma de origen
- **THEN** el idioma de origen es `es-ES`

#### Scenario: Portugués de Brasil usa pt-PT

- **GIVEN** `pt-PT`, `en-GB` y `es-ES` disponibles, sin `pt-BR`, y un dispositivo con la lista de idiomas `[pt-BR]`
- **WHEN** se resuelve el idioma de origen
- **THEN** el idioma de origen es `pt-PT`

#### Scenario: Un idioma sin región usa la variante disponible

- **GIVEN** `pt-PT`, `en-GB` y `es-ES` disponibles y un dispositivo con la lista de idiomas `[en]`
- **WHEN** se resuelve el idioma de origen
- **THEN** el idioma de origen es `en-GB`

#### Scenario: La coincidencia exacta gana a la del mismo idioma

- **GIVEN** `pt-PT`, `pt-BR` y `es-ES` disponibles y un dispositivo con la lista de idiomas `[pt-PT]`
- **WHEN** se resuelve el idioma de origen
- **THEN** el idioma de origen es `pt-PT`

#### Scenario: Varias variantes del mismo idioma se desempatan por orden alfabético

- **GIVEN** `pt-PT`, `pt-BR` y `es-ES` disponibles, en ese orden, y un dispositivo con la lista de idiomas `[pt-AO]`
- **WHEN** se resuelve el idioma de origen
- **THEN** el idioma de origen es `pt-BR`

#### Scenario: Se usa el siguiente idioma de la lista si el primero no casa

- **GIVEN** `pt-PT`, `en-GB` y `es-ES` disponibles, `es-ES` como idioma de origen por defecto y un dispositivo con
  la lista de idiomas `[eu-ES, en-US]`
- **WHEN** se resuelve el idioma de origen
- **THEN** el idioma de origen es `en-GB`

#### Scenario: El primer idioma de la lista gana aunque solo case por idioma base

- **GIVEN** `pt-PT`, `en-GB` y `es-ES` disponibles y un dispositivo con la lista de idiomas `[en-US, es-ES]`
- **WHEN** se resuelve el idioma de origen
- **THEN** el idioma de origen es `en-GB`

#### Scenario: Ningún idioma de la lista casa

- **GIVEN** `pt-PT` y `es-ES` disponibles, `es-ES` como idioma de origen por defecto y un dispositivo con la lista
  de idiomas `[ja-JP, eu-ES]`
- **WHEN** se resuelve el idioma de origen
- **THEN** el idioma de origen es `es-ES`

#### Scenario: Una lista de idiomas vacía usa el idioma por defecto

- **GIVEN** `pt-PT` y `es-ES` disponibles, `es-ES` como idioma de origen por defecto y un dispositivo con una lista
  de idiomas vacía
- **WHEN** se resuelve el idioma de origen
- **THEN** el idioma de origen es `es-ES`, sin error

#### Scenario: El idioma de origen no depende del idioma destino activo

- **GIVEN** `pt-PT`, `en-GB` y `es-ES` disponibles y un dispositivo con la lista de idiomas `[es-ES]`
- **WHEN** se resuelve el idioma de origen con `pt-PT` activo y, después, con `en-GB` activo
- **THEN** el idioma de origen es `es-ES` en ambos casos

#### Scenario: Un cambio del idioma del dispositivo cambia el origen

- **GIVEN** `pt-PT`, `en-GB` y `es-ES` disponibles y un dispositivo con la lista de idiomas `[es-ES]`
- **WHEN** la lista de idiomas del dispositivo pasa a `[en-GB]` y se vuelve a resolver el idioma de origen
- **THEN** el idioma de origen es `en-GB`

#### Scenario: La app usa en-GB como idioma de origen por defecto

- **GIVEN** la app con su configuración de producción
- **WHEN** se obtiene el idioma de origen por defecto
- **THEN** es `en-GB`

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

### Requirement: Locale de cada frase

Cada frase MUST heredar `targetLocale` de la raíz de su documento de frases. Los locales MUST ser etiquetas
BCP-47 no vacías. Un locale vacío, ausente o mal formado MUST rechazar la carga de ese documento.

#### Scenario: Frase hereda los locales de la raíz

- **GIVEN** un documento de frases destino con `targetLocale` `pt-PT`
- **WHEN** se cargan sus frases
- **THEN** cada frase tiene `targetLocale` `pt-PT`

#### Scenario: Locale vacío rechaza la carga

- **GIVEN** un documento de frases destino con `targetLocale` vacío
- **WHEN** se carga el catálogo
- **THEN** la carga de ese documento falla con `InvalidLocale` y no se devuelve ninguna frase de él

#### Scenario: Locale con formato no BCP-47 rechaza la carga

- **GIVEN** un documento de frases destino con `targetLocale` igual a `pt_PT`
- **WHEN** se carga el catálogo
- **THEN** la carga de ese documento falla con `InvalidLocale`

#### Scenario: Locale ausente rechaza la carga

- **GIVEN** un documento de frases sin el campo `targetLocale` en la raíz
- **WHEN** se carga el catálogo
- **THEN** la carga de ese documento falla con `InvalidLocale`

### Requirement: Campos obligatorios de cada frase destino

Cada frase destino MUST tener `id`, `level`, `topic` y `target`. `level` MUST ser uno de A1, A2,
B1, B2 o C1. `topic` y `target` MUST ser textos no vacíos.

#### Scenario: Nivel CEFR inválido rechaza la carga

- **GIVEN** una frase destino con `level` igual a `D1`
- **WHEN** se carga el catálogo
- **THEN** la carga de ese documento falla e indica la frase afectada

#### Scenario: Texto vacío rechaza la carga

- **GIVEN** una frase destino con `target` igual a una cadena vacía
- **WHEN** se carga el catálogo
- **THEN** la carga de ese documento falla e indica la frase afectada

#### Scenario: Topic vacío rechaza la carga

- **GIVEN** una frase destino con `topic` igual a una cadena vacía
- **WHEN** se carga el catálogo
- **THEN** la carga de ese documento falla e indica la frase afectada

### Requirement: Ids únicos y no vacíos por documento de frases

Cada frase destino MUST tener un `id` no vacío, y ningún `id` MUST aparecer más de una vez dentro
del mismo documento de frases.

#### Scenario: Ids duplicados rechazan la carga

- **GIVEN** un documento de frases destino con dos frases de id `0000-a1-saludos-001`
- **WHEN** se carga el catálogo
- **THEN** la carga de ese documento falla e indica el id duplicado

#### Scenario: Id vacío rechaza la carga

- **GIVEN** una frase destino con `id` igual a una cadena vacía
- **WHEN** se carga el catálogo
- **THEN** la carga de ese documento falla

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

### Requirement: Documento de frases no legible

Si el asset de un documento de frases no puede leerse, la carga de ese documento MUST fallar y no MUST
devolver ninguna frase de él.

#### Scenario: Asset no legible falla la carga

- **GIVEN** un asset de documento de frases destino que produce un error de lectura
- **WHEN** se carga el catálogo
- **THEN** la carga de ese documento falla con `AssetUnreadable` y no se devuelve ninguna frase de
  él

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

### Requirement: Registro de paquetes y contenido del de publicación

El catálogo MUST incluir un registro ordenado de paquetes, cada uno con id, bloques, `productId`, clave de nombre y
clave de descripción, todos no vacíos. Un registro de depuración, si existe, MUST añadirse detrás del principal. Un
registro ilegible MUST tratarse como vacío, sin error, y la base MUST cargarse igualmente. El registro de publicación MUST contener los paquetes `travel`,
`business`, `communication`, `entertainment` y `food`, en ese orden y ninguno más.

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

#### Scenario: El registro de publicación contiene el paquete Viajes

- **GIVEN** los assets de catálogo empaquetados con la app en la build de publicación
- **WHEN** se lee el registro de paquetes
- **THEN** el primer paquete es `travel`, con los bloques `["1000"]` y el `productId` `pack_travel`

#### Scenario: El registro de publicación contiene los cinco paquetes en orden

- **GIVEN** los assets de catálogo empaquetados con la app en la build de publicación
- **WHEN** se lee el registro de paquetes
- **THEN** contiene exactamente estos paquetes, en este orden: `travel` (bloques `["1000"]`, `productId` `pack_travel`),
  `business` (`["2000"]`, `pack_business`), `communication` (`["3000"]`, `pack_communication`), `entertainment`
  (`["4000"]`, `pack_entertainment`) y `food` (`["5000"]`, `pack_food`)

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

### Requirement: Paquete de depuración

La build de depuración MUST registrar el paquete `debug`, de bloque `9000`, en el registro de depuración, con un
documento por cada idioma de la base y 5 frases de cada nivel CEFR de A1 a C1 (25 por documento). La build de
publicación MUST NOT incluir ese registro ni sus documentos.

#### Scenario: El catálogo de depuración incluye el paquete debug

- **GIVEN** los assets de la build de depuración
- **WHEN** se carga el registro de paquetes
- **THEN** contiene el paquete `debug` con el bloque `9000`

#### Scenario: Cada documento del paquete debug tiene 5 frases por nivel CEFR

- **GIVEN** los documentos del paquete `debug` de la build de depuración
- **WHEN** se cuentan sus frases por nivel CEFR
- **THEN** cada documento tiene 5 frases de cada nivel de A1 a C1, y hay un documento por cada idioma de la base

#### Scenario: La build de publicación no incluye el paquete debug

- **GIVEN** los assets de la build de publicación
- **WHEN** se carga el registro de paquetes
- **THEN** no contiene el paquete `debug`

### Requirement: El catálogo de depuración cumple el contrato del catálogo

Los documentos y el registro de la build de depuración MUST cumplir los mismos contratos que los de publicación: formato
de los ids, bloques del registro, cada documento solo con bloques de su fuente, ids paralelos entre idiomas y
permanencia de los ids publicados en su `released-ids` por idioma.

#### Scenario: El contrato se ejecuta sobre el catálogo de depuración

- **GIVEN** el registro y los documentos de la build de depuración
- **WHEN** se ejecutan los contratos del catálogo
- **THEN** ninguno devuelve ninguna violación

#### Scenario: Un id publicado del paquete debug que desaparece incumple el contrato

- **GIVEN** el id `9000-a1-saludos-001` en el `released-ids` de `pt-PT` del paquete `debug` y un documento de `pt-PT`
  del paquete `debug` sin ese id
- **WHEN** se ejecuta el contrato de permanencia
- **THEN** la comprobación devuelve `9000-a1-saludos-001`

### Requirement: Muestras de cada paquete en el registro

Cada paquete del registro MUST poder declarar la lista ordenada de los ids de sus frases de muestra (`sampleIds`). Un
paquete sin esa lista MUST leerse sin muestras, sin error y sin dejar de cargar el registro ni la base.

#### Scenario: Un paquete con muestras

- **GIVEN** el registro con el paquete `p1` y las muestras `1000-a1-saludos-001` y `1000-a1-familia-001`
- **WHEN** se carga el registro de paquetes
- **THEN** `p1` tiene las muestras `1000-a1-saludos-001` y `1000-a1-familia-001`, en ese orden

#### Scenario: Un paquete sin muestras

- **GIVEN** el registro con el paquete `p1` sin el campo `sampleIds`
- **WHEN** se carga el registro de paquetes
- **THEN** el registro contiene `p1` sin muestras

### Requirement: Nombre y descripción de cada paquete

Cada paquete del registro MUST exponer su nombre y su descripción en el idioma de la interfaz, a partir de sus claves de
texto. Si la clave del nombre no existe, el nombre MUST ser el id del paquete; si la de la descripción no existe, la
descripción MUST quedar vacía. Ninguno de los dos casos MUST lanzar un error.

#### Scenario: Claves existentes

- **GIVEN** el paquete `p1` con la clave de nombre `pack_p1_name` ("Viajes") y la de descripción `pack_p1_description`
  ("Aeropuertos y hoteles")
- **WHEN** se obtienen los paquetes del registro
- **THEN** `p1` tiene el nombre "Viajes" y la descripción "Aeropuertos y hoteles"

#### Scenario: Claves inexistentes

- **GIVEN** el paquete `p1` con claves de nombre y de descripción que no existen en los recursos
- **WHEN** se obtienen los paquetes del registro
- **THEN** `p1` tiene el nombre `p1` y la descripción vacía, sin error

### Requirement: Contrato de las muestras del registro

Un test de contrato MUST comprobar que cada paquete del registro tiene exactamente 2 muestras de cada nivel CEFR de A1
a C1 (10 en total), sin repetir, todas de los bloques del paquete y presentes, con ese nivel, en el documento de cada
idioma del paquete. MUST fallar indicando el paquete, la muestra o el nivel y el motivo.

#### Scenario: Muestras correctas

- **GIVEN** el paquete `p1` de bloque `1000` con 2 muestras de cada nivel de A1 a C1, todas en los documentos de `p1` de
  cada idioma con ese nivel
- **WHEN** se ejecuta el contrato de las muestras
- **THEN** la comprobación no devuelve ninguna violación

#### Scenario: Un nivel con una sola muestra incumple el contrato

- **GIVEN** el paquete `p1` con 1 muestra de A2 y 2 de cada uno de los demás niveles
- **WHEN** se ejecuta el contrato de las muestras
- **THEN** la comprobación devuelve `p1` con el nivel A2 y 1 muestra

#### Scenario: Una muestra de otro bloque incumple el contrato

- **GIVEN** el paquete `p1` de bloque `1000` con la muestra `0000-a1-saludos-001`
- **WHEN** se ejecuta el contrato de las muestras
- **THEN** la comprobación devuelve `p1` con la muestra `0000-a1-saludos-001` fuera de sus bloques

#### Scenario: Una muestra que falta en un idioma incumple el contrato

- **GIVEN** el paquete `p1` con la muestra `1000-a1-saludos-001`, presente en su documento de `pt-PT` y ausente del de
  `es-ES`
- **WHEN** se ejecuta el contrato de las muestras
- **THEN** la comprobación devuelve `p1` con la muestra `1000-a1-saludos-001` ausente en `es-ES`

#### Scenario: Una muestra repetida incumple el contrato

- **GIVEN** el paquete `p1` con la muestra `1000-a1-saludos-001` dos veces
- **WHEN** se ejecuta el contrato de las muestras
- **THEN** la comprobación devuelve `p1` con la muestra `1000-a1-saludos-001` repetida

### Requirement: Contrato de los textos de cada paquete

Un test de contrato MUST comprobar que la clave de nombre y la de descripción de cada paquete del registro existen en
los 7 ficheros de textos de la interfaz (el de por defecto y los de `es`, `pt`, `fr`, `de`, `it` y `ru`) de los
recursos que acompañan a ese registro. MUST fallar indicando el paquete, la clave y el idioma que falta.

#### Scenario: Textos completos

- **GIVEN** el paquete `p1` con sus dos claves presentes en los 7 ficheros de textos
- **WHEN** se ejecuta el contrato de los textos
- **THEN** la comprobación no devuelve ninguna violación

#### Scenario: Una clave que falta en un idioma incumple el contrato

- **GIVEN** el paquete `p1` con la clave de descripción `pack_p1_description` ausente del fichero de textos de `ru`
- **WHEN** se ejecuta el contrato de los textos
- **THEN** la comprobación devuelve `p1` con `pack_p1_description` ausente en `ru`

### Requirement: Los registros empaquetados cumplen el contrato de muestras y textos

El registro de publicación y el de depuración, con sus documentos y sus recursos de texto, MUST cumplir el contrato de
las muestras y el de los textos. El paquete `debug` MUST tener 2 muestras de cada nivel CEFR y su nombre y su
descripción traducidos a los 7 idiomas de la interfaz.

#### Scenario: El registro de publicación cumple el contrato

- **GIVEN** el registro, los documentos y los textos de la build de publicación
- **WHEN** se ejecutan los contratos de las muestras y de los textos
- **THEN** ninguno devuelve ninguna violación

#### Scenario: El registro de depuración cumple el contrato

- **GIVEN** el registro, los documentos y los textos de la build de depuración
- **WHEN** se ejecutan los contratos de las muestras y de los textos
- **THEN** ninguno devuelve ninguna violación y el paquete `debug` tiene 10 muestras

### Requirement: Textos únicos por idioma en el catálogo empaquetado

En cada idioma, el texto normalizado de una frase MUST NOT repetirse en todo el catálogo empaquetado: ni dentro de un
documento, ni entre la base y un paquete, ni entre dos paquetes. Un test de contrato MUST fallar e indicar el idioma, el
texto normalizado y los ids que lo comparten. Los textos de idiomas distintos MUST NOT compararse entre sí. El contrato
MUST cumplirse en el catálogo de publicación y en el de depuración.

#### Scenario: Textos distintos cumplen el contrato

- **GIVEN** un documento `pt-PT` de la base con `0000-a1-saludos-001` "Bom dia." y `0000-a1-saludos-002` "Boa tarde."
- **WHEN** se ejecuta el contrato de textos únicos
- **THEN** la comprobación no devuelve ninguna violación

#### Scenario: Un texto repetido dentro de un documento incumple el contrato

- **GIVEN** un documento `pt-PT` de la base con `0000-a1-saludos-001` "Bom dia." y `0000-a1-saludos-002` "Bom dia."
- **WHEN** se ejecuta el contrato de textos únicos
- **THEN** la comprobación devuelve una violación de `pt-PT` con el texto "bom dia" y los ids `0000-a1-saludos-001` y
  `0000-a1-saludos-002`

#### Scenario: Un texto repetido entre la base y un paquete incumple el contrato

- **GIVEN** `0000-a1-saludos-001` "Bom dia." en el documento `pt-PT` de la base y `1000-a1-viajes-001` "Bom dia." en el
  documento `pt-PT` del paquete `travel`
- **WHEN** se ejecuta el contrato de textos únicos
- **THEN** la comprobación devuelve una violación de `pt-PT` con los ids `0000-a1-saludos-001` y `1000-a1-viajes-001`

#### Scenario: Un texto repetido entre dos paquetes incumple el contrato

- **GIVEN** `1000-a1-viajes-001` "Bom dia." en el documento `pt-PT` del paquete `p1` y `2000-a1-viajes-001` "Bom dia." en
  el documento `pt-PT` del paquete `p2`
- **WHEN** se ejecuta el contrato de textos únicos
- **THEN** la comprobación devuelve una violación de `pt-PT` con los ids `1000-a1-viajes-001` y `2000-a1-viajes-001`

#### Scenario: El mismo texto en dos idiomas no incumple el contrato

- **GIVEN** `0000-a1-saludos-001` "Ciao." en el documento `it-IT` de la base y en el documento `pt-PT` de la base
- **WHEN** se ejecuta el contrato de textos únicos
- **THEN** la comprobación no devuelve ninguna violación

#### Scenario: Los catálogos empaquetados cumplen el contrato de textos únicos

- **GIVEN** los documentos de la build de publicación y, por separado, los de la build de depuración
- **WHEN** se ejecuta el contrato de textos únicos sobre cada uno
- **THEN** ninguno devuelve ninguna violación

### Requirement: Normalización del texto en el contrato de textos únicos

El contrato de textos únicos MUST comparar los textos normalizados: en forma Unicode NFC, en minúsculas, sin signos de
puntuación y con cada secuencia de espacios sustituida por uno, sin espacios al principio ni al final. Las letras
acentuadas MUST conservarse, de modo que distinguen dos textos.

#### Scenario: Mayúsculas, puntuación y espacios no distinguen dos textos

- **GIVEN** un documento `es-ES` de la base con `0000-a2-compras-001` "¿Puedo pagar con tarjeta?" y
  `0000-a2-compras-002` "  puedo PAGAR   con tarjeta. "
- **WHEN** se ejecuta el contrato de textos únicos
- **THEN** la comprobación devuelve una violación de `es-ES` con el texto "puedo pagar con tarjeta" y los dos ids

#### Scenario: Las letras acentuadas sí distinguen dos textos

- **GIVEN** un documento `pt-PT` de la base con `0000-a1-saludos-001` "Está." y `0000-a1-saludos-002` "Esta."
- **WHEN** se ejecuta el contrato de textos únicos
- **THEN** la comprobación no devuelve ninguna violación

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

### Requirement: Transliteración opcional de cada frase

Cada frase destino MAY declarar `romanization`, un texto no vacío con la transliteración latina de su `target`. Añadir
el campo MUST NOT exigir cambiar `schemaVersion` ni su `revision`. Una `romanization` vacía o solo con espacios MUST
rechazar la carga de ese documento e indicar la frase afectada. Cada frase devuelta por el catálogo MUST incluir su
transliteración, o su ausencia, también tras sembrarse en las tablas locales.

#### Scenario: Frase sin transliteración

- **GIVEN** un documento de frases con `schemaVersion` igual a 1 y una frase sin el campo `romanization`
- **WHEN** se carga el catálogo
- **THEN** la frase se devuelve sin transliteración

#### Scenario: La transliteración declarada llega a la frase

- **GIVEN** un documento de frases `ru-RU` con `schemaVersion` igual a 1 y la frase `0000-a1-saludos-002` con `target`
  "Добрый день!" y `romanization` "Dobryy den'!"
- **WHEN** se carga el catálogo y se consulta desde las tablas locales
- **THEN** la frase se devuelve con `target` "Добрый день!" y transliteración "Dobryy den'!"

#### Scenario: Transliteración vacía rechaza la carga

- **GIVEN** una frase destino `0000-a1-saludos-002` con `romanization` igual a "  "
- **WHEN** se carga el catálogo
- **THEN** la carga de ese documento falla e indica la frase `0000-a1-saludos-002`

#### Scenario: Añadir transliteraciones vuelve a sembrar el documento

- **GIVEN** el idioma `ru-RU` ya sembrado con la frase B sin transliteración
- **WHEN** la app arranca con un documento de `ru-RU` en el que B tiene `romanization` "Dobryy den'!"
- **THEN** la consulta de `ru-RU` devuelve B con transliteración "Dobryy den'!" y con la misma revisión que tenía

### Requirement: El texto de origen nunca es la transliteración

El texto de origen de una frase MUST ser el `target` del documento del idioma de origen aunque esa frase declare
`romanization` en ese documento.

#### Scenario: Origen ruso en cirílico

- **GIVEN** un documento `ru-RU` con `0000-a1-saludos-002` de `target` "Добрый день!" y `romanization` "Dobryy den'!", y
  un documento `pt-PT` con la misma frase de texto "Boa tarde!"
- **WHEN** se consultan las frases de `pt-PT` con origen `ru-RU`
- **THEN** la frase tiene como texto de origen "Добрый день!"

### Requirement: Transliteración en todas las frases de un documento o en ninguna

En el catálogo empaquetado, un documento de frases MUST declarar `romanization` en todas sus frases o en ninguna. Un
test de contrato MUST fallar e indicar la fuente, el idioma y los ids sin transliteración cuando solo una parte la
declara. El contrato MUST cumplirse en el catálogo de publicación y en el de depuración.

#### Scenario: Ninguna frase con transliteración cumple el contrato

- **GIVEN** un documento `pt-PT` de la base en el que ninguna frase declara `romanization`
- **WHEN** se ejecuta el contrato de transliteración
- **THEN** la comprobación no devuelve ninguna violación

#### Scenario: Todas las frases con transliteración cumplen el contrato

- **GIVEN** un documento `ru-RU` de la base en el que sus 3 frases declaran `romanization`
- **WHEN** se ejecuta el contrato de transliteración
- **THEN** la comprobación no devuelve ninguna violación

#### Scenario: Una frase sin transliteración en un documento que la usa incumple el contrato

- **GIVEN** un documento `ru-RU` del paquete `travel` con 3 frases, de las que `1000-a1-viajes-002` no declara
  `romanization`
- **WHEN** se ejecuta el contrato de transliteración
- **THEN** la comprobación devuelve una violación de `travel`, `ru-RU` y el id `1000-a1-viajes-002`

### Requirement: La transliteración solo usa alfabeto latino

En el catálogo empaquetado, cada `romanization` MUST contener solo letras del alfabeto latino básico (A-Z, a-z), cifras
ASCII (0-9), el espacio U+0020 y signos de puntuación Unicode, incluidos los apóstrofos `'` y `"`. Un test de contrato MUST fallar e indicar la fuente, el
idioma, el id y el primer carácter no admitido. El contrato MUST cumplirse en el catálogo de publicación y en el de
depuración.

#### Scenario: Transliteración latina cumple el contrato

- **GIVEN** la frase `0000-a1-saludos-002` de `ru-RU` con `romanization` "Dobryy den'!"
- **WHEN** se ejecuta el contrato de alfabeto de la transliteración
- **THEN** la comprobación no devuelve ninguna violación

#### Scenario: Una letra cirílica en la transliteración incumple el contrato

- **GIVEN** la frase `0000-a1-saludos-002` de `ru-RU` con `romanization` "Dobryй den'!"
- **WHEN** se ejecuta el contrato de alfabeto de la transliteración
- **THEN** la comprobación devuelve una violación de la base, `ru-RU`, `0000-a1-saludos-002` y el carácter "й"

#### Scenario: Una letra con diacrítico incumple el contrato

- **GIVEN** la frase `0000-a1-saludos-002` de `ru-RU` con `romanization` "Dobryĭ den'!"
- **WHEN** se ejecuta el contrato de alfabeto de la transliteración
- **THEN** la comprobación devuelve una violación con el carácter "ĭ"

### Requirement: El ruso empaquetado declara transliteración

En el catálogo empaquetado, cada documento de frases `ru-RU`, de la base y de cada paquete, MUST declarar
`romanization` en todas sus frases. El contrato MUST cumplirse en el catálogo de publicación y en el de depuración.

#### Scenario: Los documentos rusos empaquetados tienen transliteración

- **GIVEN** los documentos `ru-RU` de la build de publicación y, por separado, los de la build de depuración
- **WHEN** se comprueba que todas sus frases declaran `romanization`
- **THEN** no falta en ninguna frase
