# Tasks: romanize-russian-phrases

Escenarios: `specs/<capacidad>/spec.md` de este cambio. Diseño: `design.md` (D1–D7).

## 1. ADR (sesión principal)

- [x] 1.1 Con el APROBADO de android-architect, cambiar el estado de `docs/adr/0036-transliteracion-opcional-del-texto-destino.md`
  de `Propuesto` a `Aceptado` y actualizar su fila en `docs/adr/README.md` (D7).

## 2. Dominio: transliteración y texto mostrado (`:core:domain`)

- [x] 2.1 Test (rojo) en `CatalogPhraseTest`: sin transliteración por defecto; una transliteración en blanco lanza
  `IllegalArgumentException`; `displayedTarget` es la transliteración si existe y `target` si no (D2; apoyo de
  `phrase-catalog` → "Transliteración vacía rechaza la carga").
- [x] 2.2 Implementar `romanization` y `displayedTarget` en `CatalogPhrase` (D2). Actualizar el KDoc: `romanization` es
  la transliteración opcional que se muestra en lugar de `target` (ADR-0036); el TTS y el texto de origen usan siempre
  `target`.
- [x] 2.3 Test (rojo) en `ObtainPracticeSessionTest`: el `PracticeItem` de una frase con transliteración la lleva, su
  `displayedTarget` es la transliteración y su `target` sigue siendo el cirílico; sin transliteración, `displayedTarget`
  es `target` (apoyo de `practice-session` → "Revelar una frase rusa muestra la transliteración", "Revelar una frase sin
  transliteración muestra su texto destino"; `phrase-audio` → "Escuchar una frase rusa transliterada reproduce el
  cirílico").
- [x] 2.4 Implementar `romanization` y `displayedTarget` en `PracticeItem` y copiarla en `ObtainPracticeSession` (D2).
  Actualizar el KDoc de `PracticeItem`: `displayedTarget` es el texto que se muestra y `target` el que lee el TTS.
- [x] 2.5 Test (rojo) en `ObtainStoreCatalogTest`: `pack-store` → "Muestra de un paquete en ruso", "Muestra sin
  transliteración".
- [x] 2.6 Implementar en `ObtainStoreCatalog` la muestra con `displayedTarget` (D2). La UI de la tienda no cambia:
  `StorePackCard` ya muestra `PackSample.target`, cubierto por sus tests actuales; el test de 2.5 basta como prueba de
  los escenarios de `pack-store`.

## 3. Datos: parseo y persistencia (`:core:data`)

- [x] 3.1 Test (rojo) en `CatalogJsonTest`: `phrase-catalog` → "Frase sin transliteración", "Transliteración vacía
  rechaza la carga" (`InvalidPhrase(id, "romanization")`), y una `romanization` declarada llega a `TargetPhrase`.
- [x] 3.2 Implementar `romanization` en `TargetPhraseDocument`, `TargetPhrase` y su validación en `CatalogJson` (D1).
- [x] 3.3 Test (rojo) en `RoomCatalogDataSourceTest`: `phrase-catalog` → "La transliteración declarada llega a la
  frase" (desde las tablas) y "Añadir transliteraciones vuelve a sembrar el documento".
- [x] 3.4 Implementar la columna nullable `romanization` en `CatalogPhraseEntity`, los mapeos de `CatalogMapping.kt` y
  `CatalogDatabase` versión 4, exportando `schemas/.../CatalogDatabase/4.json` (D3).
- [x] 3.5 Test en `RoomCatalogDataSourceTest`: `phrase-catalog` → "Origen ruso en cirílico". Es de regresión: puede
  pasar en verde sin código nuevo (D3). Si pasa en verde, anotarlo aquí. Resultado: pasó en verde sin código nuevo.

## 4. Datos: contratos del catálogo (`:core:data`, tests)

- [x] 4.1 Test (rojo) en `CatalogContractTest`, con fixtures en memoria: `phrase-catalog` → "Ninguna frase con
  transliteración cumple el contrato", "Todas las frases con transliteración cumplen el contrato", "Una frase sin
  transliteración en un documento que la usa incumple el contrato".
- [x] 4.2 Implementar `CatalogContract.romanizationPresenceViolations` (D4).
- [x] 4.3 Test (rojo) en `CatalogContractTest`: `phrase-catalog` → "Transliteración latina cumple el contrato", "Una
  letra cirílica en la transliteración incumple el contrato", "Una letra con diacrítico incumple el contrato".
- [x] 4.4 Implementar `CatalogContract.romanizationScriptViolations` (D4).

## 5. Contenido: transliteración del ruso (sesión principal, sin TDD)

Nota: este grupo añade el contrato sobre los assets reales y el contenido que lo satisface. Lo ejecuta la sesión
principal (tipo contenido): sin `tdd-implementer` y sin leer los assets enteros.

- [x] 5.1 Añadir en `RealCatalogContractTest`, sobre release y debug, los contratos de presencia y de alfabeto y la
  comprobación de que cada documento `ru-RU` declara `romanization` en todas sus frases (`phrase-catalog` → "Los
  documentos rusos empaquetados tienen transliteración"). Comprobar que falla con los assets actuales (D4).
- [x] 5.2 Escribir `scripts/romanize_ru.py` con la norma de D5. Probarlo antes con frases de ejemplo: "Добрый день!" →
  "Dobryy den'!", "Я хочу" → "Ya khochu", "Её" → "Yeyo", "объявление" → "ob\"yavleniye", "Щука" → "Shchuka", "ЖКХ" → "ZHKKH".
- [x] 5.3 Ejecutar el script sobre los tres documentos `ru-RU` (D5). Comprobar con `git diff --numstat` que hay 3050
  líneas añadidas y 1525 borradas en total, y que las borradas son solo líneas `"target"` que ahora terminan en coma
  (`git diff -U0 | grep '^-' | grep -v '^---' | grep -vc '"target"'` devuelve 0). Revisar una muestra con `grep`/`head`.
- [x] 5.4 `./gradlew :core:data:check --rerun` en verde, con los contratos de 5.1.

## 6. Presentación: práctica (`:feature:session`)

- [ ] 6.1 Test (rojo) en `PracticeSessionTranslationRevealedScreenTest` (androidTest, filtrado por clase):
  `practice-session` → "Revelar una frase rusa muestra la transliteración", "Revelar una frase sin transliteración
  muestra su texto destino".
- [ ] 6.2 Implementar en `PracticeSessionPhraseCard` el texto `item.displayedTarget` en `TranslationCard` (D6).
- [ ] 6.3 Test en `PracticeSessionScreenTest` (androidTest): `practice-session` → "Antes de revelar no se muestra la
  transliteración". Es de regresión: puede pasar en verde.
- [ ] 6.4 Test en `PracticeSessionViewModelTest`: `phrase-audio` → "Escuchar una frase rusa transliterada reproduce el
  cirílico" (`PlayPhraseAudio` recibe `target`). Es de regresión: puede pasar en verde.

## 7. Verificación final (sesión principal)

- [ ] 7.1 `./gradlew check` en verde (tests, detekt con ktlint y lint).
- [ ] 7.2 `./gradlew koverVerify` en verde.
- [ ] 7.3 Probar en el emulador con ruso como idioma destino: se ve la transliteración al revelar y el audio se oye en
  ruso.

## Workflow follow-up

- `/opsx:verify`, `/opsx:archive` y el commit de archive en la rama `1.0.0/romanize-russian-phrases`, que abre la PR.
