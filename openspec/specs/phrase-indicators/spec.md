# phrase-indicators Specification

## Purpose
Define las marcas de la tarjeta de práctica que informan sobre la frase mostrada sin cambiar cómo se practica: si el
usuario la ve por primera vez y si viene de un paquete de frases.

## Requirements

### Requirement: Marca de frase nueva

La pantalla de práctica MUST mostrar la marca "Nueva" junto al nivel CEFR, en el lugar de la insignia de nivel de
consolidación, cuando la frase mostrada no tiene ninguna autoevaluación registrada, sea de la base o de un paquete,
revelada o sin revelar. En cuanto la frase tiene una autoevaluación registrada, acierto o fallo, la pantalla MUST
mostrar su insignia de nivel y no la marca "Nueva".

#### Scenario: Una frase nunca autoevaluada muestra "Nueva"

- **GIVEN** una tanda activa cuya primera frase, de nivel de consolidación 0, no se ha autoevaluado nunca
- **WHEN** el usuario abre la pantalla de práctica
- **THEN** la pantalla muestra la marca "Nueva" para esa frase
- **AND** no muestra la insignia "sin rango"

#### Scenario: La marca "Nueva" se mantiene al revelar

- **GIVEN** una frase nunca autoevaluada sin revelar
- **WHEN** el usuario la revela
- **THEN** la pantalla sigue mostrando la marca "Nueva"

#### Scenario: Tras un primer acierto la frase muestra "sin rango"

- **GIVEN** una tanda de dos frases A y B, con A nunca autoevaluada y mostrada
- **WHEN** el usuario revela A, se autoevalúa con acierto y, tras autoevaluar B, la pantalla vuelve a mostrar A
- **THEN** la pantalla muestra la insignia "sin rango" para A
- **AND** no muestra la marca "Nueva"

#### Scenario: Tras un primer fallo la frase muestra "sin rango"

- **GIVEN** una tanda de dos frases A y B, con A nunca autoevaluada y mostrada
- **WHEN** el usuario revela A, se autoevalúa con fallo y, tras autoevaluar B, la pantalla vuelve a mostrar A
- **THEN** la pantalla muestra la insignia "sin rango" para A
- **AND** no muestra la marca "Nueva"

#### Scenario: La primera autoevaluación no muestra transición de insignia

- **GIVEN** una tanda de dos frases A y B, con A nunca autoevaluada y mostrada
- **WHEN** el usuario revela A y se autoevalúa con acierto
- **THEN** la pantalla pasa a mostrar B sin mostrar la transición animada de cambio de insignia de A

#### Scenario: Revertir la primera autoevaluación vuelve a mostrar "Nueva"

- **GIVEN** una frase A nunca autoevaluada que el usuario acaba de autoevaluar con acierto
- **WHEN** el usuario revierte esa autoevaluación y la pantalla vuelve a mostrar A
- **THEN** la pantalla muestra la marca "Nueva" para A

#### Scenario: Una frase de nivel 0 autoevaluada en una sesión anterior muestra "sin rango"

- **GIVEN** una tanda activa cuya primera frase tiene nivel de consolidación 0 y se autoevaluó con fallo en una
  sesión generada anterior
- **WHEN** el usuario abre la pantalla de práctica
- **THEN** la pantalla muestra la insignia "sin rango" para esa frase
- **AND** no muestra la marca "Nueva"

#### Scenario: Marca "Nueva" en el idioma de la interfaz

- **GIVEN** la interfaz en inglés y una frase nunca autoevaluada
- **WHEN** la pantalla de práctica la muestra
- **THEN** la marca se muestra con el texto "New"

### Requirement: Marca de frase de paquete

La pantalla de práctica MUST mostrar la marca "Paquete" a la derecha de la insignia de nivel o de la marca "Nueva"
cuando la frase mostrada viene de un paquete de frases, revelada o sin revelar y cualquiera que sea su nivel. Una
frase de la base MUST NOT mostrar ninguna marca de origen. La marca MUST NOT mostrar el nombre del paquete.

#### Scenario: Una frase de paquete muestra "Paquete"

- **GIVEN** una tanda activa cuya primera frase viene de un paquete desbloqueado y tiene nivel de consolidación 2
- **WHEN** el usuario abre la pantalla de práctica
- **THEN** la pantalla muestra la insignia "Plata" y la marca "Paquete" para esa frase

#### Scenario: Una frase de paquete nunca autoevaluada muestra "Nueva" y "Paquete"

- **GIVEN** una tanda activa cuya primera frase viene de un paquete y no se ha autoevaluado nunca
- **WHEN** el usuario abre la pantalla de práctica
- **THEN** la pantalla muestra la marca "Nueva" y la marca "Paquete" para esa frase

#### Scenario: Una frase de la base no muestra marca de origen

- **GIVEN** una tanda activa cuya primera frase viene de la base
- **WHEN** el usuario abre la pantalla de práctica
- **THEN** la pantalla no muestra la marca "Paquete"

#### Scenario: La marca de paquete cambia con la frase mostrada

- **GIVEN** una tanda con la frase A de un paquete y la frase B de la base, mostrando A
- **WHEN** el usuario autoevalúa A y la pantalla pasa a mostrar B
- **THEN** la pantalla no muestra la marca "Paquete"

#### Scenario: Marca "Paquete" en el idioma de la interfaz

- **GIVEN** la interfaz en inglés y una frase de un paquete
- **WHEN** la pantalla de práctica la muestra
- **THEN** la marca se muestra con el texto "Pack"

### Requirement: Marcas distinguibles sin depender del color

Las marcas "Nueva" y "Paquete" MUST mostrar cada una un icono y una etiqueta de texto, además de su color, y MUST
usar iconos distintos entre sí.

#### Scenario: Cada marca tiene icono y texto

- **GIVEN** una frase de un paquete nunca autoevaluada
- **WHEN** la pantalla de práctica la muestra
- **THEN** la marca "Nueva" muestra un icono y su texto
- **AND** la marca "Paquete" muestra un icono y su texto

#### Scenario: Las dos marcas no comparten icono

- **GIVEN** las marcas "Nueva" y "Paquete"
- **WHEN** se pintan ambas
- **THEN** usan iconos distintos entre sí
