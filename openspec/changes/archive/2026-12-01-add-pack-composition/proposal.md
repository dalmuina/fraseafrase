## Why

Con el catálogo de paquetes ya sembrado (B2) y los derechos de compra simulados (B1c), las frases de los paquetes
siguen fuera de la práctica y del progreso: nada decide cuáles entran. ADR-0033 fija las reglas (solo frases de fuentes
desbloqueadas, filtro de fuentes en Ajustes, recomposición al cambiar derechos o filtro), y hay que implementarlas antes
de la tienda (B5) y de Play Billing (B4), que dependen de ellas. Es B3 de `docs/plan-mvp.md`.

## What Changes

- Cada frase del catálogo sabe de qué **fuente** viene: la base o un paquete (sale de la fuente del documento que ya
  guarda `catalog.db`; el dominio no lee los ids).
- **Desbloqueo**: la tanda y el progreso (incluido el total disponible) solo cuentan frases de la base y de los
  paquetes desbloqueados. Perder un derecho saca sus frases sin borrar su progreso y sin error; recuperarlo lo devuelve
  tal cual.
- **Filtro de fuentes**: global (no por idioma destino), guardado como el conjunto de fuentes excluidas en el almacén de
  ajustes, que ya entra en la copia de seguridad. Un paquete recién desbloqueado queda activo sin hacer nada; un paquete
  excluido sin derecho se ignora. **Fuentes efectivas** = desbloqueadas − excluidas; si quedan vacías, todas las
  desbloqueadas. El filtro afecta solo a la tanda, no al progreso.
- **Recomposición**: los ajustes aplicados de cada idioma destino registran también las fuentes efectivas con que se
  compuso la tanda. Comprar, reembolsar o cambiar el filtro recompone la tanda en la siguiente obtención, como un
  cambio de ajustes (ADR-0027). Unos ajustes aplicados registrados antes de este cambio se leen con solo la base.
- **Ajustes**: sección "Fuentes de frases" con un interruptor por fuente (la base y cada paquete desbloqueado, en orden
  de catálogo). Solo se muestra si hay al menos un paquete desbloqueado; el interruptor de la última fuente activa
  queda deshabilitado. Los paquetes pendientes no aparecen.
- **Paquete de depuración** `debug` (bloque `9000`, solo en la build de depuración): 25 frases (5 por nivel CEFR,
  A1–C1) en los 7 idiomas, con su `released-ids` por idioma y su nombre en `strings.xml` de depuración.
- **Desbloqueo en depuración**: un receptor de broadcast solo en la build de depuración desbloquea (`UNLOCK`) o
  reembolsa (`REFUND`) un paquete con `--es pack <id>`, sin interfaz.

## Capabilities

### New Capabilities

- `phrase-sources`: fuentes de frases (base y paquetes), cuáles están desbloqueadas, el filtro de fuentes y las
  fuentes efectivas que usa la tanda.

### Modified Capabilities

- `practice-batch`: las candidatas a la tanda se limitan a las fuentes efectivas (sustituye "Candidatas a la tanda
  nueva"); el progreso fuera de ellas se conserva.
- `practice-persistence`: la recomposición al obtener la tanda y el registro de ajustes aplicados incluyen las fuentes
  efectivas.
- `user-settings`: persistencia del filtro de fuentes (global) y fuentes efectivas dentro de los ajustes aplicados.
- `progress-overview`: el progreso y el total disponible cuentan solo frases de fuentes desbloqueadas.
- `settings-screen`: sección del filtro de fuentes.
- `practice-session`: no se ofrece revertir una autoevaluación si la tanda se ha recompuesto.
- `phrase-catalog`: paquete de depuración y su contrato.
- `pack-purchases`: desbloqueo y reembolso por broadcast en la build de depuración.

## ADR y alcance

- Aplica ADR-0033 ("Entrada en la tanda y en el progreso" y "Pérdida del derecho"), que ya sustituye en parte a
  ADR-0027; respeta ADR-0029 (bloque `9000` de depuración), ADR-0031 (el filtro va en el almacén de ajustes, que ya se
  copia; los derechos siguen fuera) y ADR-0034 (los derechos llegan por `EntitlementRepository`).
- Dentro del alcance del MVP (ADR-0018 y la ampliación de paquetes de `docs/plan-mvp.md`). No requiere ADR nuevo.

## Fuera de alcance

- Tienda, muestras y navegación a ella (B5); Play Billing (B4); indicadores de paquete y marca "Nueva" (B6); contenido
  del primer paquete (B7).
- Recomponer la tanda en vivo mientras la pantalla de práctica está abierta: se recompone en la siguiente obtención.
- Prioridad para las frases recién compradas (descartada en ADR-0033).
- Reservar el id de paquete `base` en el contrato del registro (anotado aparte).
- Interfaz de depuración para compras.

## Impact

- `:core:domain`: `CatalogPhrase`, `PhraseSource`, casos de uso de fuentes, `ObtainActiveBatch`, `GenerateSession`,
  `RegenerateActiveBatchForLevel`, `ObtainProgressOverview`, `SettingsRepository` (filtro y ajustes aplicados con
  fuentes), puerto de nombres de paquetes.
- `:core:data`: mapeo de la fuente, `DataStoreSettingsDataSource`, data source del registro de paquetes, assets y
  `strings.xml` de depuración, contrato del catálogo de depuración.
- `:core:testing`: fakes de los puertos nuevos o cambiados.
- `:feature:settings`: sección de fuentes y sus textos en los 7 idiomas.
- `:feature:session`: descarta la reversión pendiente tras una recomposición.
- `:app`: receptor de broadcast de depuración y enlaces de DI.
- Sin librerías nuevas ni cambios en `practice.db`.
