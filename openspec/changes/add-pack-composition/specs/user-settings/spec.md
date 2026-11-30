## MODIFIED Requirements

### Requirement: Ajustes aplicados a la tanda activa

El sistema MUST ofrecer una forma de registrar y leer, por idioma destino, el nivel CEFR, la N y las
fuentes efectivas (`phrase-sources`) con los que se compuso la tanda activa vigente de ese idioma
destino ("ajustes aplicados"), independientemente de los ajustes editables de ese idioma destino.
Unos ajustes aplicados registrados sin fuentes MUST leerse con solo la base como fuente.

#### Scenario: Sin ajustes aplicados registrados

- **GIVEN** que no se ha registrado ningún ajuste aplicado para el idioma destino `pt-PT`
- **WHEN** se leen los ajustes aplicados de `pt-PT`
- **THEN** el resultado indica que no hay ninguno registrado

#### Scenario: Registrar y leer los ajustes aplicados

- **GIVEN** el nivel CEFR B1 y N igual a 25 recién compuestos para el idioma destino `pt-PT`
- **WHEN** se registran como ajustes aplicados de `pt-PT` y se leen a continuación
- **THEN** la lectura devuelve el nivel CEFR B1 y N igual a 25

#### Scenario: Los ajustes aplicados sobreviven al reinicio

- **GIVEN** el nivel CEFR B1 y N igual a 25 registrados como ajustes aplicados de `pt-PT`
- **WHEN** la app se reinicia y se leen los ajustes aplicados de `pt-PT`
- **THEN** la lectura devuelve el nivel CEFR B1 y N igual a 25

#### Scenario: Los ajustes aplicados de un idioma destino no se mezclan con los de otro

- **GIVEN** el nivel CEFR B1 y N igual a 25 registrados como ajustes aplicados de `pt-PT`
- **WHEN** se registran el nivel CEFR A2 y N igual a 10 como ajustes aplicados de `en-GB` y se leen
  los de ambos idiomas destino
- **THEN** `pt-PT` sigue devolviendo el nivel CEFR B1 y N igual a 25, y `en-GB` devuelve el nivel
  CEFR A2 y N igual a 10

#### Scenario: Los ajustes aplicados son independientes de los ajustes editables

- **GIVEN** el nivel CEFR A1 y N igual a 20 registrados como ajustes aplicados de `pt-PT`
- **WHEN** se guarda el nivel CEFR B2 y N igual a 15 como ajustes editables de `pt-PT`, sin registrar
  ningún ajuste aplicado nuevo
- **THEN** los ajustes aplicados de `pt-PT` siguen siendo el nivel CEFR A1 y N igual a 20

#### Scenario: Registrar y leer las fuentes de los ajustes aplicados

- **GIVEN** el nivel CEFR B1, N igual a 25 y la base y el paquete `p1` como fuentes efectivas recién
  compuestos para `pt-PT`
- **WHEN** se registran como ajustes aplicados de `pt-PT`, la app se reinicia y se leen
- **THEN** la lectura devuelve el nivel CEFR B1, N igual a 25 y la base y `p1` como fuentes

#### Scenario: Unos ajustes aplicados sin fuentes se leen con solo la base

- **GIVEN** el nivel CEFR A1 y N igual a 20 registrados como ajustes aplicados de `pt-PT` sin ninguna
  fuente registrada
- **WHEN** se leen los ajustes aplicados de `pt-PT`
- **THEN** la lectura devuelve el nivel CEFR A1, N igual a 20 y solo la base como fuente

## ADDED Requirements

### Requirement: Persistencia del filtro de fuentes

El sistema MUST guardar el filtro de fuentes como el conjunto de fuentes excluidas, común a todos los idiomas destino,
en el mismo almacén que los ajustes. Sin nada guardado, o con un valor ilegible, MUST NOT haber ninguna fuente excluida.
Guardar MUST sustituir el conjunto anterior.

#### Scenario: Sin filtro guardado no hay exclusiones

- **GIVEN** que no se ha guardado ningún filtro de fuentes
- **WHEN** se leen las fuentes excluidas
- **THEN** el conjunto está vacío

#### Scenario: El filtro sobrevive al reinicio

- **GIVEN** la base y el paquete `p1` guardados como fuentes excluidas
- **WHEN** la app se reinicia y se leen las fuentes excluidas
- **THEN** son la base y `p1`

#### Scenario: El filtro es el mismo para todos los idiomas destino

- **GIVEN** la base guardada como fuente excluida con `pt-PT` como idioma destino activo
- **WHEN** se cambia el idioma destino activo a `en-GB` y se leen las fuentes excluidas
- **THEN** son la base

#### Scenario: Guardar sustituye el filtro anterior

- **GIVEN** la base guardada como fuente excluida
- **WHEN** se guarda `p1` como única fuente excluida y se leen las fuentes excluidas
- **THEN** son solo `p1`

#### Scenario: Un almacén ilegible no excluye ninguna fuente

- **GIVEN** un almacén de ajustes que no se puede leer
- **WHEN** se leen las fuentes excluidas
- **THEN** el conjunto está vacío
