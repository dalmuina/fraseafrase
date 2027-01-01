# Tasks

Escenarios: `specs/settings-screen/spec.md`, requisitos "Acceso a valorar la app" y "Acceso a Cómo funciona". Los tests
instrumentados necesitan un emulador y se ejecutan filtrados por clase, con `ANDROID_SERIAL` fijado al emulador.

## 1. :feature:settings: fila de valorar (tdd-implementer)

Nota: las 7 cadenas de `settings_rate_app` van en este grupo, y no en uno de contenido, porque la fila no compila sin ellas.

- [x] 1.1 Para poder compilar el test: añadir `onOpenAppRating: () -> Unit = {}` a `SettingsScreen` (sin usarlo todavía) y
  `settings_rate_app` en los 7 `strings.xml` (textos en design D4). Verificar:
  `./gradlew :feature:settings:assembleDebug -q --console=plain`.
- [x] 1.2 Tests rojos en `SettingsScreenTest.kt`, con el tag `settings-rate-app`: sin paquetes está entre
  `settings-how-it-works` y `settings-privacy-policy`; al tocarla se llama una vez al callback; los dos tests de posición de
  "Cómo funciona" comparan con la fila nueva. Escenarios: "Valorar la app aparece sin paquetes", "Tocar la fila abre la
  ficha de Google Play", "Cómo funciona aparece sin paquetes" y "Cómo funciona va debajo de la tienda". Comprobar que
  fallan porque no existe el nodo.
- [x] 1.3 Añadir la fila en `LoadedContent` (design D1), pasar el callback desde `SettingsRoute` y actualizar los KDoc.
  `SettingsScreenTest` completo en verde.
- [x] 1.4 `./gradlew :feature:settings:check -q --console=plain` en verde, sin traducciones ausentes en lint.

## 2. :app: apertura de la ficha (tdd-implementer)

- [x] 2.1 Refactor con `PrivacyPolicyTest` en verde antes y después: extraer `openUriOrIgnore` a `ui/ExternalLinks.kt`
  (design D3).
- [x] 2.2 Test rojo `app/src/test/kotlin/com/dalmuina/fraseafrase/ui/AppRatingTest.kt` con un `UriHandler` falso: se abre
  exactamente la URL de la spec una vez; si `openUri` lanza `IllegalArgumentException`, no se propaga. Escenarios: "Tocar
  la fila abre la ficha de Google Play" y "Ninguna app puede abrir la ficha". Para que el rojo sea de comportamiento,
  crear `ui/AppRating.kt` con la función llamando a `openUri("")` y sin captura.
- [x] 2.3 Completar `APP_RATING_URL` y `openAppRating()` (design D2). `AppRatingTest` en verde.
- [x] 2.4 Test rojo `app/src/androidTest/kotlin/com/dalmuina/fraseafrase/ui/AppRatingNavigationTest.kt` (design D5): abrir
  Ajustes, tocar la fila y comprobar una apertura y que la fila sigue en pantalla. Escenario: "Tocar la fila abre la ficha
  de Google Play". Comprobar que falla con 0 aperturas.
- [x] 2.5 Conectar `onOpenAppRating` en `FraseAFraseApp`. `AppRatingNavigationTest` y `PrivacyPolicyNavigationTest` en verde.
- [x] 2.6 `./gradlew :app:check -q --console=plain` en verde.

## 3. Verificación (sesión principal)

- [ ] 3.1 `./gradlew koverVerify -q --console=plain` en verde (tests, ktlint, detekt y lint los ejecuta `check` en el hook
  de cada commit).
- [ ] 3.2 En el emulador, tocar la fila abre Google Play o el navegador, y "atrás" vuelve a Ajustes.
