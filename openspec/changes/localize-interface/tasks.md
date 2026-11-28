# Tasks

Nombres abreviados: IL = `specs/interface-localization/spec.md`, LB = `specs/level-badges/spec.md`.

## 1. Insignias como recursos (`:core:designsystem`)

- [x] 1.1 Test JVM en rojo: `levelBadgeLabelRes` devuelve un recurso por nivel 0-5 y `null` fuera de rango (LB, escenarios de nivel 0-5).
- [x] 1.2 Implementar `levelBadgeLabelRes` y las cadenas en español; `levelBadgeLabel` se mantiene de momento (design D2).
- [x] 1.3 Test instrumentado en rojo: nivel 2 con la interfaz en inglés muestra "Silver" (LB "Insignia en el idioma de la interfaz"); fijar `es-ES` en los tests de textos del módulo (design D6).
- [x] 1.4 `DsLevelBadge` y `DsLevelBadgeChange` usan el recurso; añadir `values-en` con las seis insignias para pasar 1.3.

## 2. Estado de práctica (`:feature:session`)

- [x] 2.1 Adaptar los tests de ViewModel a `nextLevel: Int` y sin `badgeLabel`; deben fallar al compilar (IL "Faltan varios aciertos en español").
- [x] 2.2 Sustituir `nextLevelBadgeLabel` por `nextLevel` y eliminar `BadgeChange.badgeLabel`; la pantalla resuelve el nombre (design D3). Actualizar también las fixtures y los tests de androidTest (`PracticeSessionScreenFixtures`, `PracticeSessionScreenTest`) y compilar con `:feature:session:compileDebugAndroidTestKotlin`.
- [x] 2.3 Refactor sin comportamiento: quitar los `pt-PT` por defecto y el campo del ViewModel; actualizar fixtures (design D5).

## 3. Aviso y plurales de práctica (`:feature:session`)

- [x] 3.1 Test JVM en rojo de `highlightedSegments`, incluido el orden invertido (IL "Destacados según el orden de la traducción").
- [x] 3.2 Implementar `highlightedSegments`.
- [x] 3.3 Test instrumentado en rojo: "Te falta 1 acierto…" y "Te faltan 2 aciertos…" (IL "Falta un acierto en español", "Faltan varios aciertos en español"); fijar `es-ES` en los tests del módulo.
- [x] 3.4 Sustituir las dos cadenas troceadas por un `plurals` y usar `highlightedSegments` (design D4).

## 4. Limpieza del design system (`:core:designsystem`)

- [x] 4.1 Borrar `levelBadgeLabel` y su test JVM; en `DsLevelBadgeChangeTest` sustituir sus usos por los literales en español (idioma fijado en 1.3) y compilar con `:core:designsystem:compileDebugAndroidTestKotlin` (design D2).

## 5. Plurales y estado de progreso (`:feature:progress`)

- [x] 5.1 Fijar `es-ES` en los tests del módulo y escribir en rojo el de "1 frase" (IL "Una sola frase en un nivel").
- [x] 5.2 Pasar los dos formatos de cantidad a `plurals`.
- [x] 5.3 Refactor sin comportamiento: quitar el `pt-PT` por defecto de `ProgressUiState.Content` y actualizar los tests (design D5).

## 6. Tests de ajustes (`:feature:settings`)

- [x] 6.1 Fijar `es-ES` en los tests de textos del módulo (design D6).

## 7. Traducciones (contenido, sin TDD, sesión principal)

- [x] 7.1 `values-{pt,en,fr,de,it,ru}` de `:core:designsystem` con la tabla de design D2.
- [x] 7.2 `values-{…}` de `:feature:session`, con plurales.
- [x] 7.3 `values-{…}` de `:feature:progress`, con plurales.
- [x] 7.4 `values-{…}` de `:feature:settings`.
- [x] 7.5 `values-{…}` de `:app`.
- [x] 7.6 `localeFilters` con los siete idiomas en `:app` (design D1).
- [x] 7.7 `check` de los módulos tocados sin `MissingTranslation`, `MissingQuantity` ni `StringFormatMatches` (IL "Ningún idioma tiene textos sin traducir"). Comprobar con una mutación (quitar una cadena de un `values-xx` de un módulo de librería y verificar que `:<módulo>:lint` falla) y dejar la evidencia aquí.
  - Evidencia (2026-11-28): sin `settings_title` en `feature/settings/.../values-de`, `:feature:settings:lint` falla con `"settings_title" is not translated in "de" (German) [MissingTranslation]`; restaurada. `check` en verde sin avisos de traducción.

## 8. Escenarios por idioma de práctica (`:feature:session`)

Nota (grupos 8 a 11): son pruebas de aceptación sobre las traducciones del grupo 7, así que no tienen fase roja previa.
Nota (grupo 11): la parte de `FraseAFraseAppTest` con textos leídos por `getString` conviene hacerla antes del grupo 7,
para que no falle en un emulador `en-US` entre grupos; el escenario "Navegación en inglés" sí va después.

- [x] 8.1 Práctica en alemán (IL "Práctica en alemán").

## 9. Escenarios por idioma de progreso (`:feature:progress`)

- [x] 9.1 Progreso en italiano y plurales en ruso (IL "Progreso en italiano", "Formas plurales del ruso").

## 10. Escenarios por idioma de ajustes (`:feature:settings`)

- [x] 10.1 Francés, `en-US`, `pt-BR` y `ja-JP` (IL "Ajustes en francés" y escenarios de "Idioma de la interfaz según el dispositivo").
- [x] 10.2 Nombres de idiomas sin traducir (IL "Los nombres de los idiomas no se traducen").

## 11. Escenarios por idioma de la app (`:app`)

- [x] 11.1 Navegación en inglés y `FraseAFraseAppTest` con textos leídos de recursos (IL "Navegación en inglés", design D6).

## 12. Verificación (sesión principal)

- [x] 12.1 `./gradlew check` y `./gradlew koverVerify`.
- [x] 12.2 Tests instrumentados de las clases tocadas, filtrados por clase.
- [x] 12.3 Búsqueda de textos y etiquetas de idioma fijos en `src/main` de las features (fuera de previews), excluido el mapeo de nombres de idioma de `:feature:settings` (fuera de alcance).
- [x] 12.4 Revisión en dispositivo: alemán y ruso (cortes y fuente) y listas `[es-MX, en-US]`, `[eu-ES, en-US]` y `[ja-JP, en-US]` (design, Risks).

## 13. Español completo sin idioma traducido (`:app`, bloqueante B1 de la revisión)

- [x] 13.1 En rojo, test JVM de la función que decide si hay que forzar `es-ES`: `ja-JP` y `[ja-JP, ko-KR]` y `eu-ES` sí; `[ja-JP, en-US]` y `es-MX` no (design D8).
- [x] 13.2 En rojo, test instrumentado: con un `Context` en `ja-JP` adaptado como lo hace la Activity, el plural de 1 frase de `:feature:progress` es "1 frase" (IL "Plural con un idioma de dispositivo sin traducción").
- [x] 13.3 Implementar la función y aplicarla en `MainActivity.attachBaseContext`, conservando el resto de la configuración y sin tocar `LocaleList.getDefault()`.

## 14. Inglés como recursos por defecto (contenido, sesión principal)

PC = `specs/phrase-catalog/spec.md`.

Decisión del usuario posterior a la revisión (design D1). Sustituye lo que los grupos 7, 10 y 13 dan por supuesto
sobre el español como valor por defecto.

- [x] 14.1 En rojo, en `:feature:settings`: el test de `ja-JP` pasa a esperar "Settings" (y se renombra, hoy `...thenTitleIsInSpanish`). Añadir el de `es-MX` con "Ajustes", que es de no regresión y no tiene fase roja (IL "Idioma sin traducción", "Español de otra región").
- [x] 14.2 En los cinco módulos con textos, mover `values/strings.xml` a `values-es/` y `values-en/strings.xml` a `values/` (design D1). En `values-es` de `:feature:session` y `:feature:progress`, añadir `many` (mismo texto que `other`) a los tres plurales.
- [x] 14.3 `check` de los cinco módulos sin avisos de traducción ni de plurales.

## 15. `en-GB` como idioma por defecto (`:app`)

- [ ] 15.1 En rojo, adaptar los tests de D8: la función fuerza `en-GB` y el plural de 1 frase con `ja-JP` es "1 phrase" (IL "Plural con un idioma de dispositivo sin traducción").
- [ ] 15.2 Aplicar `en-GB` en `InterfaceLocale.kt`, renombrando lo que mencione el español (design D8).
- [ ] 15.3 En rojo, `PersistenceWiringTest` espera `en-GB` como origen por defecto (PC "La app usa en-GB como idioma de origen por defecto").
- [ ] 15.4 Cambiar `provideDefaultSourceLocale` a `en-GB` (design D9).

## 16. Documentación y verificación (sesión principal)

- [ ] 16.1 `docs/plan-mvp.md`: actualizar D2 y la fila A8 con el inglés como valor por defecto.
- [ ] 16.2 `./gradlew check` y `./gradlew koverVerify`.
- [ ] 16.3 Clases instrumentadas de `:app`, de `:core:designsystem` y de las features con textos, de una en una.
- [ ] 16.4 Revisión en dispositivo: `[ja-JP]` (interfaz y frases en inglés), `[es-MX]` (en español) y `[en-US, es-ES]` (en inglés).
