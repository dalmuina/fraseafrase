# Proposal

## Why

La versión 1.0.0 se publica con paquetes de pago (replanificación del 2026-11-29). Toda la infraestructura ya existe
(registro, tienda, compras e indicadores, B1–B6), pero el registro de publicación sigue vacío. B7 añade el primer
paquete, **Viajes**. Un escenario vigente exige expresamente que ese registro esté vacío, y por eso el cambio no puede
hacerse como contenido puro.

## What Changes

- Se añade el paquete `travel` al registro de publicación: bloque `1000`, `productId` `pack_travel`, claves
  `pack_travel_name` y `pack_travel_description`, y 10 muestras (2 por nivel).
- Se añaden 7 documentos de frases (uno por idioma de la base): 500 frases, 100 por nivel A1–C1, sin duplicados contra la
  base.
- Se registra el bloque `1000` y cuatro temas nuevos: `turismo`, `imprevistos`, `documentacion` y `reclamaciones`.
- Se añaden el nombre y la descripción del paquete en las 7 lenguas de la interfaz.
- El escenario "El registro empaquetado de la app está vacío" pasa a exigir que el registro de publicación contenga
  exactamente el paquete `travel`.
- Decisión de alcance (2026-12-03): los paquetes son de 500 frases (100 por nivel), no de 1000. El tamaño no forma parte
  del id ni del contrato (ADR-0029, ADR-0033), así que no cambia ningún id ni ningún formato.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

- `phrase-catalog`: el requisito "Registro de paquetes" se sustituye por "Registro de paquetes y contenido del de
  publicación". Tiene el mismo texto y los mismos escenarios, salvo uno: ya no exige un registro de publicación vacío,
  sino que fija su contenido (el paquete `travel` con el bloque `1000`). Se hace con REMOVED + ADDED porque un bloque
  MODIFIED no puede quitar un escenario.

## Impact

- `:core:data`: assets de catálogo (`packs.json` y `packs/travel/phrases-*.json`), recursos `values*/strings.xml` en
  `src/main/res`, ficheros de contrato de test (`blocks.txt`, `topics.txt`) y `RealCatalogContractTest`.
- No hay código de producción nuevo: la carga, la tienda, las compras y los indicadores ya tratan cualquier paquete del
  registro.
- ADR afectados: ADR-0013 y ADR-0029 (ids nuevos al final, formato `<bloque>-<nivel>-<tema>-<nnn>`) y ADR-0033 (registro,
  bloques y siembra por documento). Se respetan todos y no hace falta un ADR nuevo. El cambio entra en el alcance del MVP
  (ADR-0018, ampliado con los paquetes en la replanificación de `docs/plan-mvp.md`).
- Play Console: el producto `pack_travel` se da de alta en A10. Hasta entonces la build de publicación no tiene Play
  Billing, y la tienda muestra el aviso sin Play que ya existe.

## Fuera de alcance

- Congelar los ids del paquete en `released-ids-*.txt`: es A11.
- Dar de alta el producto, probar la compra y comprobar los recursos sobre un APK de publicación: es A10.
- Revisión lingüística por hablantes nativos: queda anotada como paso previo a A11, no bloquea este cambio.
- Más paquetes o ampliaciones del paquete Viajes.
