# Proposal

## Why

La app solo ayuda a quien se acuerda de abrirla. El usuario quiere incluir, en la versión que se sube antes de solicitar
producción, un recordatorio diario opcional que no presione: una notificación a la hora elegida, solo si ese día no se ha
practicado.

## What Changes

- Ajustes muestra la tarjeta "Recordatorio de estudio": un interruptor, apagado por defecto, y la hora, 20:00 por defecto.
- Con el recordatorio activado, la app avisa una vez al día, desde la hora elegida, si ese día no se ha autoevaluado ninguna frase
  en ningún idioma destino. Cambiar la hora después de recibir el aviso puede producir otro ese mismo día. La notificación nombra el idioma destino activo y abre la app.
- La app guarda en el dispositivo la fecha de la última práctica.
- Al activar el recordatorio se pide el permiso de notificaciones (Android 13 o superior). Sin permiso, el interruptor sigue
  activado y la tarjeta avisa y da acceso a los ajustes de notificaciones del sistema.
- El recordatorio se mantiene tras reiniciar el móvil, cambiar la hora o la zona horaria y actualizar la app.
- Textos en los siete idiomas de la interfaz.

## Capabilities

### New Capabilities

- `study-reminder`: cuándo se recuerda practicar, qué cuenta como haber practicado, qué dice la notificación y qué se guarda.

### Modified Capabilities

- `settings-screen`: requisitos nuevos para la tarjeta del recordatorio, el permiso y el aviso de notificaciones bloqueadas.

## Impact

- `:core:domain` (reglas y puertos, incluido `Clock`, que aún no existía), `:core:testing` (fakes), `:core:data` (ajuste y
  fecha de la última práctica), `:core:platform` (reloj, alarma y notificación), `:feature:settings` (tarjeta) y `:app`
  (permisos, receptor y cableado). `AnswerPhrase` pasa a registrar la fecha de práctica.
- Permisos nuevos: `POST_NOTIFICATIONS` y `RECEIVE_BOOT_COMPLETED`. Sin librerías nuevas, sin `INTERNET` y sin alarmas exactas.
- **ADR:** nuevo ADR-0038 (recordatorio de estudio local), propuesto en este cambio. El ADR-0012 dejó las notificaciones fuera
  del MVP como cambio posterior y el ADR-0018 no cambia: la práctica, los niveles y el progreso son los mismos. Respeta el
  ADR-0010 (módulos) y el ADR-0031 (los datos nuevos son estado del usuario en el almacén de ajustes y entran en la copia).

## Fuera de alcance

- Varios recordatorios al día, días de la semana, una hora por idioma y posponer.
- Rachas de días, objetivos diarios y mensajes que presionen al usuario.
- Recuperar un recordatorio perdido con el móvil apagado.
- Retirar una notificación ya mostrada cuando el usuario practica.
- Ficha de Google Play y `versionCode`.
