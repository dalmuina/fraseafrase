# Tasks

Los grupos 2–5 son contenido: los ejecuta la sesión principal, sin leer los assets enteros. Antes de cada ejecución de
pago (`--max-cost`) se enseña la estimación al usuario y se espera su permiso. Mezclan contenido y un test a propósito:
el contrato de `:core:data` obliga a commitear juntos los documentos y el registro.

## 1. Test de la tienda independiente del número de paquetes (`:app`)

- [x] 1.1 `StoreNavigationTest`: usar `store-pack-travel` (y su casilla y sus muestras) y reembolsar `travel` en
  `setUp`, con el KDoc actualizado (escenarios de `pack-store` que ya referencia). Verificar: la clase pasa en el
  emulador, filtrada por clase, y `./gradlew :app:check`

## 2. Paquete Negocios (`:core:data`)

- [x] 2.1 Generar `work/business.jsonl` con `generate.py briefs/business.json` con 500 frases y corregir lo que marque `check.py`.
  Verificar: `generate.py` sin `--max-cost` indica 0 pendientes
- [x] 2.2 Validar con `review.py` y aplicar los hallazgos (con `--improvements`) según "Validación con correcciones de `es-ES` aparte"
  (`design.md`). Verificar: `check.py` sin repeticiones nuevas y las 500 frases en `reviewed.jsonl`
- [x] 2.3 Test: renombrar el caso del registro de publicación a `… then it has the published packs in order`, citar en su
  comentario los escenarios "El registro de publicación contiene el paquete Viajes" y "… los cinco paquetes en orden", y
  añadir `business` a la lista esperada del registro en `RealCatalogContractTest` (escenario "El registro de
  publicación contiene los cinco paquetes en orden"). Verificar: falla porque falta `business`
- [x] 2.4 Escribir los documentos con `apply.py pack` y registrar el paquete: `packs.json` con sus 10 muestras,
  `blocks.txt` (`2000`), `topics.txt` y `pack_business_name` y `pack_business_description` en los 7 `strings.xml`. Verificar:
  `./gradlew :core:data:testDebugUnitTest --rerun` y `:core:data:check` en verde

## 3. Paquete Comunicación (`:core:data`)

- [x] 3.1 Generar `work/communication.jsonl` con `generate.py briefs/communication.json` con 500 frases y corregir lo que marque `check.py`.
  Verificar: `generate.py` sin `--max-cost` indica 0 pendientes
- [x] 3.2 Validar con `review.py` y aplicar los hallazgos (con `--improvements`) según "Validación con correcciones de `es-ES` aparte"
  (`design.md`). Verificar: `check.py` sin repeticiones nuevas y las 500 frases en `reviewed.jsonl`
- [x] 3.3 Test: añadir `communication` a la lista esperada del registro en `RealCatalogContractTest` (escenario "El registro de
  publicación contiene los cinco paquetes en orden"). Verificar: falla porque falta `communication`
- [x] 3.4 Escribir los documentos con `apply.py pack` y registrar el paquete: `packs.json` con sus 10 muestras,
  `blocks.txt` (`3000`), `topics.txt` y `pack_communication_name` y `pack_communication_description` en los 7 `strings.xml`. Verificar:
  `./gradlew :core:data:testDebugUnitTest --rerun` y `:core:data:check` en verde

## 4. Paquete Entretenimiento (`:core:data`)

- [ ] 4.1 Generar `work/entertainment.jsonl` con `generate.py briefs/entertainment.json` con 500 frases y corregir lo que marque `check.py`.
  Verificar: `generate.py` sin `--max-cost` indica 0 pendientes
- [ ] 4.2 Validar con `review.py` y aplicar los hallazgos (con `--improvements`) según "Validación con correcciones de `es-ES` aparte"
  (`design.md`). Verificar: `check.py` sin repeticiones nuevas y las 500 frases en `reviewed.jsonl`
- [ ] 4.3 Test: añadir `entertainment` a la lista esperada del registro en `RealCatalogContractTest` (escenario "El registro de
  publicación contiene los cinco paquetes en orden"). Verificar: falla porque falta `entertainment`
- [ ] 4.4 Escribir los documentos con `apply.py pack` y registrar el paquete: `packs.json` con sus 10 muestras,
  `blocks.txt` (`4000`), `topics.txt` y `pack_entertainment_name` y `pack_entertainment_description` en los 7 `strings.xml`. Verificar:
  `./gradlew :core:data:testDebugUnitTest --rerun` y `:core:data:check` en verde

## 5. Paquete Gastronomía (`:core:data`)

- [ ] 5.1 Generar `work/food.jsonl` con `generate.py briefs/food.json` partiendo de las 40 frases del piloto hasta 500 y corregir lo que marque `check.py`.
  Verificar: `generate.py` sin `--max-cost` indica 0 pendientes
- [ ] 5.2 Validar con `review.py` y aplicar los hallazgos (con `--improvements`) según "Validación con correcciones de `es-ES` aparte"
  (`design.md`). Verificar: `check.py` sin repeticiones nuevas y las 500 frases en `reviewed.jsonl`
- [ ] 5.3 Test: añadir `food` a la lista esperada del registro en `RealCatalogContractTest` (escenario "El registro de
  publicación contiene los cinco paquetes en orden"). Verificar: falla porque falta `food`
- [ ] 5.4 Escribir los documentos con `apply.py pack` y registrar el paquete: `packs.json` con sus 10 muestras,
  `blocks.txt` (`5000`), `topics.txt` y `pack_food_name` y `pack_food_description` en los 7 `strings.xml`. Verificar:
  `./gradlew :core:data:testDebugUnitTest --rerun` y `:core:data:check` en verde

## 6. Verificación final (sesión principal)

- [ ] 6.1 `./gradlew check -PwarningsAsErrors=true`, `./gradlew koverVerify` y
  `python -m unittest discover -s scripts/content/tests`
- [ ] 6.2 En el emulador, con instalación limpia: la tienda muestra los 5 paquetes con nombre, descripción y muestras, y
  se mide el primer arranque. Informar al usuario del tiempo
- [ ] 6.3 `docs/plan-mvp.md`: marcar los 4 paquetes como hechos en "MVP2"
