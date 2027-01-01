## ADDED Requirements

### Requirement: Una frase sustituida cuenta en el nivel 0

En el resumen de progreso, una frase cuyo progreso guardado tenga una revisión menor que su revisión en el catálogo
(`phrase-catalog`, requisito "Revisión de cada frase") MUST contar como una frase sin progreso, en el nivel de
consolidación 0. El total disponible MUST NOT cambiar. Leer el resumen MUST NOT modificar el progreso guardado.

#### Scenario: La frase sustituida pasa a la fila de nivel 0

- **GIVEN** el nivel CEFR A1 vigente y un catálogo de cuatro frases A1, donde B tiene progreso de nivel 3 con revisión
  1 y revisión 2 en el catálogo, C tiene progreso de nivel 3 con revisión 1 y revisión 1 en el catálogo, y las otras
  dos no tienen progreso
- **WHEN** el usuario abre la pantalla de progreso
- **THEN** la fila de nivel 0 muestra 3 frases, la de nivel 3 muestra 1 frase y el total disponible es 4

#### Scenario: Leer el resumen no reinicia el progreso guardado

- **GIVEN** una frase B con progreso de nivel 3 y revisión 1, y B en revisión 2 en el catálogo
- **WHEN** se lee el resumen de progreso
- **THEN** el progreso guardado de B sigue con nivel 3 y revisión 1
