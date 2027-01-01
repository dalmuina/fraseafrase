# Proposal

## Why

El catálogo ofrece siete idiomas, pero la interfaz solo existe en español: quien tiene el dispositivo en otro idioma
no puede usar la app con comodidad. Es la fila A8 de `docs/plan-mvp.md` (decisión D3) y se publica con la MVP1.
De paso se retiran los `pt-PT` fijos del estado de las features (fila A9), que dan por supuesto el idioma destino.

## What Changes

- La interfaz se traduce a español, portugués, inglés, francés, alemán, italiano y ruso, según el idioma del
  dispositivo. El inglés británico pasa a ser el idioma por defecto (`values/`); el español va a `values-es`.
- Si ningún idioma del dispositivo está entre los siete, la Activity se configura en `en-GB` para que plurales y
  números coincidan con los textos.
- El idioma de origen por defecto de las frases pasa de `es-ES` a `en-GB`, para que coincida con la interfaz.
- Los nombres de las insignias de nivel pasan de estar fijos en `:core:designsystem` a recursos traducidos.
- Los textos con cantidad usan plurales: "Te faltan N aciertos para la insignia X" deja de componerse con dos trozos
  y desaparece "1 frases".
- El estado de Practicar deja de llevar nombres de insignia como texto: lleva el nivel y la pantalla resuelve el
  nombre.
- `PracticeSessionUiState`, `PracticeSessionViewModel` y `ProgressUiState` dejan de tener `pt-PT` como valor por
  defecto, sin cambio de comportamiento.
- Los tests instrumentados dejan de depender del idioma del dispositivo (el emulador de la CI está en `en-US`).

## Capabilities

### New Capabilities
- `interface-localization`: idioma de los textos de la interfaz según el dispositivo, cobertura de los siete idiomas
  y plurales.

### Modified Capabilities
- `level-badges`: el nombre de cada insignia depende del idioma de la interfaz.
- `phrase-catalog`: el idioma de origen por defecto de la app es `en-GB`.

## Impact

- Módulos: `:core:designsystem`, `:feature:session`, `:feature:progress`, `:feature:settings`, `:app`.
- Sin cambios en dominio, datos, bases de datos ni librerías; del idioma de origen solo cambia el valor que inyecta
  `:app`.
- ADR: respeta ADR-0010 (módulos y design system), ADR-0006 (estado de presentación), ADR-0003 (ningún idioma fijo)
  y el alcance del ADR-0018. No necesita ADR nuevo: ADR-0032 deja el valor del idioma de origen por defecto a `:app`
  (su ejemplo `[ja-JP]` → `es-ES` describe el valor anterior).
- Los escenarios vigentes que citan textos en español siguen siendo válidos con la interfaz en español.

## Fuera de alcance

- Selector de idioma de la interfaz dentro de la app o en los ajustes de Android.
- Nombre de la app, que no se traduce, y nombres de los idiomas del selector, que siguen en su propio idioma.
- Descripción de accesibilidad del icono de idioma (la etiqueta BCP-47).
- Cambios en las fuentes tipográficas.
- `check-duplicate-phrases` (A5) y `pick-new-phrases-randomly` (A7), descartados por el usuario.
