# phrase-sources Specification

## Purpose
Define las fuentes de frases (el catálogo base y cada paquete), cuáles están desbloqueadas según los derechos de compra,
el filtro de fuentes del usuario y las fuentes efectivas con las que se compone la tanda (ADR-0033).

## Requirements

### Requirement: Fuente de cada frase del catálogo

Cada frase del catálogo MUST indicar su fuente: la base, si viene de un documento de la base, o el paquete del registro
cuyo documento la contiene.

#### Scenario: Una frase de la base tiene la base como fuente

- **GIVEN** el registro con el paquete `p1` de bloque `1000` y la frase `0000-a1-saludos-001` en el documento de la base
  de `pt-PT`
- **WHEN** se consultan las frases de `pt-PT`
- **THEN** la frase `0000-a1-saludos-001` tiene como fuente la base

#### Scenario: Una frase de un paquete tiene ese paquete como fuente

- **GIVEN** el registro con el paquete `p1` de bloque `1000` y la frase `1000-a1-saludos-001` en el documento de `p1` de
  `pt-PT`
- **WHEN** se consultan las frases de `pt-PT`
- **THEN** la frase `1000-a1-saludos-001` tiene como fuente el paquete `p1`

### Requirement: Fuentes desbloqueadas

Las fuentes desbloqueadas MUST ser la base, siempre, y cada paquete desbloqueado en los derechos de compra. Un paquete
pendiente o sin derecho MUST NOT estar desbloqueado.

#### Scenario: Sin derechos solo está desbloqueada la base

- **GIVEN** ningún paquete desbloqueado ni pendiente
- **WHEN** se obtienen las fuentes desbloqueadas
- **THEN** son solo la base

#### Scenario: Un paquete desbloqueado se suma a la base

- **GIVEN** el paquete `p1` desbloqueado y el paquete `p2` pendiente
- **WHEN** se obtienen las fuentes desbloqueadas
- **THEN** son la base y `p1`, y no `p2`

### Requirement: Solo las frases de fuentes desbloqueadas están disponibles

Las frases disponibles para la tanda y el progreso de un idioma destino MUST ser solo las de fuentes desbloqueadas, en
orden de catálogo. Perder el derecho de un paquete MUST sacar sus frases sin error ni excepción, y recuperarlo MUST
devolverlas.

#### Scenario: Las frases de un paquete bloqueado no están disponibles

- **GIVEN** un catálogo con la frase de la base `0000-a1-saludos-001` y la frase `1000-a1-saludos-001` del paquete `p1`,
  y `p1` sin derecho
- **WHEN** se obtienen las frases disponibles
- **THEN** son solo `0000-a1-saludos-001`

#### Scenario: Las frases de un paquete desbloqueado están disponibles después de la base

- **GIVEN** el mismo catálogo y `p1` desbloqueado
- **WHEN** se obtienen las frases disponibles
- **THEN** son `0000-a1-saludos-001` y después `1000-a1-saludos-001`

#### Scenario: Perder y recuperar el derecho no lanza ningún error

- **GIVEN** el mismo catálogo con `p1` desbloqueado
- **WHEN** `p1` pierde el derecho, se obtienen las frases disponibles, `p1` lo recupera y se obtienen de nuevo
- **THEN** la primera obtención devuelve solo `0000-a1-saludos-001`, la segunda devuelve las dos, y ninguna falla

### Requirement: Fuentes efectivas para la tanda

Las fuentes efectivas MUST ser las fuentes desbloqueadas que no están excluidas en el filtro de fuentes. Si ninguna
queda, MUST ser todas las desbloqueadas. Una fuente excluida que no está desbloqueada MUST ignorarse.

#### Scenario: Sin exclusiones son todas las desbloqueadas

- **GIVEN** la base y `p1` desbloqueadas y un filtro sin exclusiones
- **WHEN** se obtienen las fuentes efectivas
- **THEN** son la base y `p1`

#### Scenario: Una fuente excluida queda fuera

- **GIVEN** la base y `p1` desbloqueadas y la base excluida
- **WHEN** se obtienen las fuentes efectivas
- **THEN** son solo `p1`

#### Scenario: Excluirlas todas equivale a no excluir ninguna

- **GIVEN** la base y `p1` desbloqueadas y ambas excluidas
- **WHEN** se obtienen las fuentes efectivas
- **THEN** son la base y `p1`

#### Scenario: Un paquete excluido sin derecho se ignora

- **GIVEN** solo la base desbloqueada y `p1` excluido
- **WHEN** se obtienen las fuentes efectivas
- **THEN** son solo la base

#### Scenario: Un paquete recién desbloqueado entra activo

- **GIVEN** la base desbloqueada, un filtro sin exclusiones y la base como fuentes efectivas
- **WHEN** se desbloquea el paquete `p1` y se obtienen de nuevo las fuentes efectivas
- **THEN** son la base y `p1`

### Requirement: Opciones del filtro de fuentes

El filtro de fuentes MUST ofrecer una opción para la base y otra por cada paquete del registro que esté desbloqueado,
en orden de catálogo, con el nombre del paquete y si está activa (efectiva). La opción MUST NOT poder desactivarse si es
la única fuente efectiva. Los paquetes pendientes, sin derecho o fuera del registro MUST NOT aparecer.

#### Scenario: Opciones con un paquete desbloqueado

- **GIVEN** el registro con los paquetes `p1` y `p2`, `p1` desbloqueado, `p2` pendiente y un filtro sin exclusiones
- **WHEN** se obtienen las opciones del filtro
- **THEN** son la base y después `p1` con su nombre, ambas activas y ambas desactivables

#### Scenario: La única fuente efectiva no se puede desactivar

- **GIVEN** la base y `p1` desbloqueadas y la base excluida
- **WHEN** se obtienen las opciones del filtro
- **THEN** la base aparece inactiva y desactivable, y `p1` aparece activa y no desactivable

#### Scenario: Sin paquetes desbloqueados solo está la base

- **GIVEN** ningún paquete desbloqueado
- **WHEN** se obtienen las opciones del filtro
- **THEN** la única opción es la base

### Requirement: Activar y desactivar una fuente

Activar una fuente MUST quitarla de las exclusiones y desactivarla MUST añadirla. Al desactivar, las demás fuentes
efectivas MUST dejar de estar excluidas, de modo que sigan siendo efectivas; las exclusiones de fuentes no efectivas se
conservan. Desactivar la única fuente efectiva MUST rechazarse sin cambiar el filtro.

#### Scenario: Desactivar una fuente la excluye

- **GIVEN** la base y `p1` desbloqueadas y un filtro sin exclusiones
- **WHEN** se desactiva la base
- **THEN** el filtro excluye la base y las fuentes efectivas son solo `p1`

#### Scenario: Activar una fuente la vuelve a incluir

- **GIVEN** la base y `p1` desbloqueadas y la base excluida
- **WHEN** se activa la base
- **THEN** el filtro no excluye ninguna fuente y las fuentes efectivas son la base y `p1`

#### Scenario: Desactivar la única fuente efectiva se rechaza

- **GIVEN** la base y `p1` desbloqueadas y la base excluida
- **WHEN** se desactiva `p1`
- **THEN** el resultado es un rechazo y el filtro sigue excluyendo solo la base

#### Scenario: Desactivar cuando estaban todas excluidas

- **GIVEN** la base y `p1` desbloqueadas, la base y `p1` excluidas y `p2` sin derecho
- **WHEN** se desactiva la base
- **THEN** el filtro excluye solo la base y las fuentes efectivas son solo `p1`
