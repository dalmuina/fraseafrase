# Design

## Context

- Los guiones (`scripts/content/briefs/*.json`) y la herramienta ya existen. `food` tiene 40 frases A1 (`comida` y
  `bebidas`) del piloto, aceptadas por el usuario, en `scripts/content/work/food.jsonl` (fuera de git: no borrar).
- `RealCatalogContractTest` ya recorre todos los documentos empaquetados: formato de id, bloques, temas, ids paralelos,
  idiomas, muestras, textos únicos, transliteración y textos de la interfaz. También falla si hay una carpeta de paquete
  sin registrar, así que los documentos y el registro de un paquete van en el mismo commit.
- `apply.py pack` escribe los 7 documentos, pero no toca `packs.json`, `blocks.txt`, `topics.txt` ni los textos.
- La tienda usa `LazyColumn` y `StoreNavigationTest` busca `store-pack-debug`, el último paquete de la lista.

## Goals / Non-Goals

**Goals:** cada paquete se puede cerrar, commitear y revisar por separado, sin pagar dos veces por una frase.

**Non-Goals:** cambiar `scripts/content/`, añadir un contrato sobre el número de frases (un paquete puede crecer,
ADR-0033) u optimizar la siembra.

## Decisions

- **Un grupo por paquete, en orden de bloque.** `business`, `communication`, `entertainment` y `food`. `generate.py` y
  `check.py` comparan con el catálogo ya escrito, así que escribir cada paquete antes de generar el siguiente evita
  repeticiones entre paquetes. Generar los cuatro a la vez sería más rápido, pero perdería esa comparación.
- **El test del registro crece con cada paquete.** El caso actual pasa a comparar la lista completa (id, bloques,
  `productId`). En cada grupo se añade primero la entrada esperada, se comprueba que falla y después se registra el
  paquete. Así cada commit queda en verde, y con el último se cumple el escenario de los cinco.
- **Todo en la sesión principal.** Los grupos 2–5 son contenido; el test de registro es una línea por grupo.
- **Validación con correcciones de `es-ES` aparte.** En la tarea B, Opus cambió `es-ES` sin actualizar las traducciones.
  Regla: si una frase tiene un `error` en `es-ES`, se quitan del informe todos sus hallazgos, se borra su fila y se
  regenera; las `mejora` en `es-ES` se descartan. El resto (errores y mejoras) se aplica en una sola pasada, con
  `apply.py findings … --improvements`: las mejoras quedan obsoletas si se aplican antes los errores. Después se
  vuelven a validar solo las frases regeneradas. Como mucho dos pasadas por paquete; lo que quede se lista al usuario.
- **Muestras.** La primera frase (`-001`) del primer y del segundo tema del guion en cada nivel, en orden de nivel.
- **Textos de la interfaz.** Claves `pack_<id>_name` y `pack_<id>_description`, que ya cubre el `keep.xml` de `:app`:

  | Paquete | Nombre (es) | Descripción (es) |
  |---|---|---|
  | `business` | Negocios | Frases para el trabajo: oficina, reuniones, entrevistas, clientes y negociaciones. |
  | `communication` | Comunicación | Frases para relacionarte: saludos, mensajes, invitaciones, opiniones y malentendidos. |
  | `entertainment` | Entretenimiento | Frases para tu tiempo libre: cine, música, deportes, videojuegos y fiestas. |
  | `food` | Gastronomía | Frases para comer y cocinar: restaurantes, bares, mercados, recetas y alergias. |

  En los demás idiomas, los nombres son: en Business / Communication / Entertainment / Food; pt Negócios / Comunicação /
  Entretenimento / Gastronomia; fr Affaires / Communication / Divertissement / Gastronomie; de Beruf / Kommunikation /
  Unterhaltung / Essen und Trinken; it Lavoro / Comunicazione / Intrattenimento / Gastronomia; ru Бизнес / Общение /
  Развлечения / Еда. La descripción traduce la española.
- **`StoreNavigationTest` usa `travel`.** Es el primero de la lista y siempre está visible. Antes de cada test se
  reembolsa `travel` en lugar de `debug`. Se hace antes de añadir paquetes, para que no se rompa a mitad del cambio.

**Estrategia de test:** `RealCatalogContractTest` (unitario) para el escenario nuevo y los contratos que ya existen;
`StoreNavigationTest` (instrumentado) para la navegación. Sin fakes nuevos.

## Risks / Trade-offs

- [Gasto] → La herramienta no envía nada sin `--max-cost`; se enseña la estimación y se pide permiso en cada ejecución
  de pago. Generar un paquete se estima en 0,87 $. La validación se estima al tener las frases.
- [Saldo agotado o corte] → Se relanza el mismo comando; el estado está en `work/`.
- [Assets que Gradle no detecta como entrada] → `:core:data:testDebugUnitTest --rerun` al verificar cada paquete.
- [Arranque más lento] → El catálogo pasa de 10.500 a 24.500 filas y la primera siembra tardará más. Se mide en la
  verificación final y se informa al usuario; optimizarlo sería otro cambio.
- [Calidad sin revisión nativa] → Validación con Opus; la muestra nativa es C4. Los ids no están congelados.
