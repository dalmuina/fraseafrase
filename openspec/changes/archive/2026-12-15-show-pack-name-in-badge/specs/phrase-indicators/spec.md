# Spec Delta

## ADDED Requirements

### Requirement: Marca con el nombre del paquete

La pantalla de práctica MUST mostrar una marca con el nombre del paquete, en el idioma de la interfaz, a la derecha de
la insignia de nivel o de la marca "Nueva" cuando la frase mostrada viene de un paquete de frases, revelada o sin
revelar y cualquiera que sea su nivel. Una frase de la base MUST NOT mostrar ninguna marca de origen.

#### Scenario: Una frase de paquete muestra el nombre de su paquete

- **GIVEN** la interfaz en español y una tanda activa cuya primera frase viene del paquete "Viajes", desbloqueado, y
  tiene nivel de consolidación 2
- **WHEN** el usuario abre la pantalla de práctica
- **THEN** la pantalla muestra la insignia "Plata" y la marca "Viajes" para esa frase
- **AND** no muestra el texto "Paquete"

#### Scenario: La marca de paquete se mantiene al revelar

- **GIVEN** la pantalla de práctica mostrando sin revelar una frase del paquete "Viajes"
- **WHEN** el usuario la revela
- **THEN** la pantalla sigue mostrando la marca "Viajes"

#### Scenario: Una frase de paquete nunca autoevaluada muestra "Nueva" y el nombre del paquete

- **GIVEN** una tanda activa cuya primera frase viene del paquete "Viajes" y no se ha autoevaluado nunca
- **WHEN** el usuario abre la pantalla de práctica
- **THEN** la pantalla muestra la marca "Nueva" y la marca "Viajes" para esa frase

#### Scenario: Una frase de la base no muestra marca de origen

- **GIVEN** una tanda activa cuya primera frase viene de la base
- **WHEN** el usuario abre la pantalla de práctica
- **THEN** la pantalla no muestra ninguna marca de paquete

#### Scenario: La marca de paquete cambia con la frase mostrada

- **GIVEN** una tanda con la frase A del paquete "Viajes", la frase B del paquete "Negocios" y la frase C de la base,
  mostrando A
- **WHEN** el usuario autoevalúa A y después B
- **THEN** la marca pasa de "Viajes" a "Negocios" al mostrarse B
- **AND** la pantalla no muestra ninguna marca de paquete al mostrarse C

#### Scenario: Nombre del paquete en el idioma de la interfaz

- **GIVEN** la interfaz en inglés y una frase del paquete de viajes
- **WHEN** la pantalla de práctica la muestra
- **THEN** la marca se muestra con el texto "Travel"

#### Scenario: El nombre se actualiza al cambiar el idioma del dispositivo

- **GIVEN** la pantalla de práctica mostrando la marca "Viajes" con la interfaz en español
- **WHEN** el idioma del dispositivo cambia a inglés, sin que cambie el texto de origen de la frase, y el usuario vuelve
  a la pantalla de práctica
- **THEN** la marca se muestra con el texto "Travel"

#### Scenario: Paquete sin nombre disponible

- **GIVEN** una frase de un paquete de identificador `p1` cuyo nombre no se puede obtener
- **WHEN** la pantalla de práctica la muestra
- **THEN** la marca se muestra con el texto "p1" y la práctica continúa sin error

## MODIFIED Requirements

### Requirement: Marcas distinguibles sin depender del color

La marca "Nueva" y la marca de paquete MUST mostrar cada una un icono y una etiqueta de texto, además de su color, y
MUST usar iconos distintos entre sí. El icono de la marca de paquete MUST tener la descripción accesible "Paquete" en el
idioma de la interfaz.

#### Scenario: Cada marca tiene icono y texto

- **GIVEN** una frase del paquete "Viajes" nunca autoevaluada
- **WHEN** la pantalla de práctica la muestra
- **THEN** la marca "Nueva" muestra un icono y su texto
- **AND** la marca de paquete muestra un icono y el texto "Viajes"

#### Scenario: Las dos marcas no comparten icono

- **GIVEN** la marca "Nueva" y la marca de paquete
- **WHEN** se pintan ambas
- **THEN** usan iconos distintos entre sí

#### Scenario: Un lector de pantalla distingue la marca de paquete

- **GIVEN** la interfaz en español y una frase del paquete "Viajes"
- **WHEN** la pantalla de práctica la muestra
- **THEN** el icono de la marca tiene la descripción accesible "Paquete"

## REMOVED Requirements

### Requirement: Marca de frase de paquete

**Reason**: prohibía mostrar el nombre del paquete y fijaba el texto genérico "Paquete", que no dice de qué paquete
viene la frase.
**Migration**: lo sustituye "Marca con el nombre del paquete", que conserva la posición de la marca, cuándo se muestra y
la ausencia de marca en las frases de la base.
