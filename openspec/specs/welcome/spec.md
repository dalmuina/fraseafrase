# welcome Specification

## Purpose

Define la bienvenida que explica el método de práctica y pide el idioma destino y el nivel CEFR antes de la primera tanda,
y cómo se vuelve a consultar esa explicación.

## Requirements

### Requirement: Bienvenida hasta completarla

Al arrancar, la app MUST mostrar la bienvenida, sin la barra de navegación inferior, si no se ha completado nunca en esa
instalación o en la copia restaurada. Una vez completada, MUST NOT volver a mostrarse al arrancar. Si el almacén donde se
guarda ese dato es ilegible, la app MUST NOT mostrarla.

#### Scenario: Primer arranque

- **GIVEN** una instalación nueva, sin datos guardados
- **WHEN** el usuario abre la app
- **THEN** se muestra la primera página de la bienvenida y no aparece la barra de navegación inferior

#### Scenario: Arranque con la bienvenida completada

- **GIVEN** la bienvenida completada
- **WHEN** el usuario cierra la app y la vuelve a abrir
- **THEN** se muestra Practicar y no la bienvenida

#### Scenario: Cerrar la app a medias

- **GIVEN** la bienvenida en la tercera página, con un idioma elegido y sin pulsar "Empezar"
- **WHEN** la app se cierra y se vuelve a abrir
- **THEN** se muestra la primera página de la bienvenida

#### Scenario: Usuario que ya practicaba antes de existir la bienvenida

- **GIVEN** progreso y ajustes guardados y ningún registro de la bienvenida
- **WHEN** el usuario abre la app
- **THEN** se muestra la bienvenida y el progreso y los ajustes guardados no cambian

#### Scenario: Almacén ilegible

- **GIVEN** un almacén cuya lectura falla con un error de entrada/salida
- **WHEN** se consulta si la bienvenida está completada
- **THEN** el resultado es que sí

### Requirement: Páginas de la bienvenida

La bienvenida MUST tener tres páginas, en este orden: cómo se practica, cómo se sube de rango y elección. Las dos
primeras MUST ofrecer "Siguiente", que avanza una página, y "Saltar", que lleva a la de elección.

#### Scenario: Contenido de la primera página

- **GIVEN** la interfaz en español
- **WHEN** se muestra la primera página
- **THEN** su título es "Traduce y comprueba" y su texto explica traducir mentalmente, mostrar la traducción y marcar
  acierto o fallo

#### Scenario: Contenido de la segunda página

- **GIVEN** la interfaz en español
- **WHEN** se muestra la segunda página
- **THEN** su título es "Sube de rango" y su texto dice que 3 aciertos suben de rango, que un fallo resta un solo acierto y
  que el usuario decide cuándo generar la sesión siguiente

#### Scenario: Avanzar

- **GIVEN** la primera página
- **WHEN** el usuario pulsa "Siguiente" dos veces
- **THEN** pasa por la segunda página y llega a la de elección

#### Scenario: Saltar la explicación

- **GIVEN** la primera página
- **WHEN** el usuario pulsa "Saltar"
- **THEN** se muestra la página de elección, sin completar la bienvenida

### Requirement: Volver atrás en la bienvenida

La acción de volver del sistema MUST mostrar la página anterior en la segunda y la tercera página. En la primera MUST
salir de la app sin completar la bienvenida.

#### Scenario: Volver desde la segunda página

- **GIVEN** la segunda página
- **WHEN** el usuario vuelve atrás
- **THEN** se muestra la primera página

#### Scenario: Volver desde la elección tras saltar

- **GIVEN** la página de elección, a la que se llegó con "Saltar" desde la primera
- **WHEN** el usuario vuelve atrás
- **THEN** se muestra la segunda página

#### Scenario: Volver desde la primera página

- **GIVEN** la primera página
- **WHEN** el usuario vuelve atrás
- **THEN** la bienvenida no intercepta la acción y sigue sin completarse

### Requirement: Página conservada al recrear la actividad

Cuando el sistema recrea la actividad sin terminar el proceso (giro de pantalla, cambio de tema o cambio del idioma de la
app), la bienvenida MUST conservar la página y lo elegido en ella.

#### Scenario: Giro en la página de elección

- **GIVEN** la página de elección con `pt-PT` y el nivel B1 elegidos
- **WHEN** el sistema recrea la actividad
- **THEN** sigue la página de elección con `pt-PT` y B1

### Requirement: Elección del idioma destino

La página de elección MUST ofrecer los idiomas destino disponibles salvo el idioma de origen y MUST NOT preseleccionar
ninguno. "Empezar" MUST estar desactivado hasta que haya un idioma elegido.

#### Scenario: Sin idioma preseleccionado

- **GIVEN** `de-DE`, `es-ES` y `pt-PT` disponibles y `es-ES` como idioma de origen
- **WHEN** se muestra la página de elección
- **THEN** ofrece `de-DE` y `pt-PT`, ninguno está elegido y "Empezar" está desactivado

#### Scenario: Usuario con un idioma destino guardado

- **GIVEN** `pt-PT` guardado como idioma destino activo y la bienvenida sin completar
- **WHEN** se muestra la página de elección
- **THEN** ningún idioma está elegido y "Empezar" está desactivado

#### Scenario: Elegir un idioma activa Empezar

- **GIVEN** la página de elección sin idioma elegido
- **WHEN** el usuario elige `pt-PT`
- **THEN** `pt-PT` queda elegido y "Empezar" está activado

### Requirement: Elección del nivel CEFR

La página de elección MUST mostrar el selector de nivel, de A1 a C1, solo cuando hay un idioma elegido. Al elegir un
idioma, el nivel marcado MUST ser el guardado para ese idioma o A1 si no hay ninguno.

#### Scenario: Nivel oculto sin idioma

- **GIVEN** la página de elección sin idioma elegido
- **WHEN** el usuario la mira
- **THEN** el selector de nivel no aparece

#### Scenario: Nivel inicial de un idioma sin ajustes

- **GIVEN** ningún ajuste guardado para `pt-PT`
- **WHEN** el usuario elige `pt-PT`
- **THEN** el nivel marcado es A1

#### Scenario: Nivel guardado de un idioma

- **GIVEN** el nivel B1 guardado para `en-GB` y ninguno para `pt-PT`, con `pt-PT` elegido
- **WHEN** el usuario elige `en-GB`
- **THEN** el nivel marcado es B1

#### Scenario: Cambiar el nivel

- **GIVEN** `pt-PT` elegido con el nivel A1
- **WHEN** el usuario elige A2
- **THEN** el nivel marcado es A2

### Requirement: Completar la bienvenida

Al pulsar "Empezar", el sistema MUST activar el idioma elegido, guardar el nivel para ese idioma conservando su tamaño de
tanda, registrar la bienvenida como completada y mostrar Practicar. Antes de "Empezar", MUST NOT guardar nada ni componer
ninguna tanda.

#### Scenario: La primera tanda usa lo elegido

- **GIVEN** una instalación nueva con `pt-PT` y A2 elegidos
- **WHEN** el usuario pulsa "Empezar"
- **THEN** el idioma destino activo es `pt-PT`, su nivel es A2, su N es 20 y Practicar muestra una frase A2 de `pt-PT`

#### Scenario: Se conserva el tamaño de tanda

- **GIVEN** el nivel A1 y N igual a 25 guardados para `pt-PT`, y `pt-PT` y B1 elegidos
- **WHEN** el usuario pulsa "Empezar"
- **THEN** los ajustes de `pt-PT` son B1 y N igual a 25

#### Scenario: Nada se guarda antes de Empezar

- **GIVEN** `de-DE` como idioma destino activo y ninguna tanda compuesta
- **WHEN** el usuario elige `pt-PT` y B1 en la bienvenida sin pulsar "Empezar"
- **THEN** el idioma destino activo sigue siendo `de-DE`, los ajustes de `pt-PT` no cambian y no hay ninguna tanda activa

#### Scenario: Pulsar Empezar dos veces

- **GIVEN** la página de elección con `pt-PT` elegido
- **WHEN** el usuario pulsa "Empezar" dos veces seguidas
- **THEN** la elección se guarda una sola vez

### Requirement: Idioma elegido que pasa a ser el de origen

Si al pulsar "Empezar" el idioma elegido coincide con el idioma de origen vigente, el sistema MUST NOT guardar nada ni
completar la bienvenida, y MUST mostrar de nuevo la elección con las opciones actualizadas y sin idioma elegido.

#### Scenario: El idioma del dispositivo cambia durante la bienvenida

- **GIVEN** `pt-PT` elegido y un cambio posterior del dispositivo que convierte `pt-PT` en el idioma de origen
- **WHEN** el usuario pulsa "Empezar"
- **THEN** la bienvenida sigue sin completarse, `pt-PT` ya no está entre las opciones y "Empezar" está desactivado

### Requirement: Cómo funciona

"Cómo funciona" MUST mostrar las dos páginas de explicación de la bienvenida, sin la de elección y sin "Saltar". La
primera MUST ofrecer "Siguiente" y la segunda "Entendido", que vuelve a Ajustes. Volver atrás MUST mostrar la página
anterior o, en la primera, Ajustes. MUST NOT cambiar ningún ajuste.

#### Scenario: Recorrido completo

- **GIVEN** la primera página de "Cómo funciona"
- **WHEN** el usuario pulsa "Siguiente" y después "Entendido"
- **THEN** ve la segunda página de explicación y después vuelve a Ajustes

#### Scenario: Cómo funciona vuelve a la primera página

- **GIVEN** la segunda página de "Cómo funciona"
- **WHEN** el usuario vuelve atrás
- **THEN** se muestra la primera página de "Cómo funciona"

#### Scenario: Cómo funciona vuelve a Ajustes

- **GIVEN** la primera página de "Cómo funciona"
- **WHEN** el usuario vuelve atrás
- **THEN** se muestra Ajustes
