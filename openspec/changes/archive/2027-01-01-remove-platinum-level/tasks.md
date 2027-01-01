# Tasks

## 1. Nivel máximo 4 en el dominio (`:core:domain`, más los tests unitarios de las features)

> Incluye `PracticeSessionViewModel` y dos tests unitarios de las features: fallan en cuanto cambia `Level.MAX_LEVEL`, y
> el hook exige `./gradlew check` en verde en cada commit.

- [x] 1.1 Adaptar los tests de dominio (`LevelTest`, `ReviewScheduleTest`, `PhraseProgressTest`, `AnswerPhraseTest`, `ObtainProgressOverviewTest`, `ComposeNextBatchTest`) a los niveles 0 a 4 y añadir el de certificar de nuevo en nivel 4; comprobar que fallan por el máximo y el enfriamiento antiguos. Escenarios de `spaced-repetition`: "Nivel fuera de rango se rechaza", "Niveles límite se aceptan", "Enfriamiento de cada nivel", "Espera intra-nivel de cada nivel", "Certificar de nuevo en el nivel máximo lo mantiene", "Fallo con racha 0 en nivel 5…", "Acierto que no certifica en nivel 5…"; de `practice-batch`: "Una frase de nivel alto sin vencer no entra"; de `progress-overview`: "Catálogo con frases en varios niveles"
- [x] 1.2 Cambiar `Level.MAX_LEVEL` a 4 y `ReviewSchedule.COOLDOWN_SESSIONS` a 1, 2, 4 y 8, con sus KDoc y el de `CefrLevel` (design D1); `:core:domain:test` en verde
- [x] 1.3 Adaptar `PracticeSessionViewModelTest` a nivel máximo 4 (`practice-session`: "Nivel máximo sigue mostrando el contador", "Certificar de nuevo en nivel máximo no muestra el indicador"); comprobar que el del contador falla porque el ViewModel devuelve nivel 5
- [x] 1.4 Sustituir `MAX_CONSOLIDATION_LEVEL` por `Level.MAX_LEVEL` en `PracticeSessionViewModel` (design D4); `:feature:session:check` en verde
- [x] 1.5 Quitar la entrada de nivel 5 en `ProgressViewModelTest` y en `ProgressScreenPreviews`, con Diamante en el 4 (`progress-overview`: "Ninguna frase con progreso"); `:core:domain:check` y `:feature:progress:check` en verde

## 2. Migración de `practice.db` a la versión 3 (`:core:data`)

- [x] 2.1 Extraer `withPracticeSetup()` sin cambiar el comportamiento y usarla en `createPracticeDatabase` y en los builders de los tests (design D3); `:core:data:test` en verde
- [x] 2.2 Crear `PracticeMigrationTest` (JVM) con una base de la versión 2 y sus triggers antiguos (design, "Estrategia de test"), con los cinco escenarios de `practice-persistence` "Migración del estado de práctica a la versión 3"; comprobar que fallan "Una frase en Diamante sigue en Diamante" (el 5 no se convierte) y "Una base migrada rechaza un nivel 5" (el trigger antiguo lo admite); los otros tres son de caracterización y ya pasan
- [x] 2.3 Cambiar en `PracticeSchemaTest` el caso de actualizar a nivel 6 por nivel 5; comprobar que falla porque el trigger aún admite el 5 ("Una base migrada rechaza un nivel 5")
- [x] 2.4 Subir `PracticeDatabase` a la versión 3, añadir `MIGRATION_2_3` en `PracticeMigrations.kt`, registrarla en `withPracticeSetup()`, limitar los triggers a 4 y exportar `3.json` sin tocar `1.json` ni `2.json` (design D2), con los KDoc de `PracticeDatabase` (versión 3) y `PracticeSchema` (cambiar la condición de un trigger exige borrarlo en una migración) al día; 2.2 y 2.3 en verde
- [x] 2.5 Añadir a `PracticeDatabaseMigrationTest` la migración 2 → 3 validada contra `3.json` con `runMigrationsAndValidate(3, listOf(MIGRATION_2_3))`, porque el helper no usa `withPracticeSetup()` ("Una frase en Diamante sigue en Diamante", "La tanda activa y el contador se conservan al migrar a la versión 3"); ejecutar la clase en el emulador (`ANDROID_SERIAL=emulator-5554`) y `:core:data:check` en verde

## 3. Insignias (`:core:designsystem`)

- [x] 3.1 Adaptar `DsLevelBadgeTest` (unitario e instrumentado): nivel 4 es Diamante con sus colores, y el 5 no tiene insignia; quitar los casos de Platino y comprobar que los unitarios fallan. Escenarios de `level-badges`: "Nivel 4 muestra Diamante", "Insignia en el idioma de la interfaz"
- [x] 3.2 Poner Diamante en el nivel 4 de `DsLevelBadge.kt`, eliminar Platino (constantes, colores, spec, preview y KDoc) y borrar `ic_rango_platino.xml` (design D5)
- [x] 3.3 En los 7 `strings.xml`, dar a `ds_level_badge_4` el texto de Diamante y eliminar `ds_level_badge_5`; `:core:designsystem:check` en verde y `DsLevelBadgeTest` instrumentado en verde en el emulador

## 4. Pantallas de práctica y progreso (`:feature:session`, `:feature:progress`)

> Une dos features porque en `:feature:progress` solo cambian los tests instrumentados. También borra
> `ic_rank_platino.xml` de `:core:designsystem`, que no puede quitarse en el grupo 3 porque `PracticeSessionPhraseCard`
> aún lo usa (design D5).

- [x] 4.1 Adaptar `PracticeSessionScreenTest` a Diamante en el nivel 4 (`practice-session`: "Insignia visible al revelar", "La insignia cambia con la frase mostrada", "Nivel máximo sigue mostrando el contador") y comprobar en el emulador qué casos fallan antes de 4.2
- [x] 4.2 Quitar Platino de `nextLevelBadgeIconRes` en `PracticeSessionPhraseCard`, con Diamante como nivel 4 y su KDoc al día, y borrar `ic_rank_platino.xml` de `:core:designsystem`; `:feature:session:check` y `:core:designsystem:check` en verde y la clase 4.1 en verde en el emulador
- [x] 4.3 Adaptar `ProgressScreenTest` a cinco filas (`progress-overview`: "Catálogo con frases en varios niveles", "El total coincide con la suma de los niveles"); clase en verde en el emulador y `:feature:progress:check` en verde

## 5. Documentación y verificación final (sesión principal)

- [x] 5.1 Cambiar "(0 a 5)" por "(0 a 4)" en `CLAUDE.md` y citar ADR-0037 en su regla 4; comprobar con Grep (`(?i)platin|платин|0 a 5|1 a\s+5|a 5 \(Diamante\)|6 niveles`) que no quedan menciones en código, recursos ni documentación vigente (se exceptúan `design/mock/`, ADR anteriores, ADR-0037, migración y archivo de OpenSpec)
- [x] 5.2 Aceptar ADR-0037 y actualizar la línea de estado de ADR-0017, ADR-0018 y ADR-0025 y el índice `docs/adr/README.md` con la forma "Sustituido por 0037 (solo …)", conservando las sustituciones previas de 0017 y 0025; comprobar que no cambia nada más en esos tres ADR
- [x] 5.3 Probar en el emulador la actualización sobre una instalación de la versión anterior con frases en los niveles 4 y 5: la app abre y ambas salen en Diamante. Hecho 2027-01-01 en emulador, de `develop` (9da86fc) a la rama, sembrando los niveles 4 y 5 en `practice.db`: práctica muestra Diamante y progreso cuenta 2 en Diamante, sin errores
- [x] 5.4 Ejecutar `./gradlew check` (tests, ktlint, detekt y lint) y `./gradlew koverVerify` en verde
