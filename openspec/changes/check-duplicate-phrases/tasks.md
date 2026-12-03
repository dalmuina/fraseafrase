# Tasks

Todo el cambio vive en `:core:data` (`src/test` y assets). Escenarios: `specs/phrase-catalog/spec.md`.

## 1. Contrato de textos únicos (`:core:data`, test)

Ficheros: `core/data/src/test/kotlin/com/dalmuina/fraseafrase/core/data/catalog/CatalogContract.kt` /
`CatalogContractTest.kt`. Design: D1 y D2.

- [x] 1.1 Test rojo en `CatalogContractTest` para "Textos distintos cumplen el contrato", "Un texto repetido dentro de un
  documento incumple el contrato", "Un texto repetido entre la base y un paquete incumple el contrato" y "Un texto
  repetido entre dos paquetes incumple el contrato". Debe fallar porque no existen `duplicateTextViolations` ni
  `DuplicateTextViolation`.
- [x] 1.2 Implementar `DuplicateTextViolation` y `CatalogContract.duplicateTextViolations` (D1), agrupando por idioma y por
  texto, con los ids en orden de aparición. Verificar: los tests de 1.1 en verde.
- [x] 1.3 Test rojo para "El mismo texto en dos idiomas no incumple el contrato", "Mayúsculas, puntuación y espacios no
  distinguen dos textos" y "Las letras acentuadas sí distinguen dos textos". Incluir un caso con espacio duro (`U+00A0`).
  Deben fallar los de mayúsculas, puntuación y espacio duro, porque aún se compara el texto sin normalizar.
- [x] 1.4 Implementar `normalizedText` (D2) y usarlo en `duplicateTextViolations`. Verificar: los tests de 1.1 y 1.3 en
  verde y `./gradlew :core:data:check -q --console=plain` en verde.

## 2. Corrección del contenido (contenido, sin TDD)

Sin `tdd-implementer`. No se leen los assets enteros: se editan con Python, buscando por id. Design: D4.

- [x] 2.1 Cambiar `target` de `0000-a2-salud-002` en `phrases-en-GB.json` ("I've got a headache."), `phrases-fr-FR.json`
  ("J'ai un mal de tête.") y `phrases-ru-RU.json` ("У меня головная боль.") de `core/data/src/main/assets/catalog/`.
  Verificar: el resto del documento no cambia (diff de una línea por fichero).
- [x] 2.2 Cambiar `target` de `9000-a1-casa-001` y `9000-a2-compras-001` en los 7 documentos de
  `core/data/src/debug/assets/catalog/packs/debug/` por frases equivalentes, del mismo nivel y tema, que no estén en la base.
  Verificar: diff de dos líneas por fichero, ids sin cambios.

## 3. Contrato sobre los catálogos empaquetados (`:core:data`, test)

Fichero: `core/data/src/test/kotlin/com/dalmuina/fraseafrase/core/data/catalog/RealCatalogContractTest.kt`. Design: D3.

- [x] 3.1 Añadir el test parametrizado con `catalogTrees` para "Los catálogos empaquetados cumplen el contrato de textos
  únicos". Verificar que está en verde con los assets del grupo 2 y que, al revertir a mano el cambio de 2.1 en `en-GB`,
  falla e indica `en-GB`, el texto normalizado de `0000-a1-cuerpo-005` ("i have a headache"), `0000-a1-cuerpo-005` y
  `0000-a2-salud-002` (deshacer la reversión después). Sin rojo previo: el contenido del grupo 2 ya cumple el contrato, así
  que la evidencia de mutación, anotada aquí, es la única prueba del escenario.
  Evidencia (mutación, `RealCatalogContractTest --rerun`): con `target` de `0000-a2-salud-002` en `en-GB` revertido a
  "I have a headache.", fallan los 2 casos nuevos (`release` y `debug`) de 150 tests con
  `DuplicateTextViolation(locale=en-GB, text=i have a headache, ids=[0000-a2-salud-002, 0000-a1-cuerpo-005])`.
  Reversión deshecha; el asset queda sin cambios.

## 4. Verificación final (sesión principal)

- [ ] 4.1 `./gradlew check -PwarningsAsErrors=true -q --console=plain` en verde.
- [ ] 4.2 `./gradlew koverVerify -q --console=plain` en verde.

## Workflow follow-up

- Actualizar la fila C1 de `docs/plan-mvp.md` como hecha en el commit de archive.
- `/opsx:archive` en la rama `1.0.0/check-duplicate-phrases` antes de la PR.
