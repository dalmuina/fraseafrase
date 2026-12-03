# Tasks

## 1. Contenido del paquete Viajes (`:core:data`, sin TDD)

Nota: el contenido se generó antes de este cambio, cuando B7 se trataba como contenido puro, y está en el árbol de
trabajo sin commitear. Estas tareas lo verifican y lo ajustan; no hace falta leer los assets enteros.

- [ ] 1.1 Documentos `core/data/src/main/assets/catalog/packs/travel/phrases-{pt-PT,es-ES,en-GB,fr-FR,de-DE,it-IT,ru-RU}.json`:
  500 frases, 100 por nivel, ids paralelos en el bloque `1000` (escenarios de los requisitos "Formato de los ids",
  "Un documento de cada paquete por cada idioma de la base" y "Cada documento contiene solo bloques de su fuente")
- [ ] 1.2 `packs.json` con el paquete `travel` y 10 muestras; `blocks.txt` con `1000`; `topics.txt` con `turismo`,
  `imprevistos`, `documentacion` y `reclamaciones` (requisitos "Contrato del registro de paquetes" y "Contrato de las
  muestras del registro")
- [ ] 1.3 `pack_travel_name` y `pack_travel_description` en `core/data/src/main/res/values{,-es,-pt,-fr,-de,-it,-ru}/strings.xml`
  (requisito "Contrato de los textos de cada paquete")
- [ ] 1.4 Borrar el fichero sin commitear `core/data/src/main/res/raw/keep.xml` (no hace falta `git rm`): el de `:app`
  ya cubre `@string/pack_*`

## 2. Escenario del registro de publicación (`:core:data`)

- [ ] 2.1 Test: sustituir en `RealCatalogContractTest` el caso `given the packaged registry when reading it then it is empty`
  por `given the release registry when reading it then it only has the travel pack` (escenario "El registro de
  publicación contiene el paquete Viajes", `specs/phrase-catalog/spec.md`). Comprobar que el caso nuevo falla con
  `packs.json` = `[]` (revertido de forma temporal) y pasa con el registro del grupo 1
- [ ] 2.2 `./gradlew :core:data:check` en verde

## 3. Verificación final (sesión principal)

- [ ] 3.1 `./gradlew check -PwarningsAsErrors=true` y `./gradlew koverVerify`
- [ ] 3.2 Anotar en `docs/plan-mvp.md`, en la fila de A11, la revisión lingüística nativa del paquete Viajes como paso
  previo a congelar sus ids
