# Spec Delta

## ADDED Requirements

### Requirement: Volver a Practicar tras revertir conserva la frase revertida

Después de revertir una autoevaluación, si la tanda activa no cambia, volver a la pantalla de práctica MUST conservar la
frase mostrada, su traducción revelada y su posición en la tanda. La primera autoevaluación posterior a una reversión MUST
poder revertirse, también si la tanda se recompuso al revertir, salvo que la tanda se vuelva a recomponer al avanzar
(requisito "No se ofrece revertir tras recomponer la tanda").

#### Scenario: Revertir, salir y volver conserva la frase revelada y la posición

- **GIVEN** una tanda con las frases A, B y C en ese orden; A y B autoevaluadas, y la autoevaluación de B revertida, con
  la pantalla mostrando B revelada en la posición 2 de 3
- **WHEN** el usuario sale de la pantalla de práctica y vuelve, sin que la tanda haya cambiado
- **THEN** la pantalla sigue mostrando B revelada en la posición 2 de 3

#### Scenario: Cambian los derechos entre autoevaluar y revertir

- **GIVEN** una frase autoevaluada, un cambio de derechos posterior que modifica las fuentes efectivas, y esa
  autoevaluación revertida, con la tanda recompuesta en pantalla
- **WHEN** el usuario autoevalúa la frase mostrada, sin que esa autoevaluación cambie su nivel
- **THEN** la pantalla avanza y muestra el botón flotante de revertir

### Requirement: Volver a Practicar recupera la tanda desde el estado vacío o de error

Si la pantalla de práctica muestra el estado sin frases o el de error de catálogo, y vuelve a haber una tanda activa que se
puede leer, volver a la pantalla MUST mostrar esa tanda, aunque tenga las mismas frases, orden y textos que la última
que se mostró.

#### Scenario: La misma tanda vuelve a estar disponible tras el estado vacío

- **GIVEN** la pantalla mostró la tanda A, B y después pasó al estado sin frases para practicar
- **AND** la tanda activa vuelve a ser A, B, con los mismos textos
- **WHEN** el usuario vuelve a Practicar
- **THEN** la pantalla muestra A sin revelar, en la posición 1 de 2

#### Scenario: El catálogo vuelve a leerse tras un error

- **GIVEN** la pantalla mostró la tanda A, B y después pasó al estado de error de catálogo
- **AND** el catálogo vuelve a poder leerse y la tanda activa sigue siendo A, B
- **WHEN** el usuario vuelve a Practicar
- **THEN** la pantalla muestra A sin revelar, en la posición 1 de 2

### Requirement: Revertir sin tanda que mostrar

Si después de revertir una autoevaluación no se puede mostrar ninguna tanda, la pantalla MUST mostrar el estado sin frases
para practicar o el de error de catálogo, según el motivo, y MUST NOT quedarse mostrando una frase con los controles
bloqueados.

#### Scenario: El catálogo deja de leerse al revertir

- **GIVEN** el botón flotante de revertir visible tras autoevaluar una frase, y un catálogo que deja de poder leerse
- **WHEN** el usuario pulsa el botón flotante de revertir
- **THEN** la pantalla muestra el estado de error de catálogo y no muestra ninguna frase

#### Scenario: No quedan frases disponibles al revertir

- **GIVEN** el botón flotante de revertir visible tras autoevaluar una frase, un cambio de derechos posterior que modifica
  las fuentes efectivas, y un catálogo que ya no tiene ninguna frase del nivel CEFR elegido
- **WHEN** el usuario pulsa el botón flotante de revertir
- **THEN** la pantalla indica que no hay frases para practicar y no muestra ninguna frase
