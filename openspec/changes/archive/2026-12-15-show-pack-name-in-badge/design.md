# Design

## Context

Ver proposal.md para el motivo. Estado actual:

- `ObtainPracticeSession` (`:core:domain`) une la tanda con el catálogo y crea cada `PracticeItem`, que ya lleva
  `catalogSource` (`PhraseSource.Base` o `PhraseSource.Pack(id)`). Su único uso en producción es decidir si la tarjeta
  pinta `DsPackBadge`.
- El puerto `PackRepository` ya da los paquetes con el nombre resuelto en el idioma de la interfaz. Tiene una sola
  fuente, `AssetPackDataSource` (`:core:data`), ya enlazada en `:app`; si falta el texto, usa el id como nombre.
  `ObtainSourceFilter` ya lo usa para Ajustes.
- `PracticeSessionViewModel` sobrevive al cambio de idioma del dispositivo. Al volver a componerse la pantalla,
  `Resume` relee la sesión, pero solo sustituye el estado si cambia algún `LoadedItem` (id, texto de origen, destino).

## Goals / Non-Goals

**Goals:** que el nombre llegue a la tarjeta por el flujo que ya existe, sin puertos, módulos ni textos nuevos.

**Non-Goals:** guardar en caché el registro de paquetes o cambiar cómo se resuelven sus nombres.

## Decisions

### D1. El nombre lo resuelve `ObtainPracticeSession`

`ObtainPracticeSession` recibe también `PackRepository` y rellena `PracticeItem.packName: String?`: `null` en la base, el
nombre del registro en un paquete y, si el paquete no está en el registro, su id (mismo criterio que
`AssetPackDataSource`). Hilt ya sabe construirlo: `:app` no cambia.

Alternativas descartadas:
- Resolverlo en el ViewModel con otro caso de uso: duplica la unión por id y obliga a hacerlo en `reload()` y en
  `revertLast()`.
- Un `when` de id a recurso en la feature: habría que tocarla con cada paquete nuevo y duplicaría los textos.
- Guardar el nombre en Room: fijaría el idioma y exigiría una migración.

### D2. `packName` sustituye a `catalogSource` en `PracticeItem`

`packName != null` ya dice si la frase es de paquete. Mantener los dos campos permitiría estados contradictorios y dejaría
`catalogSource` sin uso. `CatalogPhrase.catalogSource` no cambia. Se retira al final del grupo 2, cuando la tarjeta ya no
lo lee.

### D3. `DsPackBadge(name: String, modifier: Modifier = Modifier)`

El design system recibe un `String`, sin tipos del dominio. `PhraseTag` (privado) pasa a recibir el texto ya resuelto y
una descripción opcional del icono. `ds_pack_badge` ("Paquete", ya en los siete idiomas) deja de ser el texto visible y
pasa a ser la descripción del icono. El icono de "Nueva" sigue sin descripción, porque su texto ya lo dice todo.

La cabecera es un `FlowRow`: un nombre largo ("Essen und Trinken") baja a la línea siguiente. No se trunca.

### D4. El nombre entra en `LoadedItem`

`LoadedItem` añade `packName`. Así, si cambia el idioma de la interfaz sin cambiar el texto de origen (por ejemplo, por
el respaldo de origen), `Resume` detecta la diferencia y actualiza la marca. Como con cualquier otro cambio de la tanda
cargada, la frase vuelve a mostrarse sin revelar.

### D5. Tests

| Qué | Dónde | Tipo |
|---|---|---|
| Nombre, base y paquete sin registrar | `ObtainPracticeSessionTest` | unitario, `FakePackRepository` |
| Cambio de marca entre frases y cambio de idioma | `PracticeSessionIndicatorsTest` | unitario, `FakePackRepository` en `SessionEnvironment` |
| Texto, icono y descripción accesible | `DsPhraseTagTest` | instrumentado |
| Marca en la tarjeta | `PracticeSessionIndicatorsScreenTest` | instrumentado |
| "Travel" con la interfaz en inglés | `InterfaceLocaleInstrumentedTest` (`:app`) | instrumentado, `AssetPackDataSource` real con contexto `en-US` |

El último caracteriza un comportamiento que ya existe en `AssetPackDataSource`: nace en verde, así que se comprueba
que falla con un idioma distinto (mutación) y se anota en `tasks.md`.

## Risks / Trade-offs

- [Cada lectura de la sesión lee también el registro de paquetes] → Es un asset pequeño y se lee en el dispatcher de IO;
  esa misma lectura ya carga el catálogo completo del idioma.
- [El cambio de constructor y el de `DsPackBadge` rompen la compilación de otros módulos] → Cada grupo incluye los
  ajustes mínimos para que el `check` global del commit pase.
