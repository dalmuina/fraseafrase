# Tasks

Escenarios: `specs/study-reminder/spec.md` (SR) y `specs/settings-screen/spec.md` (SS). Los tests instrumentados se ejecutan en
un emulador con Android 13 o superior, filtrados por clase y con `ANDROID_SERIAL` fijado al emulador. El orden de los grupos
mantiene válido el grafo de Hilt en cada commit (design, Context).

## 1. :core:domain: reglas del recordatorio (tdd-implementer)

Nota: los fakes de `:core:testing` van en este grupo porque los tests del dominio no compilan sin ellos.

- [x] 1.1 Crear los puertos y modelos de design D1, con `nextAfter` sin implementar, y los cinco fakes en `:core:testing`.
  Verificar: `./gradlew :core:testing:check -q --console=plain`.
- [x] 1.2 Test rojo `StudyReminderTest` e implementación de `nextAfter`. Escenarios SR: "La hora aún no ha llegado", "La hora ya
  ha pasado", "Justo a la hora elegida", "Hora inexistente por el cambio de horario" y "Cambio de zona horaria".
- [x] 1.3 Tests rojos `SaveStudyReminderTest` y `ScheduleStudyReminderTest`, e implementación. Escenarios SR: "Cambiar la hora
  sustituye al programado", "Desactivar cancela", "Desactivar conserva la hora", "Reinicio del móvil", "Móvil apagado a la hora
  elegida" y "Desactivado no se programa".
- [x] 1.4 Test rojo `DeliverStudyReminderTest` e implementación en el orden de design D3. Escenarios SR: los siete del requisito
  "Recordar solo si no se ha practicado". Incluir que, si falla la lectura del idioma activo, el siguiente ya está programado.
- [x] 1.5 Test rojo `ObtainStudyReminderTest` e implementación: devuelve el ajuste y `canNotify`. Escenario SS: "Notificaciones
  bloqueadas".
- [x] 1.6 `./gradlew :core:domain:check :core:testing:check -q --console=plain` en verde.

## 2. :core:data: persistencia (tdd-implementer)

- [x] 2.1 Test rojo `DataStoreStudyReminderDataSourceTest` (ajuste) e implementación de `reminder` y `save` (design D4).
  Escenarios SR: "Valores por defecto", "Se conserva lo guardado", "Hora no válida", "Activación de otro tipo" y "Almacén
  ilegible".
- [x] 2.2 Test rojo de `lastPracticeDay` y `record` e implementación: ida y vuelta, fecha ausente o ilegible como `null`,
  `null` si la lectura produce un error de E/S, y `record` sin error cuando la escritura falla. Escenario SR: "No se puede guardar la fecha".
- [x] 2.3 `./gradlew :core:data:check -q --console=plain` en verde.

## 3. :core:platform: reloj, alarma y notificación (tdd-implementer)

Nota: los textos van en este grupo porque el notificador no compila sin ellos. Los adaptadores de Android se prueban en el
grupo 4 (design D8).

- [x] 3.1 Test rojo `NativeLanguageNameTest` con los 7 idiomas del catálogo e implementación. Escenario SR: "Idioma destino e
  idioma de la interfaz".
- [x] 3.2 Crear `SystemClock` y `AlarmReminderScheduler` (design D5). Verificar: compila; comportamiento en 4.3.
- [x] 3.3 Añadir los textos en los 7 idiomas, el icono monocromo, `LocalizedContext` y `NotificationReminderNotifier`
  (design D5). Verificar: compila; comportamiento en 4.4.
- [x] 3.4 `./gradlew :core:platform:check -q --console=plain` en verde, sin traducciones ausentes en lint.

## 4. :app: receptor y cableado (tdd-implementer)

- [x] 4.1 Tests rojos `StudyReminderBroadcastsTest` y `LaunchBroadcastTest` (JVM) e implementación (design D6): la acción propia
  entrega, las cuatro del sistema programan y una desconocida no hace nada; si la entrega lanza una excepción, no se propaga y la
  difusión termina una sola vez. Escenarios SR: "Reinicio del móvil" y "Cambio de zona
  horaria".
- [x] 4.2 Test rojo `ScheduleReminderOnStartTest` (JVM) e implementación del observador, sin registrarlo todavía. Escenario SR: "La app pasa a primer plano".
- [x] 4.3 Añadir `ReminderModule`, `StudyReminderReceiver` y el manifiesto (design D6), y registrar `ScheduleReminderOnStart` en
  `MainActivity`. Test instrumentado
  `AlarmReminderSchedulerTest`: tras programar dos veces hay un solo `PendingIntent`, y ninguno tras cancelar.
  Comprobar que falla al quitar temporalmente la cancelación. Escenarios SR: "Cambiar la hora sustituye al programado" y
  "Desactivar cancela".
- [x] 4.4 Test instrumentado `NotificationReminderNotifierTest`, con el permiso concedido: título en español con `de-DE`, título
  en inglés con `ja-JP` y `fr-FR`, una sola notificación tras dos avisos y `canNotify` falso con el canal bloqueado. Comprobar
  que falla con un id de notificación variable. Escenarios SR: los tres de "Contenido de la notificación"; SS: "Notificaciones bloqueadas".
- [x] 4.5 `./gradlew :app:check :app:compileDebugAndroidTestKotlin -q --console=plain` en verde.

## 5. :core:domain: fecha de la última práctica (tdd-implementer)

Nota: cambia el constructor de `AnswerPhrase`, así que incluye el builder de `:core:testing` y los dos ficheros de
`:feature:session` que lo construyen: `PracticeSessionFixtures.kt` usa el builder y `PracticeSessionRouteTest.kt`, instrumentado,
fakes locales de `PracticeDayRepository` y `Clock` (design D2).

- [x] 5.1 Refactor en verde: crear `anAnswerPhrase` en `PracticeUseCaseBuilders.kt` y usarlo en los tests JVM que
  construyen `AnswerPhrase`. Verificar: `./gradlew :core:domain:test :feature:session:testDebugUnitTest -q --console=plain`.
- [x] 5.2 Añadir al constructor `PracticeDayRepository` y `Clock` sin usarlos, actualizar `PracticeSessionRouteTest`, y tests rojos en `AnswerPhraseTest` y
  `RevertLastAnswerTest`. Escenarios SR: "Un fallo cuenta como práctica", "Autoevaluación rechazada" y "Revertir no borra la
  fecha".
- [x] 5.3 Registrar la fecha tras `transact` (design D2). Tests en verde.
- [x] 5.4 `./gradlew :core:domain:check :feature:session:check :feature:session:compileDebugAndroidTestKotlin -q --console=plain`
  en verde.

## 6. :feature:settings: tarjeta del recordatorio (tdd-implementer)

Nota: los textos van en este grupo porque la tarjeta no compila sin ellos.

- [x] 6.1 Tests rojos en `SettingsViewModelTest` e implementación del estado, las acciones y los casos de uso (design D7).
  Incluir que, con el guardado suspendido, `ToggleReminder(true)` seguido de `Resume` mantiene el interruptor activado.
  Actualizar `SettingsRouteTest` con fakes locales para que compile. Escenarios SS: "Activar muestra la hora", "Aceptar una hora
  nueva", "Cambiar de idioma destino no cambia el recordatorio", "Recordatorio desactivado sin aviso" y "Volver con las
  notificaciones permitidas"; SR: "Desactivar conserva la hora".
- [x] 6.2 Añadir los textos en los 7 idiomas (design D7).
- [x] 6.3 Tests rojos en `SettingsScreenTest` y `StudyReminderCard` con interruptor, hora y posición. Escenarios SS:
  "Recordatorio desactivado", "Activar muestra la hora", "Formato de 12 horas" y "La tarjeta va encima de las filas de
  navegación".
- [x] 6.4 Tests rojos en `SettingsScreenTest` y el selector de hora y el aviso. Escenarios SS: "Aceptar una hora nueva",
  "Cancelar", "Notificaciones bloqueadas", "Recordatorio desactivado sin aviso" y "Abrir los ajustes del sistema" (callback).
- [x] 6.5 Tests rojos en `SettingsRouteTest`, con un `ActivityResultRegistry` falso, y la petición del permiso con
  `LifecycleResumeEffect`. Escenarios SS: los tres de "Permiso de notificaciones al activar" y "Volver con las notificaciones
  permitidas".
- [x] 6.6 `./gradlew :feature:settings:check :feature:settings:compileDebugAndroidTestKotlin -q --console=plain` en verde, sin traducciones ausentes en lint.

## 7. :app: ajustes de notificaciones del sistema (tdd-implementer)

- [x] 7.1 Test rojo instrumentado `NotificationSettingsNavigationTest`, como `AppRatingNavigationTest`, e implementación de
  `openNotificationSettings()` conectada en `FraseAFraseApp`. Escenario SS: "Abrir los ajustes del sistema".
- [x] 7.2 `./gradlew :app:check :app:compileDebugAndroidTestKotlin -q --console=plain` en verde.

## 8. Verificación (sesión principal)

- [x] 8.1 `./gradlew koverVerify -q --console=plain` en verde (tests, ktlint, detekt y lint los ejecuta `check` en el hook de cada
  commit).
- [x] 8.2 En el emulador, con la alarma comprobada en `adb shell dumpsys alarm`: llega la notificación sin haber practicado, no
  llega tras practicar, y sigue programada tras reiniciar y tras cambiar la zona horaria.
  Evidencia: verificación manual en emulador API 37 (2027-01-01).
- [x] 8.3 En el emulador, tocar la notificación. Escenarios SR: "App cerrada" y "App en segundo plano".
  Evidencia: verificación manual en emulador API 37 (2027-01-01).
- [x] 8.4 El manifiesto combinado de `release` solo añade `POST_NOTIFICATIONS` y `RECEIVE_BOOT_COMPLETED`, sin `INTERNET` ni
  alarmas exactas (`:app:processReleaseMainManifest`).
- [x] 8.5 ADR-0038 a `Aceptado` en el propio ADR y en `docs/adr/README.md`, y citarlo en la regla 4 de `CLAUDE.md`.

## Workflow follow-up

- Antes de subir el AAB 3: actualizar la política de privacidad (`fraseafrase-web/privacy/index.html`, es y en) con los dos
  permisos y la fecha de la última práctica guardada en el dispositivo.
