# Proposal: add-pack-store

## Why

Los paquetes de frases ya se pueden comprar con el sistema simulado y ya entran en la tanda (B1c, B2, B3), pero el
usuario no tiene ninguna forma de verlos ni de comprarlos. B5 (`docs/plan-mvp.md`) añade la tienda antes de integrar
Play Billing (B4), para cerrarla con el sistema simulado, como prevé ADR-0034 (D13).

## What Changes

- Nuevo módulo `:feature:store` con la tienda de paquetes: lista del registro con nombre, descripción, muestras
  desplegables ("Ver muestras"), estado de cada paquete (bloqueado con casilla y precio; pendiente o comprado con texto
  e icono), selección múltiple con "Seleccionar todo lo no desbloqueado", total y botón de compra.
- La tienda reacciona a los derechos de compra y a cada resultado de compra (completada, pendiente, cancelada, ya
  poseída, error, compras no disponibles). Sin compras disponibles muestra los paquetes y sus muestras con un aviso,
  sin precios, casillas ni botón.
- Precio por paquete y total en la moneda de la oferta, formateados con el idioma de la interfaz (ADR-0034).
- Fila "Paquetes de frases" en Ajustes que abre la tienda como pantalla apilada con atrás; se oculta si el registro no
  tiene paquetes (la build de publicación hoy). La barra inferior no cambia (tres pestañas).
- Registro de paquetes: nuevo campo `sampleIds` (D10), exactamente 2 frases por nivel CEFR (10 por paquete). Cada
  muestra se lee del catálogo como frase en el idioma destino activo y traducción en el idioma de origen.
- Contrato del registro ampliado: muestras válidas (2 por nivel, de los bloques del paquete y presentes en todos sus
  documentos) y claves de nombre y descripción presentes en los 7 `strings.xml` de la interfaz.
- Paquete `debug`: se le añaden muestras y se traducen su nombre y descripción a los 7 idiomas de la interfaz.

ADR afectados: ADR-0033 (tienda: nombre, descripción y muestras por nivel; las muestras solo se ven en la tienda),
ADR-0034 (precio de Play, total en su moneda formateado con el idioma de la interfaz, resultados de compra),
ADR-0010 (nueva feature, que solo depende de `:core:domain` y `:core:designsystem`) y ADR-0006 (UiState + Action).
No contradice ninguno ni requiere ADR nuevo. Entra en el alcance del MVP (ADR-0018 con la ampliación de paquetes del
plan 1.0.0, B5).

## Fuera de alcance

- Play Billing real, proveedor de `Activity` y confirmación de compras (B4).
- Indicadores de paquete en otras pantallas y marca "Nueva" (B6).
- Descuento por cantidad (D11).
- Contenido del primer paquete real (B7): el registro de publicación sigue vacío.
- Cambios en la barra inferior o en la spec `app-navigation`.

## Capabilities

### New Capabilities
- `pack-store`: tienda de paquetes de frases: qué muestra de cada paquete según sus derechos y su oferta, la selección,
  el total, la compra y su resultado, el aviso sin compras disponibles y la navegación de entrada y salida.

### Modified Capabilities
- `phrase-catalog`: el registro de paquetes incluye las frases de muestra, y su contrato comprueba las muestras y las
  claves de texto de cada paquete; el paquete `debug` las cumple.
- `settings-screen`: fila de acceso a la tienda, visible solo si el registro tiene paquetes.

## Impact

- `:core:domain`: `Pack` con descripción y muestras; casos de uso para el catálogo de la tienda, el total y la compra.
- `:core:data`: `PackRegistryJson` y `AssetPackDataSource` leen `sampleIds` y resuelven la descripción; contrato del
  registro en tests.
- `:core:testing`: fake de `PackRepository` y builders.
- `:feature:settings`: fila de la tienda.
- `:feature:store` (nuevo) y `:app` (inclusión del módulo, navegación apilada, Kover).
- Assets y recursos de depuración: `packs-debug.json` y `strings.xml` de `core/data/src/debug/res/values*`.
- Sin librerías nuevas ni cambios en `practice.db` ni `catalog.db`.
