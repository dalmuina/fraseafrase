# Tasks: replace-phrases

Escenarios: `specs/<capacidad>/spec.md` de este cambio. Diseño: `design.md` (D1–D7).

## 1. Dominio: revisión y composición (`:core:domain`)

- [x] 1.1 Test (rojo): `CatalogPhrase` y `PhraseProgress` tienen revisión 1 por defecto y rechazan una revisión menor que
  1; `isCurrentAt` es falso solo con una revisión guardada menor; `restartedAt` deja nivel 0, racha 0, `dueAtSession` 0,
  sin registro, con la revisión dada y conserva `answeredInBatch` (D1; apoyo de `practice-batch` "Una frase sustituida
  de la tanda activa se presenta como nueva").
- [x] 1.2 Implementar `revision`, `isCurrentAt` y `restartedAt` en `CatalogPhrase` y `PhraseProgress` (D1).
- [x] 1.3 Test (rojo) en `ComposeNextBatchTest`: `practice-batch` → "El progreso de una revisión anterior no cuenta",
  "Una frase sustituida que no entra conserva su progreso anterior sin contarlo", "Una corrección sin cambio de revisión
  conserva el progreso", "Una revisión guardada mayor que la del catálogo cuenta como vigente".
- [x] 1.4 Implementar en `ComposeNextBatch` el filtro de progreso vigente y la revisión del catálogo en las nuevas (D2).

## 2. Dominio: tanda activa y resumen de progreso (`:core:domain`)

- [x] 2.1 Test (rojo) de `PracticeSnapshot.restartingReplaced` y `ObtainPracticeSession`: `practice-batch` → "La frase
  sustituida de la tanda activa aparece como nueva", "La frase sustituida ya respondida en la tanda sigue respondida". El
  test comprueba también el estado del repositorio tras obtener la sesión (el cambio se persiste); sin entradas
  sustituidas, la instantánea guardada es igual a la inicial (D3).
- [x] 2.2 Implementar `PracticeSnapshot.restartingReplaced` y el reinicio en `ObtainPracticeSession` dentro de
  `transact` (D3).
- [x] 2.3 Test (rojo) con `AnswerPhrase` sobre una tanda ya reiniciada: `practice-batch` → "Responder la frase
  sustituida parte del nivel 0". Si pasa en verde sin código nuevo, anotarlo: cubre el escenario (D3, `record` conserva
  la revisión).
  Pasó en verde sin código nuevo en `AnswerPhrase`: el test cubre el escenario.
- [x] 2.4 Test (rojo) en `ObtainProgressOverviewTest`: `progress-overview` → "La frase sustituida pasa a la fila de
  nivel 0", "Leer el resumen no reinicia el progreso guardado".
- [x] 2.5 Implementar el recuento con progreso vigente en `ObtainProgressOverview` (D4).

## 3. Datos: revisión en el catálogo (`:core:data`)

- [x] 3.1 Test (rojo) en `CatalogJsonTest`: `phrase-catalog` → "Frase sin revisión tiene revisión 1", "Revisión cero
  rechaza la carga", "Revisión no entera rechaza la carga", y la revisión 3 llega a `TargetPhrase`.
- [x] 3.2 Implementar `revision` en `TargetPhraseDocument`, `TargetPhrase` y su validación (D5).
- [x] 3.3 Test (rojo) en `RoomCatalogDataSourceTest`: `phrase-catalog` → "La revisión declarada llega a la frase" (desde
  las tablas) y "Una revisión nueva vuelve a sembrar el documento".
- [x] 3.4 Implementar la columna `revision` en `CatalogPhraseEntity`, los mapeos y `CatalogDatabase` versión 3 con
  `3.json` exportado (D5).
- [x] 3.5 Test (rojo) en `FixtureCatalogContractTest`: `phrase-catalog` → "Revisiones iguales pasan el contrato", "Una
  revisión distinta en un idioma falla el contrato", "Revisión ausente equivale a revisión 1", "Sustituir una frase
  publicada conserva su id y su posición" (si este pasa en verde sin código nuevo, anotarlo: cubre el escenario).
  "Sustituir una frase publicada conserva su id y su posición" pasó en verde sin código de contrato nuevo.
- [x] 3.6 Implementar `CatalogContract.revisionMismatches` y aplicarlo al catálogo de publicación y al de depuración en
  `RealCatalogContractTest` (D5).

## 4. Datos: `practice.db` versión 2 (`:core:data`)

> Toca también `gradle/libs.versions.toml` (dependencia de test que exige ADR-0030); el resto es de `:core:data`.

- [x] 4.1 Añadir `room3-testing` al catálogo de versiones y, en `core/data/build.gradle.kts`, `androidTestImplementation`
  de `room3-testing`, `androidx-test-ext-junit` y `kotlinx-coroutines-test`; schemas como assets de `androidTest` si el
  plugin de Room no lo hace (D7).
  El plugin de Room ya copia los schemas a los assets: no hizo falta añadir `srcDir`.
- [x] 4.2 Test instrumentado (rojo) `PracticeDatabaseMigrationTest`: `practice-persistence` → "El progreso de la
  versión 1 se conserva con revisión 1", "La tanda activa y el contador se conservan tras migrar" (D7).
- [x] 4.3 Test JVM (rojo) en `PracticeRestartTest`: `practice-persistence` → "La revisión practicada sobrevive al
  reinicio"; `practice-batch` → "La frase sustituida sigue como nueva tras reiniciar".
- [x] 4.4 Implementar la columna `revision` en `PhraseProgressEntity`, los mapeos y `PracticeDatabase` versión 2 con
  `@AutoMigration(1, 2)` y `2.json` exportado; comprobar que `1.json` no cambia (D6).
- [x] 4.5 Ejecutar `PracticeDatabaseMigrationTest` en el emulador filtrado por clase y anotar aquí el resultado como
  evidencia.
  Evidencia (2026-12-04, AVD Pixel_7a, Android 17): rojo previo, 2/2 fallan por falta de `2.json`; tras
  4.4, `PracticeDatabaseMigrationTest` 2 tests, 0 fallos, 0 errores, 0 omitidos.

## 5. Documentación (sesión principal)

- [x] 5.1 Escribir ADR-0035 "Sustitución de frases con revisión" (estado `Propuesto`) y añadirlo a `docs/adr/README.md`.
- [x] 5.2 Actualizar `docs/plan-mvp.md`: fila C2 (`replace-phrases`) y el principio de la versión 1 de las bases.
- [x] 5.3 Actualizar CLAUDE.md: en la regla de oro 4, "Sustitución de frases con revisión: ADR-0035"; en "No hacer",
  "No borres ids del catálogo de frases ni los reutilices salvo por sustitución subiendo `revision` (ADR-0035)".

## 6. Verificación final (sesión principal)

- [ ] 6.1 `./gradlew check -PwarningsAsErrors=true` en verde (tests, ktlint, detekt, lint).
- [ ] 6.2 `./gradlew koverVerify` en verde.
- [ ] 6.3 Al archivar: ADR-0035 a `Aceptado`.
