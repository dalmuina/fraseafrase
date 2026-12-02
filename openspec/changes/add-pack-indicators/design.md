# Design: add-pack-indicators

## Context

Ver `proposal.md` (Why). Estado de partida:

- `CatalogPhrase.catalogSource: PhraseSource` (`Base` | `Pack(id)`) ya existe (ADR-0033).
- `PhraseProgress.answerHistory: AnswerHistory?` ya existe y se persiste (ADR-0027): es `null` mientras la frase no se
  ha autoevaluado nunca y `PhraseProgress.record` lo rellena en cualquier autoevaluación, acierto o fallo, también en
  el repaso adelantado.
- `PracticeBatch.revertLastAnswer` restaura el `PhraseProgress` completo anterior, con su `answerHistory`; revertir la
  primera autoevaluación deja `answerHistory = null` otra vez.
- `ObtainPracticeSession` une cada entrada de la tanda con su `CatalogPhrase` y construye `PracticeItem`. La pantalla
  recarga la sesión tras cada respuesta (`PracticeSessionViewModel.reload`), así que los campos nuevos se refrescan sin
  tocar el ViewModel.
- `PhraseCard` (`:feature:session`, `PracticeSessionPhraseCard.kt`) pinta en `PhraseCardHeader`:
  `[CefrLevelPill] [BadgeChangeIndicator | DsLevelBadge] ... [ListenButton]`.
- `BadgeChange` solo se crea cuando el nivel cambia (`badgeChangeFor(levelBefore, levelAfter)`). Una frase nueva tiene
  nivel 0 y racha 0: un acierto la deja en racha 1 y un fallo no baja de nivel 0, así que su primera autoevaluación
  nunca produce `BadgeChange`. El escenario "La primera autoevaluación no muestra transición de insignia" se cumple con
  el código actual y solo necesita un test que lo fije.

## Goals / Non-Goals

**Goals:**
- Exponer "nueva" y "de paquete" en `PracticeItem` sin tocar persistencia ni puertos.
- Dos componentes `Ds` sin tipos del dominio, con icono, texto y color.

**Non-Goals:**
- Cambiar `BadgeChange`, `DsLevelBadgeChange` ni el flujo de respuesta del ViewModel.
- Exponer el `PackId` a la UI: la feature solo necesita saber si la frase es de paquete.

## Decisions

### D1. `PracticeItem` gana `catalogSource` e `isNew` (`:core:domain`)

```kotlin
data class PracticeItem(
    ...,
    val level: Level,
    val catalogSource: PhraseSource = PhraseSource.Base,
    val isNew: Boolean = false,
)
```

`ObtainPracticeSession.items` rellena `catalogSource = phrase.catalogSource` e `isNew = entry.answerHistory == null`.
Los valores por defecto mantienen compilando los usos actuales (previews y fixtures de `:feature:session`).

Se usa `PhraseSource` en lugar de un booleano `fromPack`: es el tipo que ya describe el origen (ADR-0033) y deja
abierta una marca por paquete sin cambiar el modelo. La feature lo reduce a `catalogSource is PhraseSource.Pack`.

Alternativa descartada: calcular "nueva" en el ViewModel. El ViewModel no ve `PhraseProgress` (solo `PracticeItem`) y
la regla es de dominio (ADR-0027).

Test: unitario en `ObtainPracticeSessionTest` con los fakes existentes (`FakePracticeRepository`, catálogo con
`CatalogPhraseBuilders` y `catalogSource`), una frase sin registro, una con registro, una de la base y una de paquete.

### D2. `DsNewPhraseBadge` y `DsPackBadge` (`:core:designsystem`)

Fichero `component/DsPhraseTag.kt`:

```kotlin
@Composable fun DsNewPhraseBadge(modifier: Modifier = Modifier)
@Composable fun DsPackBadge(modifier: Modifier = Modifier)
```

Ambos delegan en un `private fun PhraseTag(icon: ImageVector, label: String, container: Color, content: Color,
iconTestTag: String, modifier)`: `Surface` con `MaterialTheme.shapes.extraSmall` (mismo radio que la pastilla CEFR) y
una `Row` con `Icon` + `Text` (`labelMedium`), separados por `AppTheme.spacing.xs`.

- Colores del tema, sin literales: "Nueva" con `tertiaryContainer`/`onTertiaryContainer`, "Paquete" con
  `secondaryContainer`/`onSecondaryContainer`. Funcionan en claro y oscuro sin tokens nuevos.
- Iconos nuevos en `res/drawable`: `ic_new_phrase.xml` (destello) e `ic_pack.xml` (caja), vectoriales de 24 dp con
  tinte del `content` color. Test tags `ds-new-phrase-badge-icon` y `ds-pack-badge-icon` para el escenario de iconos
  distintos.
- Textos `ds_new_phrase_badge` y `ds_pack_badge` en `values` (inglés: "New", "Pack") y en `values-es` ("Nueva",
  "Paquete"), `values-pt` ("Nova", "Pacote"), `values-it` ("Nuova", "Pacchetto"), `values-de` ("Neu", "Paket"),
  `values-fr` ("Nouvelle", "Pack"), `values-ru` ("Новая", "Пакет").
- El icono es decorativo (`contentDescription = null`): el texto ya se lee con TalkBack.
- Un único `@PreviewLightDark` con las dos marcas.

Sin parámetros de dominio (ADR-0010). Dos funciones públicas sin parámetros de contenido en vez de un `DsTag` genérico:
los textos y colores son fijos para cada marca, y así las features no eligen colores (regla del design system).

Test: instrumentado `DsPhraseTagTest` (`androidTest`, `LocalizedContent` en español): texto e icono de cada marca y
tags de icono distintos. Los tests en inglés se cubren en la pantalla.

### D3. Cabecera de `PhraseCard` (`:feature:session`)

`PhraseCardHeader` recibe `isNew: Boolean` y `fromPack: Boolean` (de `item.isNew` y
`item.catalogSource is PhraseSource.Pack`). En la fila izquierda:

```
CefrLevelPill
when {
    badgeChange != null -> BadgeChangeIndicator
    isNew -> DsNewPhraseBadge(Modifier.testTag("practice_new_phrase_badge"))
    else -> DsLevelBadge(level)
}
if (fromPack) DsPackBadge(Modifier.testTag("practice_pack_badge"))
```

`badgeChange` va primero para no cambiar el comportamiento actual; en la práctica nunca coincide con `isNew` (ver
Context).

Tests:
- Instrumentados en `PracticeSessionScreenTest` (fixture `item()` con parámetros nuevos `isNew` y `catalogSource`):
  marca "Nueva" sin insignia "sin rango", al revelar, "Paquete" con insignia, "Nueva" + "Paquete", base sin marca,
  y textos en inglés con `LocalizedContent` en `en`.
- Unitarios del ViewModel en `PracticeSessionViewModelTest`/`PracticeSessionRevertTest` con los fakes de dominio:
  tras el primer acierto o fallo de A y la vuelta a A, `current.isNew == false`; tras revertir, `current.isNew == true`;
  la primera autoevaluación no deja `badgeChange`; el cambio de frase actualiza `catalogSource`.

## Risks / Trade-offs

- [La fila de cabecera se ensancha con CEFR + insignia + "Paquete" + botón de escuchar en pantallas estrechas] →
  etiquetas cortas en todos los idiomas (máximo "Pacchetto"); se revisa en la previsualización de pantalla con fuente
  grande y en B6b sobre el dispositivo.
- [`isNew` con valor por defecto `false` puede ocultar un olvido al construir `PracticeItem`] → solo lo construye
  `ObtainPracticeSession`, cubierto por test; los demás usos son previews y fixtures.
