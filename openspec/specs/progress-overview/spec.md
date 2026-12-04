# progress-overview Specification

## Purpose

Define el progreso básico (ADR-0018): el total de frases disponibles del catálogo para el nivel
CEFR vigente, ese mismo nivel CEFR, y cuántas de esas frases hay en cada nivel de consolidación, más
la pantalla que los muestra.

## Requirements

### Requirement: Total de frases por nivel

La pantalla de progreso MUST mostrar, para cada nivel de 0 a 5, el número de frases del catálogo
del nivel CEFR vigente en ese nivel de consolidación junto a la insignia de ese nivel
(`level-badges`), incluida la insignia "sin rango" del nivel 0; la insignia MUST ser la única
identificación visible del nivel de esa fila - el número de nivel en sí MUST NOT aparecer como
texto, para no duplicar la insignia con un número.

#### Scenario: Catálogo con frases en varios niveles

- **GIVEN** el nivel CEFR B1 vigente y un catálogo de diez frases de nivel CEFR B1 donde tres tienen
  progreso de nivel de consolidación 2, una de nivel 5 y las seis restantes no tienen progreso
- **WHEN** el usuario abre la pantalla de progreso
- **THEN** la pantalla muestra una fila con la insignia "sin rango" y 6 frases, una fila con la
  insignia "Plata" y 3 frases, una fila con la insignia "Diamante" y 1 frase, y las filas de las
  insignias "Bronce", "Oro" y "Platino" con 0 frases cada una

#### Scenario: Ninguna frase con progreso

- **GIVEN** el nivel CEFR vigente y un catálogo de ocho frases de ese nivel CEFR sin ningún progreso
  registrado
- **WHEN** el usuario abre la pantalla de progreso
- **THEN** la pantalla muestra una fila con la insignia "sin rango" con 8 frases y el resto de filas
  con 0

#### Scenario: La fila de nivel 0 muestra la insignia sin rango y su número de frases

- **GIVEN** el nivel CEFR vigente y un catálogo con frases de ese nivel CEFR en nivel de
  consolidación 0
- **WHEN** el usuario abre la pantalla de progreso
- **THEN** la fila de nivel 0 muestra su número de frases junto a la insignia "sin rango" y sin el
  número "0" como etiqueta de nivel

### Requirement: Recuento por nivel acotado al nivel CEFR vigente

Solo las frases del catálogo del nivel CEFR vigente en ajustes MUST contarse en las filas por nivel
de consolidación. Una de esas frases sin progreso registrado MUST contarse en el nivel 0, y con
progreso registrado MUST contarse en su nivel actual. Una frase de un nivel CEFR distinto del
vigente MUST NOT contarse en ninguna fila. La suma de los seis niveles MUST ser igual al total de
frases del catálogo del nivel CEFR vigente.

#### Scenario: Frase de la tanda activa cuenta en nivel 0 de su propio nivel CEFR

- **GIVEN** el nivel CEFR vigente y un catálogo de cinco frases de ese nivel CEFR donde una está en
  la tanda activa con nivel de consolidación 0 y racha 2, y las otras cuatro no tienen progreso
- **WHEN** el usuario abre la pantalla de progreso
- **THEN** la pantalla muestra la fila con la insignia "sin rango" con 5 frases

#### Scenario: Una frase de otro nivel CEFR no se cuenta en ninguna fila

- **GIVEN** el nivel CEFR B1 vigente y un catálogo de seis frases de nivel CEFR B1 sin progreso y
  cuatro frases de nivel CEFR C1 sin progreso
- **WHEN** el usuario abre la pantalla de progreso
- **THEN** la suma de las seis filas por nivel es 6, no 10

### Requirement: Progreso sin tanda activa

La pantalla de progreso MUST mostrar el total de frases por nivel, el total de frases disponibles
del catálogo y el nivel CEFR vigente, haya o no tanda activa: ninguno de estos tres datos depende de
si hay una tanda activa.

#### Scenario: Sin tanda activa muestra el total disponible, el nivel CEFR y el total por nivel

- **GIVEN** que no hay tanda activa, un catálogo de seis frases sin progreso y el nivel CEFR B1
  guardado
- **WHEN** el usuario abre la pantalla de progreso
- **THEN** la pantalla muestra 6 frases disponibles, el nivel CEFR B1 y el nivel 0 con 6 frases

### Requirement: Total de frases disponibles y nivel CEFR vigente

La pantalla de progreso MUST mostrar, en una tarjeta destacada, el número total de frases **del
nivel CEFR vigente en ajustes** con progreso registrado en cualquier nivel de consolidación (la
suma de las seis filas por nivel) junto con el nivel CEFR guardado en los ajustes vigentes.

#### Scenario: El total coincide con la suma de los niveles

- **GIVEN** el nivel CEFR B1 guardado y un catálogo de diez frases de nivel CEFR B1 donde tres
  tienen progreso de nivel de consolidación 2, una de nivel 5 y las seis restantes no tienen
  progreso
- **WHEN** el usuario abre la pantalla de progreso
- **THEN** la tarjeta destacada muestra 10 frases disponibles y el nivel CEFR B1

#### Scenario: El total se actualiza si cambia el catálogo disponible

- **GIVEN** el nivel CEFR vigente y un catálogo de seis frases de ese nivel CEFR sin progreso
- **WHEN** el usuario abre la pantalla de progreso
- **THEN** la tarjeta destacada muestra 6 frases disponibles

#### Scenario: El total no incluye frases de otros niveles CEFR

- **GIVEN** el nivel CEFR B1 guardado y un catálogo de seis frases de nivel CEFR B1 sin progreso y
  cuatro frases de nivel CEFR C1 sin progreso
- **WHEN** el usuario abre la pantalla de progreso
- **THEN** la tarjeta destacada muestra 6 frases disponibles, no 10

### Requirement: Error de catálogo en el progreso

Si el catálogo no se puede cargar por cualquiera de sus motivos de error, la pantalla de progreso
MUST mostrar un estado de error que indique que el progreso no está disponible y MUST NOT mostrar
números de certificadas ni de niveles.

#### Scenario: Catálogo ilegible al abrir el progreso

- **GIVEN** un catálogo que no se puede leer
- **WHEN** el usuario abre la pantalla de progreso
- **THEN** la pantalla muestra un error que indica que el progreso no está disponible y no muestra
  ningún número

### Requirement: El progreso refleja los ajustes vigentes al volver a mostrarse

Cada vez que la pantalla de progreso se muestra, también al volver a ella desde otra pantalla, MUST
mostrar el recuento por nivel, el total disponible y el nivel CEFR vigentes del idioma destino
activo en ese momento, no los de una visita anterior.

#### Scenario: Volver a Progreso tras cambiar el idioma destino activo

- **GIVEN** el idioma destino activo `pt-PT` con un catálogo de seis frases sin progreso de su nivel
  CEFR vigente, y el idioma destino `en-GB` con un catálogo de cuatro frases sin progreso de su nivel
  CEFR vigente
- **AND** el usuario ha abierto la pantalla de progreso, que muestra 6 frases disponibles
- **WHEN** el usuario cambia el idioma destino activo a `en-GB` desde Ajustes y vuelve a la pantalla de
  progreso
- **THEN** la tarjeta destacada muestra 4 frases disponibles, la fila con la insignia "sin rango"
  muestra 4 frases y la cabecera muestra el icono de `en-GB`

#### Scenario: Volver a Progreso tras aplicar otro nivel CEFR

- **GIVEN** el nivel CEFR B1 vigente y un catálogo de seis frases de nivel CEFR B1 y cuatro de nivel
  CEFR C1, todas sin progreso
- **AND** el usuario ha abierto la pantalla de progreso, que muestra 6 frases disponibles y el nivel CEFR B1
- **WHEN** el usuario aplica el nivel CEFR C1 desde Ajustes y vuelve a la pantalla de progreso
- **THEN** la tarjeta destacada muestra 4 frases disponibles y el nivel CEFR C1

### Requirement: La relectura del progreso no pasa por el estado de carga

Si la pantalla de progreso ya mostraba progreso, al volver a mostrarse MUST NOT mostrar el estado de
carga mientras relee: mantiene el progreso anterior hasta tener el nuevo.

#### Scenario: Volver a Progreso sin cambios no pasa por el estado de carga

- **GIVEN** que el usuario ha abierto la pantalla de progreso y muestra 6 frases disponibles
- **WHEN** el usuario vuelve a la pantalla de progreso sin haber cambiado ningún ajuste
- **THEN** la pantalla sigue mostrando 6 frases disponibles y en ningún momento muestra el estado de carga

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
