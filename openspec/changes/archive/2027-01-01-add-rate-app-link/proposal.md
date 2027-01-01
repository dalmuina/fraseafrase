# Proposal

## Why

El informe de la prueba cerrada (`Testers Community`) señala que la app no ofrece ninguna forma de valorarla. Las
valoraciones dan visibilidad en Google Play, y hoy el usuario tiene que buscar la ficha por su cuenta.

## What Changes

- Ajustes muestra siempre la fila "Valorar la app", entre "Cómo funciona" y "Política de privacidad".
- Tocarla abre la ficha de la app en Google Play. Si el dispositivo no puede abrirla, la app sigue en Ajustes.
- El texto de la fila se traduce a los siete idiomas de la interfaz.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

- `settings-screen`: requisito nuevo, "Acceso a valorar la app"; "Acceso a Cómo funciona" cambia de posición relativa,
  porque la fila nueva queda entre ella y la política.

## Impact

- `:feature:settings` (fila, callback y textos) y `:app` (URL y apertura).
- Sin librerías ni permisos nuevos: la ficha la abre otra app, así que `release` sigue sin `INTERNET`.
- **ADR:** respeta el ADR-0010 (la feature no conoce la URL ni navega), el ADR-0014 (tests) y el ADR-0034 (sin permiso
  `INTERNET`). No cambia la práctica ni el progreso que delimita el ADR-0018. No hace falta un ADR nuevo.

## Fuera de alcance

- Pedir la valoración automáticamente (por ejemplo, tras varios aciertos) y la API de reseñas de Google Play.
- Reducción de niveles y recordatorio de estudio: son cambios propios de la misma versión.
- Ficha de Google Play, `versionCode` y `versionName`.
