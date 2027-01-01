## ADDED Requirements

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
