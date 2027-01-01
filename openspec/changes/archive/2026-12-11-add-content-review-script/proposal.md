# Proposal

## Why

La 1.0.0 necesita 4 paquetes nuevos (2000 frases × 7 idiomas) y una revisión de las 1500 frases existentes. Hacerlo
dentro de una conversación gasta cuota sin necesidad y no es viable revisarlo a mano. Es el C3 de `docs/plan-mvp.md`,
ampliado para que también genere.

## What Changes

- Herramienta de desarrollo en `scripts/content/` que, fuera de la app y con la Batch API de Claude:
  - genera frases con sus 7 traducciones a partir de un guion por paquete (Claude Sonnet 5.5);
  - comprueba en local, sin coste, duplicados, casi duplicados y forma;
  - valida frases nuevas y existentes (Claude Opus 5.5) y devuelve solo los fallos;
  - aplica las correcciones aceptadas y escribe los documentos del catálogo.
- No envía nada de pago sin un tope de gasto indicado en el comando, y se puede reanudar tras un corte o sin saldo.
- Guía de estilo, guiones de los 4 paquetes (`business`, `communication`, `entertainment`, `food`) y un juego de
  calibración con errores introducidos a propósito.
- Ejecución de la calibración y de un piloto de 40 frases.

## Capabilities

### New Capabilities
- `content-pipeline`: generación, comprobación, validación y aplicación de frases del catálogo fuera de la app.

### Modified Capabilities

Ninguna.

## Fuera de alcance

- Corregir la base y Viajes (cambio `review-existing-phrases`).
- Generar los 4 paquetes y añadirlos al catálogo, al registro y a la tienda (cambio `add-theme-packs`).
- Cambios en la app, en el esquema de los documentos o en la CI.
- Registrar los bloques y temas nuevos en `blocks.txt` y `topics.txt` (cambio `add-theme-packs`).

## Impact

- Nuevo: `scripts/content/`. `.gitignore` excluye `scripts/content/work/`.
- Reutiliza `scripts/romanize_ru.py`.
- Dependencia de desarrollo: SDK `anthropic` de Python. No entra en el APK ni en Gradle.
- ADR: respeta la regla "sin IA en tiempo de ejecución" (la IA se usa solo al desarrollar), ADR-0029 (ids), ADR-0033 (paquetes),
  ADR-0035 (sustituciones) y ADR-0036 (transliteración). No cambia el alcance de la app (ADR-0018). No necesita un ADR
  nuevo.
- Gasto de API de este cambio (calibración y piloto): estimado en menos de 1 $.
