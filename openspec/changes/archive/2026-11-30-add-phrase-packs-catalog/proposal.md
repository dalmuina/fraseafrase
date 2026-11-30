# Proposal: add-phrase-packs-catalog

## Why

ADR-0033 decide que cada paquete de pago trae un documento de frases por idioma, que se siembra por separado y se
identifica en un registro de paquetes. Hoy el catálogo solo admite un documento por idioma (el de la base) y una huella por
idioma. B2 del plan del MVP prepara la estructura y los contratos para que B3 (composición) y B5 (tienda) puedan apoyarse en
ella. La temática de los paquetes aún no está decidida, así que B2 no incluye frases de ningún paquete.

## What Changes

- **Registro de paquetes** `catalog/packs.json` en los assets de `:core:data`. Por cada paquete guarda: id, bloques,
  `productId` y las claves de su nombre y su descripción. En `main` está vacío (`[]`). Si existe un registro de depuración
  `catalog/packs-debug.json` (en B2 no existe), se le añade detrás. Las muestras (D10) y su campo en el registro, que
  ADR-0033 incluye, pasan a B5.
- **Documentos por fuente**: la base sigue en `catalog/phrases-<idioma>.json` y cada paquete va en
  `catalog/packs/<packId>/phrases-<idioma>.json`. Una *fuente* es la base o un paquete.
- **Siembra por documento**: cada (fuente, idioma) se siembra por separado con su propia huella. Cambiar un paquete no
  vuelve a sembrar la base ni los demás paquetes. La siembra no depende del derecho de compra.
- **Orden de catálogo entre documentos**: primero la base y después los paquetes en el orden del registro. Dentro de
  cada documento se mantiene su orden.
- **Idiomas disponibles** solo a partir de los documentos de la base.
- **`catalog.db` v2**: las frases guardan su fuente y su orden de fuente, y la huella pasa a guardarse por (fuente, idioma).
  La base se recrea con `fallbackToDestructiveMigration`, que ya está y ADR-0030 permite en `catalog.db`.
- **Contratos de CI** por fuente: ids paralelos, ids publicados (`released-ids`) por (fuente, idioma) y un único documento de
  portugués por fuente. Se añaden tres más:
  - Registro: sus bloques están en `blocks.txt`, ningún bloque pertenece a dos paquetes y ningún paquete usa `0000`.
  - Cada documento contiene solo bloques de su fuente.
  - Cada paquete tiene un documento por cada idioma de la base.
- **Bloque `9000`** reservado para depuración en `blocks.txt`. Nunca aparece en el registro ni en los documentos de `main`.
- `docs/plan-mvp.md`: temática por decidir, B2 sin muestras (pasan a B5) y la línea "Siguiente" al día.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

- `phrase-catalog`:
  - Pasa de "un documento por idioma" a "un documento por (fuente, idioma)".
  - La siembra, los ids paralelos, la permanencia de ids y el portugués único pasan a ser por fuente.
  - Los idiomas disponibles salen solo de la base.
  - Requisitos nuevos: registro de paquetes y su contrato, bloques de cada documento, documentos de cada paquete por idioma,
    orden de catálogo entre documentos y bloque de depuración.
  - Se quita la referencia obsoleta a `AssetsCatalogDataSourceTest`.

## Impact

- **ADR**:
  - Aplica ADR-0033 en lo que toca a entrega, identificación, idiomas y siembra por documento. No la sustituye.
  - ADR-0029: el registro de bloques gana el bloque `9000`. ADR-0029 deja los bloques al registro, así que no hace falta un
    ADR nuevo.
  - ADR-0030: `catalog.db` se recrea.
  - ADR-0010: todo en `:core:data`.
  - Respeta el alcance del MVP (ADR-0018 y B2 de `docs/plan-mvp.md`).
- **Código**: `:core:data` (`catalog/`: parseo del registro, entidades y DAO de Room, `RoomCatalogDataSource`, lectura de
  assets y contratos de test). `core/data/schemas/` gana `2.json`. `:core:domain` no cambia: el puerto `CatalogRepository`
  sigue igual.
- **Comportamiento en producción**: con el registro vacío, la app hace lo mismo que hoy. La primera ejecución tras
  actualizar vuelve a sembrar la base.

## Fuera de alcance

- **Frases de cualquier paquete**: la temática está por decidir.
- **Registro de depuración `packs-debug.json`**: B2 deja lista la carga, pero no añade el fichero.
- **Muestras de la tienda** y comprobación de las claves de `strings.xml`: van en B5.
- **Puerto del registro en el dominio y la fuente de cada `CatalogPhrase`**: llegan con su primer consumidor (B3/B5).
- **Filtrar por derechos o por el filtro de fuentes**: va en B3. Hasta entonces, `phrases()` devuelve las frases de todas las
  fuentes sembradas. Con el registro vacío, eso solo incluye la base.
- **Permanencia del registro** (ids de paquete y `productId` no se borran ni se reutilizan): se añadirá un contrato de ids
  de paquete publicados con el primer paquete publicado. Mientras el registro esté vacío no hay nada que proteger.
