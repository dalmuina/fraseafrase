# Proposal

## Why

La pantalla de práctica guarda un apunte interno de la tanda cargada para decidir, al volver a Practicar, si tiene que
sustituir lo que muestra. Ese apunte se queda desfasado en dos casos: al revertir una autoevaluación y al pasar al estado
vacío o de error. Como consecuencia (deducido del código, sin test todavía):

- Tras revertir, girar el móvil o cambiar de pestaña y volver oculta la traducción y reinicia la posición a 1.
- Si los derechos cambian entre autoevaluar y revertir, la siguiente autoevaluación no ofrece revertir.
- Si la pantalla pasó a "no hay frases" o a "error de catálogo" y la misma tanda vuelve a estar disponible, volver a
  Practicar no la muestra.

Además, si al revertir ya no hay tanda que mostrar, la pantalla se queda con los controles bloqueados.

Los fallos del apunte (salvo el del estado de error, visto al proponer) están anotados en `docs/plan-mvp.md` ("Pendientes
anotados al cerrar B3") y conviene cerrarlos antes de pasar de la prueba cerrada a producción.

## What Changes

- Volver a Practicar después de revertir conserva la frase, su traducción revelada y la posición.
- La autoevaluación siguiente a una reversión se puede revertir, también si la tanda se recompuso al revertir.
- Volver a Practicar desde el estado vacío o de error muestra la tanda en cuanto vuelve a estar disponible, aunque sea
  idéntica a la última mostrada.
- Si tras revertir no hay tanda que mostrar, la pantalla pasa al estado vacío o al de error.
- `docs/release.md`: se marcan las pruebas de compra que el usuario confirmó el 2026-12-16.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

- `practice-session`: qué se muestra al volver a Practicar tras revertir o desde los estados vacío y de error, y qué se
  muestra si al revertir no hay tanda.

## Impact

- **Código:** solo `PracticeSessionViewModel` en `:feature:session`, y sus tests. Sin librerías ni migraciones.
- **ADR:** respeta ADR-0006 (estado inmutable y casos de uso) y ADR-0010 (dependencias). No necesita un ADR nuevo y está
  dentro del alcance del MVP (ADR-0018).
- **Documentación:** `docs/plan-mvp.md` y `docs/release.md`.

## Fuera de alcance

- Los demás "Posibles fallos" anotados al cerrar B3.
- Qué frase y qué posición se muestran si la tanda se recompone al revertir. Hoy se muestra revelada la primera frase de
  la tanda nueva, con la posición anterior; la spec no cubre ese caso y se anota en `docs/plan-mvp.md`.
- El cierre de la app por un fallo de escritura al pulsar "Empezar".
