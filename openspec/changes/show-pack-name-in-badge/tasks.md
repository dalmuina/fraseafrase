# Tasks

Escenarios: `specs/phrase-indicators/spec.md`. Los tests instrumentados necesitan un emulador y se ejecutan filtrados por
clase.

## 1. :core:domain: nombre del paquete en la sesión (tdd-implementer)

Nota: el constructor de `ObtainPracticeSession` cambia, así que 1.1 toca también los tests de `:core:data` y
`:feature:session` que lo construyen. Solo se les añade el argumento.

- [x] 1.1 Para poder compilar los tests: añadir `packName: String? = null` a `PracticeItem` (sin rellenarlo todavía) y el
  parámetro `packRepository: PackRepository` a `ObtainPracticeSession`. Ajustar las llamadas con `FakePackRepository()`
  en `ObtainPracticeSessionTest`, `ConcurrentObtainPracticeSessionTest`, `PracticeRestartTest` y
  `PracticeSessionFixtures.kt`, y con un doble local como los demás en `PracticeSessionRouteTest` (androidTest).
  Verificar: `./gradlew :core:data:compileDebugUnitTestKotlin :feature:session:compileDebugUnitTestKotlin
  :feature:session:compileDebugAndroidTestKotlin -q --console=plain`.
- [x] 1.2 Tests rojos en `ObtainPracticeSessionTest.kt`: una frase de paquete registrado lleva su nombre; una de un paquete
  sin registrar lleva su id; una de la base lleva `null` aunque haya paquetes registrados (este nace en verde).
  Escenarios: "Una frase de paquete muestra el nombre de su paquete", "Paquete sin nombre disponible" y "Una frase de la
  base no muestra marca de origen". Comprobar que los dos primeros fallan porque `packName` es `null`.
- [x] 1.3 Rellenar `packName` en `ObtainPracticeSession` (design D1) y actualizar su KDoc y el de `PracticeItem`.
  `ObtainPracticeSessionTest` en verde.
- [x] 1.4 `./gradlew :core:domain:check :core:data:check :feature:session:check -q --console=plain` en verde.

## 2. :core:designsystem y :feature:session: marca con el nombre (tdd-implementer)

Nota: se unen dos módulos porque cambiar la firma de `DsPackBadge` rompe la tarjeta, su única usuaria. 2.5 retira además
un campo de `:core:domain` que hasta entonces usa la tarjeta.

- [x] 2.1 Para poder compilar los tests: `DsPackBadge(name: String, modifier: Modifier = Modifier)` sin usar `name`
  todavía; la tarjeta le pasa `item.packName.orEmpty()` y la preview de `DsPhraseTag.kt`, un nombre de ejemplo.
  `indicatorItem` (`PracticeSessionScreenFixtures.kt`) acepta `packName` además de `catalogSource`; hasta 2.5 los tests
  de paquete pasan los dos, porque la tarjeta aún decide por `catalogSource`. Verificar:
  `./gradlew :core:designsystem:assembleDebug :feature:session:assembleDebug -q --console=plain`.
- [x] 2.2 Tests rojos. `DsPhraseTagTest`: la marca muestra "Viajes" y su icono tiene la descripción "Paquete"; ajustar también
  la llamada del test de iconos distintos. `PracticeSessionIndicatorsScreenTest`: "Plata" y "Viajes" sin el texto
  "Paquete"; "Viajes" también con la frase revelada; "Nueva" y "Viajes" en una frase nueva; sin marca en la base (nace
  en verde); sustituir la aserción de "Pack" en inglés por la descripción accesible "Pack" del icono. Escenarios: los
  tres primeros y "Una frase de la base no muestra marca de origen" de "Marca con el nombre del paquete", y los de
  "Marcas distinguibles sin depender del color". Comprobar que fallan porque se pinta el texto genérico.
- [x] 2.3 Pintar `name` y la descripción del icono en `DsPackBadge` (design D3); la tarjeta muestra la marca si
  `packName != null`. Actualizar los KDoc y las dos previews (`DsPhraseTag.kt`, `PracticeSessionScreenPreviews.kt`). Las
  dos clases de 2.2 en verde.
- [x] 2.4 Test rojo en `PracticeSessionIndicatorsTest.kt`, con `FakePackRepository` en `SessionEnvironment`: tras cambiar
  el nombre registrado de "Viajes" a "Travel" con el mismo texto de origen, `Resume` deja `packName` en "Travel".
  Escenario: "El nombre se actualiza al cambiar el idioma del dispositivo". Comprobar que falla porque sigue en
  "Viajes" y después añadir `packName` a `LoadedItem` (design D4).
- [x] 2.5 Retirar `catalogSource` de `PracticeItem` (design D2) y sus usos en `PracticeSessionScreenPreviews.kt`,
  `PracticeSessionScreenFixtures.kt` (`packSource` e `indicatorItem`) y `PracticeSessionIndicatorsScreenTest`. En
  `PracticeSessionIndicatorsTest`, el test de cambio de frase pasa a tres frases (A "Viajes", B "Negocios", C base) y
  comprueba `packName`; nace en verde, porque el comportamiento lo introdujo 1.3. En `ObtainPracticeSessionTest`, quitar
  las aserciones de `catalogSource` que ya cubre 1.2. Escenario: "La marca de paquete cambia con la frase mostrada".
  Verificar con Grep que nadie usa ya `PracticeItem.catalogSource` (`CatalogPhrase.catalogSource` se mantiene) y que
  ambas clases están en verde.
- [x] 2.6 `./gradlew :core:domain:check :core:designsystem:check :feature:session:check -q --console=plain` en verde, y
  `PracticeSessionIndicatorsScreenTest` y `PracticeSessionRouteTest` en verde en el emulador (`check` no compila
  `androidTest`).

## 3. :app: nombre en el idioma de la interfaz (tdd-implementer)

- [x] 3.1 Test en `InterfaceLocaleInstrumentedTest.kt`: `AssetPackDataSource` con el contexto `en-US` da "Travel" al paquete
  de viajes. Escenario: "Nombre del paquete en el idioma de la interfaz". Nace en verde (design D5): comprobar que
  falla con el contexto `es-ES` y anotar aquí el resultado.
  Evidencia: con `en-US` pasa; con `es-ES` falla con `expected:<[Travel]> but was:<[Viajes]>`.
- [x] 3.2 `./gradlew :app:check -q --console=plain` en verde.

## 4. Documentación (sesión principal)

- [x] 4.1 `docs/plan-mvp.md`, punto 9 ("Menores, solo anotados"): marcar como hecho que la etiqueta no decía qué paquete
  era. Verificar que el resto del punto no cambia.

## 5. Verificación (sesión principal)

- [x] 5.1 `./gradlew koverVerify -q --console=plain` en verde (tests, ktlint, detekt y lint los ejecuta `check` en el hook
  de cada commit).
- [ ] 5.2 En el emulador, en alemán y con la letra al máximo, una frase de "Essen und Trinken" muestra el nombre completo,
  sin solaparse con la insignia ni con el botón de escuchar.
