## ADDED Requirements

### Requirement: Pestaña conservada al recrear la actividad

Cuando el sistema recrea la actividad (giro de pantalla, cambio de tema o cambio del idioma de la app), la aplicación
MUST seguir mostrando la pantalla de la pestaña que estaba seleccionada y MUST mantener ese destino marcado como
seleccionado en la barra de navegación inferior. Solo un arranque nuevo de la app MUST abrir en práctica.

#### Scenario: Progreso se conserva al recrear la actividad

- **GIVEN** la aplicación muestra la pantalla de progreso
- **WHEN** el sistema recrea la actividad
- **THEN** la aplicación muestra la pantalla de progreso y el destino de progreso sigue marcado como seleccionado

#### Scenario: Ajustes se conserva al recrear la actividad

- **GIVEN** la aplicación muestra la pantalla de ajustes
- **WHEN** el sistema recrea la actividad
- **THEN** la aplicación muestra la pantalla de ajustes y el destino de ajustes sigue marcado como seleccionado
