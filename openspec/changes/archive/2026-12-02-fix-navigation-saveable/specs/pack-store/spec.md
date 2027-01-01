## ADDED Requirements

### Requirement: Tienda conservada al recrear la actividad

Cuando el sistema recrea la actividad (giro de pantalla, cambio de tema o cambio del idioma de la app) con la tienda
abierta, la aplicación MUST seguir mostrando la tienda apilada sobre Ajustes, con el destino de ajustes marcado como
seleccionado. Volver atrás desde esa tienda MUST cerrarla y mostrar Ajustes, igual que antes de la recreación.

#### Scenario: La tienda sigue abierta tras recrear la actividad

- **GIVEN** la tienda abierta desde Ajustes
- **WHEN** el sistema recrea la actividad
- **THEN** se muestra la tienda y el destino de ajustes está marcado como seleccionado en la barra inferior

#### Scenario: Atrás cierra la tienda tras recrear la actividad

- **GIVEN** la tienda abierta desde Ajustes y la actividad recreada por el sistema
- **WHEN** el usuario pulsa atrás en el sistema
- **THEN** se muestra la pantalla de Ajustes y la app sigue abierta
