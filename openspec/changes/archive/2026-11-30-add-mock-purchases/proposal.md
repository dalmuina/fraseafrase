# Proposal: add-mock-purchases

## Why

B3 (composición con paquetes), B5 (tienda) y B6 (indicadores) necesitan saber qué paquetes están desbloqueados y
poder comprarlos, pero Play Billing (B4) llega después y solo se prueba de verdad en una pista de Play. ADR-0034 (D13)
decide declarar ya los puertos de derechos y compras en el dominio y usar un sistema simulado en la build de
depuración, de modo que esos cambios se cierren sin Play.

## What Changes

- `:core:domain`: puertos `EntitlementRepository` (paquetes desbloqueados y pendientes como `Flow`, y `refresh()`
  para reconciliar) y `PurchaseRepository` (oferta con precio por paquete y compra de un conjunto de paquetes), con
  sus tipos: `PackId`, `Entitlements`, `PackOffer`, `Price` y los resultados sellados de oferta y compra (completada,
  pendiente, cancelada, ya poseída, error y compras no disponibles).
- `:core:testing`: fakes en memoria de los dos puertos.
- `:core:data`, conjunto `debug`: sistema simulado persistido en un DataStore propio, con una interfaz de control
  sin pantalla (resultado de la próxima compra, Play disponible o no, completar las pendientes, reembolsar un
  paquete y borrar la caché como tras reinstalar). Reembolso y restauración solo se reflejan al reconciliar, como
  hará Play.
- `:core:data`, conjunto `main`: implementación provisional "sin compras" para la build de publicación hasta B4
  (solo la base desbloqueada; ofertas y compras devuelven "compras no disponibles").
- `:app`: módulos de Hilt por variante (`debug` conecta el simulado, `release` el provisional) y reconciliación de
  los derechos cada vez que la actividad pasa a primer plano (`onStart`, que cubre el arranque).
- Reglas de copia de seguridad: el DataStore del simulado queda excluido (ADR-0031, dato recreable).

## Capabilities

### New Capabilities
- `pack-purchases`: derechos de los paquetes de frases (desbloqueados y pendientes), oferta, compra y
  reconciliación vistos a través de los puertos, con el comportamiento del sistema simulado de depuración y el de la
  build de publicación sin Play Billing.

### Modified Capabilities
- `data-backup`: nuevo requisito que excluye de la copia y de la transferencia el almacén del sistema simulado.

## ADR afectados

- **ADR-0034:** se implementa su apartado "Puertos del dominio" y "Sistema simulado (D13)". La build de publicación
  conecta una implementación provisional sin compras hasta que B4 integre Play Billing; no se publica ninguna versión
  entre medias, así que no contradice "la build de publicación usa siempre Play Billing" en lo publicado. Decisión del
  usuario (2026-11-29).
- **ADR-0031:** toda caché o dato recreable nuevo se excluye de la copia en el cambio que lo crea.
- **ADR-0010:** puertos en el dominio, implementaciones en `:core:data`, solo `:app` las conecta.
- **ADR-0033:** el bloque `0000` (base) no es un paquete: siempre desbloqueado y fuera de los derechos.
- **ADR-0018:** dentro del alcance de la 1.0.0 (`docs/plan-mvp.md`, B1c). No se necesita ADR nuevo.

## Fuera de alcance

- Play Billing Library, caché real de derechos y confirmación de compras (B4).
- Registro de paquetes, `productId` y documentos por paquete (B2): los puertos trabajan con `PackId` sin validar
  contra un registro.
- Uso de los derechos en la tanda y en el progreso, filtro de fuentes (B3).
- Tienda, formateo del precio y del total, y botones de control del simulado (B5).
- Casos de uso del dominio sobre los puertos: llegan con sus consumidores (B3 y B5).

## Impact

- Código nuevo en `:core:domain` (paquete `purchases`), `:core:testing`, `:core:data` (`main` y `debug`) y `:app`
  (`debug`, `release` y `MainActivity`).
- `app/src/main/res/xml/backup_rules.xml` y `data_extraction_rules.xml`, y `BackupRulesTest`.
- Nueva dependencia de test en `:app`: `androidx.lifecycle:lifecycle-runtime-testing` (misma versión `lifecycle`
  del catálogo) para probar la reconciliación en `onStart`.
