# Tasks

Escenarios: `specs/settings-screen/spec.md`, requisito "Acceso a la política de privacidad". Los tests instrumentados
necesitan un emulador y se ejecutan filtrados por clase.

## 1. :feature:settings: fila de la política (tdd-implementer)

- [x] 1.1 Para poder compilar el test: añadir `onOpenPrivacyPolicy: () -> Unit = {}` a `SettingsScreen` (sin usarlo
  todavía) y `settings_privacy_policy` en los 7 `strings.xml` (textos en design D4). Verificar:
  `./gradlew :feature:settings:assembleDebug -q --console=plain`.
- [x] 1.2 Tests rojos en `SettingsScreenTest.kt`, con el tag `settings-privacy-policy`: aparece sin paquetes; está debajo de
  `settings-pack-store` con `showPackStore = true`; al tocarla se llama una vez al callback. Escenarios: "La fila aparece
  sin paquetes", "La fila es la última" y "Tocar la fila abre la política". Comprobar que fallan porque no existe el nodo.
- [x] 1.3 Extraer `NavigationRowCard` de `PackStoreCard` y añadir la fila al final de `LoadedContent` (design D3); pasar
  el callback desde `SettingsRoute` y actualizar su KDoc. `SettingsScreenTest` completo en verde, incluidos los tests de
  la tienda.
- [x] 1.4 `./gradlew :feature:settings:check -q --console=plain` en verde, sin traducciones ausentes en lint.

## 2. :app: apertura de la URL (tdd-implementer)

- [ ] 2.1 Test rojo `app/src/test/kotlin/com/dalmuina/fraseafrase/ui/PrivacyPolicyTest.kt` con un `UriHandler` falso: se
  abre exactamente la URL de la spec una vez; si `openUri` lanza `IllegalArgumentException`, no se propaga. Escenarios:
  "Tocar la fila abre la política" y "Ninguna app puede abrir la política". Para que el rojo sea de comportamiento y no
  de compilación, crear `ui/PrivacyPolicy.kt` con la función llamando a `openUri("")` y sin captura.
- [ ] 2.2 Completar `openPrivacyPolicy()` y `PRIVACY_POLICY_URL` (design D2). `PrivacyPolicyTest` en verde.
- [ ] 2.3 Test rojo `app/src/androidTest/kotlin/com/dalmuina/fraseafrase/ui/PrivacyPolicyNavigationTest.kt`
  (`@HiltAndroidTest`, `MainActivity`, `ActivityMonitor` de design D5, retirado en `@After`): abrir Ajustes, tocar la fila y
  comprobar una apertura y que la fila sigue en pantalla. Escenario: "Tocar la fila abre la política". Comprobar que
  falla con 0 aperturas.
- [ ] 2.4 Conectar `onOpenPrivacyPolicy` en `FraseAFraseApp` con `LocalUriHandler.current`. `PrivacyPolicyNavigationTest` y
  `StoreNavigationTest` en verde.
- [ ] 2.5 `./gradlew :app:check -q --console=plain` en verde.

## 3. Documentación (sesión principal)

- [ ] 3.1 `docs/release.md`: sección "Política de privacidad" con la URL, el repo `fraseafrase-web` y el aviso de revisar el
  texto si cambian los permisos, los datos guardados o las librerías, y de mantener igual la URL en la app y en Play
  Console. Verificar que coincide con `PRIVACY_POLICY_URL`.

## 4. Verificación (sesión principal)

- [ ] 4.1 `./gradlew koverVerify -q --console=plain` en verde (tests, ktlint, detekt y lint los ejecuta `check` en el hook
  de cada commit).
- [ ] 4.2 El manifiesto fusionado de `release` (`./gradlew :app:processReleaseManifest`) sigue sin `INTERNET`.
- [ ] 4.3 En el emulador, tocar la fila abre la página publicada y "atrás" vuelve a Ajustes.
