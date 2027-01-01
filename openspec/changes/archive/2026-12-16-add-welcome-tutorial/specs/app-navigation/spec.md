# Spec Delta

## MODIFIED Requirements

### Requirement: Barra de navegación inferior con tres destinos

Con la bienvenida (`welcome`) completada, la aplicación MUST mostrar una barra de navegación inferior con tres destinos:
práctica, progreso y ajustes. Cada destino MUST mostrar un icono y una etiqueta de texto, y cuál está seleccionado.

#### Scenario: Los tres destinos están disponibles

- **GIVEN** la aplicación abierta con la bienvenida completada
- **WHEN** el usuario mira la barra de navegación inferior
- **THEN** la barra ofrece los destinos práctica, progreso y ajustes, cada uno con su icono y su
  etiqueta de texto

### Requirement: Pestaña de práctica como inicio

La aplicación MUST abrir con el destino de práctica seleccionado si la bienvenida (`welcome`) está completada. Si no lo
está, MUST mostrar antes la bienvenida y, al completarla, la práctica seleccionada.

#### Scenario: Arranque muestra la práctica seleccionada

- **GIVEN** la bienvenida completada
- **WHEN** la aplicación se abre y termina el arranque
- **THEN** la aplicación muestra la pantalla de práctica y la pestaña de práctica marcada como
  seleccionada

#### Scenario: Completar la bienvenida lleva a la práctica

- **GIVEN** la bienvenida en la página de elección con un idioma elegido
- **WHEN** el usuario pulsa "Empezar"
- **THEN** la aplicación muestra la pantalla de práctica, con la barra de navegación inferior y la pestaña de práctica
  marcada como seleccionada
