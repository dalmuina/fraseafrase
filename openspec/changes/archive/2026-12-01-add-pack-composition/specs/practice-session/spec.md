## ADDED Requirements

### Requirement: No se ofrece revertir tras recomponer la tanda

Si al avanzar después de una autoevaluación la tanda activa leída ya no es la continuación de la que había en pantalla
(se ha recompuesto, por ejemplo porque han cambiado los derechos), la pantalla MUST mostrar la tanda nueva sin el botón
flotante de revertir, y esa autoevaluación MUST NOT poder revertirse.

#### Scenario: Cambian los derechos y el usuario autoevalúa

- **GIVEN** la práctica en pantalla con una frase revelada
- **AND** un cambio de derechos que modifica las fuentes efectivas sin salir de la pantalla
- **WHEN** el usuario autoevalúa la frase
- **THEN** la pantalla muestra la tanda recompuesta sin el botón flotante de revertir y sin error
