## ADDED Requirements

### Requirement: Una frase sustituida vuelve a ser nueva al componer

Al componer la tanda, el progreso de una frase guardado con una revisión menor que su revisión en el catálogo
(`phrase-catalog`) MUST NOT contar: la frase MUST tratarse como nueva, con las reglas de cualquier nueva. Si entra, MUST
empezar con nivel 0, racha 0, sin registro de respuestas y con la revisión del catálogo. El progreso con una revisión
igual o mayor que la del catálogo MUST contar como hasta ahora.

#### Scenario: El progreso de una revisión anterior no cuenta

- **GIVEN** el nivel CEFR A1, N igual a 10, la sesión actual 8 y una frase A1 B con progreso de nivel 3, racha 1 y
  revisión 1, y B tiene revisión 2 en el catálogo y es la primera frase A1 sin progreso vigente en orden de catálogo
- **WHEN** se genera la sesión y la tanda admite al menos una frase nueva
- **THEN** B entra en la tanda como nueva, con nivel 0, racha 0, sin registro de respuestas y revisión 2

#### Scenario: Una frase sustituida que no entra conserva su progreso anterior sin contarlo

- **GIVEN** el nivel CEFR A1, una frase A1 B con progreso de nivel 3 y revisión 1, B en revisión 2 en el catálogo, y
  una composición en la que no entra ninguna frase nueva
- **WHEN** se compone la tanda
- **THEN** B no entra en la tanda, ni como nueva ni por su progreso anterior

#### Scenario: Una corrección sin cambio de revisión conserva el progreso

- **GIVEN** una frase B con progreso de nivel 3, racha 1, `dueAtSession` igual a la sesión actual y revisión 1, y B
  con otro texto y revisión 1 en el catálogo
- **WHEN** se compone la tanda
- **THEN** B entra como pendiente con nivel 3 y racha 1

#### Scenario: Una revisión guardada mayor que la del catálogo cuenta como vigente

- **GIVEN** una frase B con progreso de nivel 2, `dueAtSession` igual a la sesión actual 8 y revisión 3, y B en
  revisión 2 en el catálogo
- **WHEN** se compone la tanda
- **THEN** B entra como pendiente con nivel 2 y revisión 3, no como nueva

### Requirement: Una frase sustituida de la tanda activa se presenta como nueva

Al obtener la sesión de práctica, cada frase de la tanda activa con una revisión guardada menor que la del catálogo
MUST quedarse en su posición, pasar a nivel 0, racha 0, sin registro de respuestas, pendiente y con la revisión del
catálogo, y mostrarse como nueva. MUST conservar si ya se respondió en la tanda. El resto de la tanda, sus aciertos,
fallos y subidas y el contador de sesiones MUST NOT cambiar. El cambio MUST persistirse.

#### Scenario: La frase sustituida de la tanda activa aparece como nueva

- **GIVEN** una tanda activa de `pt-PT` con las frases A, B y C en ese orden, B con nivel 3, racha 2, registro de
  respuestas y revisión 1, y B en revisión 2 en el catálogo
- **WHEN** se obtiene la sesión de práctica
- **THEN** la tanda sigue siendo A, B, C, B se muestra con nivel 0, racha 0 y la marca de frase nueva, y A y C no
  cambian

#### Scenario: Responder la frase sustituida parte del nivel 0

- **GIVEN** la tanda activa de `pt-PT` con B ya presentada como nueva tras su sustitución, en la sesión 9
- **WHEN** el usuario acierta B
- **THEN** B tiene nivel 0, racha 1 y revisión 2

#### Scenario: La frase sustituida ya respondida en la tanda sigue respondida

- **GIVEN** una tanda activa en la que B, con revisión 1, ya se respondió en esta tanda, y B en revisión 2 en el
  catálogo
- **WHEN** se obtiene la sesión de práctica
- **THEN** B se muestra como nueva y sigue contando como respondida en la tanda, y los aciertos y fallos de la tanda
  no cambian

#### Scenario: La frase sustituida sigue como nueva tras reiniciar

- **GIVEN** la tanda activa de `pt-PT` con B ya presentada como nueva tras su sustitución y sin responder
- **WHEN** la app se reinicia y se obtiene la sesión de práctica
- **THEN** B se muestra con nivel 0, racha 0 y la marca de frase nueva
