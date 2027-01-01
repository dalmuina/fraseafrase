# practice-persistence Specification

## Purpose

Define cómo se guarda y se recupera el estado del usuario entre sesiones: el progreso por frase, la tanda activa con su orden y su capacidad, y el contador de sesiones generadas. Fija la composición de la tanda siguiente como operación atómica y la coherencia de posiciones, según ADR-0012, ADR-0013 y ADR-0017. El comportamiento de la tanda y de la resolución de cada frase se especifica en `practice-batch` y `spaced-repetition`; esta especificación solo cubre su persistencia.

## Requirements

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

### Requirement: Posición de la tanda activa

Cada frase de la tanda activa de un idioma destino MUST ocupar una posición única (`batch_position`)
**dentro de ese idioma destino**. Una frase fuera de la tanda activa de su idioma destino MUST NOT
tener posición. La misma frase MUST poder ocupar posiciones distintas, o ninguna, en tandas activas
de idiomas destino distintos.

#### Scenario: Posición repetida se rechaza

- **GIVEN** dos frases distintas del mismo idioma destino con la misma posición de tanda
- **WHEN** se intenta guardar
- **THEN** el guardado falla y no se modifica el estado

#### Scenario: La misma posición es válida en idiomas destino distintos

- **GIVEN** una frase de `pt-PT` en la posición 0 de su tanda activa
- **WHEN** se guarda una frase de `en-GB` en la posición 0 de su propia tanda activa
- **THEN** el guardado se completa sin error

### Requirement: Tanda activa única

Cada idioma destino MUST tener como máximo una tanda activa. Su existencia MUST indicarse por la
presencia de una única fila de la tabla `active_batch` para ese idioma destino. Su capacidad MUST
estar entre 10 y 30 inclusive. La tanda activa de un idioma destino MUST ser independiente de la
tanda activa de cualquier otro idioma destino.

#### Scenario: Sin tanda activa

- **GIVEN** que la tabla `active_batch` no tiene ninguna fila para el idioma destino `pt-PT`
- **WHEN** se consulta la tanda activa de `pt-PT`
- **THEN** el resultado indica que no hay tanda activa

#### Scenario: Capacidad fuera de rango se rechaza

- **GIVEN** una tanda activa con capacidad 31 para un idioma destino
- **WHEN** se intenta guardar
- **THEN** el guardado falla y no se modifica el estado

#### Scenario: La tanda activa de un idioma destino no afecta a la de otro

- **GIVEN** una tanda activa guardada para `pt-PT`
- **WHEN** se consulta si hay tanda activa para `en-GB`
- **THEN** el resultado indica que no hay tanda activa para `en-GB`

### Requirement: Orden de la tanda activa

La tanda activa de un idioma destino MUST recuperarse en el mismo orden en que se guardó, según
`batch_position`. Responder una frase MUST cambiar su posición al final de la lista de su idioma
destino, sin afectar al orden de la tanda activa de ningún otro idioma destino.

#### Scenario: Orden tras responder

- **GIVEN** una tanda activa del idioma destino `pt-PT` con las frases A, B y C en ese orden
- **WHEN** se responde A y se guarda la tanda
- **THEN** al recuperarla el orden es B, C, A

### Requirement: Persistencia del contador de sesiones generadas

El sistema MUST persistir un contador de sesiones generadas por idioma destino, en 0 si no hay
ninguno guardado para ese idioma destino. Generar sesión de un idioma destino MUST incrementar su
contador en 1 y persistir el nuevo valor en la misma transacción que la tanda siguiente de ese mismo
idioma destino, sin modificar el contador de ningún otro idioma destino. Recomponer la tanda activa
por cambio de ajustes MUST NOT modificarlo.

#### Scenario: El contador sobrevive al reinicio

- **GIVEN** un contador de sesiones generadas igual a 7 guardado para el idioma destino `pt-PT`
- **WHEN** la app se reinicia y se consulta el contador de `pt-PT`
- **THEN** su valor es 7

#### Scenario: Sin contador guardado el valor por defecto es 0

- **GIVEN** que no hay ningún contador guardado para el idioma destino `en-GB`
- **WHEN** se consulta el contador de sesiones generadas de `en-GB`
- **THEN** su valor es 0

#### Scenario: Generar sesión en un idioma destino no incrementa el contador de otro

- **GIVEN** el contador de sesiones generadas en 7 para `pt-PT` y en 3 para `en-GB`
- **WHEN** se genera sesión para `pt-PT`
- **THEN** el contador de `pt-PT` queda en 8 y el de `en-GB` sigue en 3

### Requirement: Composición atómica de la tanda siguiente

Generar una sesión o recomponer la tanda activa por cambio de ajustes, para un idioma destino, MUST
persistir en una única transacción el progreso, el contador de sesiones (si cambia) y la nueva tanda
activa de ese idioma destino, o bien no persistir nada. Si cualquier paso falla, el estado de ese
idioma destino MUST quedar exactamente como antes del intento, sin afectar al estado de ningún otro
idioma destino.

#### Scenario: Fallo a mitad de la operación no deja estado parcial

- **GIVEN** una tanda activa con tres frases y un fallo de escritura al persistir la tanda siguiente
  del idioma destino `pt-PT`
- **WHEN** se intenta generar sesión para `pt-PT`
- **THEN** la tanda activa, el progreso y el contador de sesiones de `pt-PT` quedan iguales a los de
  antes del intento

#### Scenario: Generar sesión persiste todo a la vez

- **GIVEN** una tanda activa completa de un idioma destino
- **WHEN** se genera sesión para ese idioma destino
- **THEN** el contador de sesiones y la nueva tanda activa de ese idioma destino quedan persistidos
  en la misma operación

### Requirement: Composición única tras vaciar la tanda activa

Tras vaciar la tanda activa de un idioma destino, `ObtainActiveBatch` de ese idioma destino MUST
componer la tanda siguiente una sola vez y dentro de la misma transacción de escritura que la
guarda, solo cuando no hay tanda activa para ese idioma destino. Las llamadas siguientes de ese mismo
idioma destino MUST devolver la tanda ya compuesta sin componer otra.

#### Scenario: Vaciar la tanda activa no compone la tanda siguiente por sí solo

- **GIVEN** una tanda con composición posible para la tanda siguiente de un idioma destino
- **WHEN** se vacía la tanda activa de ese idioma destino sin componer
- **THEN** no hay tanda activa para ese idioma destino y el progreso no contiene frases nuevas
  añadidas por esa operación

#### Scenario: Obtener dos veces tras vaciar compone una sola vez

- **GIVEN** la tanda activa de un idioma destino vaciada, con composición posible para la tanda
  siguiente
- **WHEN** se obtiene la tanda activa de ese idioma destino dos veces seguidas
- **THEN** la primera llamada devuelve `Created` con la tanda compuesta, la segunda devuelve
  `Existing` con la misma tanda, y no se compone otra

### Requirement: Recomposición de la tanda activa al detectar ajustes aplicados distintos

Al obtener la tanda activa de un idioma destino que ya tiene una, el sistema MUST compararla contra
sus ajustes aplicados registrados (`user-settings`) y recomponerla de inmediato si difieren de los
ajustes guardados vigentes junto con las fuentes efectivas vigentes (`phrase-sources`), sin tocar
progreso ni el contador de sesiones. Esta comparación MUST repetirse en cada obtención, sobreviva o no
la app de por medio. Si no hay ningún ajuste aplicado registrado todavía, el sistema MUST registrar
los ajustes guardados y las fuentes efectivas vigentes como sus ajustes aplicados en esa misma
obtención, sin recomponer la tanda existente.
#### Scenario: Ajustes aplicados distintos recomponen sin tocar el progreso

- **GIVEN** una tanda activa de un idioma destino compuesta con el nivel CEFR A1 y N igual a 20,
  registrados como sus ajustes aplicados, y una frase de esa tanda con racha 2
- **WHEN** los ajustes guardados de ese idioma destino pasan a tener el nivel CEFR B1 y se obtiene su
  tanda activa
- **THEN** la tanda activa se recompone con frases del nivel CEFR B1, sin incrementar el contador de
  sesiones generadas y conservando la racha, el nivel de consolidación y el `dueAtSession` de la frase
  de racha 2 sin cambios

#### Scenario: Ajustes aplicados iguales no recomponen

- **GIVEN** una tanda activa de un idioma destino compuesta con el nivel CEFR B1 y N igual a 20,
  registrados como sus ajustes aplicados, que siguen siendo los ajustes guardados vigentes de ese
  idioma destino
- **WHEN** se obtiene la tanda activa de ese idioma destino
- **THEN** se devuelve la misma tanda activa, sin recomponerla

#### Scenario: Sin ajustes aplicados registrados todavía no se recompone

- **GIVEN** una tanda activa de un idioma destino sin ningún ajuste aplicado registrado para ese
  idioma destino, con el nivel CEFR B1 y N igual a 15 guardados y ningún paquete desbloqueado
- **WHEN** se obtiene la tanda activa de ese idioma destino
- **THEN** se devuelve la tanda activa existente tal cual, sin recomponerla, y los ajustes aplicados
  registrados de ese idioma destino quedan en el nivel CEFR B1, N igual a 15 y solo la base como fuente
  efectiva

#### Scenario: Tras registrarse, un cambio posterior de ajustes ya recompone

- **GIVEN** una tanda activa de un idioma destino sin ajustes aplicados registrados, obtenida una vez
  con el nivel CEFR A1 y N igual a 20 guardados (lo que registra ese nivel y esa N como sus ajustes
  aplicados)
- **WHEN** los ajustes guardados de ese idioma destino cambian al nivel CEFR B1 y se obtiene su tanda
  activa de nuevo
- **THEN** la tanda activa se recompone con frases del nivel CEFR B1

#### Scenario: El cambio sobrevive al reinicio de la app

- **GIVEN** una tanda activa de un idioma destino compuesta con el nivel CEFR A1, registrado como su
  ajuste aplicado, y un cambio posterior de los ajustes guardados de ese idioma destino al nivel CEFR
  B1 hecho sin volver a obtener su tanda activa
- **WHEN** la app se reinicia y se obtiene la tanda activa de ese idioma destino
- **THEN** la tanda activa se recompone con frases del nivel CEFR B1

#### Scenario: Desbloquear un paquete recompone la tanda

- **GIVEN** una tanda activa de un idioma destino compuesta con solo la base como fuente efectiva,
  registrada en sus ajustes aplicados, y una frase de esa tanda con racha 2
- **WHEN** se desbloquea el paquete `p1` y se obtiene su tanda activa
- **THEN** la tanda activa se recompone con la base y `p1` como fuentes efectivas, sin incrementar el
  contador de sesiones generadas y conservando la racha, el nivel de consolidación y el `dueAtSession`
  de la frase de racha 2

#### Scenario: Perder el derecho de un paquete recompone la tanda sin sus frases

- **GIVEN** una tanda activa compuesta con la base y `p1` como fuentes efectivas, registradas en sus
  ajustes aplicados, que contiene frases de `p1`
- **WHEN** `p1` pierde el derecho y se obtiene la tanda activa
- **THEN** la tanda activa se recompone sin ninguna frase de `p1`, sin error, y el progreso de las
  frases de `p1` no cambia

#### Scenario: Cambiar el filtro de fuentes recompone la tanda

- **GIVEN** una tanda activa compuesta con la base y `p1` como fuentes efectivas, registradas en sus
  ajustes aplicados
- **WHEN** se excluye la base del filtro de fuentes y se obtiene la tanda activa
- **THEN** la tanda activa se recompone con solo `p1` como fuente efectiva

#### Scenario: Un filtro que no cambia las fuentes efectivas no recompone

- **GIVEN** una tanda activa compuesta con solo la base como fuente efectiva, registrada en sus
  ajustes aplicados, y ningún paquete desbloqueado
- **WHEN** se excluye del filtro el paquete `p1`, sin derecho, y se obtiene la tanda activa
- **THEN** se devuelve la misma tanda activa, sin recomponerla

### Requirement: Registro de los ajustes aplicados al componer

Toda composición de la tanda activa de un idioma destino (su primer uso, generar sesión, o la
recomposición al detectar ajustes aplicados distintos) MUST registrar sus ajustes guardados vigentes y
las fuentes efectivas con que se compuso como los ajustes aplicados de ese idioma destino, en la
misma operación.

#### Scenario: El primer uso registra sus ajustes aplicados

- **GIVEN** un idioma destino sin tanda activa ni ajustes aplicados registrados, con el nivel CEFR A1
  y N igual a 20 guardados y ningún paquete desbloqueado
- **WHEN** se obtiene la tanda activa de ese idioma destino
- **THEN** los ajustes aplicados registrados de ese idioma destino quedan en el nivel CEFR A1, N
  igual a 20 y solo la base como fuente efectiva

#### Scenario: Generar sesión registra sus ajustes aplicados

- **GIVEN** un idioma destino con el nivel CEFR B1 y N igual a 15 guardados
- **WHEN** se genera sesión para ese idioma destino
- **THEN** los ajustes aplicados registrados de ese idioma destino quedan en el nivel CEFR B1 y N
  igual a 15

#### Scenario: Generar sesión registra sus fuentes efectivas

- **GIVEN** un idioma destino con la base y el paquete `p1` desbloqueados y un filtro sin exclusiones
- **WHEN** se genera sesión para ese idioma destino
- **THEN** los ajustes aplicados registrados de ese idioma destino tienen la base y `p1` como fuentes
  efectivas

### Requirement: Lectura coherente del estado

La lectura del estado de un idioma destino MUST devolver un único estado consistente: el progreso,
la tanda activa y el contador de sesiones de ese idioma destino corresponden a la misma versión
persistida.

#### Scenario: Lectura durante una composición

- **GIVEN** una composición de la tanda siguiente en curso para un idioma destino
- **WHEN** se lee el estado de ese idioma destino
- **THEN** la lectura devuelve el estado anterior o el posterior a la composición, nunca una mezcla
  de ambos

### Requirement: Primer uso

Si la base de datos no tiene progreso ni tanda para un idioma destino, `ObtainActiveBatch` de ese
idioma destino MUST componer la primera tanda de ese idioma destino con las frases nuevas del nivel
elegido para ese idioma destino.

#### Scenario: Primer uso crea la primera tanda

- **GIVEN** una base de datos sin progreso ni tanda para el idioma destino `pt-PT`, un catálogo de
  `pt-PT` con quince frases A1 y el nivel elegido A1 con N igual a 20 para `pt-PT`
- **WHEN** se obtiene la tanda activa de `pt-PT`
- **THEN** el resultado es `Created` con las quince frases en orden de catálogo, todas de nivel 0
  (la primera tanda se llena hasta N o hasta agotar las frases del nivel, ADR-0026)

#### Scenario: El primer uso de un idioma destino no crea tanda para otro

- **GIVEN** `pt-PT` con progreso y tanda activa ya existentes, y `en-GB` sin progreso ni tanda
- **WHEN** se obtiene la tanda activa de `en-GB`
- **THEN** se compone la primera tanda de `en-GB` y la tanda activa de `pt-PT` no se modifica

### Requirement: Existe una única instancia de `PracticeDatabase` en el grafo de la aplicación

En el grafo de la aplicación, toda obtención de `PracticeDatabase` MUST devolver la misma instancia.

#### Scenario: Dos obtenciones de la base de datos desde el grafo de producción devuelven la misma instancia

- **GIVEN** la aplicación con su grafo de Hilt de producción (`PersistenceModule`)
- **WHEN** se obtiene `PracticeDatabase` dos veces
- **THEN** ambas referencias son la misma instancia

### Requirement: Obtención concurrente de la tanda activa

Cuando dos obtenciones de la tanda activa de un mismo idioma destino coinciden y las dos deciden componer o
recomponer, el sistema MUST componer una sola vez. La obtención que, al escribir, encuentra la tanda activa distinta
de la que observó (por otra obtención o por una autoevaluación) MUST devolver la tanda vigente como `Existing`, o
`NothingAvailable` si ya no hay tanda activa, sin vaciarla ni recomponerla, sin añadir progreso y sin cambiar el
contador de sesiones generadas.

#### Scenario: Dos obtenciones simultáneas sin tanda activa componen una sola tanda

- **GIVEN** `pt-PT` sin tanda activa, con el contador de sesiones generadas a 0, un catálogo de `pt-PT` con treinta
  frases A1, el nivel elegido A1 con N igual a 10, y progreso previo de 4 frases A1 con nivel de consolidación 1 y
  `dueAtSession` 5
- **WHEN** se obtienen dos veces a la vez la tanda activa de `pt-PT` y las dos leen "sin tanda activa" antes de que
  ninguna escriba
- **THEN** queda una única tanda activa de 10 frases, exactamente una obtención devuelve `Created` y la otra
  `Existing` con esa misma tanda en el mismo orden, el progreso de `pt-PT` contiene exactamente las 4 frases previas
  y las 6 nuevas de esa tanda, y el contador de sesiones generadas sigue a 0

#### Scenario: La obtención que llega tarde no recompone la tanda ya compuesta

- **GIVEN** una obtención de la tanda activa de un idioma destino que ha leído "sin tanda activa" y otra que, antes
  de que la primera escriba, ya ha guardado una tanda de 10 frases
- **WHEN** la primera obtención escribe
- **THEN** el resultado es `Existing` con la tanda de 10 frases ya guardada, en el mismo orden, y el progreso no
  cambia

#### Scenario: La obtención que llega tarde sin tanda vigente devuelve que no hay frases

- **GIVEN** una obtención de la tanda activa de un idioma destino que ha leído una tanda activa y otra que, antes de
  que la primera escriba, ha vaciado esa tanda sin encontrar frases para componer la siguiente
- **WHEN** la primera obtención escribe
- **THEN** el resultado es `NothingAvailable`, no hay tanda activa y el progreso y el contador de sesiones generadas
  no cambian

#### Scenario: Dos obtenciones simultáneas tras un cambio de ajustes recomponen una sola vez

- **GIVEN** una tanda activa de un idioma destino compuesta con el nivel CEFR A1 y N igual a 10, registrados como sus
  ajustes aplicados, con el contador de sesiones generadas a 0, progreso previo de 4 frases B1 con nivel de
  consolidación 1 y `dueAtSession` 5, un catálogo con las frases A1 de la tanda activa y treinta frases B1, y los ajustes guardados de ese idioma
  destino cambiados al nivel CEFR B1
- **WHEN** se obtienen dos veces a la vez la tanda activa de ese idioma destino y las dos leen la tanda A1 antes de
  que ninguna escriba
- **THEN** la tanda activa se recompone una sola vez con 10 frases B1, exactamente una obtención devuelve `Created` y
  la otra `Existing` con esa misma tanda, y el progreso solo añade las 6 frases B1 nuevas de esa tanda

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
