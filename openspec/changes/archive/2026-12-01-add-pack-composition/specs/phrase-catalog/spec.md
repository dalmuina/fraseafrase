## ADDED Requirements

### Requirement: Paquete de depuración

La build de depuración MUST registrar el paquete `debug`, de bloque `9000`, en el registro de depuración, con un
documento por cada idioma de la base y 5 frases de cada nivel CEFR de A1 a C1 (25 por documento). La build de
publicación MUST NOT incluir ese registro ni sus documentos.

#### Scenario: El catálogo de depuración incluye el paquete debug

- **GIVEN** los assets de la build de depuración
- **WHEN** se carga el registro de paquetes
- **THEN** contiene el paquete `debug` con el bloque `9000`

#### Scenario: Cada documento del paquete debug tiene 5 frases por nivel CEFR

- **GIVEN** los documentos del paquete `debug` de la build de depuración
- **WHEN** se cuentan sus frases por nivel CEFR
- **THEN** cada documento tiene 5 frases de cada nivel de A1 a C1, y hay un documento por cada idioma de la base

#### Scenario: La build de publicación no incluye el paquete debug

- **GIVEN** los assets de la build de publicación
- **WHEN** se carga el registro de paquetes
- **THEN** no contiene el paquete `debug`

### Requirement: El catálogo de depuración cumple el contrato del catálogo

Los documentos y el registro de la build de depuración MUST cumplir los mismos contratos que los de publicación: formato
de los ids, bloques del registro, cada documento solo con bloques de su fuente, ids paralelos entre idiomas y
permanencia de los ids publicados en su `released-ids` por idioma.

#### Scenario: El contrato se ejecuta sobre el catálogo de depuración

- **GIVEN** el registro y los documentos de la build de depuración
- **WHEN** se ejecutan los contratos del catálogo
- **THEN** ninguno devuelve ninguna violación

#### Scenario: Un id publicado del paquete debug que desaparece incumple el contrato

- **GIVEN** el id `9000-a1-saludos-001` en el `released-ids` de `pt-PT` del paquete `debug` y un documento de `pt-PT`
  del paquete `debug` sin ese id
- **WHEN** se ejecuta el contrato de permanencia
- **THEN** la comprobación devuelve `9000-a1-saludos-001`
