## ADDED Requirements

### Requirement: Con Play, la oferta usa el precio que devuelve Play
Con Play disponible, la oferta de un conjunto de paquetes MUST devolver una entrada por cada paquete cuyo producto
devuelve Play, con el precio en micros y la moneda que da Play. Un paquete sin producto en Play o fuera del registro
MUST quedar sin entrada. Si Play no está disponible, el resultado MUST ser "compras no disponibles".

#### Scenario: Oferta con los precios de Play
- **GIVEN** Play disponible con el producto de `p1` a 1290000 micros en `USD` y el de `p2` a 120000000 micros en `JPY`
- **WHEN** se pide la oferta de `p1` y `p2`
- **THEN** devuelve `p1` con 1290000 micros en `USD` y `p2` con 120000000 micros en `JPY`

#### Scenario: Producto que Play no devuelve
- **GIVEN** Play disponible que solo devuelve el producto de `p1`
- **WHEN** se pide la oferta de `p1` y `p2`
- **THEN** devuelve solo la entrada de `p1`

#### Scenario: Paquete fuera del registro
- **GIVEN** Play disponible y `px` sin entrada en el registro de paquetes
- **WHEN** se pide la oferta de `px`
- **THEN** devuelve una oferta sin entradas

#### Scenario: Oferta con Play no disponible
- **GIVEN** Play responde que el servicio de compras no está disponible
- **WHEN** se pide la oferta de `p1`
- **THEN** el resultado es "compras no disponibles" y no se lanza ninguna excepción

### Requirement: Con Play, una compra lanza un único flujo con todos los paquetes
Una compra de uno o varios paquetes a la venta MUST lanzar un único flujo de compra de Play con los productos de todos
ellos sobre la pantalla en primer plano y MUST devolver el resultado de ese flujo.

#### Scenario: Un flujo para dos paquetes
- **GIVEN** Play disponible con los productos de `p1` y `p2` y una pantalla en primer plano
- **WHEN** se compran `p1` y `p2`
- **THEN** se lanza un único flujo de compra con los productos de `p1` y `p2`

#### Scenario: Compra completada con Play
- **GIVEN** una compra de `p1` y `p2` cuyo flujo termina con una compra `PURCHASED` de ambos productos
- **WHEN** termina el flujo
- **THEN** el resultado es "compra completada" con `p1` y `p2`, y los derechos muestran `p1` y `p2` desbloqueados

#### Scenario: Compra pendiente con Play
- **GIVEN** una compra de `p1` cuyo flujo termina con una compra `PENDING` de su producto
- **WHEN** termina el flujo
- **THEN** el resultado es "compra pendiente" con `p1`, y `p1` está pendiente y no desbloqueado

#### Scenario: Compra cancelada en Play
- **GIVEN** una compra de `p1` cuyo flujo termina con la respuesta "cancelada por el usuario"
- **WHEN** termina el flujo
- **THEN** el resultado es "compra cancelada" y los derechos no cambian

#### Scenario: Producto ya poseído en Play
- **GIVEN** `p1` sin derecho en la caché y una compra de `p1` cuyo flujo termina con la respuesta "ya poseído"
- **WHEN** termina el flujo
- **THEN** el resultado es "ya poseído" y los derechos no cambian

#### Scenario: Error de Play al comprar
- **GIVEN** una compra de `p1` cuyo flujo termina con una respuesta de error distinta de las anteriores
- **WHEN** termina el flujo
- **THEN** el resultado es "error" y los derechos no cambian

### Requirement: Con Play, una compra que no puede lanzarse no lanza ningún flujo
Una compra MUST devolver "compras no disponibles", sin lanzar ningún flujo, si Play no está disponible, y MUST devolver
"error", sin lanzar ningún flujo, si no hay ninguna pantalla en primer plano o si algún paquete pedido no tiene
producto en Play.

#### Scenario: Compra con Play no disponible
- **GIVEN** Play responde que el servicio de compras no está disponible
- **WHEN** se compra `p1`
- **THEN** el resultado es "compras no disponibles" y no se lanza ningún flujo

#### Scenario: Compra sin pantalla en primer plano
- **GIVEN** Play disponible con el producto de `p1` y ninguna pantalla en primer plano
- **WHEN** se compra `p1`
- **THEN** el resultado es "error" y no se lanza ningún flujo

#### Scenario: Compra de un paquete sin producto en Play
- **GIVEN** Play disponible que solo devuelve el producto de `p1`
- **WHEN** se compran `p1` y `p2`
- **THEN** el resultado es "error" y no se lanza ningún flujo

### Requirement: Con Play, no hay dos compras en curso a la vez
Mientras el flujo de una compra no ha terminado, otra compra MUST devolver "error" sin lanzar un segundo flujo, aunque
quien lanzó la primera haya dejado de esperar su resultado. Al terminar el flujo se MUST poder comprar de nuevo.

#### Scenario: Segunda compra con la primera en curso
- **GIVEN** una compra de `p1` cuyo flujo todavía no ha terminado
- **WHEN** se compra `p2`
- **THEN** el resultado de `p2` es "error" y solo se ha lanzado un flujo

#### Scenario: Segunda compra tras abandonar la espera de la primera
- **GIVEN** una compra de `p1` cuyo flujo no ha terminado y cuya espera se ha cancelado (p. ej. al salir de la tienda)
- **WHEN** se compra `p2`
- **THEN** el resultado de `p2` es "error" y solo se ha lanzado un flujo

#### Scenario: Compra abandonada antes de lanzar el flujo
- **GIVEN** una compra de `p1` cuya espera se cancela mientras Play todavía no ha devuelto los productos
- **WHEN** se compra `p1` de nuevo
- **THEN** se lanza un flujo de compra

#### Scenario: Compra tras terminar la anterior
- **GIVEN** una compra de `p1` cuyo flujo ha terminado como "cancelada"
- **WHEN** se compra `p1` de nuevo
- **THEN** se lanza un segundo flujo

### Requirement: Con Play, toda compra recibida se entrega aunque nadie espere el resultado
Toda compra que Play comunica como `PURCHASED` MUST desbloquear todos sus paquetes, y toda compra `PENDING` MUST
dejarlos pendientes, aunque no haya ninguna compra esperando el resultado. Un producto que no está en el registro de
paquetes MUST ignorarse sin error.

#### Scenario: Entrega tras abandonar la espera
- **GIVEN** una compra de `p1` cuya espera se ha cancelado antes de terminar el flujo
- **WHEN** Play comunica una compra `PURCHASED` del producto de `p1`
- **THEN** `p1` está desbloqueado

#### Scenario: Compra pendiente que se completa con la app abierta
- **GIVEN** `p1` pendiente y ninguna compra en curso
- **WHEN** Play comunica una compra `PURCHASED` del producto de `p1`
- **THEN** `p1` está desbloqueado y ya no está pendiente

#### Scenario: Compra con un producto desconocido
- **GIVEN** ninguna compra en curso
- **WHEN** Play comunica una compra `PURCHASED` con el producto de `p1` y un producto que no está en el registro
- **THEN** `p1` está desbloqueado, no aparece ningún otro paquete y no se lanza ninguna excepción

### Requirement: Con Play, toda compra entregada se confirma con reintentos
Tras desbloquear una compra `PURCHASED` no confirmada, la app MUST confirmarla una vez ante Play. Si la confirmación
falla, MUST reintentarla tras esperar 1, 2, 4, 8 y 16 segundos (6 intentos como máximo) y en cada reconciliación,
hasta que Play la acepte. Una compra ya confirmada o `PENDING` MUST NOT confirmarse.

#### Scenario: Confirmación de una compra nueva
- **GIVEN** ninguna compra en curso
- **WHEN** Play comunica una compra `PURCHASED` no confirmada del producto de `p1`
- **THEN** se confirma una vez

#### Scenario: Confirmación que falla dos veces
- **GIVEN** una compra `PURCHASED` no confirmada cuya confirmación falla las dos primeras veces
- **WHEN** Play la comunica y pasan 3 segundos
- **THEN** se ha intentado confirmar 3 veces, a los 0, 1 y 3 segundos, y no hay más intentos

#### Scenario: Confirmación que siempre falla
- **GIVEN** una compra `PURCHASED` no confirmada cuya confirmación siempre falla
- **WHEN** Play la comunica y pasan 60 segundos
- **THEN** se ha intentado confirmar 6 veces y el paquete sigue desbloqueado

#### Scenario: Reconciliación con una compra sin confirmar
- **GIVEN** Play reconoce una compra `PURCHASED` no confirmada del producto de `p1`
- **WHEN** se reconcilia
- **THEN** `p1` está desbloqueado y la compra se confirma una vez

#### Scenario: Compras que no se confirman
- **GIVEN** Play reconoce una compra `PURCHASED` ya confirmada de `p1` y una compra `PENDING` de `p2`
- **WHEN** se reconcilia
- **THEN** no se confirma ninguna compra

### Requirement: Con Play, reconciliar sustituye la caché por las compras de Play
Si la consulta de compras a Play tiene éxito, los derechos MUST pasar a ser exactamente los paquetes de sus compras
`PURCHASED` (desbloqueados) y `PENDING` (pendientes). Si la consulta falla o Play no está disponible, los derechos
MUST NOT cambiar.

#### Scenario: Restauración desde Play
- **GIVEN** una caché vacía y Play reconoce una compra `PURCHASED` de `p1` y otra `PENDING` de `p2`
- **WHEN** se reconcilia
- **THEN** `p1` está desbloqueado y `p2` pendiente

#### Scenario: Reembolso detectado al reconciliar
- **GIVEN** `p1` y `p2` desbloqueados en la caché y Play solo reconoce la compra de `p2`
- **WHEN** se reconcilia
- **THEN** solo `p2` está desbloqueado

#### Scenario: Entrega durante una reconciliación
- **GIVEN** una reconciliación cuya consulta a Play aún no ha respondido y no incluye `p1`
- **WHEN** Play comunica una compra `PURCHASED` de `p1` y después responde la consulta
- **THEN** `p1` está desbloqueado

#### Scenario: Consulta fallida
- **GIVEN** `p1` desbloqueado en la caché y la consulta de compras a Play falla
- **WHEN** se reconcilia
- **THEN** `p1` sigue desbloqueado y no se lanza ninguna excepción

### Requirement: Con Play, los derechos se leen de una caché que sobrevive al reinicio
Con Play, los derechos MUST leerse de una caché local que conserva los paquetes desbloqueados y pendientes al cerrar y
volver a abrir la app, sin esperar a Play. Una caché ilegible MUST leerse como sin derechos, sin lanzar una excepción.

#### Scenario: Reinicio sin Play
- **GIVEN** `p1` desbloqueado y `p2` pendiente en la caché, y Play no disponible
- **WHEN** se crea una nueva implementación de Play sobre la misma caché y se leen los derechos
- **THEN** `p1` está desbloqueado y `p2` pendiente

#### Scenario: Caché ilegible
- **GIVEN** una caché de derechos que falla al leerse
- **WHEN** se leen los derechos
- **THEN** no hay ningún paquete desbloqueado ni pendiente y no se lanza ninguna excepción

### Requirement: La build de publicación no pide el permiso de INTERNET
El manifiesto fusionado de la build de publicación MUST NOT declarar el permiso `android.permission.INTERNET`
(ADR-0034).

#### Scenario: Manifiesto de publicación sin INTERNET
- **GIVEN** el manifiesto fusionado de la build de publicación
- **WHEN** se buscan los permisos declarados
- **THEN** no aparece `android.permission.INTERNET`

## MODIFIED Requirements

### Requirement: Cada variante conecta su implementación de compras
La build de depuración MUST usar el sistema de compras simulado para los derechos y las compras, y la de publicación
MUST usar la implementación de Play Billing para ambos.

#### Scenario: Variante debug
- **GIVEN** el grafo de dependencias de la build de depuración
- **WHEN** se resuelven los derechos y las compras
- **THEN** ambos los proporciona el sistema de compras simulado, sobre el mismo almacén

#### Scenario: Variante release
- **GIVEN** el grafo de dependencias de la build de publicación
- **WHEN** se compila
- **THEN** los derechos y las compras los proporciona la implementación de Play Billing, sobre la misma caché

## REMOVED Requirements

### Requirement: La build de publicación no ofrece compras hasta integrar Play Billing
**Reason**: Play Billing se integra en este cambio (B4); la build de publicación ya ofrece y vende paquetes.
**Migration**: Sustituido por los requisitos "Con Play, ..." y por el requisito "Cada variante conecta su
implementación de compras" modificado.
