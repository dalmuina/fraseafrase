# Tasks

Tests: `python -m unittest discover -s scripts/content/tests`. Escenarios: `specs/content-pipeline/spec.md`.

## 1. Lógica local (`scripts/content/`)

- [x] 1.1 Tests de las comprobaciones: repetida, casi repetida, frases distintas, signo de apertura, longitud por nivel,
  puntuación francesa, signo final y cirílico ("Detección local de repeticiones", "Comprobación local de forma").
  Verificar que fallan
- [x] 1.2 `catalog.py`, `checks.py` y `check.py` hasta que pasen; `check.py` sobre el catálogo actual termina e imprime
  un resumen
- [x] 1.3 Tests de aplicación y escritura: corrección en ruso, id inexistente, corrección de una fila aún no escrita,
  paquete incompleto, paquete completo con
  ids correctos, memoria de lo revisado ("Aplicación de correcciones", "Un paquete se escribe completo", "Memoria de lo
  revisado"). Verificar que fallan
- [x] 1.4 `apply.py` y el registro `reviewed.jsonl` hasta que pasen, reutilizando `scripts/romanize_ru.py`

## 2. API (`scripts/content/`)

- [x] 2.1 Tests con cliente falso: sin tope, tope insuficiente, falta la clave, corte con lote abierto y saldo agotado a
  mitad ("Ningún gasto sin autorización", "Reanudación sin pagar dos veces"). Verificar que fallan
- [x] 2.2 `batches.py` hasta que pasen (consultar antes la documentación vigente del SDK para lotes y salida
  estructurada)
- [x] 2.3 Tests de generación y validación: respuesta completa, falta un idioma, falta una frase de un tema (con
  asignación de id), frase con error, frase correcta, informe de calibración (sin tocar `reviewed.jsonl`). Verificar que
  fallan
- [x] 2.4 `generate.py` y `review.py` (con `--calibrate`) hasta que pasen
- [x] 2.5 `.gitignore` excluye `scripts/content/work/` y `__pycache__/`, y `scripts/content/README.md` documenta los comandos; verificar
  que `python scripts/content/generate.py --help` coincide

## 3. Contenido de la herramienta (sin TDD)

- [x] 3.1 `style-guide.md` con las reglas de calidad de `design.md` y de la fase 1 del plan: contexto real, literalidad
  respecto a `es-ES` sin perder naturalidad, mismo tiempo, persona, modalidad y registro, `pt-PT` europeo, género en
  ruso y puntuación
- [x] 3.2 `briefs/{business,communication,entertainment,food}.json`: bloque, 100 frases por nivel A1–C1 en 5 temas de 20
  y temas relacionados del catálogo; verificar con un test que cada guion suma 500, que cada tema cumple
  `^[a-z]+(_[a-z]+)*$` (ADR-0029) y que los bloques son 2000, 3000, 4000 y 5000 sin repetirse
- [x] 3.3 `calibration.jsonl` con al menos 40 filas: 20 o más con error y 15 o más correctas; verificar los mínimos con
  un test

## 4. Verificación final (sesión principal)

- [x] 4.1 Tests de Python en verde, `./gradlew check` y `./gradlew koverVerify`
- [x] 4.2 **Con permiso del usuario (gasto):** calibración; detección ≥ 85 % y falsas alarmas ≤ 15 %. Anotar aquí el
  resultado y el coste real
  - 2026-12-11: detección 26/26 (100 %), falsas alarmas 0/20 (0 %). 3 peticiones, 18 218 tokens de entrada y 4 359 de
    salida, 0,08 $ (estimado 0,20 $)
- [x] 4.3 **Con permiso del usuario (gasto):** piloto de 40 frases (2 peticiones), `check.py`, validación y revisión del
  usuario en `es-ES`. Anotar el coste real y la estimación corregida de la fase 1
  - 2026-12-11: 40 frases generadas, `check.py` sin fallos, 6 hallazgos (todos "mejora", ningún error). Coste real
    0,09 $ (generar 0,035 $, validar 0,052 $). Fase 1 corregida: unos 6–7 $ (antes 9–12 $). Revisado por el usuario:
    frases aceptadas y las 6 mejoras aplicadas (las traducciones de comida-009 y 016 se rehicieron a mano)
- [x] 4.4 `docs/plan-mvp.md`: fila C3 con el alcance real y la 1.0.0 con 5 paquetes
