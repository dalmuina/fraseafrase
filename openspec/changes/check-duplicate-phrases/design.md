# Design

## Context

Los contratos del catálogo son funciones puras de `CatalogContract` (`core/data/src/test/.../catalog/`), con casos
sintéticos en `CatalogContractTest` y su ejecución sobre los assets reales en `RealCatalogContractTest`. Ese test ya carga
dos árboles (`CatalogTree.load` para publicación y `CatalogTree.loadDebug` para depuración), y cada `CatalogTreeDocument`
expone `source`, `locale` y `phrases()`. El único texto de una frase es `target`: el texto de origen sale del documento del
idioma de origen (ADR-0022, ADR-0023). Por eso basta con comprobar `target` en los documentos de cada idioma.

Escaneo del 2026-12-03 con la normalización de la spec: 14 grupos repetidos en total. Hay 3 en la base
(`0000-a2-salud-002` = `0000-a1-cuerpo-005` en `en-GB`, `fr-FR` y `ru-RU`) y 11 del paquete `debug` contra la base
(`9000-a1-casa-001` en los 7 idiomas y `9000-a2-compras-001` en 4). Ninguno está en `travel`.

## Goals / Non-Goals

**Goals:**
- Una comprobación pura y reutilizable por cada paquete nuevo (2 a 10) sin tocar el test.
- Catálogos de publicación y de depuración sin violaciones.

**Non-Goals:**
- Comprobar en tiempo de ejecución o al sembrar: es un contrato de CI, como el resto.
- Casi duplicados y lista de excepciones (ver proposal, "Fuera de alcance").

## Decisions

**D1. Función pura en `CatalogContract`.** Se añade
`internal fun duplicateTextViolations(documents: List<CatalogTreeDocument>): List<DuplicateTextViolation>`. Agrupa por
`locale`; dentro de cada idioma agrupa las frases de todas las fuentes por texto normalizado y devuelve los grupos con dos
o más ids. Se añade `data class DuplicateTextViolation(val locale: String, val text: String, val ids: List<String>)`,
con los ids en orden de aparición en `documents`, para que el mensaje del fallo sea legible y estable. Como los bloques no
se comparten entre fuentes (ADR-0033), el id identifica la fuente y no hace falta incluirla en la violación.
Alternativa descartada: una comprobación por documento y otra entre fuentes. Serían dos funciones con la misma regla.

**D2. Normalización.** `internal fun normalizedText(text: String): String` en `CatalogContract`:
`Normalizer.normalize(text, NFC)`, `lowercase(Locale.ROOT)`, quitar `\p{P}` y sustituir `[\s\p{Z}]+` por un espacio, con
`trim()`. `\p{P}` cubre `¿`, `¡`, `«»`, apóstrofos tipográficos y guiones, y `\p{Z}` cubre el espacio duro (`U+00A0`) del
francés, que `\s` de Java no reconoce. No se quitan los diacríticos: "está" y "esta" son frases distintas. Usar
`Locale.ROOT` evita que el resultado dependa del idioma de la JVM. `java.text.Normalizer` es del JDK: no hace falta
ninguna librería nueva.

**D3. Ejecución sobre los dos árboles.** Un `@ParameterizedTest` con `@MethodSource("catalogTrees")` en
`RealCatalogContractTest`, igual que los demás contratos de árbol completo. El árbol de depuración contiene el de
publicación, pero se comprueban los dos para que una violación entre la base y `travel` se vea también con el nombre
"release".

**D4. Corrección del contenido.** Solo cambia `target`; ids, nivel y tema se mantienen (ADR-0013, ADR-0029). Ninguna de
estas frases está publicada.
- `0000-a2-salud-002` ("Tengo dolor de cabeza", con el sustantivo frente al verbo de `0000-a1-cuerpo-005`):
  `en-GB` "I've got a headache.", `fr-FR` "J'ai un mal de tête.", `ru-RU` "У меня головная боль.".
- `9000-a1-casa-001` y `9000-a2-compras-001` del paquete `debug`: se sustituyen en los 7 idiomas por frases equivalentes
  del mismo nivel y tema que no estén en la base. El texto concreto se elige en el grupo de contenido y se comprueba con el
  propio contrato.
Alternativa descartada: excluir el paquete `debug` del contrato. El requisito "El catálogo de depuración cumple el
contrato del catálogo" pide que cumpla los mismos contratos.

**Estrategia de test.** `CatalogContractTest`: un caso por escenario de los dos requisitos, con documentos sintéticos
(`CatalogTreeDocument` con JSON en línea, como `sampleDocument`). `RealCatalogContractTest`: el escenario "Los catálogos
empaquetados cumplen el contrato de textos únicos". No hacen falta fakes.

**Módulos.** Todo vive en `:core:data` (`src/test` y assets). No hay clases de producción ni dependencias nuevas, así que
se cumple ADR-0010.

## Risks / Trade-offs

- [Dos significados distintos pueden tener la misma traducción natural en un idioma (tú/usted, por ejemplo)] → La regla
  obliga a retraducir con un matiz distinto o a cambiar la frase de origen. Si un caso no tiene arreglo razonable, se
  propondrá una lista de excepciones en un cambio aparte.
- [Los paquetes 2 a 10 pueden chocar con la base o entre sí] → Es lo que se busca: el contrato falla al añadir cada
  paquete y el mensaje dice qué ids corregir.
- [Coste del test con unas 42.000 frases] → Una agrupación en memoria por idioma es lineal. No es un riesgo real.
