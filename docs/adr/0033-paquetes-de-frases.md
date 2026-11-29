# ADR-0033: Paquetes de frases

- **Estado:** Propuesto
- **Fecha:** 2026-11-29
- **Sustituye a:** ADR-0028 (parcialmente: la huella y la siembra pasan a ser por documento, no por idioma) y ADR-0027
  (parcialmente: qué frases son candidatas y qué es "orden de catálogo"). Siguen vigentes el resto de ambas,
  ADR-0029 (formato de ids y bloques) y ADR-0031 (copia de seguridad).

## Contexto

La 1.0.0 incluye paquetes temáticos de pago (`docs/plan-mvp.md`, decisiones D4, D5, D6, D9 y D10). ADR-0029 ya
reserva un bloque del id para cada paquete, pero no dice cómo se entrega un paquete, cómo se relaciona con un producto
de Play, cómo entran sus frases en la tanda ni qué pasa si se pierde el derecho de uso. La compra en sí (Play Billing,
compras simuladas, caché de derechos) es objeto de un ADR aparte.

## Decisión

### Entrega

- El contenido de todos los paquetes viaja en el APK. Una compra desbloquea; no descarga nada.
- Cada paquete tiene un documento de frases por idioma, con el mismo formato que el catálogo base. Un documento
  contiene solo frases de los bloques de su paquete.
- Cada documento se siembra por separado, con su propia huella SHA-256 (sustituye la siembra por idioma de ADR-0028).
  Cambiar un paquete no resiembra la base ni los demás paquetes. Sembrar un paquete no depende de tener su derecho.
- El formato admite una futura descarga sin cambios: el dominio solo ve frases y derechos, no de dónde llegan.

### Identificación

- **Registro de paquetes**: un asset versionado en el repositorio. Por paquete guarda un id estable, sus bloques
  (ADR-0029: el principal y, si los hay, los de ampliación), el `productId` de Play, la clave de su nombre y la de su
  descripción en `strings.xml` y los ids de sus frases de muestra.
- El paquete de una frase se deduce de su bloque. El bloque `0000` es el catálogo base: siempre desbloqueado, no está
  en el registro de paquetes ni tiene producto.
- El id de paquete y el `productId` son permanentes: no se borran ni se reutilizan, como los ids de frase.
- Un test de contrato comprueba que todo bloque del registro está en `blocks.txt`, que ningún bloque pertenece a dos
  paquetes y que todas las frases de un documento son de los bloques de su paquete.

### Idiomas

- Un paquete se compra una vez y vale para los 7 idiomas.
- Cada paquete tiene un documento por cada idioma soportado, con los mismos ids (el contrato de ids paralelos de la
  base se extiende a cada paquete), y su propio `released-ids` por idioma.

### Tienda

- Cada paquete se muestra con su nombre, su descripción de temas y varias frases de muestra de cada nivel CEFR. Las
  muestras se ven sin comprar; fuera de la tienda no se muestra ninguna frase de un paquete bloqueado.

### Crecimiento

- Un paquete ya vendido puede crecer: sus frases nuevas van al final de su documento y se numeran dentro de su bloque
  (o en un bloque de ampliación registrado). Quien lo compró las recibe sin pagar de nuevo.
- Un paquete nunca pierde frases publicadas (permanencia de ids).

### Entrada en la tanda y en el progreso

- **Fuentes**: la base y cada paquete desbloqueado. En Ajustes, un filtro de fuentes indica cuáles entran en la tanda.
  Todo lo desbloqueado está activo por defecto, también un paquete recién desbloqueado. Siempre queda al menos una
  fuente activa.
- **Candidatas** (sustituye "solo frases del nivel CEFR elegido" de ADR-0027): las frases del nivel CEFR elegido
  (ADR-0021) cuya fuente está desbloqueada y activa. Se aplica a todos los tramos, también a las frases con progreso.
- **Orden de catálogo** (sustituye su definición en ADR-0027): primero la base y después los paquetes en el orden del
  registro; dentro de cada documento, su orden. Las nuevas siguen entrando por nivel CEFR y, dentro del nivel, en ese
  orden.
- Cambiar el filtro de fuentes recompone la tanda igual que un cambio de ajustes de ADR-0027.
- **Progreso**: cuenta solo frases de fuentes desbloqueadas. El filtro de fuentes afecta solo a la tanda.
- El filtro se guarda con los ajustes y entra en la copia de seguridad (ADR-0031). Un paquete activo en el filtro sin
  derecho se ignora hasta que se recupera el derecho.

### Pérdida del derecho

- Si se pierde el derecho de un paquete (reembolso o compra anulada), sus frases dejan de ser candidatas y dejan de
  contar en el progreso. La tanda activa se recompone sin ellas, como con un cambio de ajustes.
- Su progreso en `practice.db` no se borra. Si se recupera el derecho, vuelve tal como estaba.
- No es un error: no se lanza ninguna excepción ni se muestra un fallo, solo el estado del paquete en la tienda.

## Consecuencias

- **Positivas:**
  - `practice.db` no cambia: el progreso ya se guarda por (id, idioma) y el paquete sale del id.
  - Añadir un paquete no toca la base, el esquema ni los ids existentes.
  - Entregar en el APK evita alojamiento, verificación de integridad y el permiso de INTERNET para el contenido.
  - Perder un derecho es reversible y no destruye datos.
- **Negativas:**
  - El APK lleva el contenido de todos los paquetes, comprados o no (unos 200 KB comprimidos por cada 1000 frases).
    El contenido de pago se puede extraer del APK.
  - `catalog.db` sube de versión para guardar la huella por documento (se recrea: ADR-0030 solo exige migración en
    `practice.db`).
  - La composición y el progreso dependen ahora de los derechos de compra.
- **Descartado:**
  - Campo `pack` en cada frase: repite el bloque y cambia el esquema de todos los documentos.
  - `productId` igual al bloque, sin registro: ata los ids de Play a los del catálogo y no deja sitio para la
    descripción ni las muestras.
  - Paquetes en el mismo documento que la base: cualquier cambio de un paquete resembraría todo el idioma y el
    contrato por paquete sería más difícil.
  - Descarga de los paquetes: no ahorra peso y obliga a backend o alojamiento.
  - Sin filtro de fuentes: quien compra un paquete temático no puede centrarse en él.
  - Prioridad para lo recién comprado entre las nuevas: más estado y reglas en la composición; se puede revisar después.
  - Borrar el progreso al perder el derecho: perdería datos si el derecho vuelve (compra restaurada).
