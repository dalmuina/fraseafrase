# Proposal: add-pack-indicators

## Why

Con los paquetes de frases (B2–B5) el usuario practica frases de la base y de los paquetes comprados mezcladas en la
misma tanda, sin forma de saber de dónde viene cada una ni cuáles ve por primera vez. El plan de la MVP (B6) pide
marcarlo en la tarjeta antes de producir el contenido del primer paquete (B7).

## What Changes

- La tarjeta de práctica muestra la marca **"Nueva"** en lugar de la insignia de nivel cuando la frase nunca se ha
  autoevaluado (sin registro de respuestas, ADR-0027). Tras su primera autoevaluación, acierto o fallo, la frase
  muestra la insignia de su nivel ("Sin rango" en nivel 0) sin la transición animada de cambio de insignia, que solo
  existe para cambios de nivel. Revertir esa primera respuesta vuelve a mostrar "Nueva".
- La tarjeta muestra la marca **"Paquete"** a la derecha de la insignia (o de "Nueva") en las frases que vienen de un
  paquete. Las frases de la base no llevan marca de origen. La marca no muestra el nombre del paquete.
- Ambas marcas combinan color con icono y texto: el color solo no basta para distinguirlas.
- Dos componentes nuevos en `:core:designsystem` (`DsNewPhraseBadge`, `DsPackBadge`) con sus textos traducidos a los
  idiomas de la interfaz.
- `PracticeItem` gana el origen de la frase y si es nueva; `ObtainPracticeSession` los rellena a partir de
  `CatalogPhrase.catalogSource` y `PhraseProgress.answerHistory`. Sin cambios de persistencia.

## Capabilities

### New Capabilities

- `phrase-indicators`: marcas de la tarjeta de práctica que informan de la frase sin cambiar su práctica: frase nueva
  (nunca autoevaluada) y frase de paquete.

### Modified Capabilities

- `practice-session`: el requisito "Insignia de nivel de consolidación visible" deja de aplicarse a las frases nuevas,
  que muestran la marca "Nueva" en su lugar.

## Impact

- `:core:domain`: `PracticeItem` (campos nuevos con valor por defecto) y `ObtainPracticeSession`.
- `:core:designsystem`: `DsNewPhraseBadge`, `DsPackBadge`, dos iconos vectoriales y dos textos en los 7 idiomas de la
  interfaz.
- `:feature:session`: cabecera de `PhraseCard` (`PracticeSessionPhraseCard.kt`) y sus previews.
- Sin dependencias nuevas, sin cambios de base de datos ni de navegación.

### ADR afectados

- ADR-0027: "nueva" se define como frase sin registro de respuestas, el dato que este ADR ya mantiene.
- ADR-0033: el origen de la frase es su `PhraseSource`; no se lee el registro de paquetes.
- ADR-0010: los componentes `Ds` reciben solo tipos de Kotlin/Compose; el mapeo desde el dominio lo hace la feature.
- ADR-0018 (alcance del MVP): los paquetes están dentro del alcance de la 1.0.0 (ADR-0033, ADR-0034) y B6 forma parte
  del plan. No hace falta un ADR nuevo.

## Fuera de alcance

- Nombre o color propio de cada paquete en la tarjeta (exigiría leer `PackRepository` desde la sesión).
- Marcas en Progreso, en la tienda o en cualquier pantalla distinta de Practicar.
- Prioridad o filtro de frases nuevas o de paquete en la composición de la tanda.
- Cambios en la animación de cambio de insignia (`DsLevelBadgeChange`).
