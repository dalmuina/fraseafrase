# Design

## Context

- La carga de paquetes (`AssetPackDataSource`), la siembra por documento, la tienda, las compras y los indicadores ya
  funcionan con cualquier entrada del registro. Hoy solo los ejercita el paquete `debug` (bloque `9000`, `src/debug`).
- El contrato real del catálogo (`RealCatalogContractTest`) ya recorre todos los documentos de `src/main/assets` y
  `src/debug/assets`: formato de id, bloque y tema registrados, ids paralelos por fuente, idiomas iguales a los de la base,
  bloques por documento, muestras (2 por nivel, del propio bloque, presentes en todos los idiomas) y textos (`nameKey` y
  `descriptionKey` en los 7 `strings.xml`). Con el paquete nuevo, todos estos casos pasan salvo uno: el que exige un
  registro de publicación vacío.
- `:app` ya declara `res/raw/keep.xml` con `tools:keep="@string/pack_*"`, porque los textos se resuelven con
  `getIdentifier` y la build de publicación reduce recursos (`isShrinkResources = true`).

## Goals / Non-Goals

**Goals:**
- Publicar el paquete `travel` en la build de publicación, cubierto por el contrato existente.
- Sustituir el escenario del registro vacío por uno que fije el contenido del registro de publicación.

**Non-Goals:**
- Código de producción nuevo, migraciones (`catalog.db` es recreable y `practice.db` no cambia) o cambios de UI.
- Congelar ids (A11) y la prueba sobre un APK de publicación firmado (A10).

## Decisions

- **Contenido generado fuera del repositorio.** Las frases se escriben como filas `tema|pt|es|en|fr|de|it|ru`, 100 por
  nivel, y un script genera los 7 documentos numerando `nnn` por (bloque, nivel, tema). Así los documentos son paralelos
  por construcción. El script comprueba también que ninguna frase coincide con una de la base en el mismo idioma (texto
  normalizado), que no hay frases repetidas dentro del paquete y la puntuación de cada idioma (`¿` en es-ES, espacio
  antes de `? ! : ;` en fr-FR, el mismo signo final en los 7 idiomas). El script no entra en el repositorio: es una
  herramienta de un solo uso, y el test de contrato es la verificación que queda.
- **Reparto.** 5 temas de 20 frases por nivel. A1: viajes, hoteles, transporte, restaurante, turismo. A2: aeropuerto,
  hoteles, transporte, turismo, compras. B1: viajes, aeropuerto, hoteles, imprevistos, documentacion. B2: viajes,
  reclamaciones, imprevistos, turismo, transporte. C1: viajes, reclamaciones, turismo_sostenible, cultura, documentacion.
  Los temas que ya existen se reutilizan. Como el bloque es distinto, no hay colisión de ids con la base.
- **Primera persona.** Se evita la primera persona del singular en pasado cuando en ruso marcaría el género; se usa
  "nosotros". Es coherente con que la app no conoce el género del usuario.
- **Escenario nuevo: contenido exacto, no "no vacío".** El test compara el registro de publicación con un único paquete
  (`travel`, `["1000"]`, `pack_travel`). Un paquete que se añada o se quite por error hará fallar el test. El próximo
  paquete actualizará el escenario en su propio cambio.
- **Sin `keep.xml` en `:core:data`.** El de `:app` ya cubre `@string/pack_*`, y la reducción de recursos solo se aplica
  en `:app`. El duplicado que se creó al generar el contenido se elimina.

Estrategia de test: un único test unitario del escenario nuevo en `RealCatalogContractTest` (sustituye al del registro
vacío). El resto lo cubren los tests de contrato parametrizados que ya existen, que ahora reciben también los documentos
de `travel`. No hacen falta fakes.

## Risks / Trade-offs

- [Calidad lingüística sin revisión nativa] → Validación automática de forma, frases revisadas a mano por nivel y
  revisión nativa anotada antes de A11 (los ids aún no están congelados, así que los textos se pueden corregir).
- [Duplicados semánticos con la base que no son literales] → El script solo detecta coincidencias exactas tras
  normalizar. Se revisaron a mano los temas de viajes de la base para evitar frases casi iguales.
- [Recursos eliminados en la build de publicación] → Lo cubre el `keep.xml` de `:app`. La comprobación sobre el APK
  firmado queda en A10, como ya anotaba el plan.
