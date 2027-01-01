# Architecture Decision Records

Registro de decisiones de arquitectura del proyecto. Cada ADR es inmutable una vez aceptado:
si una decisión cambia, se crea un ADR nuevo que **sustituye** al anterior (y el antiguo pasa a estado `Sustituido por ADR-XXXX`).
Un ADR `Propuesto` puede editarse. La única edición permitida a un ADR `Aceptado` es el cambio de su línea de estado al aceptar el ADR que lo sustituye.

| ADR | Título | Estado |
|-----|--------|--------|
| [0001](0001-registrar-decisiones-con-adr.md) | Registrar decisiones de arquitectura con ADR | Aceptado |
| [0002](0002-desarrollo-guiado-por-especificaciones-openspec.md) | Desarrollo guiado por especificaciones con OpenSpec | Aceptado |
| [0003](0003-portugues-europeo-modelo-multivariante.md) | Portugués europeo con modelo de datos multivariante | Aceptado |
| [0004](0004-offline-first-sin-backend-ni-ia.md) | Offline-first, sin backend ni IA en el MVP | Sustituido por 0013 |
| [0005](0005-clean-architecture-modular.md) | Clean Architecture modular | Sustituido por 0010 |
| [0006](0006-ui-compose-mvvm-udf-hilt.md) | UI con Jetpack Compose, MVVM/UDF e inyección con Hilt | Aceptado |
| [0007](0007-estrategia-de-testing-tdd.md) | Estrategia de testing y TDD obligatorio | Sustituido por 0014 |
| [0008](0008-minsdk-26.md) | minSdk 26 | Aceptado |
| [0009](0009-alcance-del-mvp.md) | Alcance del MVP | Sustituido por 0012 |
| [0010](0010-clean-architecture-modular-design-system-y-data-sources.md) | Clean Architecture modular con design system y data sources | Aceptado |
| [0011](0011-detekt-1-23-con-daemon-gradle-jdk-21.md) | detekt 1.23 con el daemon de Gradle en JDK 21 | Aceptado |
| [0012](0012-modelo-de-practica-por-tandas.md) | Modelo de práctica por tandas y alcance del MVP | Sustituido por 0015 |
| [0013](0013-persistencia-catalogo-json-y-estado-en-room.md) | Persistencia con catálogo JSON en assets y estado del usuario en Room 3 | Sustituido por 0019 |
| [0014](0014-estrategia-de-testing-junit-6-y-junit-4-instrumentado.md) | Estrategia de testing con JUnit 6 y JUnit 4 en instrumentados | Aceptado |
| [0015](0015-bajada-instantanea-de-nivel-ante-un-fallo.md) | Bajada instantánea de nivel de consolidación ante un fallo | Sustituido por 0016 |
| [0016](0016-generar-sesion-por-cuotas.md) | Generar sesión por cuotas en vez de cerrar tanda con aviso | Sustituido por 0017 |
| [0017](0017-repeticion-por-contador-de-sesiones.md) | Repetición por contador de sesiones, sin cola de arrastradas | Sustituido por 0018, 0021, 0024, 0025 y 0037 (solo nivel máximo y enfriamiento de 4 y 5) |
| [0018](0018-progreso-basico-sin-certificadas-de-la-tanda-activa.md) | Progreso básico sin certificadas de la tanda activa | Sustituido por 0037 (solo el rango "0 a 5" del desglose) |
| [0019](0019-catalogo-en-room-y-seleccion-de-idioma-destino.md) | Catálogo en Room, selección de idioma destino y origen derivado del dispositivo | Sustituido por 0022, 0023 y 0028 |
| [0020](0020-respaldo-de-origen-sin-coincidir-con-el-destino.md) | El respaldo del idioma de origen nunca coincide con el idioma destino | Sustituido por 0023 |
| [0021](0021-filtro-cefr-exacto-en-reforzar-y-dominadas.md) | Filtro CEFR exacto en "a reforzar" y "dominadas" | Aceptado |
| [0022](0022-separar-frases-destino-de-sus-traducciones.md) | Separar las frases destino de sus traducciones en documentos y tablas independientes | Sustituido por 0023 |
| [0023](0023-origen-del-dispositivo-y-texto-de-origen-desde-frases.md) | Origen del dispositivo y texto de origen desde las frases | Sustituido por 0032 (solo la regla "Idioma de origen") |
| [0024](0024-un-fallo-resta-un-acierto.md) | Un fallo resta un acierto, no un nivel | Aceptado |
| [0025](0025-rotacion-de-tanda-por-prioridad-y-aprendizaje.md) | Rotación de la tanda por prioridad y aprendizaje | Sustituido por 0026, 0027 y 0037 (solo espera intra-nivel de 4 y 5) |
| [0026](0026-tanda-llena-hasta-n-con-repaso-adelantado.md) | Tanda llena hasta N con repaso adelantado | Sustituido por 0027 |
| [0027](0027-rotacion-anti-bloqueo-de-la-tanda.md) | Rotación anti-bloqueo de la tanda | Sustituido por 0033 (solo candidatas y orden de catálogo) |
| [0028](0028-resembrado-del-catalogo-por-huella-de-contenido.md) | Resembrado del catálogo por huella de contenido | Sustituido por 0033 (solo siembra y huella por documento) |
| [0029](0029-formato-de-los-ids-de-frase.md) | Formato de los ids de frase | Aceptado |
| [0030](0030-politica-de-migraciones-de-las-bases-room.md) | Política de migraciones de las bases Room | Aceptado |
| [0031](0031-politica-de-copia-de-seguridad.md) | Política de copia de seguridad | Aceptado |
| [0032](0032-origen-por-lista-de-idiomas-e-idioma-base.md) | Origen por la lista de idiomas del dispositivo y el idioma base | Aceptado |
| [0033](0033-paquetes-de-frases.md) | Paquetes de frases | Aceptado |
| [0034](0034-compras-de-paquetes-con-play-billing.md) | Compras de paquetes con Play Billing | Aceptado |
| [0035](0035-sustitucion-de-frases-con-revision.md) | Sustitución de frases con revisión | Aceptado |
| [0036](0036-transliteracion-opcional-del-texto-destino.md) | Transliteración opcional del texto destino | Aceptado |
| [0037](0037-cinco-niveles-de-consolidacion.md) | Cinco niveles de consolidación, sin Platino | Aceptado |
| [0038](0038-recordatorio-de-estudio-local.md) | Recordatorio de estudio local | Propuesto |

## Plantilla

```markdown
# ADR-XXXX: Título

- **Estado:** Propuesto | Aceptado | Sustituido por ADR-YYYY
- **Fecha:** AAAA-MM-DD

## Contexto
Qué problema o fuerza obliga a decidir.

## Decisión
Qué se decide, en presente y de forma concreta.

## Consecuencias
Positivas, negativas y lo que queda descartado.
```
