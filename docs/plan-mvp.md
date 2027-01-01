# Plan: versión 1.0.0 con la base y los paquetes de pago

Estado: **borrador** (2026-11-26; replanificado el 2026-11-29). No sustituye a OpenSpec ni a los ADR: cada fila se
convierte en un cambio con su rama, creada por el usuario desde `develop`.

**Replanificación (2026-11-29).** La primera versión publicada (1.0.0) ya incluye los paquetes de pago y su compra.
Orden: el trabajo pendiente de la MVP1 que no depende de los paquetes, después la MVP2 (B1–B7 y los 4 paquetes
restantes, hechos) y, para cerrar el contenido, A11 (congelar ids de la base y de los 5 paquetes). Publicidad fuera de la
1.0.0 (D12).

**La release no es un paso de este plan (2026-12-03).** El usuario indica cuándo se prepara y se publica; hasta
entonces el plan no tiene punto final. Lo que haya que comprobar al publicar está en "Comprobaciones antes de publicar".

## Principios

- La primera publicación sale con `practice.db` en la **versión 2**, con su migración desde la 1 probada (ADR-0030,
  ADR-0035).
- Desde la publicación, `practice.db` solo cambia con migración y test. `catalog.db` es una caché y puede recrearse.
- El paquete de una frase se **deduce de su id**. No se añade ningún campo a la base de datos para ello.
- Los paquetes son temáticos (viajes, negocios…), el primero es Viajes y la de los siguientes está por decidir. El campo `topic` actual se mantiene como está.
- Los ids son permanentes desde la publicación: su formato se decide **antes**.

## Decisiones de la MVP1

| # | Decisión (2026-11-26) |
|---|---|
| D1 | Los ids se cambian ya, incluidos los de la base, para que los paquetes futuros no colisionen. Formato: `<bloque>-<nivel>-<tema>-<nnn>`, con `0000` para la base (`0000-a1-saludos-001`) y `1000`, `2000`… para los paquetes |
| D2 | El idioma de origen se detecta por idioma aunque cambie la región: coincidencia exacta; si no, el mismo idioma (`en-US` → `en-GB`, `es-MX` → `es-ES`); si no, `en-GB` (2026-11-28; antes `es-ES`) |
| D3 | La app se traduce a todos los idiomas del catálogo: es, pt, en, fr, de, it, ru |
| D7 | ~~Las frases nuevas se eligen al azar dentro del nivel CEFR seleccionado~~ **Descartada** (2026-11-28): se mantiene el orden de catálogo |
| D8 | El filtro futuro usará un registro de **categorías y subcategorías**. La subcategoría es el `topic` actual y cada una pertenece a una categoría. La categoría no va en el id ni en la frase. Nombres visibles en `strings.xml`. Se implementa después de la MVP1 |

Sobre D2: el historial no muestra que la detección por idioma llegara a implementarse. Las tres versiones de
`ResolveSourceLocale` (`f98b409`, `6010123`, `27cfd96`) comparan la etiqueta exacta. Quedó planificada como
`device-language-by-base-language` en `remove-pt-br` ("Fuera de alcance") y no se hizo.

## MVP1: cerrar y depurar (1.0.0)

En este orden: A1 (resembrado), A2 (ids nuevos) y A3 (versión 1) van seguidos.

**Siguiente (2026-12-02):** A6 y A8 (incluye A9) ya están hechos. De la MVP2, B1a–B1c y B2–B6 están hechos. B6b
(revisión en dispositivo) está en curso: sus hallazgos están en "Hallazgos de la revisión B6b" y se cierran antes de
B7. A11 cierra el contenido, después de los 5 paquetes y de la revisión de calidad (C1–C4).

| # | Cambio (rama `1.0.0/…`) | Tipo | Contenido | Hecho cuando |
|---|---|---|---|---|
| A1 | `fix-catalog-reseed` | normal | Resembrar cuando cambie la huella del contenido de cada documento, no `schemaVersion` (ADR-0028). Delta de `phrase-catalog` | Un test añade frases a un catálogo ya sembrado, las ve, y el progreso no cambia |
| A2 | `renumber-phrase-ids` | normal | ADR con el formato de id (D1). Renombrar con script los 7 assets, `released-ids`, tests y escenarios (por delta). Test de contrato del formato y de la lista cerrada de temas (hoy 114) | Los 7 × 1000 ids cumplen el formato y siguen siendo paralelos |
| A3 | `reset-database-v1` | normal | Ambas bases a `version = 1`, esquemas regenerados, fuera `PracticeMigrationTest` y el escenario "Una base anterior se abre vacía". Fuera `fallbackToDestructiveMigration()` en `practice.db`. ADR con la política de migraciones | `check` en verde y solo existe `1.json` por base |
| A4 | `configure-backup-rules` | ligero | Excluir `catalog.db` de la copia de seguridad y decidir `practice.db` y ajustes | Restaurar una copia no deja un catálogo antiguo |
| A5 | `check-duplicate-phrases` | — | **Descartado** (2026-11-28) | — |
| A6 | `match-source-language` | normal | Regla D2 en `ResolveSourceLocale`. ADR nuevo que sustituye esa regla del 0023 | Escenarios `en-US`, `es-MX`, `pt-BR` e idioma sin catálogo cubiertos |
| A7 | `pick-new-phrases-randomly` | — | **Descartado** (2026-11-28), junto con D7 | — |
| A8 | `localize-interface` | normal | D3. `values/` en inglés (`en-GB`, por defecto) y `values-{es,pt,fr,de,it,ru}`; origen por defecto `en-GB`. Mover a recursos las insignias de `DsLevelBadge`. Rehacer "Te faltan N aciertos…" (hoy en dos trozos) con plurales | Sin textos fijos y sin `MissingTranslation` |
| A9 | `remove-hardcoded-locales` | — | **Incluido en A8** (2026-11-28) | — |
| A10 | `prepare-release-1-0` | — | **Fuera del plan** (2026-12-03): la release la inicia el usuario. Sus comprobaciones pasan a "Comprobaciones antes de publicar" | — |
| A11 | `freeze-released-ids` | contenido | **Después de los 5 paquetes y de C1–C4.** Rellenar los `released-ids-*.txt` de la base y de los 5 paquetes. Con C2 hecho, congelar ya no es irreversible: una frase mala se sustituye en su mismo id (ADR-0035). La revisión nativa completa deja de ser requisito (C4 la sustituye por una muestra). Último cambio de contenido antes de publicar | El contrato protege las frases de la base y de los 5 paquetes |

### Avisos

- **A2 invalida el progreso guardado.** Con ids antiguos en `practice.db`, `ComposeNextBatch` lanza una excepción
  ("Some progress belongs to phrases missing from the catalog"). Desinstalar o borrar datos tras A2 y A3.
- **A8 y A6 deben coincidir.** Android elige los textos con toda la lista de idiomas del dispositivo; el idioma de
  origen usa solo el primero. A6 debe decidir si usa también la lista.
- **A8:** las traducciones de la interfaz necesitan revisión, sobre todo los plurales en ruso.

### Comprobaciones antes de publicar

Cuando el usuario indique la release (antiguo A10):

- Prueba de `release` con R8 en dispositivo (el icono y `versionName = 1.0.0` ya están).
- Productos de los 5 paquetes dados de alta en Play Console, testers de licencia y prueba de compra, reembolso y
  restauración desde la pista interna (Play Billing no se puede probar de verdad fuera de una pista). Estado de las pruebas en
  `docs/release.md`.

**Hecho (`add-welcome-tutorial`):** bienvenida en el primer arranque (dos páginas de explicación y una para elegir
idioma destino y nivel) y fila "Cómo funciona" en Ajustes.

Sin código:

- Revisión lingüística de las traducciones, sobre todo `pt-PT`.
- Audio en un dispositivo sin voz instalada para el idioma destino (no verificado).
- Política de privacidad, ficha de Play, cuenta de Play Console y pista de pruebas.
- Copia de seguridad del keystore (`docs/release.md`).

## Después de la MVP1: categorías

Registro de categorías (id estable) con sus subcategorías (`topic`), y filtro en la app. No requiere cambiar ids ni
`practice.db`. Al crearlo, revisar temas muy parecidos (`mascotas` / `mascotas_cuidado`, `ropa` / `ropa_compras`).
El bloque del id dice de qué paquete viene una frase; la categoría, de qué trata.

## MVP2: paquetes temáticos de pago (dentro de la 1.0.0)

La 1.0.0 sale con **5 paquetes** (decidido el 2026-12-11; antes 10). El primero es **Viajes**; los otros 4 son
`business` (bloque `2000`), `communication` (`3000`), `entertainment` (`4000`) y `food` (`5000`). Cada uno tiene
500 frases × 7 idiomas, 100 por nivel A1–C1, y pasa por C1 y C3 antes de A11.

**Hecho (2026-12-11, `add-theme-packs`):** los 4 paquetes (`business`, `communication`, `entertainment`, `food`)
están en el catálogo, con sus 500 frases × 7 idiomas, y la tienda muestra los 5. Falta A11.

### Decisiones de la MVP2

| # | Decisión (2026-11-29) |
|---|---|
| D4 | **Entrega en el APK y desbloqueo por compra.** El formato queda preparado para una futura descarga: un documento por (paquete, idioma), sembrado por la misma vía que la base, y derechos detrás de un puerto que no sabe de dónde llega el contenido. Motivo: 1000 frases × 7 idiomas ocupan unos 200 KB comprimidas; descargar no ahorra peso y obligaría a alojamiento, verificación de integridad, permiso de INTERNET y a rehacer el ADR-0031 |
| D9 | Un paquete incluye los **7 idiomas**: se compra una vez y vale para cualquier idioma destino |
| D10 | Cada paquete muestra en la tienda una **descripción de sus temas** y **varias frases de muestra de cada nivel CEFR** |
| D11 | **Selector de paquetes con precio fijo** (2026-11-29): el usuario marca los paquetes que quiere (o "seleccionar todo lo no desbloqueado"), ve el precio total y los paga en **una sola compra**. Cada paquete cuesta **0,99 €**, sin descuentos por cantidad y sin tener en cuenta compras anteriores. Play convierte automáticamente los 0,99 € a la moneda de cada país. El descuento por cantidad se revisará cuando la compra funcione. **Precio final (2026-12-16):** 0,99 € es el precio base sin impuestos; se deja así y en España se paga 1,19 € |
| D13 | **Sistema de compras simulado** (2026-11-29): una implementación falsa del puerto de compras permite probar la tienda y el desbloqueo sin Play (en tests y en la build de depuración), antes de integrar Play Billing |
| D12 | **Sin publicidad** en la 1.0.0. Exigiría permiso de INTERNET, el SDK de anuncios, consentimiento GDPR y un ADR que sustituya el "sin analítica remota" |
| D5 | **Identificación** (2026-11-29): el paquete es el bloque del id (ADR-0029) más un registro de paquetes con sus bloques, `productId` de Play, nombre y descripción en `strings.xml` y frases de muestra. Borrador en ADR-0033 |
| D6 | **Entrada en la tanda** (2026-11-29): filtro de fuentes en Ajustes, con todo lo desbloqueado activo por defecto; nuevas por nivel CEFR y, dentro del nivel, en orden de catálogo (base y después paquetes en el orden del registro). Borrador en ADR-0033 |

### Compra de varios paquetes (D11)

- **Cómo encaja en Play Billing.** Cada paquete es un producto de pago único (no consumible) a 0,99 €. Play admite
  comprar varios productos de pago único en un solo flujo: la compra es una única `Purchase` asociada a todos los
  paquetes elegidos, y se confirma una sola vez. No hacen falta ofertas.
- **Precio en la tienda.** El precio de cada paquete y el total se muestran con el precio localizado que devuelve Play
  (`ProductDetails`), nunca con un importe fijo en la app. En Play Console se fija 0,99 € como precio base (sin
  impuestos; 1,19 € finales en España) y Play genera el de cada país, redondeado a su moneda.
- **Pendiente de revisar con la compra funcionando:** descuento por cantidad (idea inicial: 0,10 € menos por cada
  paquete extra, con un mínimo) y si cuentan los paquetes ya comprados. Con un descuento, la app elegiría la oferta
  de cada producto, y habría que comprobar que Play permite combinar ofertas en una compra de varios productos.

### Compras simuladas (D13)

- El dominio declara el puerto de compras y de derechos; la tienda y la composición dependen solo de él.
- Una implementación simulada en memoria (o en DataStore en depuración) permite comprar, dejar una compra pendiente,
  fallar, reembolsar y restaurar sin Play. Vive en `:core:testing` para los tests y se conecta en la build de
  depuración desde `:app`; la de publicación usa siempre Play Billing.
- Con ella se cierran B2, B3, B5 y B6 antes de integrar Play Billing (B4).

| # | Cambio | Tipo | Contenido |
|---|---|---|---|
| B1a | ADR de paquetes (ADR-0033, aceptado) | ADR | D4, D5, D6, D9, D10. Si un paquete puede crecer tras venderse (al final de su bloque). Qué pasa con las frases de un paquete cuyo derecho se pierde (salen de la tanda sin borrar su progreso y sin lanzar excepción) |
| B1b | ADR de compras (ADR-0034, aceptado) | ADR | Play Billing sin servidor (confirmación en el cliente en menos de 3 días, compra pendiente, restauración y reembolso con `queryPurchasesAsync`). Compra de varios paquetes a precio fijo (D11) y sistema simulado (D13). Puerto `EntitlementRepository` en el dominio; módulo de la implementación (`:core:platform` o uno nuevo). Caché de derechos en DataStore **excluida de la copia de seguridad** (ADR-0031: la verdad la tiene Play) |
| B1c | `add-mock-purchases` | normal | Puerto de compras y derechos en el dominio e implementación simulada (D13) conectada en la build de depuración. Va antes que B3 y B5, que dependen de él |
| B2 | `add-phrase-packs-catalog` | normal | Ficheros por paquete e idioma, siembra por (paquete, idioma) con huella por documento (ADR-0028), orden estable entre ficheros, paquete deducido del id, contratos de ids paralelos y `released-ids` por paquete. Registro de paquetes sin muestras (D10 pasa a B5) y sin frases de ningún paquete |
| B3 | `add-pack-composition` | normal | Solo entran frases desbloqueadas (tanda y progreso) y filtro de fuentes. Reglas de D6 en ADR-0033, que ya sustituye en parte al 0027 |
| B4 | `add-pack-purchases` | normal | Play Billing detrás del puerto de B1c: caché sin conexión, compra pendiente, confirmación con reintentos, restauración, reembolso y compra de varios paquetes en un solo flujo (D11). Se hace después de B5, con la tienda ya probada sobre el sistema simulado |
| B5 | `add-pack-store` | normal | `:feature:store` y navegación: lista con descripción y muestras (D10: campo de muestras en el registro y comprobación de las claves de `strings.xml`), selector múltiple con "seleccionar todo lo no desbloqueado", precio localizado por paquete y total, estados (bloqueado, pendiente, comprado) y aviso sin Play |
| B6 | `add-pack-indicators` | ligero | Componente `Ds` con color **e** icono o texto (el color solo no basta). Marca "Nueva" a partir de `last_answered_session` vacío |
| B6b | Revisión previa a B7 | revisión | **Antes de empezar B7 (nota de 2026-12-01).** Revisar el trabajo hecho hasta ahora, recorrer la interfaz en el dispositivo y corregir los elementos manuales que se vean (textos, traducciones, aspecto de la tienda, tema oscuro). No se empiezan los bloques de frases hasta cerrar estos detalles. Lo que salga se clasifica por Tipo (vía rápida, ligero o normal) | Interfaz revisada y detalles corregidos o anotados |
| B7 | `add-travel-pack` | ligero | **Viajes** (decidido el 2026-12-03). Ligero y no contenido porque cambia el escenario "El registro empaquetado de la app está vacío". 500 frases × 7 idiomas, 100 por nivel A1–C1, en el bloque `1000`, sin duplicados contra la base; revisión lingüística nativa pendiente, antes de A11. Los paquetes son de 500 frases (100 por nivel), no de 1000 |

### Calidad del contenido (decidido el 2026-12-03)

Con unas 6.000 frases × 7 idiomas no es viable revisarlo todo a mano. Los duplicados se detectan con un test; la
calidad, con una revisión automática cuya memoria vive en el repositorio y una muestra revisada por nativos.

| # | Cambio | Tipo | Contenido |
|---|---|---|---|
| C1 | `check-duplicate-phrases` | ligero | **Hecho (2026-12-03).** Test de contrato: ningún texto normalizado se repite dentro de un documento, entre la base y un paquete ni entre paquetes, en los 7 idiomas. Corregir lo que salga en la base y en Viajes. Sustituye al A5 descartado |
| C2 | `replace-phrases` | normal | **Hecho (2026-12-04).** ADR-0035, que completa la permanencia de ids: una frase publicada puede sustituirse en su mismo id subiendo `revision`, y quien la practicaba la empieza de cero. No se retiran frases y ningún id se borra. `practice.db` sube a la versión 2. Hace que congelar ids (A11) no sea irreversible |
| C3 | `add-content-review-script` | ligero | Herramienta fuera de la app (`scripts/content/`) que **genera y revisa** frases con la API de Claude (Batch): Sonnet genera y traduce los paquetes nuevos a partir de un guion; Opus valida los 7 idiomas (naturalidad, equivalencia, nivel CEFR, casi duplicados), también de la base y de Viajes. Comprobaciones locales de repeticiones y forma, y transliteración del ruso al escribir los documentos. Memoria versionada: guía de estilo y registro de lo revisado (id + huella). Calibrada el 2026-12-11 (26/26 errores, 0 falsas alarmas). La revisión de la base y de Viajes, incluido `1000-b2-turismo-012` en de-DE, y los 4 paquetes nuevos son cambios posteriores |
| C4 | Muestra nativa | revisión | Sin código. Un nativo por idioma revisa una muestra aleatoria y lo marcado por C3, para medir la tasa de errores que se escapan |

### Método de creación de paquetes con la Batch API (hecho el 2026-12-11)

Los 4 paquetes nuevos (`business`, `communication`, `entertainment`, `food`; 500 frases × 7 idiomas cada uno) y la
revisión de la base y de Viajes se hicieron con este sistema. **Gasto total: 9,85 $** (estimado 9–12 $), sin gastar
cuota de la suscripción: las frases nunca entraron en la conversación. **Es el método a reutilizar en los paquetes
futuros** (documentación operativa en `scripts/content/README.md`).

- **Reparto de modelos:** Sonnet 5.5 genera y traduce los 7 idiomas; Opus 5.5 valida (solo devuelve fallos). Todo por
  Message Batches (mitad de precio), con clave propia `FRASEAFRASE_REVIEW_API_KEY` y workspace con tope de saldo.
- **Pipeline:** guion `briefs/<paquete>.json` → `generate.py` (lotes de 20 por nivel y tema, con frases existentes de
  temas parecidos como contexto) → `check.py` (local y gratis: repetidas, casi repetidas, forma, alfabeto) →
  `review.py` (Opus) → `apply.py findings` → `apply.py pack` (escribe los 7 documentos y translitera el ruso).
- **Control de gasto:** cada script estima y no envía nada sin `--max-cost`; ninguna llamada de pago sin permiso del
  usuario. Es reanudable: el id del lote se guarda antes de esperar y solo se reenvía lo que falta.
- **Antes del gasto grande:** calibración de Opus (26/26 errores, 0 falsas alarmas) y un piloto de 40 frases revisado
  por el usuario (0,17 $). Después: base + Viajes (2,76 $) y los 4 paquetes.
- **Lecciones:** las `repeated` y casi repetidas se regeneran tras `check.py` y, si el modelo insiste, se sustituyen a
  mano; las mejoras de Opus pueden cambiar es-ES sin actualizar las traducciones (comprobar los hallazgos de es-ES tras
  `apply.py findings`); hay cortes de red (WinError 10013), relanzar recupera el lote; `review.py` puede pasar de
  10 min (lanzarlo en segundo plano); `check.py` no compara con el paquete de depuración (comprobarlo antes de
  `apply.py pack`).
- **Siguiente paquete:** mismo flujo, un guion nuevo y un bloque libre en `blocks.txt`; `apply.py` no toca `packs.json`,
  `blocks.txt` ni `topics.txt`.

### Por qué el esquema de la primera publicación aguanta la MVP2

- El paquete sale del id, y el progreso ya se guarda por (id, idioma): los paquetes no exigen cambios en `practice.db`.
- La marca "Nueva" usa columnas que ya existen.
- Los derechos de compra se cachean fuera de Room (DataStore).
- Lo que cambie en `catalog.db` es recreable.

### Riesgos a resolver en B1

- El filtro CEFR es de nivel exacto (ADR-0021): un paquete sin reparto por niveles queda invisible para parte de los
  usuarios.
- Con 1000 frases por bloque, decidir si un paquete puede crecer después de venderse. (Resuelto en ADR-0033: puede
  crecer dentro de su bloque. Desde el 2026-12-03 los paquetes son de 500 frases, lo que no afecta a los ids: el
  tamaño no forma parte del id y `nnn` se numera por bloque, nivel y tema, hasta 999.)
- Cada idioma nuevo obliga a traducir la base y todos los paquetes.

## Hallazgos de la revisión B6b (2026-12-02)

Recorrido en el emulador (es-ES → de-DE, tema claro y oscuro). Orden acordado: 1, 2 y después un vía rápida por
pantalla.

1. **Hecho (`fix-dark-theme-colors`).** Los tokens propios (`AppColors`) no tenían variante oscura: la traducción no se
   leía, las barras parecían llenas y los textos secundarios eran casi invisibles.
2. **Hecho (`fix-navigation-saveable`).** La navegación se perdía al recrear la actividad (giro, cambio de tema o de
   idioma): la pestaña y la tienda abierta se guardaban con `remember`, no con `rememberSaveable`.
3. **Hecho (`fix-progress-level-zero-row`).** Progreso, fila de nivel 0: "Sin rango" dos veces y barra corta. Ahora la
   cifra usa "N frases" en todos los niveles y la barra va debajo, a todo el ancho.
4. **Hecho (`fix-title-margins`).** Márgenes del título: Practicar tenía más margen que Progreso y Ajustes. Ahora las
   tres cabeceras dejan el título a `spacing.l` del borde superior y de los laterales.
5. **Hecho (`fix-settings-layout`).** Ajustes: la tarjeta de idioma tiene título ("Idioma que aprendes"); el campo
   del tamaño de tanda tiene el alto de los botones −/+ y el error va debajo; sin hueco inferior de más;
   "Paquetes de frases" lleva un chevron.
6. **Hecho (`fix-store-layout`).** Tienda: cuando no queda nada a la venta, en lugar del total se explica por qué
   "Comprar" está desactivado; "Ver muestras" queda alineado con la descripción; la columna de nivel de las muestras
   tiene el ancho del nivel más ancho.
7. **Hecho (`fix-practice-card-listen`).** Tarjeta de práctica: el botón de escuchar aparecía al revelar y la
   cabecera saltaba; estaba junto a la frase de origen aunque lee la traducción. Ahora va dentro de la tarjeta de
   traducción, a la derecha del texto que lee, y la cabecera no cambia al revelar.
8. **Hecho (`fix-settings-layout`).** Interruptor de la única fuente activa: está bloqueado por la spec (siempre queda una fuente activa, así que no
   hace falta un estado "sin paquetes activos"), pero el `Switch` deshabilitado se ve gris y no parece activado, aún
   menos en oscuro. Pintarlo con el primario y añadir "Debe quedar al menos una fuente activa". Vía rápida (settings),
   con el 5.
9. **Menores, solo anotados:** el arranque en frío muestra el indicador de carga varios segundos; la etiqueta "Paquete"
   de la tarjeta no dice cuál. **Hecho (`fix-success-button-contrast`):** en claro, el texto blanco del botón
   "Acierto" sobre `#0B8A4A` daba 4.42:1; ahora `success` es `#0B7A42` en los dos temas.
   **Hecho (`show-pack-name-in-badge`):** la insignia de la tarjeta muestra el nombre del paquete (Viajes, Negocios…)
   en el idioma de la interfaz.

## Pendientes anotados al cerrar B3 (2026-12-01)

Ninguno bloqueó `add-pack-composition`. Los que tocan lógica necesitan su propio cambio.

### Posibles fallos (deducidos del código o vistos en revisión, sin test)

- Hecho (`fix-revert-loaded-batch`): `PracticeSessionViewModel.revertLast()` mantiene `loadedBatch` al día, así que un
  `Resume` tras revertir conserva la traducción revelada y la posición.
- Hecho (`fix-revert-loaded-batch`): `PracticeSessionViewModel` limpia `loadedBatch` cuando no hay tanda que mostrar
  (`NothingToPractice` y `CatalogFailed`), así que una tanda idéntica recompuesta después se vuelve a mostrar.
- Si la tanda se recompone al revertir, se muestra revelada la primera frase de la tanda nueva, con la posición anterior.
  La spec no lo cubre.
- Si la composición da `NothingAvailable` (p. ej. el filtro deja solo un paquete sin frases del nivel elegido), no se
  registran ajustes aplicados y cada obtención reintenta componer.
- Tras recomponerse la tanda al autoevaluar, el indicador de posición sigue desde el anterior. La spec no lo cubre.
- `registryViolations` no reserva el id de paquete `base`: un paquete así pisaría las frases de la base. Añadirlo con el
  contrato de ids de paquete publicados.
- Compras simuladas (solo debug): un pendiente reembolsado y sin reconciliar vuelve a quedar desbloqueado al completar.
  La spec no cubre el caso.

### Antes de publicar

- Revisar los textos `settings_sources_title` y `settings_sources_base` en los 7 idiomas (redactados por Claude).
- B7: `release` recorta recursos y los nombres de paquete se resuelven con `getIdentifier`; comprobar sobre un APK de
  `release` que no se eliminan (probable `keep.xml`).

### Mejoras menores

- Ajustes: revisar en pantalla el margen de la tarjeta de fuentes.
- `DebugPackReceiver`: `android:permission="android.permission.DUMP"` quitaría el aviso `ExportedReceiver` (sin probar;
  requiere cambiar D10 del diseño archivado).
- Compose BOM 2026.11.01 (Compose 1.13) exige `compileSdk` 37.1 y migrar `ExposedDropdownMenu` en `DsLanguageOptions`.
- MockK no se usa en ningún test, pero figura en ADR-0014: quitarlo requiere un ADR nuevo.
