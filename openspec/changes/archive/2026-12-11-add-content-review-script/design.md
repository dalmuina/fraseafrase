# Design

## Context

- El catálogo son documentos JSON por idioma (`core/data/src/main/assets/catalog/`), con ids paralelos. El contrato
  (`CatalogContract.kt`) ya comprueba ids, paralelismo, duplicados exactos, muestras y transliteración.
- `scripts/romanize_ru.py` genera `romanization` y conserva el formato del fichero.
- El paquete Viajes se generó con un script desechable. Este cambio lo sustituye por una herramienta versionada.
- Hay SDK `anthropic` 2.20.0 en Python 3.12 y un saldo de 20 $ sin recarga automática.

## Goals / Non-Goals

**Goals:** gastar lo mínimo, no repetir trabajo pagado y que las frases no pasen por la conversación de Claude Code
(los comandos imprimen solo resúmenes).

**Non-Goals:** integrarlo en Gradle o CI; interfaz; sustituir al test de contrato.

## Decisions

### Estructura

```
scripts/content/
  catalog.py     lectura y escritura de documentos, normalización, huellas
  checks.py      comprobaciones locales (puras)
  batches.py     estimación, tope de gasto, envío y reanudación
  generate.py    CLI: guion → filas
  check.py       CLI: comprobaciones sobre filas o catálogo
  review.py      CLI: filas o catálogo → hallazgos; --calibrate
  apply.py       CLI: hallazgos → filas o catálogo; filas completas → documentos de un paquete
  style-guide.md briefs/<pack>.json calibration.jsonl reviewed.jsonl
  tests/         unittest
  work/          estado, resultados e informes (fuera de git)
```

Todo en `scripts/`, fuera de los módulos Gradle, así que ADR-0010 no se ve afectado.

### Modelos y coste

- Generación con `claude-sonnet-5-5`, validación con `claude-opus-5-5` (decisión del usuario), siempre por Message
  Batches (50 % de descuento), con salida estructurada (`output_config.format`) y `effort` explícito (`low` para
  generar, `medium` para validar; la calibración puede cambiarlo).
- La guía de estilo es el prompt de sistema compartido, la misma para generar y validar: así el validador mide contra
  las reglas que recibió el generador.
- Precios por millón en una constante: Sonnet 2/10 $, Opus 4/20 $, la mitad en lote. La estimación usa caracteres/3
  para la entrada y un tamaño medio de salida por frase, más un margen por los tokens de razonamiento, que se facturan
  como salida (importa sobre todo al validar, que devuelve poco texto). Cada petición fija `max_tokens`. Tras el piloto
  la estimación se ajusta con el `usage` real, que cada ejecución imprime.
- El tope es un argumento (`--max-cost 0.50`) y no una pregunta interactiva: funciona igual lanzado por Claude Code.
- Alternativa descartada: generar desde la sesión de Claude Code. Gasta cuota Pro y mete miles de frases en contexto.

### Unidades de trabajo

- Generación: una petición por (paquete, nivel, tema) con las filas que le falten, hasta 20. Un lote por paquete y
  nivel (hasta 100 frases).
- Validación: una petición por cada 20 frases, un lote por cada 100.
- Una petición recibe solo las frases `es-ES` existentes de los temas relacionados que lista el guion, para no
  repetirlas sin enviar el catálogo entero.

### Reanudación

`work/<ejecución>/state.json` guarda el id del lote abierto; `results.jsonl`, un resultado por `custom_id`. El
`custom_id` incluye la huella de la petición. Al arrancar: recoger el lote abierto, calcular lo que falta y enviar solo
eso.

- Generación: lo que falta se calcula a partir de las filas aceptadas, no de la huella; así un cambio en la guía o en las
  frases relacionadas no vuelve a pedir lo ya generado. La huella solo sirve para recoger resultados de la misma
  petición.
- Validación: lo que falta lo da el registro de lo revisado.
- Una respuesta cortada (`stop_reason` `max_tokens` o `refusal`) o con JSON no válido no es un resultado correcto.

### Filas intermedias

JSONL con `id`, `level`, `topic` y `texts` (7 idiomas). El id definitivo `<bloque>-<nivel>-<tema>-<nnn>` se asigna al
aceptar la fila, con el número libre más bajo de su (bloque, nivel, tema): así la fila se puede validar y corregir antes
de escribir el paquete, y una fila eliminada y regenerada ocupa el mismo número sin desplazar a las demás. El documento
del paquete usa esos ids. Las filas del piloto usan el mismo formato.

### Normalización y similitud

La normalización es la misma que `CatalogContract.normalizedText`: NFC, minúsculas, sin puntuación Unicode (con
`unicodedata`, porque `re` no admite `\p{P}`) y espacios simples, incluido el de no separación; las tildes se
conservan. La similitud es `difflib.SequenceMatcher.ratio()` sobre el texto normalizado.

### Aplicación

`apply.py` no toca `revision`. Eso solo es válido mientras las frases no estén publicadas; después, cambiar una frase por
otra (por ejemplo, por un hallazgo "casi repetida") exige subir `revision` (ADR-0035).

### Calibración

`calibration.jsonl` lleva filas con el error esperado (idioma y tipo): cambio de tiempo o persona, cambio de modal,
brasileñismo, calco literal, registro tú/usted incoherente, género en ruso. Objetivo antes de gastar en grande:
detectar al menos el 85 % y marcar como mucho el 15 % de las correctas. Si no llega, se ajusta la guía y se repite.

### Tests

`unittest` de la biblioteca estándar, sin dependencias nuevas: `python -m unittest discover -s scripts/content/tests`.
La API se sustituye por un cliente falso que simula lotes, fallos y cortes. Ningún test hace llamadas reales.

## Risks / Trade-offs

- [Corte justo entre crear el lote y guardar su id] → Ventana de milisegundos; como mucho se repite un lote de 100.
- [La similitud de caracteres no detecta paráfrasis] → La validación de Opus tiene el tipo "casi repetida" y recibe las
  frases del mismo tema.
- [La validación la hace un modelo de la misma familia] → La muestra nativa (C4) sigue pendiente.
- [Los tests de Python no corren en CI] → Es una herramienta de desarrollo; el contenido que produce sí lo verifica el
  test de contrato en CI.
