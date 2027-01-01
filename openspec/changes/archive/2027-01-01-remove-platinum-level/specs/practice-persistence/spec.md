# Spec Delta

## ADDED Requirements

### Requirement: Migración del estado de práctica a la versión 3

Al actualizar desde un estado de práctica en la versión 2, el sistema MUST migrarlo a la versión 3 sin migración
destructiva (ADR-0030, ADR-0037). Cada frase guardada con nivel 4 (Platino) o 5 (Diamante) MUST quedar en nivel 4
(Diamante), y el resto de sus datos y de niveles MUST NOT cambiar. La tanda activa, su desglose y el contador de
sesiones MUST conservarse. Tras migrar, el estado MUST rechazar un nivel mayor que 4.

#### Scenario: Una frase en Diamante sigue en Diamante

- **GIVEN** una base en la versión 2 con una frase de `pt-PT` de nivel 5, racha 1, `dueAtSession` igual a 30 y
  revisión 2
- **WHEN** la app actualizada abre la base
- **THEN** la frase tiene nivel 4, racha 1, `dueAtSession` igual a 30 y revisión 2

#### Scenario: Una frase en Platino pasa a Diamante

- **GIVEN** una base en la versión 2 con una frase de `pt-PT` de nivel 4, racha 2 y `dueAtSession` igual a 20
- **WHEN** la app actualizada abre la base
- **THEN** la frase tiene nivel 4, racha 2 y `dueAtSession` igual a 20

#### Scenario: Los niveles de 0 a 3 no cambian al migrar

- **GIVEN** una base en la versión 2 con cuatro frases de niveles 0, 1, 2 y 3
- **WHEN** la app actualizada abre la base
- **THEN** las cuatro frases conservan sus niveles 0, 1, 2 y 3

#### Scenario: La tanda activa y el contador se conservan al migrar a la versión 3

- **GIVEN** una base en la versión 2 con una tanda activa de `pt-PT` de capacidad 10, con 3 aciertos y 1 fallo, una
  frase de nivel 5 en la posición 0 de la tanda y el contador de sesiones de `pt-PT` en 7
- **WHEN** la app actualizada abre la base
- **THEN** la tanda tiene capacidad 10, 3 aciertos y 1 fallo, la frase sigue en la posición 0 y el contador es 7

#### Scenario: Una base migrada rechaza un nivel 5

- **GIVEN** una base creada en la versión 2, que admitía niveles hasta 5, ya migrada a la versión 3
- **WHEN** se intenta guardar una frase con nivel 5
- **THEN** el guardado se rechaza con un error y no queda guardada ninguna frase de nivel 5
