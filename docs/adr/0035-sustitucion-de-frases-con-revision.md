# ADR-0035: Sustitución de frases con revisión

- **Estado:** Propuesto
- **Fecha:** 2026-12-04

## Contexto

La regla de permanencia de ids del spec `phrase-catalog`, originada en ADR-0013 y citada como vigente por ADR-0029,
ADR-0031 y ADR-0033, prohíbe borrar o reutilizar el id de una frase publicada. Si una frase publicada resulta ser mala,
solo puede corregirse sin cambiar su sentido. Cambiarla por otra distinta no tiene salida: el progreso guardado por
`(phrase_id, target_locale)` pasaría a contar para una frase que el usuario no ha practicado.

Es un caso extremo: en producción se evitará publicar frases que haya que sustituir. Basta con una salida mínima que
haga que congelar los ids no sea irreversible.

## Decisión

Este ADR completa la permanencia de ids. No sustituye a ningún ADR.

- **Un id nunca se borra.** Una frase publicada conserva su id, su posición en la lista y su fuente.
- **La sustitución es la única excepción a "los ids no se reutilizan".** Un id puede pasar a otra frase si sube su
  `revision`.
- **`revision`** es un campo opcional de cada frase destino: un entero mayor o igual que 1 (ausente = 1). Añadirlo no
  cambia `schemaVersion`. Un mismo id tiene la misma revisión en todos los documentos de su fuente, y un test de
  contrato lo comprueba.
- **Corrección y sustitución.** Corregir el texto sin cambiar su sentido no toca `revision`, y el progreso se conserva.
  Cambiar la frase por otra sube `revision`.
- **Reinicio del progreso.** El progreso guarda la revisión practicada. Si es menor que la del catálogo, deja de contar:
  la frase vuelve a ser nueva y empieza en el nivel 0. En la tanda activa se queda en su posición y pasa a presentarse
  como nueva.
- **El reinicio es perezoso.** Se calcula en el dominio al usar el progreso; no hay una pasada global al arrancar ni al
  sembrar el catálogo. Una revisión guardada mayor que la del catálogo cuenta como vigente.

## Consecuencias

- Positivas:
  - Una frase publicada que resulte ser mala puede cambiarse sin romper ids, orden ni copias de seguridad: como ningún
    id se borra, ADR-0031 sigue siendo cierto.
  - El formato de los ids (ADR-0029) y los paquetes (ADR-0033) no cambian.
- Negativas:
  - Quien practicaba la frase sustituida pierde su progreso en ella, sin aviso.
  - `practice.db` sube a la versión 2 con su migración y su test (ADR-0030).
  - La fila de una frase sustituida que no vuelve a entrar en una tanda sigue guardada con su progreso anterior, así que
    toda lectura del progreso tiene que comprobar su revisión.
  - Ningún test impide que una revisión publicada baje.
- Descartadas:
  - Retirar frases (sacarlas de las tandas sin sustituirlas).
  - Sustituir con un id nuevo y marcar el antiguo como retirado.
  - Reiniciar el progreso en una escritura global al arrancar.
  - Conservar o archivar el progreso de la revisión anterior.
