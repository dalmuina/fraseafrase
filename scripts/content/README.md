# Herramienta de contenido

Crea y revisa las frases del catálogo fuera de la app, con la API de Claude (Message Batches). Python 3.12 con el SDK
`anthropic`; `check.py` y `apply.py` no lo necesitan. Todos los comandos se lanzan desde la raíz del repositorio e
imprimen solo resúmenes: las frases se quedan en los ficheros.

## Gasto

- `generate.py` y `review.py` muestran el coste estimado y **no envían nada sin `--max-cost <dólares>`**. Si la
  estimación supera el tope, terminan con error.
- La clave se lee solo de `FRASEAFRASE_REVIEW_API_KEY`. `ANTHROPIC_API_KEY` no se usa.
- Cada ejecución imprime el uso real de tokens y su coste.
- Si se corta (o se agota el saldo), relanza el mismo comando: recoge el lote abierto y envía solo lo que falta. El
  estado está en `work/` (fuera de git).

## Flujo de un paquete

```
# 1. Generar (sin --max-cost solo estima). Escribe work/business.jsonl
python scripts/content/generate.py scripts/content/briefs/business.json --max-cost 0.50

# 2. Comprobaciones locales, gratis (repetidas y forma). Detalle en work/check-report.jsonl
python scripts/content/check.py --rows scripts/content/work/business.jsonl

# 3. Validar. Deja los hallazgos en work/review-business/findings.jsonl
python scripts/content/review.py --rows scripts/content/work/business.jsonl --max-cost 1.00

# 4. Aplicar los errores (añade --improvements para aplicar también las mejoras)
python scripts/content/apply.py findings scripts/content/work/review-business/findings.jsonl --rows scripts/content/work/business.jsonl

# 5. Escribir los 7 documentos, solo cuando estén todas las frases del guion
python scripts/content/apply.py pack scripts/content/briefs/business.json --rows scripts/content/work/business.jsonl
```

Para regenerar una frase, borra su línea del fichero de filas y relanza el paso 1: ocupará el mismo número.

## Comandos

### `generate.py <guion>`

Pide solo las frases que faltan, hasta 20 por nivel y tema, en un lote por nivel. Modelo `claude-sonnet-5-5`.

| Opción | Efecto |
|---|---|
| `--max-cost` | Tope de gasto en dólares. Sin él no se envía nada. |
| `--rows` | Fichero de filas (por defecto `work/<paquete>.jsonl`). |
| `--level`, `--topic` | Limita a esos niveles o temas; se pueden repetir. Un piloto de 40 frases: `--level A1 --topic <t1> --topic <t2>`. |
| `--guide`, `--catalog`, `--run-dir` | Rutas alternativas de la guía de estilo, el catálogo y el estado. |

### `review.py`

Valida filas (`--rows`) o, sin esa opción, el catálogo. Modelo `claude-opus-5-5`, 20 frases por petición. Omite las
frases registradas en `reviewed.jsonl` cuyos textos no hayan cambiado; registra todas las revisadas, tengan o no
hallazgos, así que **los hallazgos solo quedan en el informe** (`work/review-<filas>/findings.jsonl`), que se va
completando sin perder los anteriores. Si borras una fila que tiene hallazgos, quítalos del informe antes de aplicarlo.

Cada hallazgo lleva la huella de los textos revisados. Si la frase cambió después (editada a mano, regenerada con el
mismo id o ya corregida), `apply.py` lo omite y lo cuenta como obsoleto. Por eso, para aplicar también las mejoras,
usa `--improvements` en la primera pasada. Si dos errores proponen textos distintos para lo mismo, avisa y la frase se
vuelve a validar.

`apply.py pack` no sobrescribe un paquete ya escrito: para escribirlo de nuevo, borra antes su carpeta.

| Opción | Efecto |
|---|---|
| `--max-cost` | Tope de gasto en dólares. Sin él no se envía nada. |
| `--rows` | Filas a validar. |
| `--calibrate [fichero]` | Calibración (por defecto `calibration.jsonl`). No lee ni modifica `reviewed.jsonl`. |
| `--effort` | `low`, `medium` (por defecto) o `high`. |
| `--report`, `--reviewed`, `--guide`, `--catalog`, `--run-dir` | Rutas alternativas. |

La calibración imprime la detección (hallazgo en la frase y el idioma esperados) y las falsas alarmas (frases correctas
con algún hallazgo `error`). Objetivo antes de gastar en grande: detección ≥ 85 % y falsas alarmas ≤ 15 %.

### `check.py`

`python scripts/content/check.py [--rows filas] [--catalog dir] [--report informe]`

### `apply.py`

`python scripts/content/apply.py findings <informe> [--rows filas] [--improvements]`

`python scripts/content/apply.py pack <guion> --rows filas`

No sube `revision`: solo vale mientras las frases no estén publicadas (ADR-0035).

## Ficheros

| Fichero | Formato |
|---|---|
| `style-guide.md` | Reglas de calidad. Es el prompt de sistema al generar y al validar. |
| `briefs/<paquete>.json` | `{"pack": "business", "block": "2000", "relatedTopics": ["..."], "levels": {"A1": {"<tema>": 20}}}` |
| Filas (`work/<paquete>.jsonl`) | `{"id", "level", "topic", "texts": {"es-ES": "...", ...}}` con los 7 idiomas. |
| `calibration.jsonl` | Filas como las anteriores; las que tienen un error añaden `"expected": {"locale": "pt-PT", "type": "brasileñismo"}`. El id no debe delatar si la frase es correcta. |
| Hallazgos | `{"id", "locale", "type", "severity": "error" o "mejora", "proposal", "reason", "fingerprint"}` |
| `reviewed.jsonl` | Versionado: id y huella de los 7 textos de cada frase revisada. |

## Tests

`python -m unittest discover -s scripts/content/tests`. Usan un cliente falso: nunca llaman a la API.
