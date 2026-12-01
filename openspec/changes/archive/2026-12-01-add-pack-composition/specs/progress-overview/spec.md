## ADDED Requirements

### Requirement: El progreso cuenta solo frases de fuentes desbloqueadas

El total disponible y el recuento por nivel MUST contar solo frases de fuentes desbloqueadas (`phrase-sources`),
estén o no excluidas en el filtro de fuentes. Las frases de un paquete sin derecho MUST NOT contar, tengan o no
progreso.

#### Scenario: Un paquete bloqueado no cuenta

- **GIVEN** el nivel CEFR A1 vigente, seis frases A1 de la base sin progreso y cuatro frases A1 del paquete `p1` sin
  derecho, una de ellas con progreso de nivel 2
- **WHEN** el usuario abre la pantalla de progreso
- **THEN** la tarjeta destacada muestra 6 frases disponibles y la fila de la insignia "Plata" muestra 0 frases

#### Scenario: Un paquete desbloqueado cuenta

- **GIVEN** el mismo catálogo y progreso con `p1` desbloqueado
- **WHEN** el usuario abre la pantalla de progreso
- **THEN** la tarjeta destacada muestra 10 frases disponibles y la fila de la insignia "Plata" muestra 1 frase

#### Scenario: El filtro de fuentes no cambia el progreso

- **GIVEN** el mismo catálogo y progreso con `p1` desbloqueado y la base excluida del filtro de fuentes
- **WHEN** el usuario abre la pantalla de progreso
- **THEN** la tarjeta destacada muestra 10 frases disponibles
