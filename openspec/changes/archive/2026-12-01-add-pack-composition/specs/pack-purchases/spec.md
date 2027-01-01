## ADDED Requirements

### Requirement: Desbloqueo y reembolso por broadcast en la build de depuración

La build de depuración MUST aceptar un broadcast con la acción de desbloqueo y el extra `pack` que desbloquea ese
paquete en el sistema simulado, y otro con la acción de reembolso que lo reembolsa y reconcilia los derechos. Un
broadcast sin `pack` MUST ignorarse sin error. La build de publicación MUST NOT declarar el receptor.

#### Scenario: Desbloquear por broadcast

- **GIVEN** la build de depuración sin ningún paquete desbloqueado
- **WHEN** llega el broadcast de desbloqueo con `pack` igual a `debug`
- **THEN** los derechos tienen `debug` desbloqueado

#### Scenario: Reembolsar por broadcast

- **GIVEN** la build de depuración con el paquete `debug` desbloqueado
- **WHEN** llega el broadcast de reembolso con `pack` igual a `debug`
- **THEN** los derechos dejan de tener `debug` desbloqueado

#### Scenario: Un broadcast sin paquete se ignora

- **GIVEN** la build de depuración con el paquete `debug` desbloqueado
- **WHEN** llega el broadcast de reembolso sin el extra `pack`
- **THEN** los derechos no cambian y no se produce ningún error

#### Scenario: La build de publicación no declara el receptor

- **GIVEN** el manifiesto fusionado de la build de publicación
- **WHEN** se buscan receptores de las acciones de desbloqueo y reembolso
- **THEN** no hay ninguno
