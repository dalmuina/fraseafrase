# Proposal

## Why

La 1.0.0 sale con la base y 10 paquetes, unas 6.000 frases por idioma. Dos frases con el mismo texto en un idioma son
la misma tarjeta para el usuario, pero cuentan como dos: ocupan sitio en la tanda, se certifican por separado y, si una es
de pago, el usuario paga por algo que ya tiene. Hoy nada lo impide. Al revisar los assets sin normalizar ya aparecen
duplicados en la base (`0000-a2-salud-002` y `0000-a1-cuerpo-005` en `en-GB`, `fr-FR` y `ru-RU`). Este cambio es C1
del plan ("Calidad del contenido") y sustituye al A5 descartado. Debe estar antes de los paquetes 2 a 10 y de A11.

## What Changes

- Nuevo test de contrato sobre los catálogos empaquetados, el de publicación y el de depuración. En cada idioma, ningún
  texto normalizado se repite: ni dentro de un documento, ni entre la base y un paquete, ni entre dos paquetes. La
  normalización compara sin distinguir mayúsculas, sin signos de puntuación y con los espacios agrupados. El test falla
  e indica el idioma, el texto normalizado y los ids implicados.
- Corrección del contenido que hoy incumple el contrato, en un escaneo hecho el 2026-12-03:
  - Base: `0000-a2-salud-002` ("Tengo dolor de cabeza") tiene el mismo texto que `0000-a1-cuerpo-005` ("Me duele la
    cabeza") en `en-GB`, `fr-FR` y `ru-RU`. Se retraduce `0000-a2-salud-002` en esos tres idiomas con la construcción
    nominal ("I've got a headache.", "J'ai un mal de tête.", "У меня головная боль.").
  - Paquete `debug` (solo en depuración): `9000-a1-casa-001` copia el texto de `0000-a1-casa-001` en los 7 idiomas, y
    `9000-a2-compras-001` copia el de `0000-a2-compras-002` en `en-GB`, `es-ES`, `it-IT` y `pt-PT`. Se cambia el texto de
    las dos frases del paquete `debug` en los 7 idiomas.
  - Viajes (`travel`): sin duplicados con esta normalización. No se cambia.
- Ningún id cambia, se añade ni se retira: solo cambia el texto de frases ya existentes, todas sin publicar (los
  `released-ids` solo contienen `0000-a1-saludos-001` y `0000-a1-comida-001` en `pt-PT`).

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

- `phrase-catalog`: se añaden los requisitos "Textos únicos por idioma en el catálogo empaquetado" y "Normalización del
  texto en el contrato de textos únicos" (ADDED). No se modifica ningún requisito existente.

## Impact

- `:core:data`, solo en código de test y assets: nueva comprobación en `CatalogContract` (test), sus casos en
  `CatalogContractTest` y su ejecución sobre los dos árboles en `RealCatalogContractTest`. También cambian los textos de
  los documentos de la base (`en-GB`, `fr-FR`, `ru-RU`) y del paquete `debug` (`src/debug/assets`, 7 idiomas).
- Sin código de producción, sin librerías nuevas y sin migraciones: la carga y la siembra no cambian. La comprobación es
  de CI, no de tiempo de ejecución.
- ADR: ADR-0013 y ADR-0029 (no cambia ningún id) y ADR-0033 (fuentes y paquetes; la comprobación abarca todas las fuentes
  de un idioma). Los respeta todos y no hace falta un ADR nuevo. Entra en el alcance del MVP (ADR-0018 con los paquetes
  de la replanificación de `docs/plan-mvp.md`).

## Fuera de alcance

- Casi duplicados (paráfrasis, sinónimos, diferencias de una palabra): son de C3, el script de revisión con la API de
  Claude.
- Duplicados del texto entre idiomas distintos (por ejemplo, la misma cadena en `es-ES` e `it-IT`): no es un error.
- Una lista de excepciones permitidas: no hay ninguna necesaria hoy. Si aparece un caso legítimo, será un cambio aparte.
- Retirar frases: es C2.
- Revisión lingüística de las retraducciones: entra en C3 y C4.
