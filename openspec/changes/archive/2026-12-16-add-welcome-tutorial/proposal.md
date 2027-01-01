# Proposal

## Why

La app abre directamente en Practicar y no explica el método: que un fallo resta un solo acierto o que el repaso va por
sesiones no se dice en ningún sitio. Además, un usuario nuevo empieza con el primer idioma disponible (hoy alemán A1) sin
que nada le diga que puede cambiarlo. Conviene resolverlo antes de la prueba cerrada de Play.

## What Changes

- En el primer arranque, la app muestra una bienvenida de tres páginas antes de Practicar: dos explican el método y la
  tercera pide elegir el idioma destino y el nivel CEFR.
- "Saltar" lleva a la página de elección, no a la práctica. Ningún idioma aparece preseleccionado, y "Empezar" se activa
  al elegir uno.
- La primera tanda se compone después de elegir, con ese idioma y ese nivel.
- La bienvenida se muestra hasta que se completa. Quien ya usa la app también la ve una vez, sin perder progreso ni ajustes.
- Ajustes muestra la fila "Cómo funciona", que abre solo las dos páginas de explicación.
- Todos los textos se traducen a los siete idiomas de la interfaz.

## Capabilities

### New Capabilities

- `welcome`: bienvenida del primer arranque (explicación y elección de idioma destino y nivel) y consulta posterior de la
  explicación.

### Modified Capabilities

- `app-navigation`: la app abre en práctica solo si la bienvenida está completada, y la barra inferior solo se muestra
  a partir de entonces.
- `settings-screen`: requisito nuevo, "Acceso a Cómo funciona". Además se corrige un dato obsoleto en el escenario
  "Registro vacío" del requisito "Acceso a la tienda de paquetes" (anotado en `docs/plan-mvp.md`), sin cambiar su
  comportamiento.

## Impact

- Módulo nuevo `:feature:welcome`. Cambian `:core:domain`, `:core:data`, `:core:testing`, `:core:designsystem`,
  `:feature:settings` y `:app`.
- Dato nuevo en el almacén de ajustes: si la bienvenida se ha completado. Sin migraciones ni librerías nuevas.
- **ADR:** respeta el ADR-0010 (la feature nueva depende solo de `:core:domain` y `:core:designsystem`), el ADR-0006, el
  ADR-0019 y el ADR-0032 (el origen no se puede elegir como destino) y el ADR-0031 (el dato es estado del usuario y se
  copia con los ajustes). No cambia el método de práctica ni el progreso que delimita el ADR-0018; es una ayuda pedida por
  el usuario para la 1.0.0. No hace falta un ADR nuevo.

## Fuera de alcance

- Elegir en la bienvenida el tamaño de tanda, las fuentes o los paquetes, y mencionar la tienda.
- Avisos superpuestos sobre la pantalla de práctica.
- Cambiar el idioma destino por defecto o el idioma de origen.
- `versionCode` y `versionName` (`prepare-play-testing`).
