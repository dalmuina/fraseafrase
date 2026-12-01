## MODIFIED Requirements

### Requirement: Candidatas a la tanda nueva

La tanda nueva MUST componerse solo con frases del nivel CEFR exactamente igual al elegido (ADR-0021) y de una fuente
efectiva (`phrase-sources`, ADR-0033), de tres tipos: pendientes (con progreso y `dueAtSession` igual o anterior a la
sesión actual), nuevas (sin progreso) y repaso adelantado (con progreso y `dueAtSession` posterior a la sesión actual).
Cada tipo MUST entrar en el tramo que le corresponde según la composición por tramos (ADR-0027); las frases en descanso
solo MUST entrar en el último tramo.

#### Scenario: Una frase pendiente vuelve a estar disponible en su sesión

- **GIVEN** una frase con `dueAtSession` igual a 12, y la sesión actual es 12
- **WHEN** se compone la tanda
- **THEN** la frase entra en la tanda

#### Scenario: Una frase con sesión futura no entra antes de su vencimiento

> El título es el heredado (OpenSpec no permite renombrar un escenario dentro de MODIFIED). Desde ADR-0026 la
> frase solo queda fuera si la tanda se llena antes; el caso contrario está en el escenario siguiente.

- **GIVEN** N igual a 10, sesión actual 12, diez pendientes de nivel 1, ninguna de nivel 0, ninguna frase nueva
  disponible, y una frase F con `dueAtSession` igual a 13
- **WHEN** se compone la tanda
- **THEN** la tanda contiene las diez pendientes y F no entra

#### Scenario: Una frase con sesión futura entra como repaso adelantado si falta sitio

- **GIVEN** N igual a 10, sesión actual 12, dos pendientes, ninguna frase nueva disponible, y una frase F con
  `dueAtSession` igual a 13
- **WHEN** se compone la tanda
- **THEN** la tanda contiene las dos pendientes y F

#### Scenario: Una frase de nivel alto sin vencer no entra

- **GIVEN** N igual a 10, sesión actual 20, ocho pendientes de nivel 1, ninguna de nivel 0, veinte frases nuevas
  disponibles, una frase de nivel 5 con `dueAtSession` igual a 30 y una frase de nivel 4 con `dueAtSession`
  igual a 25
- **WHEN** se compone la tanda
- **THEN** la tanda contiene las ocho pendientes y 2 nuevas, y ninguna de las dos frases de nivel 4 y 5

#### Scenario: Una pendiente de nivel CEFR inferior o superior no entra

- **GIVEN** una frase pendiente de nivel CEFR A1, otra pendiente de nivel CEFR C1 y otra de nivel CEFR C1 con
  `dueAtSession` posterior a la sesión actual, una frase nueva B1 N1, con el nivel elegido B1
- **WHEN** se compone la tanda
- **THEN** la tanda es solo N1

#### Scenario: Una pendiente del nivel CEFR elegido entra

- **GIVEN** dos frases pendientes de nivel CEFR A1, con el nivel elegido A1
- **WHEN** se compone la tanda
- **THEN** la tanda contiene ambas

#### Scenario: Sin material del nivel elegido la tanda sale más pequeña

- **GIVEN** todas las frases con progreso son de un nivel CEFR distinto al elegido, salvo dos pendientes del nivel
  elegido, sin frases nuevas del nivel elegido, con N igual a 20
- **WHEN** se compone la tanda
- **THEN** la tanda tiene exactamente esas dos frases


#### Scenario: Una frase de un paquete bloqueado no entra

- **GIVEN** el nivel elegido A1, una frase nueva A1 de la base y una frase nueva A1 del paquete `p1`, con `p1` sin
  derecho
- **WHEN** se compone la tanda
- **THEN** la tanda es solo la frase de la base

#### Scenario: Una pendiente de un paquete bloqueado no entra

- **GIVEN** el nivel elegido A1, una pendiente A1 de la base y una pendiente A1 del paquete `p1`, con `p1` sin derecho
- **WHEN** se compone la tanda
- **THEN** la tanda es solo la pendiente de la base

#### Scenario: Una frase de una fuente excluida no entra

- **GIVEN** el nivel elegido A1, la base y `p1` desbloqueadas, la base excluida del filtro, una frase nueva A1 de la
  base y una frase nueva A1 de `p1`
- **WHEN** se compone la tanda
- **THEN** la tanda es solo la frase de `p1`

#### Scenario: Las nuevas de un paquete desbloqueado entran después de las de la base

- **GIVEN** el nivel elegido A1, N igual a 10, ningún progreso, dos frases nuevas A1 de la base y dos del paquete `p1`
  desbloqueado
- **WHEN** se compone la tanda
- **THEN** la tanda contiene las dos frases de la base y después las dos de `p1`

## ADDED Requirements

### Requirement: El progreso fuera de las fuentes efectivas se conserva

Componer la tanda MUST NOT borrar ni cambiar el progreso de las frases que no son de una fuente efectiva. Si su fuente
vuelve a ser efectiva, MUST volver a ser candidata con el mismo nivel, racha y `dueAtSession`.

#### Scenario: El progreso de un paquete reembolsado no se borra

- **GIVEN** una frase del paquete `p1` con nivel 3, racha 1 y `dueAtSession` igual a 8, y `p1` sin derecho
- **WHEN** se compone la tanda
- **THEN** la frase no está en la tanda y su progreso sigue con nivel 3, racha 1 y `dueAtSession` igual a 8

#### Scenario: Al recuperar el derecho la frase vuelve con su progreso

- **GIVEN** la misma frase, con su nivel CEFR igual al elegido, y `p1` desbloqueado de nuevo en la sesión actual 8
- **WHEN** se compone la tanda
- **THEN** la frase entra en la tanda como pendiente con nivel 3, racha 1 y `dueAtSession` igual a 8
