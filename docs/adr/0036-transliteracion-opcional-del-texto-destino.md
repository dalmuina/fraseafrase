# ADR-0036: Transliteración opcional del texto destino

- **Estado:** Aceptado
- **Fecha:** 2026-12-10

## Contexto

El `target` de una frase cumple hoy tres papeles: es el texto que se muestra al aprender ese idioma, el que lee el TTS y
el texto de origen cuando ese idioma es el de origen (ADR-0023, ADR-0032). En un idioma con alfabeto no latino, como el
ruso, quien aprende tiene que leer ese alfabeto desde la primera frase. Mostrar el texto en alfabeto latino ayuda a
quien aprende, pero el TTS necesita el alfabeto original para pronunciar bien, y quien tiene el dispositivo en ese
idioma espera ver su idioma de origen en su alfabeto.

## Decisión

- Cada frase destino puede declarar un campo opcional `romanization`: la transliteración latina de su `target`. El campo
  no nombra ningún idioma (ADR-0003) y no cambia `schemaVersion`. Si está presente, no puede estar vacío.
- **Texto mostrado:** cuando el idioma es el destino, la app muestra `romanization` si existe y `target` si no. Lo
  decide el dominio, no cada feature.
- **Texto leído:** el TTS lee siempre `target`.
- **Texto de origen:** cuando el idioma es el de origen, se usa siempre `target`, nunca `romanization`.
- Un documento declara `romanization` en todas sus frases o en ninguna. En el catálogo empaquetado, el ruso (`ru-RU`) la
  declara en todas.
- La transliteración es contenido: se genera antes de empaquetar con un script determinista (`scripts/romanize_ru.py`)
  y la app nunca translitera. Para el ruso, la norma es BGN/PCGN simplificada sin diacríticos. Si se corrige un
  `target`, se vuelve a ejecutar el script.
- Añadir o regenerar la transliteración no cambia el sentido de la frase: no sube `revision` (ADR-0035).

Este ADR completa ADR-0003 y ADR-0023 y no sustituye a ninguno.

## Consecuencias

- Positivas:
  - Quien aprende ruso lee en alfabeto latino, y la voz y el origen siguen en cirílico.
  - Cualquier otro idioma con otro alfabeto puede usar el mismo campo sin código nuevo.
- Negativas:
  - Dos textos por frase que deben mantenerse sincronizados. Ningún test comprueba que la transliteración coincida con
    la del script.
  - `catalog.db` sube de versión por la columna nueva (recreación destructiva, ADR-0030).
- Descartadas:
  - Sustituir el cirílico por la transliteración en `target`: el TTS en ruso pronunciaría mal y el origen ruso se vería
    en alfabeto latino.
  - Transliterar en la app: lógica dependiente de un idioma concreto y sin posibilidad de correcciones a mano.
  - Un documento de transliteraciones aparte: duplicaría ids y contratos para un campo 1:1.
  - Mostrar a la vez el cirílico y la transliteración, o un ajuste para elegir: queda para un cambio posterior.
