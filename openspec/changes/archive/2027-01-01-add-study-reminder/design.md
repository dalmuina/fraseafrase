# Design

## Context

Motivo en `proposal.md`; decisión de arquitectura en `docs/adr/0038-recordatorio-de-estudio-local.md`. Estado actual:

- No hay alarmas, notificaciones ni puerto `Clock`, aunque `CLAUDE.md` lo cita. El dominio no usa fechas.
- Los receptores no pasan por `MainActivity`, que es quien aplica `withTranslatedLocale()`. `DebugPackReceiver` ya es un
  receptor de Hilt en `:app`, con `goAsync()` y la lógica en otra clase.
- `RefreshEntitlementsOnStart` ya ejecuta trabajo cada vez que la app pasa a primer plano.
- El hook ejecuta `./gradlew check` en cada commit, grafo de Hilt incluido: una clase alcanzable desde `:app` no puede pedir un
  puerto sin enlazar. Eso fija el orden de los grupos.

## Goals / Non-Goals

**Goals:** reglas de fecha y hora en el dominio, probadas sin Android; adaptadores de Android sin lógica.

**Non-Goals:** componente `Ds*` nuevo (solo lo usa Ajustes), sistema genérico de notificaciones y cambios en el repaso.

## Decisions

### D1. Dominio (`:core:domain`, paquete `reminder`, salvo `Clock` en `time`)

| Pieza | Contrato |
|---|---|
| `Clock` | `fun now(): ZonedDateTime` |
| `StudyReminder(enabled: Boolean, time: LocalTime)` | `DEFAULT` = desactivado, 20:00. `nextAfter(now): ZonedDateTime` |
| `StudyReminderRepository` | `suspend fun reminder(): StudyReminder`, `suspend fun save(reminder)` |
| `PracticeDayRepository` | `suspend fun lastPracticeDay(): LocalDate?`, `suspend fun record(day: LocalDate)` |
| `ReminderScheduler` | `fun schedule(at: ZonedDateTime)` (sustituye al anterior), `fun cancel()` |
| `ReminderNotifier` | `fun canNotify(): Boolean`, `fun notify(targetLocale: LanguageTag)` |
| `StudyReminderStatus(reminder, canNotify)` | Lo que pinta Ajustes |

Casos de uso:

- `ObtainStudyReminder`: devuelve `StudyReminderStatus`.
- `SaveStudyReminder(reminder)`: guarda y después programa o cancela.
- `ScheduleStudyReminder()`: lee y programa el próximo, o cancela si está desactivado.
- `DeliverStudyReminder()`: ver D3.

`nextAfter` combina la fecha local con la hora en la zona de `now`; si el resultado no es estrictamente posterior, usa el día
siguiente. `java.time` resuelve las horas inexistentes adelantándolas, que es lo que pide la spec. `java.time` está disponible
desde minSdk 26 sin *desugaring*. El tiempo y los fakes llegan por constructor; fakes en `:core:testing`: `FakeClock`,
`FakeStudyReminderRepository`, `FakePracticeDayRepository`, `FakeReminderScheduler` y `FakeReminderNotifier`.

*Descartado:* `java.time.Clock` como puerto; obliga a fijar la zona al crearlo, y la zona puede cambiar con el proceso vivo.

### D2. Registro del día de práctica en `AnswerPhrase`

`AnswerPhrase` recibe también `PracticeDayRepository` y `Clock`, y llama a `record(clock.now().toLocalDate())` **después** de
`transact`: si la autoevaluación se rechaza, no se registra nada. `record` es de mejor esfuerzo por contrato: la implementación
absorbe la `IOException`, porque perder la fecha solo puede causar un recordatorio de más. `RevertLastAnswer` no cambia.

Un builder `anAnswerPhrase(practiceRepository, ...)` en `:core:testing` (`PracticeUseCaseBuilders.kt`) evita repetir los
parámetros nuevos en los tests JVM que ya construyen el caso de uso. Los tests instrumentados de las features no ven
`:core:testing`: `PracticeSessionRouteTest` y `SettingsRouteTest` usan fakes locales de los puertos nuevos.

*Descartado:* registrar la fecha desde `PracticeSessionViewModel`; la regla "qué cuenta como practicar" es del dominio.
*Descartado:* guardarla en `practice.db`; exigiría una migración para un dato ajeno al progreso.

### D3. Entrega

`DeliverStudyReminder`, en este orden:

1. Lee el recordatorio. Desactivado: termina sin programar.
2. Programa `nextAfter(now)`. Va primero para que ningún fallo posterior corte la cadena.
3. No notifica si la hora local es anterior a la elegida: la alarma nunca se adelanta, así que es la de ayer retrasada.
4. No notifica si `lastPracticeDay()` es hoy. Se compara por igualdad, de modo que una fecha futura no silencia el recordatorio.
5. No notifica si `canNotify()` es falso.
6. Notifica con `ObtainActiveLanguage`.

### D4. Persistencia (`:core:data`)

`DataStoreStudyReminderDataSource` implementa `StudyReminderRepository` y `PracticeDayRepository`: una sola fuente, el DataStore
`settings` (ADR-0010). Claves: `study_reminder_enabled` (Boolean), `study_reminder_minute_of_day` (Int, 0 a 1439) y
`last_practice_day` (texto ISO `yyyy-MM-dd`). Se lee del mapa completo sin castear, como en `DataStoreSettingsDataSource`. Una
fecha ilegible es `null`, y también si el almacén no puede leerse. `save` propaga el fallo de escritura, igual que el resto de ajustes; `record` no (D2). Sin estado en
memoria, por lo que no lleva `@Singleton` (`ArchitectureTest`). Las reglas de copia no cambian: `settings` ya entra (ADR-0031).

### D5. Plataforma (`:core:platform`, paquete `reminder`, salvo el reloj)

- `SystemClock : Clock`: `ZonedDateTime.now()`.
- `AlarmReminderScheduler : ReminderScheduler`: `setAndAllowWhileIdle(RTC_WAKEUP, ...)` con un único `PendingIntent` de difusión
  (`FLAG_IMMUTABLE | FLAG_UPDATE_CURRENT`), acción `com.dalmuina.fraseafrase.action.STUDY_REMINDER` y paquete propio. Usar la
  acción y no la clase evita que `:core:platform` conozca el receptor de `:app`.
- `NotificationReminderNotifier : ReminderNotifier`: crea el canal `study_reminder` (importancia por defecto) y notifica
  siempre con el mismo id. `canNotify()` es falso si las notificaciones de la app o el canal están bloqueados; un canal aún sin
  crear cuenta como permitido.
- `fun interface LocalizedContext { fun get(): Context }`: el notificador toma de aquí los textos. `:app` lo enlaza con
  `withTranslatedLocale()` sobre el contexto de la aplicación, evaluado en cada uso porque el idioma puede cambiar.
- `nativeLanguageName(LanguageTag): String`: `Locale.getDisplayLanguage` en su propio idioma, con la inicial en mayúscula. No
  se usa `dsLanguageOption`, que vive en el design system. El nombre va tras dos puntos para no declinarlo en ruso.
- Al tocarla abre el *intent* de inicio de la app sin paquete, con `NEW_TASK | SINGLE_TOP`, y `autoCancel`. Así vuelve a la
  `MainActivity` existente sin cambiar su `launchMode`.
- Icono `ic_notification_study_reminder`: silueta monocroma del loro, a partir de `ic_launcher_monochrome`.

Textos (`strings.xml` de `:core:platform`):

| Carpeta | `reminder_channel_name` | `reminder_title` | `reminder_text` |
|---|---|---|---|
| `values` | Study reminder | Time to practise: %1$s | A few phrases are enough for today. |
| `values-es` | Recordatorio de estudio | Hora de practicar: %1$s | Con unas pocas frases basta por hoy. |
| `values-pt` | Lembrete de estudo | Hora de praticar: %1$s | Bastam algumas frases por hoje. |
| `values-fr` | Rappel d’étude | C’est l’heure de pratiquer : %1$s | Quelques phrases suffisent pour aujourd’hui. |
| `values-de` | Lernerinnerung | Zeit zum Üben: %1$s | Ein paar Sätze reichen für heute. |
| `values-it` | Promemoria di studio | È ora di esercitarsi: %1$s | Per oggi bastano poche frasi. |
| `values-ru` | Напоминание об учёбе | Время практики: %1$s | На сегодня достаточно нескольких фраз. |

### D6. Integración (`:app`)

- Manifiesto: `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED` y `StudyReminderReceiver` con `exported="false"`, que escucha la
  acción propia, `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET` y `TIMEZONE_CHANGED`. El sistema entrega esas difusiones
  aunque el receptor no esté exportado, y están exentas del límite de difusiones implícitas.
- `StudyReminderReceiver` solo hace `goAsync()` y delega en `StudyReminderBroadcasts.handle(action)`: la acción propia llama a
  `DeliverStudyReminder`, las del sistema a `ScheduleStudyReminder` y cualquier otra no hace nada.
- El receptor lanza la corrutina con `launchBroadcast(scope, finish) { ... }`, una función que recibe el `CoroutineScope` y la
  lambda que termina la difusión. Usa un `CoroutineExceptionHandler` que registra el error en el log y llama a `finish` en
  `finally`. `ObtainActiveLanguage` puede lanzar (almacén o catálogo ilegibles) y sin esa captura, que `DebugPackReceiver` no
  tiene, se cerraría la app. Un fallo solo pierde ese aviso: el siguiente ya está programado (D3, paso 2).
- `ScheduleReminderOnStart`, observador de ciclo de vida como `RefreshEntitlementsOnStart`, registrado en `MainActivity`.
- `ReminderModule` enlaza los puertos y `LocalizedContext`. Va aparte de `PersistenceModule` para poder sustituirlo en tests.
- `ui/NotificationSettings.kt`: `Context.openNotificationSettings()` con `ACTION_APP_NOTIFICATION_SETTINGS`; si ninguna
  actividad lo atiende, no hace nada.

### D7. Ajustes (`:feature:settings`)

- `SettingsUiState.Loaded` gana `reminder: StudyReminder` y `notificationsBlocked: Boolean` (activado y `!canNotify`).
- Acciones `ToggleReminder(enabled)` y `ChangeReminderTime(time)`. El ViewModel actualiza el estado de inmediato, guarda y relee
  `canNotify`.
- `Resume` relee las fuentes y `canNotify`, pero **no** sustituye `reminder`: solo se cambia en esta pantalla y su valor en
  memoria es el vigente. Releerlo podría devolver el valor anterior a un guardado en curso y dejar el interruptor apagado con el
  recordatorio activado, porque el resultado del permiso envía `Resume` enseguida. `notificationsBlocked` se calcula siempre con
  el `reminder` del estado actual y el `canNotify` recién leído.
- `ObtainStudyReminder` y `SaveStudyReminder` entran en `UserSettingsUseCases`, para no superar el límite de parámetros de
  detekt. Por el límite de funciones por clase, las dos acciones comparten una función y `isValidBatchSize` pasa a ser privada
  del fichero.
- `SettingsRoute` envía `Resume` con `LifecycleResumeEffect`, no solo al entrar en composición: es lo que actualiza el aviso al
  volver de los ajustes del sistema. Releer también las fuentes no tiene efectos secundarios.
- `SettingsRoute` pide el permiso con `rememberLauncherForActivityResult` cuando la acción es `ToggleReminder(true)` y el sistema
  es Android 13 o superior; el resultado envía `Resume`. Con el permiso ya concedido, el sistema no muestra ningún diálogo.
  Necesita `androidx.activity.compose`, ya en el catálogo y usada por `:feature:welcome`.
- `StudyReminderCard.kt`, tras la tarjeta de fuentes: fila con interruptor como `SourceRow`, fila de la hora, aviso con botón y
  `TimePickerDialog` de Material 3 con `TimePicker`. `SettingsRoute` lee `DateFormat.is24HourFormat` y lo
  pasa como `is24Hour: Boolean` a `SettingsScreen` y a la tarjeta, para que los tests lo fijen de forma explícita.
- Si `LoadedContent` supera el límite de longitud de detekt, sus filas de navegación se extraen a un composable privado.
- `onOpenNotificationSettings: () -> Unit` llega de `:app`, como las demás salidas de la pantalla.
- Tags: `settings-reminder-card`, `settings-reminder-switch`, `settings-reminder-time`, `settings-reminder-blocked` y
  `settings-reminder-open-system`.

Textos (`settings_reminder_*`):

| Carpeta | `title` | `help` | `time` | `blocked` | `open_system` | `accept` | `cancel` |
|---|---|---|---|---|---|---|---|
| `values` | Study reminder | Once a day, only if you haven’t practised yet. | Time | Notifications for this app are turned off. | Open settings | OK | Cancel |
| `values-es` | Recordatorio de estudio | Una vez al día, solo si aún no has practicado. | Hora | Las notificaciones de la app están desactivadas. | Abrir ajustes | Aceptar | Cancelar |
| `values-pt` | Lembrete de estudo | Uma vez por dia, só se ainda não praticaste. | Hora | As notificações da app estão desativadas. | Abrir definições | Aceitar | Cancelar |
| `values-fr` | Rappel d’étude | Une fois par jour, seulement si tu n’as pas encore pratiqué. | Heure | Les notifications de l’application sont désactivées. | Ouvrir les réglages | OK | Annuler |
| `values-de` | Lernerinnerung | Einmal am Tag, nur wenn du noch nicht geübt hast. | Uhrzeit | Die Benachrichtigungen der App sind deaktiviert. | Einstellungen öffnen | OK | Abbrechen |
| `values-it` | Promemoria di studio | Una volta al giorno, solo se non hai ancora fatto pratica. | Ora | Le notifiche dell’app sono disattivate. | Apri impostazioni | OK | Annulla |
| `values-ru` | Напоминание об учёбе | Раз в день, только если вы ещё не занимались. | Время | Уведомления приложения отключены. | Открыть настройки | ОК | Отмена |

El tratamiento sigue el de los textos existentes: tú en todos los idiomas salvo el ruso, que usa usted. Ningún texto depende
del género del usuario.

### D8. Tests

| Qué | Dónde |
|---|---|
| Próximo recordatorio, entrega, guardado, estado y fecha de práctica | JVM, `:core:domain`, con fakes |
| Claves ausentes, corruptas, almacén ilegible o sin escritura | JVM, `:core:data`, DataStore en fichero temporal |
| Nombre nativo del idioma | JVM, `:core:platform` |
| Acción del receptor → caso de uso; fallo durante la entrega; programar al pasar a primer plano | JVM, `:app` |
| Alarma única y cancelada; canal, textos, idioma de la interfaz y una sola notificación | Instrumentado, `:app`, con los adaptadores reales |
| Estado y acciones de la tarjeta | JVM (`SettingsViewModelTest`) e instrumentado (`SettingsScreenTest`) |
| Petición del permiso y aviso al volver | Instrumentado (`SettingsRouteTest`), con un `ActivityResultRegistry` falso |
| Apertura de los ajustes del sistema | Instrumentado, `:app`, como `AppRatingNavigationTest` |
| Reinicio real, toque de la notificación con la app cerrada y en segundo plano | Manual en el emulador |

Los adaptadores se prueban en `:app` porque `:core:platform` no tiene tests instrumentados y `:app` ya tiene la configuración.

## Risks / Trade-offs

- [El ahorro de batería retrasa la alarma] → Aceptado en el ADR-0038; la spec solo promete que nunca se adelanta.
- [Abrir la app entre la hora elegida y la llegada de una alarma retrasada la sustituye por la de mañana] → Aceptado: el
  usuario ya está en la app.
- [La primera lectura del idioma activo tras actualizar puede sembrar el catálogo dentro del receptor] → La siguiente alarma ya
  está programada (D3, paso 2); como mucho se pierde un aviso. `MY_PACKAGE_REPLACED` no lee el catálogo.
- [El aviso puede verse un instante detrás del diálogo del permiso] → Desaparece al concederlo.
- [Cada autoevaluación escribe en DataStore] → DataStore no reescribe el fichero si el valor no cambia: una escritura al día.

## Migration Plan

Sin migración: las claves nuevas ausentes equivalen a los valores por defecto. Una versión anterior las ignora.
