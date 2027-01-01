# settings-screen Specification

## Purpose

Define la pantalla de ajustes: cómo el usuario ve y cambia el nivel CEFR y el tamaño de tanda N
vigentes, los guarda, y cómo llega a esta pantalla desde la práctica y vuelve a ella.

## Requirements

### Requirement: Ajustes vigentes al abrir la pantalla

Al abrir la pantalla de ajustes, el sistema MUST mostrar el idioma destino activo, y el nivel CEFR y
el tamaño de tanda N guardados para ese idioma destino en ese momento.

#### Scenario: Se muestran los ajustes guardados

- **GIVEN** el idioma destino activo `pt-PT` con nivel CEFR B1 y N igual a 25 guardados para `pt-PT`
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la pantalla muestra `pt-PT` como idioma destino, el nivel CEFR B1 y N igual a 25

### Requirement: Selección del nivel CEFR

El usuario MUST poder elegir el nivel CEFR entre A1, A2, B1, B2 y C1. La pantalla MUST NOT permitir
seleccionar un valor fuera de esos cinco.

#### Scenario: Elegir un nivel CEFR de la lista

- **GIVEN** la pantalla de ajustes abierta con nivel CEFR A1
- **WHEN** el usuario elige el nivel B1
- **THEN** la pantalla muestra B1 como nivel CEFR seleccionado

### Requirement: Edición del tamaño de tanda N con validación

El usuario MUST poder editar el tamaño de tanda N como un valor de texto libre, o con los controles
de disminuir y aumentar. Mientras el valor editado no sea un entero entre 10 y 30 inclusive, la
pantalla MUST mostrar que no es válido y el sistema MUST NOT autoguardar ese valor: los ajustes
persistidos del idioma destino mostrado conservan la última N válida. El control de disminuir MUST
estar deshabilitado cuando N ya es 10 y el control de aumentar MUST estar deshabilitado cuando N ya
es 30, de modo que ninguno de los dos pueda dejar N fuera de ese rango.

#### Scenario: N fuera de rango impide guardar

- **GIVEN** la pantalla de ajustes abierta con N igual a 20 guardado para el idioma destino mostrado
- **WHEN** el usuario escribe 31 como tamaño de tanda
- **THEN** la pantalla indica que el valor no es válido y una lectura posterior de los ajustes de ese
  idioma destino sigue devolviendo N igual a 20, porque no se autoguarda

#### Scenario: N no numérico impide guardar

- **GIVEN** la pantalla de ajustes abierta con N igual a 20 guardado para el idioma destino mostrado
- **WHEN** el usuario escribe `veinte` como tamaño de tanda
- **THEN** la pantalla indica que el valor no es válido y una lectura posterior de los ajustes de ese
  idioma destino sigue devolviendo N igual a 20, porque no se autoguarda

#### Scenario: N dentro de rango permite guardar

- **GIVEN** la pantalla de ajustes abierta
- **WHEN** el usuario escribe 25 como tamaño de tanda
- **THEN** una lectura posterior de los ajustes del idioma destino mostrado devuelve N igual a 25,
  porque se autoguarda

#### Scenario: El control de disminuir se deshabilita en el mínimo

- **GIVEN** la pantalla de ajustes abierta con el tamaño de tanda en 10
- **WHEN** la pantalla se muestra
- **THEN** el control de disminuir el tamaño de tanda está deshabilitado

#### Scenario: El control de aumentar se deshabilita en el máximo

- **GIVEN** la pantalla de ajustes abierta con el tamaño de tanda en 30
- **WHEN** la pantalla se muestra
- **THEN** el control de aumentar el tamaño de tanda está deshabilitado

#### Scenario: El control de disminuir se reactiva por encima del mínimo

- **GIVEN** la pantalla de ajustes abierta con el tamaño de tanda en 10
- **WHEN** el usuario escribe 15 como tamaño de tanda
- **THEN** el control de disminuir el tamaño de tanda deja de estar deshabilitado

### Requirement: Guardado de los ajustes editados

Al elegir un nivel CEFR, escribir una N válida o elegir un idioma destino en la pantalla de ajustes,
el sistema MUST persistir ese valor de inmediato para el idioma destino correspondiente, sin esperar
ninguna confirmación del usuario, de modo que una lectura posterior de los ajustes de ese idioma
destino lo refleje, sin modificar los ajustes de ningún otro idioma destino.

#### Scenario: Guardar persiste el nuevo nivel CEFR y N

- **GIVEN** la pantalla de ajustes abierta con el idioma destino `pt-PT`, nivel CEFR A1 y N igual a
  20 guardados para `pt-PT`
- **WHEN** el usuario elige el nivel B2 y escribe 15 como tamaño de tanda
- **THEN** una lectura posterior de los ajustes de `pt-PT` devuelve el nivel CEFR B2 y N igual a 15,
  sin que el usuario confirme ningún guardado

#### Scenario: Guardar tras cambiar de idioma destino persiste en el idioma destino elegido

- **GIVEN** la pantalla de ajustes abierta con el idioma destino activo `pt-PT`
- **WHEN** el usuario elige `en-GB` como idioma destino, elige el nivel B2 y escribe 15 como tamaño
  de tanda
- **THEN** una lectura posterior de los ajustes de `en-GB` devuelve el nivel CEFR B2 y N igual a 15,
  y los ajustes de `pt-PT` no cambian

### Requirement: Alineación visual del stepper del tamaño de tanda

Los controles de disminuir y aumentar el tamaño de tanda N MUST tener su borde superior alineado con
el borde superior del campo de texto editable adyacente, de modo que ambos arranquen a la misma
altura visual. Esta alineación MUST mantenerse aunque el campo de texto reserve espacio adicional
por debajo de su línea de entrada, por ejemplo para mostrar el texto de error del tamaño de tanda
no válido.

#### Scenario: Los controles se alinean con el campo de texto sin error visible

- **GIVEN** la pantalla de ajustes abierta con un tamaño de tanda válido, sin texto de error visible
- **WHEN** la pantalla se muestra
- **THEN** el borde superior de los controles de disminuir y aumentar coincide con el borde superior
  del campo de texto del tamaño de tanda

#### Scenario: Los controles se mantienen alineados cuando el campo muestra el texto de error

- **GIVEN** la pantalla de ajustes abierta con un tamaño de tanda no válido, con su texto de error
  visible bajo el campo
- **WHEN** la pantalla se muestra
- **THEN** el borde superior de los controles de disminuir y aumentar sigue coincidiendo con el
  borde superior del campo de texto del tamaño de tanda

### Requirement: Selección del idioma destino

La pantalla de ajustes MUST mostrar un desplegable con los idiomas destino disponibles excepto el idioma de
origen, con el idioma destino activo preseleccionado. El usuario MUST poder elegir cualquiera de las opciones
mostradas; la pantalla MUST NOT permitir seleccionar un idioma destino que no esté disponible ni el idioma de
origen.

#### Scenario: Elegir un idioma destino de la lista

- **GIVEN** la pantalla de ajustes abierta con `pt-PT` y `en-GB` disponibles y `pt-PT` como idioma
  destino activo
- **WHEN** el usuario elige `en-GB` en el desplegable
- **THEN** la pantalla muestra `en-GB` como idioma destino seleccionado

#### Scenario: El desplegable de destino excluye el idioma de origen

- **GIVEN** la pantalla de ajustes abierta con `pt-PT`, `es-ES` y `en-GB` disponibles, `es-ES` como idioma de
  origen y `pt-PT` como idioma destino activo
- **WHEN** el usuario abre el desplegable de idioma destino
- **THEN** las opciones son `pt-PT` y `en-GB`, y `es-ES` no aparece

#### Scenario: Elegir un idioma que ha pasado a ser el origen recarga las opciones sin cerrar la app

- **GIVEN** la pantalla de ajustes cargada con `es-ES` como origen, `pt-PT` como destino activo y `en-GB` entre las
  opciones, y después el idioma del dispositivo pasa a `en-GB`
- **WHEN** el usuario elige `en-GB` en el desplegable
- **THEN** la app no se cierra, el idioma destino activo sigue siendo `pt-PT` y las opciones pasan a ser las
  disponibles menos `en-GB`

### Requirement: Estilo de tarjeta del selector de idioma destino

El selector de idioma destino MUST mostrarse con el mismo estilo de tarjeta (fondo blanco, esquinas
redondeadas y relleno interior) que las tarjetas de nivel CEFR y de tamaño de tanda, en vez de quedar
directamente sobre el fondo de la pantalla.

#### Scenario: El selector de idioma destino usa el mismo estilo que las demás tarjetas

- **GIVEN** la pantalla de ajustes abierta
- **WHEN** la pantalla se muestra
- **THEN** el selector de idioma destino tiene el mismo fondo, forma y relleno que las tarjetas de
  nivel CEFR y de tamaño de tanda

### Requirement: Cambiar el idioma destino actualiza el CEFR y la N mostrados

Al elegir un idioma destino distinto en el desplegable, la pantalla MUST mostrar el nivel CEFR y la
N guardados para ese idioma destino, en vez de los del idioma destino mostrado anteriormente.

#### Scenario: Cambiar de idioma destino muestra sus propios ajustes

- **GIVEN** la pantalla de ajustes abierta con `pt-PT` activo, nivel CEFR B1 y N igual a 25
  guardados para `pt-PT`, y nivel CEFR A2 y N igual a 10 guardados para `en-GB`
- **WHEN** el usuario elige `en-GB` en el desplegable
- **THEN** la pantalla muestra el nivel CEFR A2 y N igual a 10

### Requirement: Elegir un idioma destino lo activa de inmediato

Al elegir un idioma destino en el desplegable, el sistema MUST activarlo de inmediato como idioma
destino activo de la aplicación, sin esperar ninguna confirmación del usuario ni que el usuario salga
de la pantalla de ajustes.

#### Scenario: Elegir un idioma destino lo activa sin salir de ajustes

- **GIVEN** la pantalla de ajustes abierta con `pt-PT` como idioma destino activo
- **WHEN** el usuario elige `en-GB` en el desplegable
- **THEN** una lectura posterior del idioma destino activo devuelve `en-GB`, aunque el usuario siga
  en la pantalla de ajustes

### Requirement: Sección del filtro de fuentes

La pantalla de ajustes MUST mostrar la sección "Fuentes de frases" solo si hay al menos un paquete desbloqueado, con un
interruptor por cada opción del filtro de fuentes (`phrase-sources`) en su orden: la base con un nombre propio de la
interfaz y cada paquete con su nombre. Cada interruptor MUST reflejar si su fuente está activa.

#### Scenario: Sin paquetes desbloqueados no hay sección

- **GIVEN** ningún paquete desbloqueado
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la sección "Fuentes de frases" no aparece

#### Scenario: Con un paquete desbloqueado aparece la sección

- **GIVEN** el paquete `p1` desbloqueado con el nombre "Viajes" y un filtro sin exclusiones
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la sección muestra el interruptor de la base y después el de "Viajes", ambos activados

#### Scenario: Un paquete pendiente no aparece

- **GIVEN** el paquete `p1` desbloqueado y el paquete `p2` pendiente
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la sección muestra solo los interruptores de la base y de `p1`

### Requirement: Cambiar un interruptor de fuente

Cambiar un interruptor MUST activar o desactivar su fuente de inmediato, sin botón de guardar, y la sección MUST
mostrar el filtro resultante. El interruptor de la única fuente activa MUST mostrarse deshabilitado.

#### Scenario: Desactivar la base

- **GIVEN** la sección con la base y `p1` activadas
- **WHEN** el usuario desactiva el interruptor de la base
- **THEN** el interruptor de la base queda desactivado, el de `p1` queda activado y deshabilitado, y la base queda
  excluida del filtro guardado

#### Scenario: Volver a activar la base

- **GIVEN** la sección con la base desactivada y `p1` activada y deshabilitada
- **WHEN** el usuario activa el interruptor de la base
- **THEN** ambos interruptores quedan activados y habilitados, y el filtro guardado no excluye ninguna fuente

### Requirement: Acceso a la tienda de paquetes

La pantalla de ajustes MUST mostrar la fila "Paquetes de frases" si el registro de paquetes tiene al menos un paquete, y
MUST NOT mostrarla si está vacío. Tocar la fila MUST abrir la tienda de paquetes (`pack-store`).

#### Scenario: Registro vacío

- **GIVEN** un registro de paquetes vacío
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la fila "Paquetes de frases" no aparece

#### Scenario: Registro con paquetes

- **GIVEN** el registro con el paquete `p1`, sin ningún paquete desbloqueado
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la fila "Paquetes de frases" aparece

#### Scenario: Tocar la fila abre la tienda

- **GIVEN** la pantalla de ajustes con la fila "Paquetes de frases"
- **WHEN** el usuario toca la fila
- **THEN** se pide abrir la tienda de paquetes

### Requirement: Acceso a la política de privacidad

La pantalla de ajustes MUST mostrar, como último elemento, la fila "Política de privacidad", haya o no paquetes en el
registro. Tocar la fila MUST pedir al dispositivo que abra `https://dalmuina.github.io/fraseafrase-web/privacy/` fuera de
la app. Si el dispositivo no tiene ninguna app que pueda abrirla, la app MUST NOT cerrarse y MUST seguir en la pantalla
de ajustes.

#### Scenario: La fila aparece sin paquetes

- **GIVEN** un registro de paquetes vacío
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la fila "Política de privacidad" aparece

#### Scenario: La fila es la última

- **GIVEN** el registro con el paquete `p1`
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la fila "Política de privacidad" aparece debajo de la fila "Paquetes de frases"

#### Scenario: Tocar la fila abre la política

- **GIVEN** la pantalla de ajustes abierta
- **WHEN** el usuario toca la fila "Política de privacidad"
- **THEN** se pide al dispositivo abrir `https://dalmuina.github.io/fraseafrase-web/privacy/` una sola vez

#### Scenario: Ninguna app puede abrir la política

- **GIVEN** un dispositivo sin ninguna app que pueda abrir páginas web
- **WHEN** el usuario toca la fila "Política de privacidad"
- **THEN** la app no se cierra y sigue en la pantalla de ajustes

### Requirement: Acceso a Cómo funciona

La pantalla de ajustes MUST mostrar siempre la fila "Cómo funciona", justo encima de "Valorar la app". Tocarla
MUST abrir "Cómo funciona" (`welcome`) con el destino de ajustes seleccionado en la barra de navegación inferior.

#### Scenario: Cómo funciona aparece sin paquetes

- **GIVEN** un registro de paquetes vacío
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la fila "Cómo funciona" aparece justo encima de la fila "Valorar la app"

#### Scenario: Cómo funciona va debajo de la tienda

- **GIVEN** el registro con el paquete `p1`
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la fila "Cómo funciona" aparece entre "Paquetes de frases" y "Valorar la app"

#### Scenario: Tocar la fila abre la explicación

- **GIVEN** la pantalla de ajustes abierta
- **WHEN** el usuario toca la fila "Cómo funciona"
- **THEN** se muestra la primera página de "Cómo funciona" y el destino de ajustes sigue seleccionado

#### Scenario: Cambiar de pestaña cierra la explicación

- **GIVEN** "Cómo funciona" abierto desde Ajustes
- **WHEN** el usuario selecciona Progreso y después Ajustes
- **THEN** se muestra la pantalla de ajustes

### Requirement: Acceso a valorar la app

La pantalla de ajustes MUST mostrar siempre la fila "Valorar la app", justo encima de "Política de privacidad". Tocar la
fila MUST pedir al dispositivo que abra `https://play.google.com/store/apps/details?id=com.dalmuina.fraseafrase` fuera de
la app. Si el dispositivo no tiene ninguna app que pueda abrirla, la app MUST NOT cerrarse y MUST seguir en la pantalla
de ajustes.

#### Scenario: Valorar la app aparece sin paquetes

- **GIVEN** un registro de paquetes vacío
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la fila "Valorar la app" aparece entre "Cómo funciona" y "Política de privacidad"

#### Scenario: Tocar la fila abre la ficha de Google Play

- **GIVEN** la pantalla de ajustes abierta
- **WHEN** el usuario toca la fila "Valorar la app"
- **THEN** se pide al dispositivo abrir `https://play.google.com/store/apps/details?id=com.dalmuina.fraseafrase` una sola
  vez

#### Scenario: Ninguna app puede abrir la ficha

- **GIVEN** un dispositivo sin ninguna app que pueda abrir la ficha de Google Play ni páginas web
- **WHEN** el usuario toca la fila "Valorar la app"
- **THEN** la app no se cierra y sigue en la pantalla de ajustes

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
