# ADR-0034: Compras de paquetes con Play Billing

- **Estado:** Propuesto
- **Fecha:** 2026-11-29
- **Relacionado con:** ADR-0033 (paquetes de frases: qué desbloquea un derecho y qué pasa al perderlo), ADR-0031 (copia
  de seguridad), ADR-0013 (sin backend), ADR-0010 (módulos, repositorios y data sources). No sustituye a ninguno.

## Contexto

ADR-0033 decide qué es un paquete y cómo entran sus frases en la tanda según los derechos de compra, pero no de dónde
salen esos derechos. La 1.0.0 vende los paquetes con Google Play (`docs/plan-mvp.md`, D11 y D13):

- La app no tiene backend ni cuentas (ADR-0013). Toda la gestión de compras ocurre en el cliente.
- Cada paquete cuesta 0,99 € y el usuario puede pagar varios en una sola compra (D11). Play admite comprar varios
  productos de pago único en un mismo flujo: el resultado es una única `Purchase` asociada a todos ellos.
- Play reembolsa y revoca toda compra que no se confirme (acknowledge) en 3 días desde que pasa a `PURCHASED`. Las
  compras pueden quedar pendientes (pago en efectivo, aprobación familiar) y solo se entregan al pasar a `PURCHASED`.
- Sin servidor no hay notificaciones en tiempo real ni API de compras anuladas: un reembolso solo se detecta porque
  la compra deja de aparecer al consultar las compras con `queryPurchasesAsync`.
- La tienda, la composición y el progreso deben poder probarse sin Play, antes de integrarlo (D13).

## Decisión

### Productos

- Cada paquete es un producto de pago único no consumible de Play, con el `productId` de su entrada del registro de
  paquetes (ADR-0033). No se usan suscripciones, consumibles ni ofertas.
- El precio se fija en Play Console (0,99 € de base; Play genera el de cada país). La app nunca guarda ni muestra un
  importe fijo: el precio de cada paquete es el que devuelve Play, y el total es la suma de esos importes en la moneda
  que devuelve Play, formateada con el idioma de la interfaz.
- Una compra puede incluir uno o varios paquetes no desbloqueados. Se lanza un solo flujo de compra con todos ellos y
  se confirma una sola vez.

### Puertos del dominio

- `EntitlementRepository`: expone como `Flow` los paquetes desbloqueados y los que tienen una compra pendiente. Es lo
  único que leen la composición de la tanda y el progreso (ADR-0033). No sabe de Play ni de productos.
- `PurchaseRepository`: devuelve la oferta de los paquetes (precio localizado por paquete) y compra un conjunto de
  paquetes. Solo lo usa la tienda.
- Los resultados esperables son `sealed interface`, no excepciones: compra completada, pendiente, cancelada por el
  usuario, ya poseída, error y "compras no disponibles" (sin Play, cuenta no válida, sin conexión al servicio).
- Los puertos trabajan con ids de paquete. La traducción a `productId` y de vuelta vive en la implementación, a partir
  del registro de paquetes.

### Implementación con Play Billing

- Vive en `:core:data`, como prevé ADR-0010 para las fuentes remotas: `OfflineFirstEntitlementRepository` compone un
  data source de Play Billing y otro de DataStore (la caché). La implementación de `PurchaseRepository` usa el mismo
  data source de Play. Ninguna feature depende de Play Billing Library.
- Lanzar el flujo de compra exige una `Activity`. La implementación la obtiene de un proveedor de la actividad en
  primer plano que registra `:app`. El puerto no recibe ningún tipo de Android.
- Se activan las compras pendientes de productos de pago único. Un paquete pendiente no se desbloquea: la tienda lo
  muestra como pendiente.
- **Entrega:** toda compra en estado `PURCHASED` desbloquea sus paquetes (todos los productos de la `Purchase`) en
  cuanto se recibe, y después se confirma con `acknowledgePurchase` si no lo está. Un fallo de confirmación se
  reintenta con espera exponencial y en cada reconciliación, hasta que Play la acepte o la revoque.
- **Reconciliación:** al arrancar la app y cada vez que vuelve a primer plano se consultan las compras con
  `queryPurchasesAsync`. Si la consulta tiene éxito, su resultado sustituye por completo al estado en caché: un
  paquete que ya no aparece pierde el derecho (reembolso, compra anulada o no confirmada a tiempo) y uno que aparece
  lo recupera, con las reglas de ADR-0033. La restauración tras reinstalar o cambiar de dispositivo es esta misma
  consulta: no hay botón "Restaurar compras".
- Si la consulta falla, la caché se mantiene tal cual. Un error de Play nunca quita un derecho.
- No hay verificación local de la firma de la compra: la clave pública viajaría en el mismo APK que el contenido, que
  ya se puede extraer (ADR-0033), y no añade protección real sin servidor.
- La app no añade el permiso de INTERNET: Play Billing Library habla con la app de Play Store del dispositivo. Al
  integrarla se comprueba el manifiesto fusionado.

### Caché de derechos

- Los paquetes desbloqueados y pendientes se guardan en un DataStore propio, separado de los ajustes. Así la
  composición funciona sin conexión y desde el primer fotograma, antes de que responda Play.
- La caché es recreable: la verdad la tiene Play. Se excluye de la copia de seguridad y de la transferencia entre
  dispositivos (regla de ADR-0031 para todo dato recreable), en el mismo cambio que la crea. Tras restaurar, la
  primera reconciliación la rellena.
- Sin caché y sin respuesta de Play (por ejemplo, primer arranque sin Play) solo está desbloqueada la base.

### Sistema simulado (D13)

- Para los tests unitarios, `:core:testing` ofrece fakes en memoria de los dos puertos, con los que cada test elige
  el resultado de una compra y el estado de los derechos.
- La build de depuración usa una implementación simulada de ambos puertos, persistida en su propio DataStore (también
  excluido de la copia), que permite comprar, dejar una compra pendiente y completarla, fallar, reembolsar y restaurar
  sin Play. Vive en el conjunto de fuentes `debug` de `:core:data`, y `:app` la conecta solo en `debug`.
- La build de publicación usa siempre Play Billing. Las pruebas reales de compra se hacen con la build de publicación
  en la pista interna con testers de licencia (A10).
- Con el sistema simulado se cierran la composición, la tienda y los indicadores antes de integrar Play Billing.

## Consecuencias

- **Positivas:**
  - Sin backend ni cuentas: se mantiene ADR-0013 y no hace falta permiso de INTERNET.
  - Las features y el dominio no dependen de Play: los fakes y el sistema simulado bastan para probarlos.
  - Un reembolso o una compra no confirmada se reflejan en la siguiente reconciliación, sin borrar progreso
    (ADR-0033).
  - Restaurar compras no necesita ninguna acción del usuario.
- **Negativas:**
  - Sin servidor no se detecta un reembolso hasta la siguiente reconciliación con Play disponible: mientras tanto, la
    caché mantiene el derecho.
  - Sin verificación de firma ni servidor, un dispositivo manipulado puede desbloquear paquetes. Se acepta por el
    precio y porque el contenido ya está en el APK.
  - `:core:data` pasa a depender de Play Billing Library y necesita un proveedor de la actividad en primer plano.
  - La compra real solo se puede probar en una pista de Play, no en local.
- **Descartado:**
  - Backend propio o verificación con la Google Play Developer API: contradice ADR-0013 y exige alojamiento y cuentas.
  - Un flujo de compra por paquete: obliga a confirmar varias veces y contradice D11.
  - Precio fijo en la app: no respeta la moneda ni los impuestos de cada país.
  - Caché de derechos en Room o en los ajustes: los ajustes entran en la copia (ADR-0031) y restaurarían derechos
    que Play quizá ya no reconoce; Room solo cambia con migración (ADR-0030).
  - Botón "Restaurar compras": la reconciliación automática ya restaura.
  - Módulo nuevo para las compras: ADR-0010 ya ubica las fuentes remotas en `:core:data`; se revisará si Play Billing
    pesa en sus tests.
  - Sistema simulado en `:core:testing` conectado en `debug`: metería las librerías de test en el APK de depuración.
  - Descuento por cantidad: pendiente de revisar con la compra funcionando (D11); exigiría ofertas por producto.
