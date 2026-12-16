# Tasks

Escenarios: `specs/welcome/spec.md` (W), `specs/app-navigation/spec.md` (N) y `specs/settings-screen/spec.md` (S). Los
tests instrumentados necesitan un emulador y se ejecutan filtrados por clase. "Rojo → verde" significa escribir el test,
ver que falla por el motivo esperado y solo entonces implementar.

## 1. :core:domain: puerto y casos de uso (tdd-implementer)

Incluye un fake en `:core:testing`, que los tests del grupo necesitan para compilar.

- [x] 1.1 Crear el puerto `WelcomeRepository` (design D1) y `FakeWelcomeRepository(completed: Boolean = false)` en
  `:core:testing`. Verificar: ambos módulos compilan.
- [x] 1.2 Tests rojos de `CompleteWelcome`: activa el idioma, guarda el nivel y marca como completada (W "La primera tanda
  usa lo elegido"); conserva N (W "Se conserva el tamaño de tanda"); con el idioma de origen no guarda nada (W "El idioma
  del dispositivo cambia durante la bienvenida"); si falla el guardado de ajustes, no marca como completada (design D1).
- [x] 1.3 Implementar `CompleteWelcome` hasta poner 1.2 en verde.
- [x] 1.4 Rojo → verde de `ObserveWelcomeCompleted`: emite `false` y, tras completar, `true` (W "Primer arranque" y
  "Arranque con la bienvenida completada").
- [x] 1.5 `./gradlew :core:domain:check :core:testing:check -q --console=plain` en verde.

## 2. :core:data: persistencia (tdd-implementer)

- [x] 2.1 Tests rojos en `DataStoreWelcomeDataSourceTest`: sin dato → `false` (W "Primer arranque"); marcada y releída con
  otra instancia de la fuente → `true` (W "Arranque con la bienvenida completada"); clave de otro tipo → `false`; lectura
  con `IOException` → `true` (W "Almacén ilegible"); marcar no cambia los ajustes guardados (W "Usuario que ya practicaba
  antes de existir la bienvenida").
- [x] 2.2 Implementar `DataStoreWelcomeDataSource` y pasar `settingsDataStore` a `internal` (design D2). 2.1 en verde.
- [x] 2.3 `./gradlew :core:data:check -q --console=plain` en verde.

## 3. :core:designsystem: componentes promocionados (tdd-implementer)

- [x] 3.1 Rojo → verde en `DsLanguageOptionsTest`: con `selectedCode = null` se ve el `placeholder` y ninguna opción está
  seleccionada (W "Sin idioma preseleccionado"; design D3).
- [x] 3.2 Rojo → verde de `dsLanguageOption` con los siete códigos y uno desconocido (spec vigente `interface-localization`,
  "Los nombres de los idiomas no se traducen").
- [x] 3.3 Rojo → verde de `DsSegmentedOptions`: marca la opción elegida y notifica la pulsada (W "Cambiar el nivel"), con el
  aspecto de `CefrLevelButton` y `@PreviewLightDark`.
- [x] 3.4 `./gradlew :core:designsystem:check -q --console=plain` en verde.

## 4. Módulo y textos (sesión principal)

Contenido, sin TDD. Toca varios módulos porque el módulo vacío y los textos deben existir para compilar los grupos 5 a 8.

- [x] 4.1 Crear `:feature:welcome` (`build.gradle.kts` como el de `:feature:store`) e incluirlo en `settings.gradle.kts` y
  en el `kover` del `build.gradle.kts` raíz. La dependencia de `:app` llega en 8.1, con el enlace de Hilt: antes, el
  grafo de `:app` no compilaría. Verificar: `./gradlew :feature:welcome:assembleDebug`.
- [x] 4.2 Añadir los textos de design D7 en los 7 idiomas: `welcome_*` en `:feature:welcome` y `settings_how_it_works` en
  `:feature:settings`. Verificar: el lint de ambos módulos no informa de traducciones ausentes.

## 5. :feature:settings: componentes promocionados y fila (tdd-implementer)

- [x] 5.1 Usar `dsLanguageOption` y `DsSegmentedOptions` en Ajustes y borrar `LanguageTagDsLanguageOptionMapping.kt`, su test
  y `CefrLevelButton`. Verificar: `SettingsScreenTest` y `SettingsRouteTest` siguen en verde.
- [x] 5.2 Tests rojos en `SettingsScreenTest`, con el tag `settings-how-it-works`: sin paquetes aparece encima de
  `settings-privacy-policy`; con paquetes va entre las otras dos filas; al tocarla llama una vez a `onOpenHowItWorks` (S
  "Cómo funciona aparece sin paquetes", "Cómo funciona va debajo de la tienda" y "Tocar la fila abre la explicación").
- [x] 5.3 Añadir la fila con `NavigationRowCard` y el callback en `SettingsScreen` y `SettingsRoute`. 5.2 en verde.
- [x] 5.4 `./gradlew :feature:settings:check -q --console=plain` en verde.

## 6. :feature:welcome: ViewModel (tdd-implementer)

- [ ] 6.1 Rojo → verde de las páginas: avanzar, saltar y volver (W "Avanzar", "Saltar la explicación", "Volver desde la
  segunda página" y "Volver desde la elección tras saltar"). Un `WelcomeViewModel` nuevo con el mismo repositorio, tras
  elegir idioma sin pulsar "Empezar", empieza en `Translate` con la bienvenida sin completar (W "Cerrar la app a medias").
- [ ] 6.2 Rojo → verde de la elección de idioma (W "Sin idioma preseleccionado", "Usuario con un idioma destino guardado" y
  "Elegir un idioma activa Empezar").
- [ ] 6.3 Rojo → verde del nivel (W "Nivel inicial de un idioma sin ajustes", "Nivel guardado de un idioma" y "Cambiar el
  nivel").
- [ ] 6.4 Rojo → verde de `Start` (W "La primera tanda usa lo elegido", "Nada se guarda antes de Empezar", "Pulsar Empezar dos
  veces" y "El idioma del dispositivo cambia durante la bienvenida").
- [ ] 6.5 `./gradlew :feature:welcome:check -q --console=plain` en verde.

## 7. :feature:welcome: pantallas (tdd-implementer)

- [ ] 7.1 Tests rojos en `WelcomeScreenTest`: títulos, textos y acciones de las dos primeras páginas (W "Contenido de la
  primera página" y "Contenido de la segunda página"); en la elección sin idioma, nivel oculto y "Empezar" desactivado (W
  "Nivel oculto sin idioma" y "Sin idioma preseleccionado").
- [ ] 7.2 Implementar `ExplanationPage`, `WelcomeScreen` y `WelcomeRoute` con `BackHandler` (design D4) y
  `@PreviewLightDark`. 7.1 en verde.
- [ ] 7.3 Tests rojos en `HowItWorksRouteTest`, que comprueban también que no hay "Saltar" (W "Recorrido completo", "Cómo
  funciona vuelve a la primera página" y "Cómo funciona vuelve a Ajustes").
- [ ] 7.4 Implementar `HowItWorksRoute`. 7.3 en verde.
- [ ] 7.5 `./gradlew :feature:welcome:check -q --console=plain` en verde.

## 8. :app: arranque y navegación (tdd-implementer)

- [ ] 8.1 Rojo → verde en `PersistenceWiringTest`: `WelcomeRepository` se resuelve con el grafo real. Para el verde,
  crear `WelcomeModule` y añadir `implementation(projects.feature.welcome)` a `:app`, en el mismo paso.
  Pasar los tres tests que abren `MainActivity` a `InMemoryWelcomeRepository(completed = true)` (design D6); siguen en
  verde.
- [ ] 8.2 Rojo → verde de `StartViewModel`: `Loading` antes del primer valor, `Welcome` con `false` y `Main` al pasar a `true`
  (W "Primer arranque"; N "Arranque muestra la práctica seleccionada").
- [ ] 8.3 Tests rojos en `WelcomeNavigationTest`: primera página sin barra inferior (W "Primer arranque"); volver desde la
  primera no se intercepta (W "Volver desde la primera página"); tras "Saltar", `Espresso.pressBack()` muestra la segunda
  página y otro la primera (W "Volver desde la elección tras saltar" y "Volver desde la segunda página"); recrear
  la actividad conserva página y elección (W "Giro en la página de elección"); "Empezar" lleva a Practicar con una frase del idioma y nivel elegidos (N "Completar la bienvenida
  lleva a la práctica"; W "La primera tanda usa lo elegido").
- [ ] 8.4 Implementar `FraseAFraseRoot` y usarlo en `MainActivity` (design D5). 8.3 en verde.
- [ ] 8.5 Rojo → verde en `HowItWorksNavigationTest` (S "Tocar la fila abre la explicación" y "Cambiar de pestaña cierra la
  explicación"): sustituir `isStoreOpen` por `SettingsDestination` y conectar `HowItWorksRoute`. `StoreNavigationTest` sigue
  en verde.
- [ ] 8.6 `./gradlew :app:check -q --console=plain` en verde.

## 9. Documentación (sesión principal)

- [ ] 9.1 `docs/plan-mvp.md`: anotar la bienvenida como hecha y quitar el pendiente sobre el escenario "Registro vacío".
  `CLAUDE.md`: añadir `:feature:welcome` al mapa de módulos. Verificar con Grep.

## 10. Verificación (sesión principal)

- [ ] 10.1 `./gradlew koverVerify -q --console=plain` en verde (tests, ktlint, detekt y lint los ejecuta `check` en el hook
  de cada commit).
- [ ] 10.2 En el emulador, con los datos de la app borrados: completar la bienvenida, cerrar y reabrir (W "Arranque con la
  bienvenida completada"), y repetir cerrando a medias (W "Cerrar la app a medias").
- [ ] 10.3 En el emulador, con letra grande y en alemán y ruso: los textos no se cortan y los botones siguen visibles; en
  claro y en oscuro, nada queda bajo las barras del sistema y el texto se lee bien.
