# ADR-0038: Recordatorio de estudio local

- **Estado:** Propuesto
- **Fecha:** 2027-01-01

## Contexto

El ADR-0012 dejó las notificaciones fuera del MVP, como cambio posterior. El usuario decide añadir, antes de solicitar
producción, un recordatorio diario opcional que solo avisa si ese día no se ha practicado.

La app no tiene servidor ni cuentas, así que el aviso debe generarse en el dispositivo. Android limita el trabajo en segundo
plano (Doze, ahorro de batería) y borra las alarmas al reiniciar el móvil o forzar el cierre de la app. El repaso se mide en
sesiones, no en días (ADR-0012), por lo que hasta ahora la app no guardaba ninguna fecha.

## Decisión

- El recordatorio es **local**: una alarma inexacta de un solo uso (`AlarmManager.setAndAllowWhileIdle`) que, al llegar,
  programa la siguiente. No se usan alarmas exactas, mensajería remota ni WorkManager.
- La alarma se vuelve a programar al arrancar el móvil, al cambiar la hora o la zona, al actualizar la app y cada vez que la app
  pasa a primer plano. Una alarma perdida no se recupera.
- Está apagado por defecto y es común a todos los idiomas destino. El permiso de notificaciones se pide solo al activarlo.
- "Ha practicado hoy" significa haber autoevaluado al menos una frase en la fecha local. Esa fecha es **solo** para el
  recordatorio: no interviene en el repaso, los niveles ni la composición de la tanda, que siguen contando sesiones.
- El ajuste y la fecha de la última práctica son estado del usuario: viven en el almacén de ajustes y entran en la copia de
  seguridad (ADR-0031).
- El dominio lee el tiempo por el puerto `Clock`; las reglas viven en `:core:domain` y los adaptadores de alarma y notificación
  en `:core:platform` (ADR-0010).
- El tono no presiona: sin rachas de días ni mensajes de culpa.

## Consecuencias

- **Positivas:** funciona sin conexión, sin librerías nuevas y sin enviar datos; no necesita el permiso de alarmas exactas.
- **Negativas:**
  - La hora es aproximada: en Android 12 o superior suele llegar en menos de una hora, y más tarde con ahorro de batería.
  - Algunos fabricantes restringen las alarmas en segundo plano; la app no puede evitarlo.
  - Dos permisos nuevos que declarar en la política de privacidad.
- **Descartado:**
  - WorkManager: aplaza el trabajo en Doze y añade una librería.
  - Alarma exacta: exige un permiso especial que Google Play reserva para alarmas y calendarios.
  - Guardar el historial de días practicados: no hace falta para esta regla y acercaría la app a las rachas.
