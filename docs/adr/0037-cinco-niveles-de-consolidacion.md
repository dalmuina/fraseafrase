# ADR-0037: Cinco niveles de consolidación, sin Platino

- **Estado:** Propuesto
- **Fecha:** 2027-01-01
- **Sustituye a:** ADR-0017 (parcialmente, solo el nivel máximo y el enfriamiento de los niveles 4 y 5), ADR-0018
  (parcialmente, solo el rango "0 a 5" del desglose) y ADR-0025 (parcialmente, solo la espera intra-nivel de los
  niveles 4 y 5)

## Contexto

El nivel de consolidación va de 0 a 5: Sin rango, Bronce, Plata, Oro, Platino y Diamante. Cada subida exige 3 aciertos
y un descanso que dobla al anterior (1, 2, 4, 8 y 16 sesiones generadas), así que el último tramo queda muy lejos.

Tras la prueba cerrada, el usuario decide acortar el recorrido quitando un nivel antes de solicitar producción. Ya hay
instalaciones con progreso guardado, incluidas posibles frases en los niveles 4 y 5.

## Decisión

El nivel de consolidación va de **0 a 4**:

| Nivel | 0 | 1 | 2 | 3 | 4 |
|---|---|---|---|---|---|
| Insignia | Sin rango | Bronce | Plata | Oro | Diamante |
| Enfriamiento tras certificar (sesiones) | – | 1 | 2 | 4 | 8 |
| Espera intra-nivel (sesiones) | 1 | 1 | 1 | 2 | 4 |

- Certificar sube a `min(nivel + 1, 4)`. Una frase de nivel 4 que se vuelve a certificar sigue en nivel 4.
- El progreso guardado en los niveles 4 (Platino) y 5 (Diamante) pasa a nivel 4 (Diamante), con una migración no
  destructiva de `practice.db` (ADR-0030). La racha y `dueAtSession` no cambian.

No cambian: la certificación con 3 aciertos, la regla de fallo (ADR-0024), la fórmula de la espera intra-nivel (mitad
del enfriamiento, mínimo 1), la composición de la tanda (ADR-0027) ni los niveles 0 a 3.

## Consecuencias

- **Positivas:**
  - El nivel máximo se alcanza con 12 aciertos en vez de 15.
  - Se mantiene la progresión en la que cada descanso dobla al anterior.
  - Nadie pierde progreso al actualizar.
- **Negativas:**
  - Las frases dominadas vuelven el doble de a menudo: cada 8 sesiones tras certificar, en vez de 16.
  - Las frases que estaban en Platino llegan a Diamante sin los 3 aciertos que les faltaban.
  - Tras migrar no se puede distinguir un Diamante antiguo de un Platino: la conversión no es reversible.
- **Descartado:**
  - Conservar 16 sesiones en Diamante: el salto de 4 a 16 rompe la progresión.
  - Bajar Platino a Oro al migrar: el usuario vería retroceder frases al actualizar.
  - Mantener los valores 0 a 5 y ocultar Platino solo en la interfaz: dejaría un nivel sin insignia propia y dos
    numeraciones distintas.
