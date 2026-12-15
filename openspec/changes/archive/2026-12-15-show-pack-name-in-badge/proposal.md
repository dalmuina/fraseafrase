# Proposal

## Why

La tarjeta de práctica marca las frases de paquete con un texto genérico, "Paquete". Con cinco paquetes a la venta, quien
tiene más de uno activo no sabe de cuál viene cada frase. El usuario pidió corregirlo antes de la prueba cerrada.

## What Changes

- La marca de paquete muestra el nombre del paquete de la frase ("Viajes", "Negocios"…) en lugar de "Paquete", en el
  idioma de la interfaz y con el mismo nombre que ya usan la tienda y Ajustes.
- El icono de la marca pasa a tener la descripción accesible "Paquete", para que un lector de pantalla siga
  anunciando que el nombre es el de un paquete.
- Las frases de la base siguen sin marca.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

- `phrase-indicators`: "Marca con el nombre del paquete" sustituye a "Marca de frase de paquete", que prohibía mostrar el
  nombre; "Marcas distinguibles sin depender del color" se ajusta al texto nuevo.

## Impact

- `:core:domain` (sesión de práctica), `:core:designsystem` (`DsPackBadge`) y `:feature:session` (tarjeta). Se ajustan
  los tests de `:core:data` que construyen el caso de uso.
- Sin cambios de esquema, assets, textos traducidos, permisos ni librerías.
- **ADR:** respeta el ADR-0033 (paquetes y registro), el ADR-0010 (el design system no conoce el dominio y la feature
  no conoce `:core:data`) y el ADR-0006. No cambia la práctica ni el progreso que delimita el ADR-0018. No hace falta un
  ADR nuevo.

## Fuera de alcance

- Un color o icono distinto por paquete.
- Que tocar la marca abra la tienda o el filtro de fuentes.
- Mostrar el paquete en Progreso o en el resumen de la tanda.
- Marcar las frases de la base.
- Cambiar los nombres de los paquetes o sus traducciones.
