# Design

## Context

- Los textos están en `values/strings.xml` de `:app`, `:feature:session`, `:feature:progress` y `:feature:settings`
  (unas 40 cadenas), todos en español.
- `:core:designsystem` tiene los nombres de insignia fijos en Kotlin (`levelBadgeLabel(level): String?`).
- `PracticeSessionViewModel` llama a `levelBadgeLabel` y guarda el `String` en el estado
  (`nextLevelBadgeLabel`, `BadgeChange.badgeLabel`). Un ViewModel no puede resolver recursos.
- `PracticeSessionPhraseCard` compone el aviso con dos trozos de texto y la cantidad en medio.
- `activeTargetLocale` tiene `pt-PT` por defecto en dos `UiState`, y el ViewModel de sesión lo repite en un campo.
- El job instrumentado de la CI usa un emulador `en-US`; hay muchas aserciones sobre textos en español.

## Goals / Non-Goals

**Goals:** interfaz en siete idiomas, sin textos fijos en producción, plurales correctos y tests que no dependan del
idioma del dispositivo.

**Non-Goals:** ver "Fuera de alcance" en `proposal.md`.

## Decisions

### D1. Carpetas de recursos por idioma, sin región

`values/` (inglés, por defecto) más `values-{es,pt,fr,de,it,ru}` en cada módulo con textos. Sin región, para que
`en-US` o `pt-BR` encuentren traducción. El portugués es europeo y el inglés británico, como el catálogo.
No se crea `values-en`: Android da por soportado el inglés en `values/`. Sin librerías nuevas.

El inglés como valor por defecto es decisión del usuario (2026-11-28): sustituye al español de la fila A8 y de la
decisión D2 de `docs/plan-mvp.md`.

`:app` declara `androidResources { localeFilters += listOf("es", "pt", "en", "fr", "de", "it", "ru") }`. Android
elige el idioma de la interfaz con todos los idiomas del APK, también los de las librerías (p. ej. `values-eu` de
AppCompat). Sin el filtro, `[eu-ES, es-ES]` elegiría `eu` y nuestros textos caerían a `values/` (inglés), mientras
que el origen sería `es-ES` (ADR-0032). Con el filtro, la elección de Android coincide con la regla del origen.

### D2. Las insignias exponen un recurso, no un texto

En `:core:designsystem`: `@StringRes fun levelBadgeLabelRes(level: Int): Int?` sustituye a `levelBadgeLabel`.
Las cadenas (`ds_level_badge_0` … `ds_level_badge_5`) viven en ese módulo. `DsLevelBadge` y `DsLevelBadgeChange`
las resuelven con `stringResource`. El módulo sigue sin depender de ningún otro (ADR-0010).

| Nivel | es | pt | en | fr | de | it | ru |
|---|---|---|---|---|---|---|---|
| 0 | Sin rango | Sem nível | Unranked | Sans rang | Ohne Rang | Senza grado | Без ранга |
| 1 | Bronce | Bronze | Bronze | Bronze | Bronze | Bronzo | Бронза |
| 2 | Plata | Prata | Silver | Argent | Silber | Argento | Серебро |
| 3 | Oro | Ouro | Gold | Or | Gold | Oro | Золото |
| 4 | Platino | Platina | Platinum | Platine | Platin | Platino | Платина |
| 5 | Diamante | Diamante | Diamond | Diamant | Diamant | Diamante | Бриллиант |

Para no romper la compilación entre grupos, `levelBadgeLabelRes` se añade primero y `levelBadgeLabel` se borra
cuando `:feature:session` ya no lo usa.

### D3. El estado lleva niveles

`PracticeSessionUiState.Practicing.nextLevelBadgeLabel: String` pasa a `nextLevel: Int`.
`BadgeChange.badgeLabel` se elimina: la pantalla ya pinta el cambio con `fromLevel` y `toLevel`.
La pantalla resuelve el nombre con `levelBadgeLabelRes`. El ViewModel calcula `nextLevel` acotado a 0..5; la
pantalla usa `levelBadgeLabelRes(nextLevel) ?: return` (no pinta el aviso) en vez de `!!`.

### D4. Aviso con plural y destacados por búsqueda

Un `plurals` con dos argumentos (`%1$d` cantidad, `%2$s` insignia) por idioma. Una función pura de
`:feature:session`, `highlightedSegments(text, highlights): List<DsInfoBannerSegment>`, parte el texto ya formateado
destacando cada fragmento allí donde aparezca, en cualquier orden. Busca cada fragmento con coincidencia exacta,
distinguiendo mayúsculas, sin solapes, y destaca todas sus apariciones; si un fragmento no aparece, el texto se
devuelve sin destacarlo. Se prueba en JVM.
Alternativa descartada: marcado HTML o anotaciones en los recursos, que obliga a procesar `Spanned` y complica las
siete traducciones.

`progress_phrases_count_format` y `progress_no_rank_format` pasan a `plurals`.

### D5. El idioma destino sale del estado, sin valor por defecto

- `activeTargetLocale` pierde el valor por defecto en `Practicing` y en `ProgressUiState.Content`.
- Se elimina el campo `activeTargetLocale` de `PracticeSessionViewModel`: `answer`, `requestGenerateSession` y
  `revertLast` usan `state.activeTargetLocale`, y `reload` una variable local. No se usa `lateinit`
  (`LanguageTag` es una `value class`) ni un campo anulable.
- Es un refactor: lo cubren los tests actuales de los ViewModels, sin tests nuevos.
- Las previews conservan sus etiquetas fijas.

### D6. Los tests fijan el idioma que comprueban

- Tests con `createComposeRule`: el contenido se envuelve en
  `DeviceConfigurationOverride(DeviceConfigurationOverride.Locales(LocaleList("es-ES")))`, con un helper por módulo
  en `androidTest`. Los escenarios de otros idiomas usan la misma vía con su etiqueta.
- `FraseAFraseAppTest` arranca la `Activity` real: sus aserciones leen el texto esperado con `getString`.
- El escenario de navegación en inglés se prueba resolviendo los recursos de `:app` con un `Context` creado con
  `createConfigurationContext` y comparándolos con los literales "Practice", "Progress" y "Settings" (no con otro
  `getString`).
- Alternativa descartada: cambiar el idioma del emulador en la CI, que dejaría los tests dependiendo del dispositivo.

### D7. Traducciones como contenido

Las escribe la sesión principal, sin TDD. La integridad la vigila Android lint (`MissingTranslation`,
`StringFormatMatches`, `MissingQuantity`), ya incluido en `check`.

Textos fijados por la spec: "Settings" / "Definições" / "Ajustes" (`settings_title`), "Übersetzung anzeigen"
(`practice_reveal`, de), "Niveau CECRL" (`settings_cefr_level_label`, fr), "Frasi disponibili"
(`progress_available_label`, it), "Practice", "Progress", "Settings" (navegación, en).

### D8. Sin idioma traducido en el dispositivo, la Activity se configura en `en-GB`

Android elige la categoría plural con el idioma de la configuración, no con el de los recursos que resuelve
(`ResourcesImpl.getPluralRule`). Con `ja-JP` como único idioma, los textos salen de `values/` (inglés) pero la regla
es la japonesa: "1 phrases".

`:app` aplica `en-GB` en `MainActivity.attachBaseContext` (con `createConfigurationContext`) cuando **ningún** idioma
de la configuración está entre los siete (comparando solo el subtag de idioma). Así textos, plurales y dígitos usan el
mismo idioma. Si alguno está entre los siete, no se toca nada.

- La decisión es una función pura de `:app`, probada en JVM con `ja-JP`, `[ja-JP, ko-KR]`, `[ja-JP, en-US]` y
  `eu-ES`.
- Solo se cambia el idioma: el resto de la configuración del dispositivo (tamaño de fuente, modo oscuro) se conserva.
- No se toca `LocaleList.getDefault()`: `AndroidDeviceLocaleProvider` sigue viendo los idiomas reales (ADR-0032).
- Alternativa descartada: aceptar la limitación y acotar la spec. Cambiar los XML no lo arregla.

### D9. El idioma de origen por defecto es `en-GB`

`PersistenceModule.provideDefaultSourceLocale` pasa de `es-ES` a `en-GB`, el mismo idioma que la interfaz por
defecto: un dispositivo en un idioma sin traducción ve menús y frases en inglés. La regla de ADR-0032 y el dominio no
cambian; los tests de dominio declaran su propio valor por defecto y se mantienen. Si el destino activo es `en-GB`,
actúa la regla vigente "origen ≠ destino".

## Estrategia de test

| Pieza | Test |
|---|---|
| `levelBadgeLabelRes` | Unitario JVM (ids de recurso) |
| Insignias traducidas | Instrumentado con idioma fijado |
| `highlightedSegments` | Unitario JVM |
| `nextLevel` en el estado | Unitario de ViewModel (tests existentes adaptados) |
| Pantallas y plurales | Instrumentado con idioma fijado |
| Cobertura de traducciones | Android lint en `check` |
| Elección de `en-GB` (D8) | Unitario JVM en `:app` |
| Plural con idioma sin traducción (D8) | Instrumentado en `:app` con un `Context` en `ja-JP` |
| Origen por defecto (D9) | Instrumentado en `:app` (`PersistenceWiringTest`) |

## Risks / Trade-offs

- [`check` no ejecuta tests instrumentados] → se ejecutan a mano, filtrados por clase, en la verificación final.
- [Un literal nuevo en Compose no lo detecta lint] → búsqueda manual en la verificación final.
- [Textos en alemán o ruso más largos pueden cortar la barra de navegación o los botones] → revisión visual en
  dispositivo.
- [Space Grotesk puede no tener cirílico (sin comprobar)] → Android usaría la fuente del sistema; revisión visual.
- [Con varios idiomas en el dispositivo, las librerías pueden influir en el que Android elige] → `localeFilters`
  (D1); comprobar `[es-MX, en-US]` → español y `[eu-ES, en-US]` → inglés a mano en dispositivo.
- [Traducciones sin revisión nativa, en especial los plurales rusos] → revisión lingüística antes de publicar, ya
  prevista en `docs/plan-mvp.md`.
- [`app_name` se genera con `resValue`] → confirmar que lint no lo marca como sin traducir; si lo hace, declararlo
  no traducible.
