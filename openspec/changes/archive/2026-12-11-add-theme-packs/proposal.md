# Proposal

## Why

La 1.0.0 se publica con 5 paquetes de pago (decisión del 2026-12-11) y hoy solo existe Viajes. La herramienta que los
genera y valida (`scripts/content/`) ya está lista, con sus guiones, y el escenario que fija el contenido del registro
de publicación impide añadirlos como contenido puro.

## What Changes

- Se añaden 4 paquetes al registro de publicación, detrás de `travel` y en este orden:

  | Paquete | Bloque | `productId` |
  |---|---|---|
  | `business` | `2000` | `pack_business` |
  | `communication` | `3000` | `pack_communication` |
  | `entertainment` | `4000` | `pack_entertainment` |
  | `food` | `5000` | `pack_food` |

- Cada uno lleva 500 frases (100 por nivel A1–C1, 5 temas de 20 por nivel) en los 7 idiomas, 10 muestras (2 por nivel) y
  nombre y descripción en los 7 idiomas de la interfaz.
- Se registran los 4 bloques y los temas nuevos de los guiones.
- El registro de publicación pasa a contener exactamente los 5 paquetes, en ese orden.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

- `phrase-catalog`: el requisito "Registro de paquetes y contenido del de publicación" fija los 5 paquetes en lugar de
  solo Viajes.

## Impact

- `:core:data`: `packs.json`, `packs/<paquete>/phrases-*.json`, `values*/strings.xml`, `blocks.txt`, `topics.txt` y
  `RealCatalogContractTest`.
- `:app`: `StoreNavigationTest` (instrumentado), que hoy depende de que el paquete `debug` se vea sin desplazar la lista.
- `scripts/content/reviewed.jsonl`: registra las frases validadas.
- Sin código de producción nuevo ni migraciones: la carga, la siembra, la tienda y las compras ya tratan cualquier paquete.
- **Gasto en la API:** unos 8 $ en total (extrapolado del piloto). Cada ejecución de pago necesita el permiso del usuario.
- ADR: respeta 0013 y 0029 (ids), 0033 (registro y siembra por documento), 0034 (un producto por paquete) y 0036
  (transliteración). No hace falta un ADR nuevo. Entra en el alcance del MVP (ADR-0018, ampliado con los paquetes en
  `docs/plan-mvp.md`).

## Fuera de alcance

- Congelar los ids (A11) y la revisión por nativos (C4).
- Dar de alta los productos en Play Console y probar compras reales (tarea D).
- Cambios en la tienda, en la herramienta de contenido o en el tiempo de arranque.
- Categorías de temas.
