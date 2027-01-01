# Proposal: add-pack-purchases

## Why

La tienda, la composición y los indicadores de paquetes ya funcionan con el sistema simulado de la build de depuración,
pero la build de publicación usa `UnavailablePurchaseDataSource` y no vende nada. B4 (`docs/plan-mvp.md`) integra Google
Play Billing tal como decide ADR-0034 para que la 1.0.0 pueda vender los paquetes y restaurarlos sin backend.

## What Changes

- Nueva implementación de los puertos `EntitlementRepository` y `PurchaseRepository` sobre Play Billing Library 9 en
  `:core:data`, con una caché de derechos en un DataStore propio (ADR-0034). Los puertos del dominio no cambian.
- **Entrega con alcance de app:** un único receptor de actualizaciones de Play desbloquea en la caché toda compra
  `PURCHASED` (todos sus productos) y la confirma, aunque nadie espere el resultado (salir de la tienda o rotar ya no
  pierde la entrega). Una segunda compra mientras otra sigue en curso devuelve "error" sin lanzar otro flujo.
- **Confirmación con reintentos:** una confirmación fallida se reintenta con espera exponencial (1, 2, 4, 8 y 16 s) y en
  cada reconciliación.
- **Reconciliación con Play:** al pasar a primer plano se consultan las compras de Play; si la consulta tiene éxito
  sustituye a la caché, si falla la caché no cambia.
- La oferta usa el precio y la moneda que devuelve Play; un producto que Play no devuelve queda sin oferta.
- El lanzamiento del flujo de compra obtiene la actividad en primer plano de un proveedor registrado en `:app`.
- La build de publicación conecta la implementación de Play; se elimina `UnavailablePurchaseDataSource` y su test.
  La de depuración sigue con el sistema simulado.
- La caché de derechos se excluye de la copia en la nube, de la transferencia entre dispositivos y de la copia
  completa (ADR-0031).
- El precio formateado de la tienda usa los decimales por defecto de la moneda (p. ej. JPY sin decimales).
- Sin permiso de INTERNET: se comprueba en el manifiesto fusionado de publicación.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

- `pack-purchases`: se sustituye el requisito "La build de publicación no ofrece compras hasta integrar Play Billing" por
  los de oferta, compra, entrega, confirmación, reconciliación y caché con Play, y el de cableado pasa a usar Play en
  publicación.
- `pack-store`: el precio de un paquete bloqueado usa los decimales de su moneda.
- `data-backup`: la caché de derechos queda fuera de la copia de seguridad.

## ADR afectados

- **ADR-0034** (compras con Play Billing): se implementa tal cual; no se contradice. Concreta el número de reintentos
  de la confirmación, que el ADR deja abierto.
- **ADR-0033** (paquetes): mapeo `productId` ↔ paquete desde el registro existente.
- **ADR-0031** (copia de seguridad): exclusión de la caché recreable en el mismo cambio que la crea.
- **ADR-0010** (módulos): todo en `:core:data` y `:app`; ninguna feature ni el dominio dependen de Play.
- **ADR-0013/ADR-0004** (sin backend ni INTERNET): se mantienen.
- Alcance del MVP (ADR-0018 y `docs/plan-mvp.md`, B4): la compra de paquetes con Play forma parte de la 1.0.0.

No hace falta ningún ADR nuevo.

## Fuera de alcance

- Prueba real de compra en la pista interna con testers de licencia (A10).
- Descuento por cantidad, suscripciones, consumibles y verificación de firma (descartados en ADR-0034).
- Botón "Restaurar compras".
- Elegir "pendiente" o "fallar" del sistema simulado desde la app o por broadcast.
- Revisión visual de la tienda y traducciones a otros idiomas.
- Comprobar en `StoreScreenTest` el precio con el idioma de la interfaz.

## Impact

- `:core:data`: dependencia nueva `com.android.billingclient:billing-ktx` (9.1.0) en `gradle/libs.versions.toml`;
  clases nuevas en `core/data/.../purchases/`; se borra `UnavailablePurchaseDataSource`.
- `:app`: `PurchaseModule` de `release`, proveedor de la actividad en primer plano, ámbito de corrutinas de la app,
  `backup_rules.xml` y `data_extraction_rules.xml`, `BackupRulesTest`.
- `:feature:store`: `PriceFormatting.kt` y su test.
- Sin cambios en `:core:domain` ni en `:core:testing`.
