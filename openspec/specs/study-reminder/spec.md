# study-reminder Specification

## Purpose

Define el recordatorio diario opcional de estudio: cuándo se muestra, qué cuenta como haber practicado ese día, qué contiene
la notificación y qué datos se guardan en el dispositivo.

## Requirements

### Requirement: Ajuste del recordatorio

El sistema MUST guardar si el recordatorio está activado y su hora (hora y minuto), comunes a todos los idiomas destino. Sin
valor guardado, el recordatorio MUST estar desactivado y su hora MUST ser las 20:00. Desactivarlo MUST conservar la hora.

#### Scenario: Valores por defecto

- **GIVEN** ningún ajuste de recordatorio guardado
- **WHEN** se lee el recordatorio
- **THEN** está desactivado y su hora es 20:00

#### Scenario: Se conserva lo guardado

- **GIVEN** el recordatorio guardado como activado a las 07:30
- **WHEN** se vuelve a leer
- **THEN** está activado y su hora es 07:30

#### Scenario: Desactivar conserva la hora

- **GIVEN** el recordatorio activado a las 07:30
- **WHEN** el usuario lo desactiva
- **THEN** una lectura posterior devuelve desactivado y 07:30

### Requirement: Ajuste del recordatorio ilegible

Un valor guardado de otro tipo o fuera de rango MUST sustituirse por su valor por defecto sin afectar al otro. Si el almacén no
puede leerse, el recordatorio MUST leerse como desactivado a las 20:00, sin lanzar error.

#### Scenario: Hora no válida

- **GIVEN** el recordatorio activado con una hora guardada que no es una hora del día
- **WHEN** se lee el recordatorio
- **THEN** está activado y su hora es 20:00

#### Scenario: Activación de otro tipo

- **GIVEN** un texto guardado donde se espera si está activado, y la hora 07:30
- **WHEN** se lee el recordatorio
- **THEN** está desactivado y su hora es 07:30

#### Scenario: Almacén ilegible

- **GIVEN** un almacén de ajustes que produce un error de E/S al leerse
- **WHEN** se lee el recordatorio
- **THEN** está desactivado, su hora es 20:00 y no se lanza error

### Requirement: Fecha de la última práctica

Al registrar la autoevaluación de una frase, acierto o fallo, en cualquier idioma destino, el sistema MUST guardar la fecha
local del dispositivo como fecha de la última práctica. Revertir la autoevaluación MUST NOT cambiarla. Si no puede guardarse,
la autoevaluación MUST quedar registrada igualmente y MUST NOT lanzarse error.

#### Scenario: Un fallo cuenta como práctica

- **GIVEN** ninguna práctica registrada y la fecha local 2027-01-10
- **WHEN** el usuario se autoevalúa con fallo
- **THEN** la fecha de la última práctica es 2027-01-10

#### Scenario: Revertir no borra la fecha

- **GIVEN** una autoevaluación registrada el 2027-01-10
- **WHEN** el usuario la revierte
- **THEN** la fecha de la última práctica sigue siendo 2027-01-10

#### Scenario: No se puede guardar la fecha

- **GIVEN** un almacén de ajustes que produce un error de E/S al escribirse
- **WHEN** el usuario se autoevalúa con acierto
- **THEN** la autoevaluación queda registrada en la tanda y no se lanza error

#### Scenario: Autoevaluación rechazada

- **GIVEN** ninguna práctica registrada y una frase que no está en la tanda activa
- **WHEN** se intenta registrar su autoevaluación
- **THEN** no se guarda ninguna fecha de práctica

### Requirement: Próximo recordatorio

Con el recordatorio activado, el sistema MUST tener programado un único recordatorio: el de la próxima vez que el reloj local
marque la hora elegida, estrictamente después del momento actual. Cambiar la hora MUST sustituir al programado y desactivarlo
MUST cancelarlo.

#### Scenario: La hora aún no ha llegado

- **GIVEN** las 18:00 del 2027-01-10
- **WHEN** el usuario activa el recordatorio a las 20:00
- **THEN** queda programado para el 2027-01-10 a las 20:00

#### Scenario: La hora ya ha pasado

- **GIVEN** las 21:00 del 2027-01-10
- **WHEN** el usuario activa el recordatorio a las 20:00
- **THEN** queda programado para el 2027-01-11 a las 20:00

#### Scenario: Justo a la hora elegida

- **GIVEN** las 20:00 en punto del 2027-01-10
- **WHEN** el usuario activa el recordatorio a las 20:00
- **THEN** queda programado para el 2027-01-11 a las 20:00

#### Scenario: Cambiar la hora sustituye al programado

- **GIVEN** las 18:00 del 2027-01-10 y el recordatorio programado para las 20:00
- **WHEN** el usuario cambia la hora a las 19:00
- **THEN** solo queda programado el del 2027-01-10 a las 19:00

#### Scenario: Desactivar cancela

- **GIVEN** el recordatorio programado
- **WHEN** el usuario lo desactiva
- **THEN** no queda ninguno programado

#### Scenario: Hora inexistente por el cambio de horario

- **GIVEN** la zona `Europe/Madrid`, las 12:00 del 2027-03-27 y el recordatorio a las 02:30
- **WHEN** se programa
- **THEN** queda para el 2027-03-28 a las 03:30, porque ese día las 02:30 no existen

### Requirement: Recordar solo si no se ha practicado

Cuando llega el recordatorio, el sistema MUST mostrar una notificación solo si sigue activado y la fecha de la última práctica
no es la fecha local actual. En todos los casos en que siga activado MUST programar el siguiente. El sistema MUST NOT
mostrarla antes de la hora elegida; puede retrasarla por el ahorro de energía.

#### Scenario: Sin práctica ese día

- **GIVEN** el recordatorio activado a las 20:00 y la última práctica el 2027-01-09
- **WHEN** llega el recordatorio el 2027-01-10 a las 20:10
- **THEN** se muestra una notificación y queda programado el del 2027-01-11 a las 20:00

#### Scenario: Nunca se ha practicado

- **GIVEN** el recordatorio activado a las 20:00 y ninguna práctica registrada
- **WHEN** llega el recordatorio el 2027-01-10 a las 20:00
- **THEN** se muestra una notificación

#### Scenario: Ya se ha practicado en otro idioma

- **GIVEN** el idioma destino activo `de-DE` y una frase de `pt-PT` autoevaluada el 2027-01-10
- **WHEN** llega el recordatorio el 2027-01-10 a las 20:00
- **THEN** no se muestra ninguna notificación y queda programado el del 2027-01-11 a las 20:00

#### Scenario: Fecha de práctica futura

- **GIVEN** la última práctica guardada como 2027-02-01 porque el reloj estaba adelantado
- **WHEN** llega el recordatorio el 2027-01-10 a las 20:00
- **THEN** se muestra una notificación

#### Scenario: Retraso hasta el día siguiente

- **GIVEN** el recordatorio activado a las 23:50 y la última práctica el 2027-01-09
- **WHEN** el recordatorio del 2027-01-10 llega el 2027-01-11 a las 00:20
- **THEN** no se muestra ninguna notificación y queda programado el del 2027-01-11 a las 23:50

#### Scenario: Desactivado antes de llegar

- **GIVEN** el recordatorio desactivado
- **WHEN** llega un recordatorio programado antes
- **THEN** no se muestra ninguna notificación ni se programa otro

#### Scenario: Notificaciones bloqueadas

- **GIVEN** el recordatorio activado a las 20:00, sin práctica ese día y las notificaciones de la app bloqueadas
- **WHEN** llega el recordatorio el 2027-01-10 a las 20:00
- **THEN** no se muestra ninguna notificación, no se lanza error y queda programado el del 2027-01-11 a las 20:00

### Requirement: El recordatorio se mantiene

Con el recordatorio activado, el sistema MUST volver a programar el próximo al arrancar el móvil, al cambiar la hora o la zona
horaria del dispositivo, al actualizar la app y cada vez que la app pasa a primer plano. Un recordatorio cuya hora pasó sin
mostrarse MUST NOT recuperarse.

#### Scenario: Reinicio del móvil

- **GIVEN** el recordatorio activado a las 20:00
- **WHEN** el móvil termina de arrancar el 2027-01-10 a las 09:00
- **THEN** queda programado el del 2027-01-10 a las 20:00

#### Scenario: Móvil apagado a la hora elegida

- **GIVEN** el recordatorio activado a las 20:00
- **WHEN** el móvil termina de arrancar el 2027-01-10 a las 22:00
- **THEN** no se muestra ninguna notificación y queda programado el del 2027-01-11 a las 20:00

#### Scenario: Cambio de zona horaria

- **GIVEN** el recordatorio activado a las 20:00 y programado en la zona `Europe/Madrid`
- **WHEN** el dispositivo pasa a la zona `America/New_York` a las 12:00 locales
- **THEN** queda programado para las 20:00 de ese día en `America/New_York`

#### Scenario: La app pasa a primer plano

- **GIVEN** el recordatorio activado y ninguno programado, por ejemplo tras restaurar una copia
- **WHEN** la app pasa a primer plano
- **THEN** queda programado el próximo

#### Scenario: Desactivado no se programa

- **GIVEN** el recordatorio desactivado
- **WHEN** el móvil termina de arrancar
- **THEN** no queda ninguno programado

### Requirement: Contenido de la notificación

La notificación MUST nombrar el idioma destino activo, escrito en ese mismo idioma, y sus textos MUST mostrarse en el idioma de
la interfaz. MUST NOT mencionar rachas ni días perdidos. Una notificación nueva MUST sustituir a la anterior.

#### Scenario: Idioma destino e idioma de la interfaz

- **GIVEN** la interfaz en español y el idioma destino activo `de-DE`
- **WHEN** se muestra la notificación
- **THEN** su título es "Hora de practicar: Deutsch"

#### Scenario: Dispositivo sin idioma traducido

- **GIVEN** un dispositivo con `ja-JP` como único idioma y el idioma destino activo `fr-FR`
- **WHEN** se muestra la notificación
- **THEN** su título es "Time to practise: Français"

#### Scenario: No se acumulan

- **GIVEN** una notificación de recordatorio sin abrir
- **WHEN** se muestra la del día siguiente
- **THEN** solo hay una notificación de recordatorio

### Requirement: Abrir la app desde la notificación

Tocar la notificación MUST abrir la app y retirar la notificación. Si la app ya estaba abierta, MUST volver a ella tal como
estaba, sin abrir una segunda pantalla.

#### Scenario: App cerrada

- **GIVEN** la app cerrada y una notificación de recordatorio
- **WHEN** el usuario la toca
- **THEN** se abre la app y la notificación desaparece

#### Scenario: App en segundo plano

- **GIVEN** la app en segundo plano con Ajustes en pantalla y una notificación de recordatorio
- **WHEN** el usuario la toca
- **THEN** la app vuelve con Ajustes en pantalla y "atrás" no muestra otra copia de la app
