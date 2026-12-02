# Tasks: add-pack-indicators

- Specs: `specs/phrase-indicators/spec.md` (PI), `specs/practice-session/spec.md` (PS). Diseño: `design.md` (D1–D3).
- Paquete base: `com.dalmuina.fraseafrase.<módulo>`.

## 1. Origen y frase nueva en `PracticeItem` (`:core:domain`)

> Nota: los tests usan `FakePracticeRepository`, `FakeCatalogRepository` y `CatalogPhraseBuilders` de `:core:testing`,
> que ya bastan.

- [x] 1.1 Test rojo en `practice/ObtainPracticeSessionTest.kt`: una entrada sin `answerHistory` da `isNew = true`; una
  con `answerHistory` (fallo en una sesión anterior, nivel 0) da `isNew = false`; una frase con
  `catalogSource = PhraseSource.Pack(PackId("p1"))` da ese mismo `catalogSource`, y una de la base da
  `PhraseSource.Base`. Escenarios: PI "Una frase nunca autoevaluada muestra "Nueva"", "Una frase de nivel 0
  autoevaluada en una sesión anterior muestra "sin rango"", "Una frase de paquete muestra "Paquete"", "Una frase de la
  base no muestra marca de origen". Verifica: no compila porque `PracticeItem` no tiene `isNew` ni `catalogSource`.
- [x] 1.2 Añadir `catalogSource` e `isNew` a `PracticeItem` con valores por defecto y rellenarlos en
  `ObtainPracticeSession.items` (D1). Verifica: 1.1 en verde y `./gradlew :core:domain:check`.

## 2. Marcas `Ds` (`:core:designsystem`)

- [x] 2.1 Test rojo instrumentado `component/DsPhraseTagTest.kt` (`androidTest`, `LocalizedContent` en español):
  `DsNewPhraseBadge` muestra "Nueva" y un nodo con tag `ds-new-phrase-badge-icon`; `DsPackBadge` muestra "Paquete" y
  un nodo con tag `ds-pack-badge-icon`; los dos tags de icono son distintos. Escenarios: PI "Cada marca tiene icono y
  texto", "Las dos marcas no comparten icono". Verifica: no compila porque no existen los componentes.
- [x] 2.2 Crear `ic_new_phrase.xml`, `ic_pack.xml`, los textos `ds_new_phrase_badge`/`ds_pack_badge` en `values` y en
  los seis `values-<idioma>`, y `DsPhraseTag.kt` con `DsNewPhraseBadge`, `DsPackBadge` y su `@PreviewLightDark` (D2).
  Verifica: 2.1 en verde (`-Pandroid.testInstrumentationRunnerArguments.class=...DsPhraseTagTest`) y
  `./gradlew :core:designsystem:check`. Los textos van en la misma tarea porque `DsPhraseTag.kt` los referencia
  (`R.string`) y no compila sin ellos.

## 3. Cabecera de la tarjeta (`:feature:session`)

> Nota: los tests instrumentados amplían la fixture `item()` de `PracticeSessionScreenFixtures.kt` con `isNew` y
> `catalogSource`. Los unitarios usan `activeBatchSnapshot`/`sessionViewModel` de `PracticeSessionFixtures.kt`.

- [x] 3.1 Tests rojos instrumentados en `PracticeSessionScreenTest.kt`: frase nueva muestra
  `practice_new_phrase_badge` con "Nueva" y no "sin rango", también revelada; frase de paquete de nivel 2 muestra
  "Plata" y `practice_pack_badge` con "Paquete"; frase nueva de paquete muestra las dos marcas; frase de la base sin
  `practice_pack_badge`; con la interfaz en inglés, "New" y "Pack". Escenarios: PI "Una frase nunca autoevaluada
  muestra "Nueva"", "La marca "Nueva" se mantiene al revelar", "Una frase de paquete muestra "Paquete"", "Una frase de
  paquete nunca autoevaluada muestra "Nueva" y "Paquete"", "Una frase de la base no muestra marca de origen", "Marca
  "Nueva" en el idioma de la interfaz", "Marca "Paquete" en el idioma de la interfaz"; PS "Insignia sin rango en nivel
  0". Verifica: falla porque la cabecera no pinta las marcas.
- [x] 3.2 Pintar las marcas en `PhraseCardHeader` (D3) y añadir a `PracticeSessionScreenPreviews.kt` una preview con
  frase nueva de paquete. Verifica: 3.1 en verde (clase filtrada).
- [x] 3.3 Tests unitarios en `PracticeSessionViewModelTest.kt` y `PracticeSessionRevertTest.kt`: tanda A (sin
  registro) y B; tras acierto de A y de B, `current` es A con `isNew = false`; ídem con fallo de A; la primera
  autoevaluación de A deja `badgeChange == null` y avanza a B; tras revertir el primer acierto de A, `current` es A con
  `isNew = true`; con A de paquete y B de la base, tras autoevaluar A `current.catalogSource` es `Base`. Escenarios: PI
  "Tras un primer acierto la frase muestra "sin rango"", "Tras un primer fallo la frase muestra "sin rango"", "La
  primera autoevaluación no muestra transición de insignia", "Revertir la primera autoevaluación vuelve a mostrar
  "Nueva"", "La marca de paquete cambia con la frase mostrada". Verifica: deben pasar en verde sin cambios de
  producción, porque el comportamiento sale de D1 y de la recarga existente (ver design, Context); si alguno falla,
  parar y avisar. Comprobar por mutación (forzar `isNew = true` en `ObtainPracticeSession`) que los de `isNew` fallan, y
  anotarlo aquí como evidencia, nombrando los tests que fallan; hacer lo mismo con la mutación contraria
  (`isNew = false` forzado).
  Evidencia (mutación en `ObtainPracticeSession`): con `isNew = true` forzado fallan `PracticeSessionIndicatorsTest` "...hit and the batch comes back..." y "...missed and the batch comes back..."; con `isNew = false` forzado fallan esa misma de acierto y `PracticeSessionRevertTest` "given a first hit on a new phrase when reverting...".
- [x] 3.4 `./gradlew :feature:session:check`.

## 4. Verificación final (sesión principal)

- [ ] 4.1 `./gradlew check -PwarningsAsErrors=true` y `./gradlew koverVerify` en verde.
- [ ] 4.2 Revisar en el emulador una frase nueva de paquete (`debug`) en claro y oscuro, en español y alemán, y que la
  cabecera cabe con el botón de escuchar visible.
