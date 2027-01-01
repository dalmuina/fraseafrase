# pack-purchases Specification

## Purpose

Define qué paquetes de frases están desbloqueados o pendientes y cómo se ofrecen, se compran y se reconcilian, tal
como lo ven la composición, el progreso y la tienda, tanto con el sistema de compras simulado de la build de depuración
como en la build de publicación mientras no hay Play Billing (ADR-0034, D13).

## Requirements

### Requirement: Sin datos de compras solo está desbloqueada la base
Sin ninguna compra registrada, o si el almacén de compras no se puede leer, los derechos MUST NOT incluir ningún
paquete desbloqueado ni pendiente. El catálogo base (bloque `0000`) no es un paquete y nunca aparece en los derechos:
está siempre desbloqueado (ADR-0033).

#### Scenario: Primera ejecución
- **GIVEN** un sistema de compras simulado sin datos guardados
- **WHEN** se leen los derechos
- **THEN** no hay ningún paquete desbloqueado ni pendiente

#### Scenario: Almacén de compras ilegible
- **GIVEN** un sistema de compras simulado cuyo almacén falla al leerse
- **WHEN** se leen los derechos
- **THEN** no hay ningún paquete desbloqueado ni pendiente y no se lanza ninguna excepción

#### Scenario: Datos de compras inconsistentes
- **GIVEN** un almacén de compras simulado con un id en blanco, o con `p1` guardado a la vez como desbloqueado y pendiente
- **WHEN** se leen los derechos
- **THEN** no se lanza ninguna excepción, el id en blanco no aparece y `p1` está desbloqueado y no pendiente

### Requirement: Un paquete no está desbloqueado y pendiente a la vez
Los derechos MUST mostrar cada paquete como mucho en uno de los dos estados: desbloqueado o pendiente.

#### Scenario: Pendiente que se completa
- **GIVEN** el paquete `p1` pendiente
- **WHEN** se completan las compras pendientes
- **THEN** `p1` está desbloqueado y ya no está pendiente

#### Scenario: Recompra tras borrar la caché
- **GIVEN** `p1` pendiente en la tienda simulada, la caché borrada y el resultado "completar"
- **WHEN** se compra `p1` y después se reconcilia
- **THEN** la compra devuelve "ya poseído", no se lanza ninguna excepción y `p1` está pendiente y no desbloqueado

### Requirement: Oferta de los paquetes con precio por paquete
Con las compras disponibles, la oferta de un conjunto de paquetes MUST devolver una entrada por cada paquete pedido,
con su precio en micros y su código de moneda ISO 4217. El sistema simulado MUST ofrecer cada paquete a 990000 micros
en `EUR` (0,99 €, D11).

#### Scenario: Oferta de dos paquetes
- **GIVEN** un sistema de compras simulado con las compras disponibles
- **WHEN** se pide la oferta de `p1` y `p2`
- **THEN** devuelve dos entradas, `p1` y `p2`, cada una con 990000 micros y moneda `EUR`

#### Scenario: Oferta sin compras disponibles
- **GIVEN** un sistema de compras simulado con las compras no disponibles
- **WHEN** se pide la oferta de `p1`
- **THEN** el resultado es "compras no disponibles"

### Requirement: Una compra completada desbloquea todos sus paquetes
Una compra de uno o varios paquetes que se completa MUST desbloquear todos sus paquetes en una sola operación y
devolver "compra completada" con esos paquetes.

#### Scenario: Compra completada de dos paquetes
- **GIVEN** un sistema de compras simulado con las compras disponibles, sin derechos y con el resultado "completar"
- **WHEN** se compran `p1` y `p2`
- **THEN** el resultado es "compra completada" con `p1` y `p2`, y los derechos muestran `p1` y `p2` desbloqueados

### Requirement: Una compra pendiente no desbloquea hasta completarse
Una compra que queda pendiente MUST devolver "compra pendiente" con sus paquetes y MUST mostrarlos como pendientes, no
desbloqueados, hasta que se complete.

#### Scenario: Compra pendiente
- **GIVEN** un sistema de compras simulado con las compras disponibles y el resultado "dejar pendiente"
- **WHEN** se compra `p1`
- **THEN** el resultado es "compra pendiente" con `p1`, y `p1` está pendiente y no desbloqueado

#### Scenario: Completar una compra pendiente
- **GIVEN** `p1` pendiente en el sistema de compras simulado
- **WHEN** se completan las compras pendientes
- **THEN** `p1` está desbloqueado

### Requirement: Una compra cancelada o fallida no cambia los derechos
Una compra que el usuario cancela o que falla MUST devolver "compra cancelada" o "error", respectivamente, y MUST NOT
cambiar los derechos.

#### Scenario: Compra cancelada
- **GIVEN** un sistema de compras simulado sin derechos y con el resultado "cancelar"
- **WHEN** se compra `p1`
- **THEN** el resultado es "compra cancelada" y no hay ningún paquete desbloqueado ni pendiente

#### Scenario: Compra fallida
- **GIVEN** un sistema de compras simulado sin derechos y con el resultado "fallar"
- **WHEN** se compra `p1`
- **THEN** el resultado es "error" y no hay ningún paquete desbloqueado ni pendiente

### Requirement: No se compra un paquete ya desbloqueado o pendiente
Una compra que incluye algún paquete ya desbloqueado o pendiente MUST devolver "ya poseído" y MUST NOT cambiar los
derechos de ninguno de los paquetes pedidos.

#### Scenario: Compra con un paquete ya desbloqueado
- **GIVEN** `p1` desbloqueado y el resultado "completar"
- **WHEN** se compran `p1` y `p2`
- **THEN** el resultado es "ya poseído" y solo `p1` está desbloqueado

#### Scenario: Compra con un paquete pendiente
- **GIVEN** `p1` pendiente y el resultado "completar"
- **WHEN** se compra `p1`
- **THEN** el resultado es "ya poseído" y `p1` sigue pendiente

### Requirement: Una compra sin paquetes es un error
Una compra de un conjunto vacío de paquetes, o una compra que no puede leer o escribir el almacén de compras, MUST
devolver "error" y MUST NOT cambiar los derechos ni lanzar una excepción.

#### Scenario: Compra vacía
- **GIVEN** un sistema de compras simulado con las compras disponibles y sin derechos
- **WHEN** se compra un conjunto vacío
- **THEN** el resultado es "error" y no hay ningún paquete desbloqueado ni pendiente

#### Scenario: Compra con el almacén ilegible
- **GIVEN** un sistema de compras simulado cuyo almacén falla al leerse
- **WHEN** se compra `p1`
- **THEN** el resultado es "error" y no se lanza ninguna excepción

### Requirement: Sin compras disponibles no se compra
Con las compras no disponibles (sin Play, cuenta no válida o sin conexión al servicio), una compra MUST devolver
"compras no disponibles" y MUST NOT cambiar los derechos.

#### Scenario: Compra sin compras disponibles
- **GIVEN** un sistema de compras simulado con las compras no disponibles y el resultado "completar"
- **WHEN** se compra `p1`
- **THEN** el resultado es "compras no disponibles" y `p1` no está desbloqueado

### Requirement: El resultado configurado se mantiene hasta cambiarlo
El sistema simulado MUST aplicar el resultado de compra configurado a todas las compras siguientes hasta que se
configure otro. Sin configurar, el resultado MUST ser "completar" y las compras MUST estar disponibles.

#### Scenario: Valores iniciales del simulado
- **GIVEN** un sistema de compras simulado sin datos guardados
- **WHEN** se compra `p1`
- **THEN** el resultado es "compra completada" con `p1`

#### Scenario: Resultado configurado en dos compras
- **GIVEN** un sistema de compras simulado con el resultado "dejar pendiente"
- **WHEN** se compra `p1` y después `p2`
- **THEN** las dos compras devuelven "compra pendiente" y `p1` y `p2` están pendientes

### Requirement: Reconciliar sustituye los derechos por los que reconoce la tienda
Al reconciliar con las compras disponibles, los derechos MUST pasar a ser exactamente los paquetes desbloqueados y
pendientes que reconoce la tienda (Play o su simulación). Con las compras no disponibles, reconciliar MUST NOT cambiar
los derechos: un fallo de la tienda nunca quita un derecho (ADR-0034). Un fallo al leer o escribir el almacén MUST
NOT lanzar una excepción ni cambiar los derechos.

#### Scenario: Reconciliar sin cambios en la tienda
- **GIVEN** `p1` desbloqueado y `p2` pendiente, y la tienda reconoce lo mismo
- **WHEN** se reconcilia
- **THEN** `p1` sigue desbloqueado y `p2` sigue pendiente

#### Scenario: Reconciliar sin compras disponibles
- **GIVEN** `p1` desbloqueado, reembolsado en la tienda, y las compras no disponibles
- **WHEN** se reconcilia
- **THEN** `p1` sigue desbloqueado

#### Scenario: Reconciliar con el almacén ilegible
- **GIVEN** un sistema de compras simulado cuyo almacén falla al leerse
- **WHEN** se reconcilia
- **THEN** no se lanza ninguna excepción y no hay ningún paquete desbloqueado ni pendiente

### Requirement: Un reembolso se refleja al reconciliar
En el sistema simulado, reembolsar un paquete, desbloqueado o pendiente, MUST quitarlo de lo que reconoce la tienda sin cambiar los derechos;
el paquete MUST perder el derecho en la siguiente reconciliación con las compras disponibles.

#### Scenario: Reembolso antes de reconciliar
- **GIVEN** `p1` y `p2` desbloqueados
- **WHEN** se reembolsa `p1`
- **THEN** `p1` y `p2` siguen desbloqueados

#### Scenario: Reembolso tras reconciliar
- **GIVEN** `p1` y `p2` desbloqueados y `p1` reembolsado
- **WHEN** se reconcilia con las compras disponibles
- **THEN** solo `p2` está desbloqueado

### Requirement: Restaurar las compras al reconciliar
En el sistema simulado, borrar la caché (como tras reinstalar o restaurar una copia) MUST dejar los derechos sin
ningún paquete y MUST conservar lo que reconoce la tienda; la siguiente reconciliación con las compras disponibles
MUST recuperar todos esos paquetes.

#### Scenario: Caché borrada
- **GIVEN** `p1` desbloqueado y `p2` pendiente
- **WHEN** se borra la caché
- **THEN** no hay ningún paquete desbloqueado ni pendiente

#### Scenario: Restauración al reconciliar
- **GIVEN** `p1` desbloqueado y `p2` pendiente, y la caché borrada
- **WHEN** se reconcilia con las compras disponibles
- **THEN** `p1` está desbloqueado y `p2` pendiente

### Requirement: Las compras simuladas sobreviven al reinicio
El sistema simulado MUST conservar los derechos, lo que reconoce la tienda, el resultado configurado y la
disponibilidad de las compras al cerrar y volver a abrir la app.

#### Scenario: Reinicio tras comprar
- **GIVEN** `p1` comprado con el resultado "completar" y después configurado el resultado "fallar"
- **WHEN** se crea un nuevo sistema simulado sobre el mismo almacén
- **THEN** `p1` está desbloqueado y una compra de `p2` devuelve "error"

### Requirement: Los observadores reciben cada cambio de derechos
Los derechos MUST poder observarse de forma continua: cada compra, compra completada, borrado de la caché o
reconciliación que los cambia MUST emitir los derechos nuevos.

#### Scenario: Emisión tras una compra
- **GIVEN** un observador de los derechos del sistema simulado sin derechos
- **WHEN** se compra `p1` con el resultado "completar"
- **THEN** el observador recibe primero unos derechos vacíos y después `p1` desbloqueado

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

### Requirement: Se reconcilia cada vez que la app pasa a primer plano
La app MUST reconciliar los derechos una vez cada vez que su pantalla pasa a primer plano, lo que incluye el arranque
y cada vuelta desde segundo plano (ADR-0034).

#### Scenario: Arranque
- **GIVEN** la pantalla principal recién creada
- **WHEN** pasa a primer plano
- **THEN** se reconcilia una vez

#### Scenario: Vuelta desde segundo plano
- **GIVEN** la pantalla principal en primer plano, que ya ha reconciliado una vez
- **WHEN** pasa a segundo plano y vuelve a primer plano
- **THEN** se ha reconciliado dos veces en total

### Requirement: Desbloqueo y reembolso por broadcast en la build de depuración

La build de depuración MUST aceptar un broadcast con la acción de desbloqueo y el extra `pack` que desbloquea ese
paquete en el sistema simulado, y otro con la acción de reembolso que lo reembolsa y reconcilia los derechos. Un
broadcast sin `pack` MUST ignorarse sin error. La build de publicación MUST NOT declarar el receptor.

#### Scenario: Desbloquear por broadcast

- **GIVEN** la build de depuración sin ningún paquete desbloqueado
- **WHEN** llega el broadcast de desbloqueo con `pack` igual a `debug`
- **THEN** los derechos tienen `debug` desbloqueado

#### Scenario: Reembolsar por broadcast

- **GIVEN** la build de depuración con el paquete `debug` desbloqueado
- **WHEN** llega el broadcast de reembolso con `pack` igual a `debug`
- **THEN** los derechos dejan de tener `debug` desbloqueado

#### Scenario: Un broadcast sin paquete se ignora

- **GIVEN** la build de depuración con el paquete `debug` desbloqueado
- **WHEN** llega el broadcast de reembolso sin el extra `pack`
- **THEN** los derechos no cambian y no se produce ningún error

#### Scenario: La build de publicación no declara el receptor

- **GIVEN** el manifiesto fusionado de la build de publicación
- **WHEN** se buscan receptores de las acciones de desbloqueo y reembolso
- **THEN** no hay ninguno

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
