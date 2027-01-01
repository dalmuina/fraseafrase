# Proposal

## Why

Quien aprende ruso desde la app tiene que leer cirílico desde la primera frase, y eso añade una barrera de alfabeto
encima de la del idioma. El usuario decide (2026-12-10) mostrar el ruso en alfabeto latino, pero sin perder el
cirílico: el TTS en ruso lo necesita para pronunciar bien y quien tiene el dispositivo en ruso debe seguir viendo su
idioma de origen en su alfabeto (ADR-0023, ADR-0032).

## What Changes

- Cada frase destino del catálogo puede declarar un campo opcional `romanization`: la transliteración latina de su
  `target`. El campo es genérico (no menciona ningún idioma, ADR-0003) y no cambia `schemaVersion`.
- `target` sigue siendo la fuente de verdad: lo lee el TTS y es el texto de origen cuando ese idioma es el de origen.
- Cuando una frase tiene `romanization`, la práctica (traducción revelada) y las muestras de la tienda muestran la
  transliteración en lugar de `target`.
- Los tres documentos `ru-RU` (base, paquete `travel` y paquete de depuración) se rellenan con la transliteración
  BGN/PCGN simplificada, sin diacríticos, generada por un script determinista desde el cirílico.
- Tests de contrato: dentro de un documento, todas las frases declaran `romanization` o ninguna; la transliteración
  solo usa alfabeto latino; los documentos `ru-RU` empaquetados la declaran.
- `CatalogDatabase` sube de versión por la columna nueva (recreación destructiva, ADR-0030).
- ADR-0036 nuevo: transliteración opcional del texto destino (texto mostrado distinto del texto leído).

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

- `phrase-catalog`: campo opcional `romanization` en las frases destino, su validación, su llegada a las frases
  devueltas tras la siembra y los contratos de presencia y alfabeto.
- `practice-session`: la traducción revelada muestra la transliteración cuando la frase la tiene.
- `phrase-audio`: el audio reproduce siempre `target`, nunca la transliteración.
- `pack-store`: las muestras muestran la transliteración cuando la frase la tiene.

## ADR afectados

- **ADR-0036 (nuevo):** transliteración opcional del texto destino. Completa ADR-0003 y ADR-0023 sin sustituirlos.
- ADR-0003 (idiomas BCP-47, sin idiomas fijos en el dominio): se respeta, porque el campo es genérico.
- ADR-0023 / ADR-0032 (texto de origen desde el `target` del idioma de origen): sin cambios; el origen sigue siendo
  `target`, nunca la transliteración.
- ADR-0030: `catalog.db` sube de versión y exporta el esquema; mantiene la migración destructiva.
- ADR-0033 (paquetes) y ADR-0035 (revisión): sin cambios. Añadir la transliteración no cambia el sentido de la frase,
  así que no sube `revision` y el progreso se conserva.
- ADR-0018 (alcance del MVP): el ruso ya está en el catálogo; el cambio solo afecta a cómo se muestra su texto.

## Fuera de alcance

- Mostrar el cirílico y la transliteración a la vez, o un ajuste para elegir la escritura.
- Transliterar otros idiomas, o el texto de origen.
- Acentos de intensidad o pronunciación en la transliteración.
- Que el contrato compruebe que la transliteración coincide exactamente con la que genera el script.
- Revisar la calidad de las traducciones rusas (C3, `add-content-review-script`).

## Impact

- `:core:domain`: `CatalogPhrase`, `PracticeItem` y la construcción de muestras de `ObtainStoreCatalog`.
- `:core:data`: `CatalogJson`, `TargetPhrase`, `CatalogPhraseEntity` y mapeos, `CatalogDatabase` (v3 → v4, esquema
  exportado), contratos del catálogo.
- `:feature:session`: la tarjeta de traducción.
- Assets: `catalog/phrases-ru-RU.json` (1000 frases), `catalog/packs/travel/phrases-ru-RU.json` (500) y
  `debug/.../packs/debug/phrases-ru-RU.json` (25).
- Script de generación en `scripts/` (Python, fuera del build de la app). Sin librerías nuevas.
- `docs/adr/0036-*.md` y el índice `docs/adr/README.md`.
