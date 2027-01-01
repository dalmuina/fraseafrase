# Spec Delta

## ADDED Requirements

### Requirement: Tarjeta del recordatorio de estudio

La pantalla de ajustes MUST mostrar siempre la tarjeta "Recordatorio de estudio", justo encima de las filas de navegación, con
un interruptor que refleja si está activado. La hora MUST mostrarse solo con el recordatorio activado, en el formato de 12 o 24
horas del dispositivo. Cada cambio MUST guardarse de inmediato, sin botón de guardar.

#### Scenario: Recordatorio desactivado

- **GIVEN** el recordatorio desactivado
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la tarjeta aparece con el interruptor desactivado y sin hora

#### Scenario: Activar muestra la hora

- **GIVEN** la pantalla de ajustes con el recordatorio desactivado, nunca configurado, y el formato de 24 horas
- **WHEN** el usuario activa el interruptor
- **THEN** la tarjeta muestra la hora 20:00 y el recordatorio queda guardado como activado a las 20:00

#### Scenario: Formato de 12 horas

- **GIVEN** la interfaz en inglés, el formato de 12 horas y el recordatorio activado a las 20:00
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la hora mostrada contiene "8:00" y no contiene "20:00"

#### Scenario: La tarjeta va encima de las filas de navegación

- **GIVEN** el registro con el paquete `p1`
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la tarjeta aparece encima de la fila "Paquetes de frases"

#### Scenario: Cambiar de idioma destino no cambia el recordatorio

- **GIVEN** el recordatorio activado a las 07:30
- **WHEN** el usuario elige otro idioma destino
- **THEN** la tarjeta sigue activada a las 07:30

### Requirement: Cambiar la hora del recordatorio

Tocar la hora MUST abrir un selector con la hora guardada. Aceptar MUST guardar la hora elegida y cerrar el selector; cancelar
MUST cerrarlo sin cambiar nada.

#### Scenario: Aceptar una hora nueva

- **GIVEN** el recordatorio activado a las 20:00 y el selector abierto
- **WHEN** el usuario elige las 07:30 y acepta
- **THEN** la tarjeta muestra 07:30 y queda guardada esa hora

#### Scenario: Cancelar

- **GIVEN** el recordatorio activado a las 20:00 y el selector abierto
- **WHEN** el usuario elige las 07:30 y cancela
- **THEN** la tarjeta sigue mostrando 20:00 y la hora guardada no cambia

### Requirement: Permiso de notificaciones al activar

En Android 13 o superior, activar el recordatorio MUST pedir el permiso de notificaciones. La pantalla MUST NOT pedirlo en
ningún otro momento. Denegarlo MUST NOT desactivar el recordatorio.

#### Scenario: Activar pide el permiso

- **GIVEN** un dispositivo con Android 13 o superior, sin el permiso, y el recordatorio desactivado
- **WHEN** el usuario activa el interruptor
- **THEN** se pide el permiso de notificaciones una sola vez

#### Scenario: Abrir Ajustes no pide el permiso

- **GIVEN** un dispositivo con Android 13 o superior, sin el permiso, y el recordatorio activado
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** no se pide el permiso

#### Scenario: Permiso denegado

- **GIVEN** la petición del permiso abierta al activar el recordatorio
- **WHEN** el usuario lo deniega
- **THEN** el interruptor sigue activado y aparece el aviso de notificaciones bloqueadas

### Requirement: Aviso de notificaciones bloqueadas

Con el recordatorio activado y las notificaciones de la app o de su canal bloqueadas, la tarjeta MUST mostrar un aviso con un
botón que abre los ajustes de notificaciones de la app en el sistema. En cualquier otro caso MUST NOT mostrarlo. La pantalla
MUST actualizar el aviso al volver a primer plano.

#### Scenario: Notificaciones bloqueadas

- **GIVEN** el recordatorio activado y las notificaciones de la app bloqueadas
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la tarjeta muestra el aviso

#### Scenario: Recordatorio desactivado sin aviso

- **GIVEN** el recordatorio desactivado y las notificaciones de la app bloqueadas
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la tarjeta no muestra el aviso

#### Scenario: Abrir los ajustes del sistema

- **GIVEN** la tarjeta con el aviso
- **WHEN** el usuario toca su botón
- **THEN** se pide al dispositivo abrir los ajustes de notificaciones de la app una sola vez

#### Scenario: Volver con las notificaciones permitidas

- **GIVEN** la tarjeta con el aviso
- **WHEN** el usuario permite las notificaciones en los ajustes del sistema y vuelve a la app
- **THEN** el aviso desaparece y el recordatorio sigue activado
