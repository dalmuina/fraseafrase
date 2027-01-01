# pack-store Specification

## Purpose

Define la tienda de paquetes de frases: qué muestra de cada paquete según sus derechos y su oferta, cómo se eligen y se
compran uno o varios paquetes, cómo reacciona a cada resultado de compra y cómo se entra y se sale de ella (ADR-0033,
ADR-0034).

## Requirements

### Requirement: Abrir y cerrar la tienda

La tienda MUST abrirse desde la fila "Paquetes de frases" de Ajustes como una pantalla apilada sobre Ajustes. Volver
atrás, con el botón de la barra superior o con el gesto o botón atrás del sistema, MUST cerrar la tienda y mostrar
Ajustes. La barra de navegación inferior MUST seguir mostrando sus tres pestañas, y elegir una pestaña MUST cerrar la
tienda.

#### Scenario: Abrir la tienda desde Ajustes

- **GIVEN** la pantalla de Ajustes con la fila "Paquetes de frases" visible
- **WHEN** el usuario toca la fila
- **THEN** se muestra la tienda y la barra inferior sigue mostrando las pestañas de práctica, progreso y ajustes

#### Scenario: Volver con el botón de la barra superior

- **GIVEN** la tienda abierta desde Ajustes
- **WHEN** el usuario toca el botón atrás de la barra superior
- **THEN** se muestra la pantalla de Ajustes

#### Scenario: Volver con el botón atrás del sistema

- **GIVEN** la tienda abierta desde Ajustes
- **WHEN** el usuario pulsa atrás en el sistema
- **THEN** se muestra la pantalla de Ajustes y la app sigue abierta

#### Scenario: Elegir otra pestaña cierra la tienda

- **GIVEN** la tienda abierta desde Ajustes
- **WHEN** el usuario elige la pestaña de práctica y después la de ajustes
- **THEN** se muestra la pantalla de Ajustes, no la tienda

#### Scenario: Reabrir la tienda empieza de cero

- **GIVEN** la tienda abierta con las muestras de `p1` desplegadas y `p1` seleccionado
- **WHEN** el usuario vuelve a Ajustes y abre otra vez la tienda
- **THEN** las muestras de `p1` están plegadas y la selección está vacía

### Requirement: Lista de paquetes de la tienda

La tienda MUST mostrar una tarjeta por cada paquete del registro, en el orden del registro, con su nombre y su
descripción en el idioma de la interfaz, sea cual sea su estado.

#### Scenario: Dos paquetes en orden del registro

- **GIVEN** el registro con `p1` ("Viajes", "Aeropuertos y hoteles") y después `p2` ("Trabajo", "Reuniones y correos")
- **WHEN** se abre la tienda
- **THEN** se muestra la tarjeta de `p1` con "Viajes" y "Aeropuertos y hoteles" y después la de `p2` con "Trabajo" y
  "Reuniones y correos"

### Requirement: Muestras desplegables de cada paquete

Cada tarjeta MUST tener un control "Ver muestras" que despliega y vuelve a plegar sus frases de muestra; al abrir la
tienda están plegadas. Cada muestra MUST mostrar su nivel CEFR, su texto en el idioma destino activo y su traducción en
el idioma de origen, en el orden del registro. Las muestras MUST verse en cualquier estado del paquete.

#### Scenario: Muestras plegadas al abrir

- **GIVEN** el paquete `p1` con 10 muestras
- **WHEN** se abre la tienda
- **THEN** la tarjeta de `p1` muestra "Ver muestras" y ninguna muestra

#### Scenario: Desplegar las muestras

- **GIVEN** el idioma destino activo `pt-PT`, el idioma de origen `es-ES` y el paquete `p1` bloqueado con la muestra
  `1000-a1-saludos-001` ("Bom dia" / "Buenos días") como primera de sus 10
- **WHEN** el usuario toca "Ver muestras" en `p1`
- **THEN** se muestran las 10 muestras, la primera con el nivel A1, "Bom dia" y "Buenos días"

#### Scenario: Volver a plegar las muestras

- **GIVEN** las muestras de `p1` desplegadas
- **WHEN** el usuario vuelve a tocar el control
- **THEN** no se muestra ninguna muestra de `p1`

#### Scenario: Una muestra que no está en el catálogo se omite

- **GIVEN** el paquete `p1` con 10 muestras, de las que `1000-a1-saludos-001` no está en el catálogo del idioma destino
  activo
- **WHEN** el usuario despliega las muestras de `p1`
- **THEN** se muestran las otras 9, sin ningún error

#### Scenario: Un catálogo que no se carga deja los paquetes sin muestras

- **GIVEN** el paquete `p1` y un catálogo del idioma destino activo que no se puede cargar
- **WHEN** se abre la tienda y el usuario despliega las muestras de `p1`
- **THEN** se muestran el nombre y la descripción de `p1` sin ninguna muestra, sin ningún error

### Requirement: Paquete bloqueado a la venta

Con las compras disponibles, un paquete sin derecho ni compra pendiente y con oferta MUST mostrarse bloqueado: con una
casilla de selección y su precio, en la moneda de la oferta, con los decimales por defecto de esa moneda y con el
formato del idioma de la interfaz.

#### Scenario: Precio de un paquete bloqueado en español

- **GIVEN** la interfaz en español, las compras disponibles y `p1` sin derecho con una oferta de 990000 micros en `EUR`
- **WHEN** se abre la tienda
- **THEN** la tarjeta de `p1` muestra una casilla sin marcar y el precio "0,99 €"

#### Scenario: Precio de un paquete bloqueado en inglés

- **GIVEN** la interfaz en inglés (`en-GB`), las compras disponibles y `p1` sin derecho con una oferta de 990000 micros
  en `EUR`
- **WHEN** se abre la tienda
- **THEN** la tarjeta de `p1` muestra el precio "€0.99"

#### Scenario: Precio en una moneda sin decimales

- **GIVEN** la interfaz en español, las compras disponibles y `p1` sin derecho con una oferta de 120000000 micros en
  `JPY`
- **WHEN** se abre la tienda
- **THEN** el precio de la tarjeta de `p1` muestra el importe "120" sin ninguna coma decimal ni decimales

### Requirement: Paquete comprado o pendiente

Un paquete desbloqueado MUST mostrarse como comprado y uno con la compra pendiente como pendiente, cada uno con un texto
y un icono propios, sin casilla ni precio, y MUST NOT poder seleccionarse.

#### Scenario: Paquete comprado

- **GIVEN** las compras disponibles y `p1` desbloqueado
- **WHEN** se abre la tienda
- **THEN** la tarjeta de `p1` muestra el texto "Comprado" con su icono, sin casilla ni precio

#### Scenario: Paquete pendiente

- **GIVEN** las compras disponibles y `p1` con la compra pendiente
- **WHEN** se abre la tienda
- **THEN** la tarjeta de `p1` muestra el texto "Compra pendiente" con su icono, sin casilla ni precio

### Requirement: Paquete sin oferta

Con las compras disponibles, un paquete sin derecho ni compra pendiente cuya oferta no llega MUST mostrarse como no
disponible, sin casilla ni precio, y MUST NOT poder seleccionarse.

#### Scenario: Paquete sin oferta

- **GIVEN** las compras disponibles, `p1` y `p2` sin derecho y una oferta solo para `p1`
- **WHEN** se abre la tienda
- **THEN** la tarjeta de `p2` muestra "No disponible", sin casilla ni precio, y la de `p1` muestra su casilla y su precio

### Requirement: Selección de paquetes

El usuario MUST poder marcar y desmarcar la casilla de cada paquete bloqueado a la venta. La selección MUST contener
solo paquetes bloqueados a la venta: un paquete seleccionado que deja de estarlo (por ejemplo, porque se desbloquea)
MUST salir de la selección.

#### Scenario: Marcar y desmarcar un paquete

- **GIVEN** `p1` bloqueado a la venta y sin seleccionar
- **WHEN** el usuario marca su casilla y después la desmarca
- **THEN** primero `p1` está seleccionado y después ya no

#### Scenario: Un paquete que se desbloquea sale de la selección

- **GIVEN** `p1` y `p2` bloqueados a la venta y seleccionados
- **WHEN** `p1` se desbloquea fuera de la tienda (por ejemplo, al reconciliar)
- **THEN** `p1` se muestra como comprado y la selección contiene solo `p2`

### Requirement: Seleccionar todo lo no desbloqueado

La tienda MUST ofrecer la acción "Seleccionar todo lo no desbloqueado", que selecciona todos los paquetes bloqueados a
la venta y ningún otro. La acción MUST ocultarse si no hay ningún paquete bloqueado a la venta.

#### Scenario: Seleccionar todo

- **GIVEN** `p1` y `p3` bloqueados a la venta, `p2` comprado y `p4` pendiente
- **WHEN** el usuario toca "Seleccionar todo lo no desbloqueado"
- **THEN** la selección contiene exactamente `p1` y `p3`

#### Scenario: Sin paquetes bloqueados no se ofrece la acción

- **GIVEN** `p1` comprado y `p2` pendiente
- **WHEN** se abre la tienda
- **THEN** no se muestra "Seleccionar todo lo no desbloqueado"

### Requirement: Total y botón de compra

La tienda MUST mostrar el total de la selección, suma de los precios de los paquetes seleccionados en la moneda de sus
ofertas, con el formato del idioma de la interfaz, y un botón de compra. El botón MUST estar deshabilitado mientras la
selección está vacía o mientras hay una compra en curso.

#### Scenario: Total de dos paquetes

- **GIVEN** la interfaz en español y `p1` y `p2` bloqueados a la venta, cada uno con una oferta de 990000 micros en
  `EUR`
- **WHEN** el usuario selecciona `p1` y `p2`
- **THEN** el total es "1,98 €" y el botón de compra está habilitado

#### Scenario: Sin selección el botón está deshabilitado

- **GIVEN** `p1` bloqueado a la venta y sin seleccionar
- **WHEN** se abre la tienda
- **THEN** el total es "0,00 €" en la interfaz en español y el botón de compra está deshabilitado

#### Scenario: Compra en curso

- **GIVEN** `p1` seleccionado y una compra que todavía no ha devuelto resultado
- **WHEN** el usuario toca el botón de compra
- **THEN** el botón queda deshabilitado hasta que llega el resultado y solo se lanza una compra

### Requirement: Compra de los paquetes seleccionados

Tocar el botón de compra MUST lanzar una sola compra con todos los paquetes seleccionados.

#### Scenario: Comprar dos paquetes en una compra

- **GIVEN** `p1` y `p2` seleccionados
- **WHEN** el usuario toca el botón de compra
- **THEN** se lanza una única compra con `p1` y `p2`

### Requirement: Resultado de la compra

Según el resultado, la tienda MUST: con "completada", mostrar "Paquetes desbloqueados" y vaciar la selección; con
"pendiente", mostrar "Compra pendiente" y vaciar la selección; con "cancelada", no mostrar nada y conservar la
selección; con "ya poseído", mostrar su mensaje y reconciliar los derechos; con "error", mostrar su mensaje y conservar
la selección.

#### Scenario: Compra completada

- **GIVEN** `p1` y `p2` seleccionados y una compra que se completa
- **WHEN** el usuario compra
- **THEN** se muestra "Paquetes desbloqueados", la selección queda vacía y `p1` y `p2` se muestran como comprados

#### Scenario: Compra pendiente

- **GIVEN** `p1` seleccionado y una compra que queda pendiente
- **WHEN** el usuario compra
- **THEN** se muestra "Compra pendiente", la selección queda vacía y `p1` se muestra como pendiente

#### Scenario: Compra cancelada

- **GIVEN** `p1` seleccionado y una compra que el usuario cancela
- **WHEN** el usuario compra
- **THEN** no se muestra ningún mensaje, `p1` sigue seleccionado y bloqueado

#### Scenario: Compra de un paquete ya poseído

- **GIVEN** `p1` seleccionado y una compra que devuelve "ya poseído"
- **WHEN** el usuario compra
- **THEN** se muestra el mensaje de paquete ya poseído y los derechos se reconcilian una vez

#### Scenario: Compra fallida

- **GIVEN** `p1` seleccionado y una compra que falla
- **WHEN** el usuario compra
- **THEN** se muestra el mensaje de error de compra y `p1` sigue seleccionado y bloqueado

#### Scenario: El mensaje se muestra una sola vez

- **GIVEN** el mensaje "Paquetes desbloqueados" mostrado tras una compra completada
- **WHEN** el mensaje se descarta
- **THEN** la tienda deja de mostrar ningún mensaje

### Requirement: Tienda sin compras disponibles

Si la oferta o una compra devuelve "compras no disponibles", la tienda MUST mostrar un aviso de que las compras no están
disponibles y MUST seguir mostrando el nombre, la descripción, el estado comprado o pendiente y las muestras de cada
paquete, pero MUST NOT mostrar precios, casillas, "Seleccionar todo lo no desbloqueado", total ni botón de compra.

#### Scenario: Oferta sin compras disponibles

- **GIVEN** `p1` sin derecho, `p2` comprado y la oferta devuelve "compras no disponibles"
- **WHEN** se abre la tienda
- **THEN** se muestra el aviso, la tarjeta de `p1` con su nombre y descripción sin casilla ni precio, la de `p2` como
  comprado, y no hay total, botón de compra ni "Seleccionar todo lo no desbloqueado"

#### Scenario: Las muestras se ven sin compras disponibles

- **GIVEN** `p1` sin derecho con 10 muestras y la oferta devuelve "compras no disponibles"
- **WHEN** el usuario despliega las muestras de `p1`
- **THEN** se muestran las 10 muestras

#### Scenario: Compra sin compras disponibles

- **GIVEN** `p1` seleccionado y una compra que devuelve "compras no disponibles"
- **WHEN** el usuario compra
- **THEN** se muestra el aviso de compras no disponibles, la selección queda vacía y no hay casillas, precios ni botón
  de compra

### Requirement: La tienda refleja los derechos al momento

El estado de cada paquete en la tienda MUST seguir a los derechos de compra mientras está abierta: un cambio de derechos
fuera de la tienda (reconciliación, desbloqueo o reembolso) MUST verse sin volver a abrirla.

#### Scenario: Reembolso con la tienda abierta

- **GIVEN** la tienda abierta, las compras disponibles y `p1` comprado con una oferta de 990000 micros en `EUR`
- **WHEN** `p1` pierde el derecho
- **THEN** la tarjeta de `p1` pasa a mostrarse bloqueada con su casilla y su precio

#### Scenario: Una compra pendiente que se completa

- **GIVEN** la tienda abierta y `p1` pendiente
- **WHEN** la compra pendiente de `p1` se completa
- **THEN** la tarjeta de `p1` pasa a mostrarse como comprado

### Requirement: Tienda conservada al recrear la actividad

Cuando el sistema recrea la actividad (giro de pantalla, cambio de tema o cambio del idioma de la app) con la tienda
abierta, la aplicación MUST seguir mostrando la tienda apilada sobre Ajustes, con el destino de ajustes marcado como
seleccionado. Volver atrás desde esa tienda MUST cerrarla y mostrar Ajustes, igual que antes de la recreación.

#### Scenario: La tienda sigue abierta tras recrear la actividad

- **GIVEN** la tienda abierta desde Ajustes
- **WHEN** el sistema recrea la actividad
- **THEN** se muestra la tienda y el destino de ajustes está marcado como seleccionado en la barra inferior

#### Scenario: Atrás cierra la tienda tras recrear la actividad

- **GIVEN** la tienda abierta desde Ajustes y la actividad recreada por el sistema
- **WHEN** el usuario pulsa atrás en el sistema
- **THEN** se muestra la pantalla de Ajustes y la app sigue abierta

### Requirement: Muestras transliteradas

Si una frase de muestra declara transliteración en el idioma destino activo, su muestra MUST mostrar la transliteración
en lugar de su `target`. La traducción en el idioma de origen no cambia.

#### Scenario: Muestra de un paquete en ruso

- **GIVEN** el idioma destino activo `ru-RU`, el idioma de origen `es-ES` y el paquete `p1` con la muestra
  `1000-a1-saludos-001` de `target` "Доброе утро", transliteración "Dobroye utro" y origen "Buenos días" como primera
- **WHEN** el usuario toca "Ver muestras" en `p1`
- **THEN** la primera muestra muestra el nivel A1, "Dobroye utro" y "Buenos días", y no muestra "Доброе утро"

#### Scenario: Muestra sin transliteración

- **GIVEN** el idioma destino activo `pt-PT`, el idioma de origen `es-ES` y el paquete `p1` con la muestra
  `1000-a1-saludos-001` ("Bom dia" / "Buenos días") sin transliteración como primera
- **WHEN** el usuario toca "Ver muestras" en `p1`
- **THEN** la primera muestra muestra el nivel A1, "Bom dia" y "Buenos días"
