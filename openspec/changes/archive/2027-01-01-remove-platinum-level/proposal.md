# Proposal

## Why

Tras la prueba cerrada se quiere acortar el recorrido hasta dominar una frase: seis niveles con descansos que se doblan
dejan el último muy lejos. Se hace ahora porque entra en la versión previa a solicitar producción, cuando hay pocas
instalaciones con progreso que convertir.

## What Changes

- Se retira el nivel Platino. Quedan cinco niveles: 0 Sin rango, 1 Bronce, 2 Plata, 3 Oro y 4 Diamante.
- Diamante (nivel 4) descansa 8 sesiones tras certificar y 4 dentro del nivel. Antes descansaba 16 y 8.
- **BREAKING** (datos guardados): las frases guardadas en Platino (4) o Diamante (5) quedan en Diamante (4), con su
  racha y su próximo repaso intactos. La migración no es destructiva, pero no se puede deshacer.
- La pantalla de progreso muestra cinco filas en vez de seis.
- Desaparecen el nombre de Platino en los 7 idiomas y sus iconos.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

- `level-badges`: cinco insignias, con Diamante en el nivel 4.
- `spaced-repetition`: nivel máximo 4, y su enfriamiento y espera intra-nivel.
- `practice-persistence`: migración del estado de práctica de la versión 2 a la 3.
- `practice-session`: nivel máximo en el contador de aciertos, la insignia y su animación.
- `progress-overview`: cinco filas por nivel.
- `practice-batch`: solo los niveles citados en un escenario; la composición no cambia.

## Impact

- **ADR:** se propone ADR-0037, que sustituye en parte a ADR-0017, ADR-0018 y ADR-0025. Se respetan ADR-0024 (fallo),
  ADR-0027 (composición), ADR-0030 (migraciones) y ADR-0031 (copia de seguridad). El alcance del MVP (ADR-0018) solo
  cambia en el rango de niveles del desglose.
- **Módulos:** `:core:domain`, `:core:data`, `:core:designsystem`, `:feature:session` y `:feature:progress`.
- **Datos:** `practice.db` pasa a la versión 3. Una copia de seguridad hecha con la versión 2 se migra al abrirse.
- **Dependencias:** ninguna nueva.

## Fuera de alcance

- Cambiar los 3 aciertos por nivel, la regla de fallo o la composición de la tanda.
- Subir `versionCode` y actualizar la ficha de Play ("from 0 to 5"): van con la preparación de la versión.
- El recordatorio de estudio, que es otro cambio.
- Los mocks de referencia de `design/mock/`, que conservan Platino como histórico.
