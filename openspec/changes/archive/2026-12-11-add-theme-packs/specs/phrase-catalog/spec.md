## MODIFIED Requirements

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
