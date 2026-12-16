# Design

## Context

`MainActivity` compone `FraseAFraseApp`, que abre siempre en `PracticeSessionRoute`; su ViewModel compone la primera tanda
al cargar. No hay pila de navegación: la tienda se apila sobre Ajustes con un booleano `rememberSaveable`.
`ObtainActiveLanguage` devuelve el primer idioma disponible distinto del origen y no distingue si está guardado. El
DataStore `settings` es un delegado privado de `DataStoreSettingsDataSource.kt`, y solo puede haber uno por fichero.

## Goals / Non-Goals

**Goals:** que Practicar no se componga hasta completar la bienvenida; que completar sea una sola operación del dominio;
compartir las páginas de explicación entre la bienvenida y "Cómo funciona".

**Non-Goals:** introducir una pila de navegación; detectar progreso previo; cambiar cómo se trata en Ajustes un fallo de
escritura.

## Decisions

### D1. Puerto y casos de uso (`:core:domain`, paquete `core.domain.welcome`)

- Puerto `WelcomeRepository`: `val completed: Flow<Boolean>` y `suspend fun markCompleted()`.
- `ObserveWelcomeCompleted`: devuelve `completed`.
- `CompleteWelcome(targetLocale, cefrLevel): SelectLanguageResult`, en este orden:
  1. `SelectActiveLanguage`; si devuelve `RejectedSourceLocale`, lo devuelve sin hacer nada más.
  2. `ObtainUserSettings(targetLocale).copy(cefrLevel = …)` y `SaveUserSettings` (conserva N).
  3. `markCompleted()`, siempre lo último: si algo falla antes, la bienvenida vuelve a salir.

Se usa `Flow` y no una lectura puntual para que `:app` pase a Practicar al escribirse el dato, sin un evento de un solo
uso entre `:feature:welcome` y `:app`. Descartado: añadir métodos a `SettingsRepository`, que es de ajustes por idioma.

### D2. Persistencia (`:core:data`, paquete `core.data.settings`)

Una sola fuente → `DataStoreWelcomeDataSource : WelcomeRepository` (ADR-0010), con la clave booleana `welcome_completed`
en el DataStore `settings`. El delegado `settingsDataStore` pasa de `private` a `internal` para compartir la instancia: un
segundo delegado con el mismo fichero haría fallar la app. Clave ausente o de otro tipo → `false`; `IOException` al leer →
`true` (mejor entrar en Practicar, como hoy, que repetir la bienvenida en cada arranque).

Al ir en `settings.preferences_pb`, entra en la copia de seguridad sin tocar las reglas (ADR-0031).

### D3. Design system (`:core:designsystem`)

La bienvenida es la segunda feature que necesita estos elementos, así que se promocionan:

- `DsLanguageOptions`: `selectedCode: String?` y `placeholder: String? = null`, visible si no hay selección.
- `dsLanguageOption(code: String): DsLanguageOption`: el mapeo de código a nombre nativo, hoy en `:feature:settings`
  (`toDsLanguageOption`). Recibe `String`, sin tipos del dominio, como `DsLanguageBadge`.
- `DsSegmentedOptions(options: List<String>, selected: String, onSelect, modifier)`: la fila de botones de nivel, hoy
  `CefrLevelButton` en `:feature:settings`, con el mismo aspecto y semántica (`selectableGroup`, `Role.RadioButton`).

### D4. `:feature:welcome`

Plugin `fraseafrase.android.feature`, paquete `com.dalmuina.fraseafrase.feature.welcome`.

```
WelcomeRoute --> WelcomeScreen --+
                                 +--> ExplanationPage (título, texto, imagen)
HowItWorksRoute -----------------+
```

- `WelcomeUiState(page: WelcomePage, choice: WelcomeChoiceUiState)`, con `WelcomePage { Translate, LevelUp, Choose }` y
  `WelcomeChoiceUiState`: `Loading` | `Ready(availableTargetLocales, selectedTargetLocale: LanguageTag?, cefrLevel, saving)`.
  `canStart` = hay idioma y no se está guardando.
- `WelcomeAction`: `Next`, `Skip`, `Back`, `SelectLanguage`, `SelectCefrLevel`, `Start`.
- `WelcomeViewModel` usa `ObtainAvailableLanguages`, `ObtainSourceLanguage`, `ObtainUserSettings` y `CompleteWelcome`.
  Carga las opciones al crearse: la primera consulta siembra el catálogo, y así ocurre mientras el usuario lee la
  explicación. Ante `RejectedSourceLocale`, recarga las opciones y quita la selección.
- La página vive en el ViewModel: sobrevive a la recreación de la actividad, y tras cerrar la app empieza por la primera.
- `BackHandler(enabled = page != Translate)`. Desde la elección siempre se vuelve a la segunda página.
- `HowItWorksRoute(onClose, modifier)` no tiene datos ni casos de uso: la página es estado de interfaz local con
  `rememberSaveable`, sin ViewModel.
- Cada página es desplazable en vertical y los botones quedan fijos abajo, para pantallas pequeñas y textos grandes.
- Imágenes ya existentes: `ic_loro_feliz` en la primera página y las insignias de rango (`DsLevelBadge`) en la segunda.

### D5. Arranque y navegación (`:app`)

- `StartViewModel` expone `StartUiState { Loading, Welcome, Main }` a partir de `ObserveWelcomeCompleted`.
- `FraseAFraseRoot`, nuevo contenido de `MainActivity`: `Loading` → superficie vacía con el fondo del tema; `Welcome` →
  `WelcomeRoute` dentro de un `Scaffold` sin barra inferior, que aplica su `innerPadding` (barras del sistema) y el fondo
  y color de contenido del tema (`MainActivity` usa `enableEdgeToEdge()`); `Main` → `FraseAFraseApp`.
  Así ni Practicar ni la barra existen durante la bienvenida.
- En `FraseAFraseApp`, `isStoreOpen` se sustituye por un enum guardable
  `SettingsDestination { Settings, Store, HowItWorks }`. Cambiar de pestaña lo devuelve a `Settings`.
- El enlace de `WelcomeRepository` va en un módulo de Hilt propio, `WelcomeModule`, para poder sustituirlo en los tests.

### D6. Tests

- Dominio: unitarios con `FakeWelcomeRepository` (nuevo, en `:core:testing`) y `FakeSettingsRepository`.
- Datos: `DataStoreWelcomeDataSourceTest` contra un DataStore real en fichero temporal, como
  `DataStoreSettingsDataSourceTest`.
- Presentación: unitarios de `WelcomeViewModel` y `StartViewModel`; instrumentados de las pantallas.
- `:app`: los tests instrumentados que abren `MainActivity` (`FraseAFraseAppTest`, `PrivacyPolicyNavigationTest` y
  `StoreNavigationTest`) encontrarían la bienvenida. Usan `@UninstallModules(WelcomeModule::class)` y `@BindValue` con un
  `InMemoryWelcomeRepository(completed = true)` de su propio `androidTest`; `WelcomeNavigationTest` usa el mismo sin
  completar. Así no dependen del estado del emulador, y `:core:testing` (JUnit Jupiter) no entra en el APK de test. El
  enlace real se comprueba en `PersistenceWiringTest`.

### D7. Textos

`values/` es inglés. En la interfaz, una tanda se llama "sesión", como en Practicar.

| Clave | en | es | pt |
|---|---|---|---|
| `welcome_translate_title` | Translate and check | Traduce y comprueba | Traduz e confirma |
| `welcome_translate_body` | Read the phrase and translate it in your head. Then show the translation and say whether you got it right or missed it. | Lee la frase y tradúcela mentalmente. Después muestra la traducción y marca si ha sido acierto o fallo. | Lê a frase e traduz mentalmente. Depois mostra a tradução e marca se foi acerto ou falha. |
| `welcome_level_title` | Rank up | Sube de rango | Sobe de nível |
| `welcome_level_body` | With 3 correct answers, a phrase ranks up. A miss takes away just one. There are no daily deadlines: you decide when to generate the next session. | Con 3 aciertos, una frase sube de rango. Un fallo resta un solo acierto. No hay plazos diarios: tú decides cuándo generar la sesión siguiente. | Com 3 acertos, uma frase sobe de nível. Uma falha retira apenas um acerto. Não há prazos diários: tu decides quando gerar a sessão seguinte. |
| `welcome_choose_title` | What do you want to learn? | ¿Qué quieres aprender? | O que queres aprender? |
| `welcome_choose_body` | You can change this at any time in Settings. | Puedes cambiarlo cuando quieras en Ajustes. | Podes alterar isto quando quiseres em Definições. |
| `welcome_language_label` | Language to learn | Idioma que aprendes | Língua a aprender |
| `welcome_language_placeholder` | Choose a language | Elige un idioma | Escolhe uma língua |
| `welcome_cefr_level_label` | CEFR level | Nivel CEFR | Nível QECR |
| `welcome_next` | Next | Siguiente | Seguinte |
| `welcome_skip` | Skip | Saltar | Saltar |
| `welcome_start` | Start | Empezar | Começar |
| `welcome_done` | Got it | Entendido | Entendido |
| `settings_how_it_works` | How it works | Cómo funciona | Como funciona |

| Clave | fr | de | it | ru |
|---|---|---|---|---|
| `welcome_translate_title` | Traduis et vérifie | Übersetzen und prüfen | Traduci e controlla | Переводите и проверяйте |
| `welcome_translate_body` | Lis la phrase et traduis-la dans ta tête. Affiche ensuite la traduction et indique si c'est réussi ou raté. | Lies den Satz und übersetze ihn im Kopf. Zeig dann die Übersetzung an und gib an, ob du richtig oder falsch lagst. | Leggi la frase e traducila a mente. Poi mostra la traduzione e indica se era giusto o sbagliato. | Прочитайте фразу и переведите её в уме. Затем откройте перевод и отметьте, верно вы ответили или ошиблись. |
| `welcome_level_title` | Monte de rang | Steig im Rang auf | Sali di grado | Повышайте ранг |
| `welcome_level_body` | Avec 3 bonnes réponses, une phrase monte de rang. Une erreur n'en retire qu'une. Aucun délai quotidien : c'est toi qui décides quand générer la session suivante. | Mit 3 richtigen Antworten steigt ein Satz im Rang auf. Ein Fehler zieht nur eine davon ab. Es gibt keine täglichen Fristen: Du entscheidest, wann du die nächste Sitzung erstellst. | Con 3 risposte giuste una frase sale di grado. Un errore ne toglie solo una. Non ci sono scadenze giornaliere: decidi tu quando generare la sessione successiva. | После 3 верных ответов ранг фразы повышается. Ошибка отнимает только один верный ответ. Ежедневных сроков нет: вы сами решаете, когда создать следующее занятие. |
| `welcome_choose_title` | Que veux-tu apprendre ? | Was möchtest du lernen? | Cosa vuoi imparare? | Что вы хотите изучать? |
| `welcome_choose_body` | Tu peux changer cela à tout moment dans Réglages. | Du kannst das jederzeit unter Einstellungen ändern. | Puoi cambiarlo quando vuoi in Impostazioni. | Это можно изменить в любой момент в разделе «Настройки». |
| `welcome_language_label` | Langue à apprendre | Zu lernende Sprache | Lingua da imparare | Изучаемый язык |
| `welcome_language_placeholder` | Choisis une langue | Wähle eine Sprache | Scegli una lingua | Выберите язык |
| `welcome_cefr_level_label` | Niveau CECRL | GER-Niveau | Livello QCER | Уровень CEFR |
| `welcome_next` | Suivant | Weiter | Avanti | Далее |
| `welcome_skip` | Passer | Überspringen | Salta | Пропустить |
| `welcome_start` | Commencer | Los geht's | Inizia | Начать |
| `welcome_done` | Compris | Verstanden | Ho capito | Понятно |
| `settings_how_it_works` | Comment ça marche | So funktioniert's | Come funziona | Как это работает |

En francés, el espacio antes de `?` y `:` es `&#160;`, como en los textos actuales. Los apóstrofos se escapan (`\'`).

## Risks / Trade-offs

- [Un fallo de escritura al pulsar "Empezar" no se captura] → Igual que hoy al guardar en Ajustes. Como el dato se marca
  lo último, el siguiente arranque vuelve a mostrar la bienvenida.
- [Pantalla vacía mientras se lee el dato al arrancar] → Es una sola lectura de DataStore y usa el color de fondo del tema.
- [La siembra del catálogo no ha terminado al llegar a la elección] → `Loading` muestra un indicador de progreso.
