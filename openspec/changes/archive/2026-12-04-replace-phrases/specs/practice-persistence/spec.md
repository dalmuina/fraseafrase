## MODIFIED Requirements

### Requirement: Persistencia del progreso por frase

El sistema MUST persistir una fila por cada frase con progreso o con posición en la tanda activa de
un idioma destino, con su nivel, su racha, su `dueAtSession`, su registro de respuestas (última sesión
respondida, sesiones seguidas y última sesión fallada) y la revisión de la frase con la que se practicó
(`phrase-catalog`, requisito "Revisión de cada frase"). El progreso de una frase MUST ser específico de su
idioma destino: la misma frase puede tener progreso distinto en dos idiomas destino. Tras reiniciar la app, el
progreso recuperado de cada idioma destino MUST ser igual al último guardado para ese idioma destino.

#### Scenario: Progreso sobrevive al reinicio

- **GIVEN** una frase de nivel 2 con `dueAtSession` igual a 13 guardada tras generar sesión en el
  idioma destino `pt-PT`
- **WHEN** la app se reinicia y se consulta el progreso de `pt-PT`
- **THEN** la frase tiene nivel 2 y `dueAtSession` igual a 13

#### Scenario: El registro de respuestas sobrevive al reinicio

- **GIVEN** una frase de `pt-PT` respondida por última vez en la sesión 12 con 3 sesiones seguidas y fallada en la
  sesión 11, y otra nunca respondida
- **WHEN** la app se reinicia y se consulta el progreso de `pt-PT`
- **THEN** la primera tiene última sesión respondida 12, 3 sesiones seguidas y última sesión fallada 11, y la
  segunda no tiene registro de respuestas

#### Scenario: El progreso de dos idiomas destino para la misma frase no se mezcla

- **GIVEN** la frase `0000-a1-saludos-001` con nivel 3 en el idioma destino `pt-PT` y nivel 0 en `en-GB`
- **WHEN** se consulta el progreso de esa frase en cada idioma destino
- **THEN** `pt-PT` devuelve nivel 3 y `en-GB` devuelve nivel 0

#### Scenario: La revisión practicada sobrevive al reinicio

- **GIVEN** una frase de `pt-PT` guardada con revisión 2 y nivel 1
- **WHEN** la app se reinicia y se consulta el progreso de `pt-PT`
- **THEN** la frase tiene revisión 2 y nivel 1

## ADDED Requirements

### Requirement: Migración del estado de práctica a la versión 2

Al actualizar desde un estado de práctica en la versión 1, el sistema MUST migrarlo a la versión 2 sin migración
destructiva (ADR-0030). Cada fila de progreso MUST conservar sus datos y quedar con revisión 1, y MUST conservarse la
tanda activa, su desglose y el contador de sesiones de cada idioma destino. La migración MUST probarse con un test que
parte de una base de la versión 1 con datos.

#### Scenario: El progreso de la versión 1 se conserva con revisión 1

- **GIVEN** una base del estado de práctica en la versión 1 con una frase de `pt-PT` de nivel 3, racha 2,
  `dueAtSession` igual a 20, en la posición 4 de la tanda activa y respondida por última vez en la sesión 18
- **WHEN** la app actualizada abre la base
- **THEN** la frase tiene nivel 3, racha 2, `dueAtSession` igual a 20, posición 4, última sesión respondida 18 y
  revisión 1

#### Scenario: La tanda activa y el contador se conservan tras migrar

- **GIVEN** una base del estado de práctica en la versión 1 con una tanda activa de `pt-PT` de capacidad 10, con 3
  aciertos y 1 fallo, y el contador de sesiones de `pt-PT` en 7
- **WHEN** la app actualizada abre la base
- **THEN** la tanda activa de `pt-PT` tiene capacidad 10, 3 aciertos y 1 fallo, y el contador de sesiones es 7
