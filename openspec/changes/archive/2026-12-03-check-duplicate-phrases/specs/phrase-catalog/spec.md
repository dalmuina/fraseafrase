## ADDED Requirements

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
