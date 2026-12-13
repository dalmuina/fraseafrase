# Proposal

## Why

Google Play exige que toda app tenga su política de privacidad en la ficha de Play Console y también dentro de la propia
app (enlace o texto), aunque no recoja datos. La política ya está publicada en
`https://dalmuina.github.io/fraseafrase-web/privacy/`, pero la app no la enlaza; sin el enlace, la 1.0.0 no cumple.

## What Changes

- Ajustes muestra al final, siempre, la fila "Política de privacidad".
- Tocarla abre la página de la política fuera de la app. Si el dispositivo no puede abrirla, la app sigue en Ajustes.
- El texto de la fila se traduce a los siete idiomas de la interfaz.
- `docs/release.md` recoge dónde está la política y qué hay que mantener alineado.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

- `settings-screen`: requisito nuevo, "Acceso a la política de privacidad".

## Impact

- `:feature:settings` (fila, callback y textos), `:app` (URL y apertura) y `docs/release.md`.
- Sin librerías ni permisos nuevos: la página la abre otra app, así que `release` sigue sin `INTERNET`.
- **ADR:** respeta el ADR-0034 (sin backend, sin cuentas y sin permiso `INTERNET`), el ADR-0010 (la feature no conoce la
  URL ni navega) y el ADR-0014 (tests). No cambia la práctica ni el progreso que delimita el ADR-0018: es un requisito de publicación. No
  hace falta un ADR nuevo.

## Fuera de alcance

- Cambiar el texto de la política o traducirlo a más idiomas (repo `fraseafrase-web`).
- Mostrar la política dentro de la app (WebView o texto incluido).
- Otros enlaces: contacto, licencias, valorar la app.
- Declaraciones de Play Console, `versionCode` y `versionName`.
