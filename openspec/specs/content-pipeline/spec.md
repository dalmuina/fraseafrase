# content-pipeline Specification

## Purpose

Permite crear y revisar las frases del catálogo fuera de la app, con la API de Claude, gastando solo lo autorizado y
sin repetir trabajo ya pagado.

## Requirements

### Requirement: Ningún gasto sin autorización
La herramienta SHALL mostrar el coste estimado antes de enviar peticiones de pago y MUST enviarlas solo si el comando
indica un tope de gasto en dólares igual o superior a la estimación. La clave de API SHALL leerse únicamente de
`FRASEAFRASE_REVIEW_API_KEY`.

#### Scenario: Sin tope de gasto
- **WHEN** se ejecuta la generación o la validación sin tope de gasto
- **THEN** muestra la estimación y no envía ninguna petición

#### Scenario: Estimación por encima del tope
- **WHEN** la estimación es de 1,20 $ y el tope es de 1,00 $
- **THEN** no envía ninguna petición y termina con error

#### Scenario: Falta la clave
- **WHEN** `FRASEAFRASE_REVIEW_API_KEY` no está definida aunque exista `ANTHROPIC_API_KEY`
- **THEN** termina con error sin enviar ninguna petición

### Requirement: Reanudación sin pagar dos veces
La herramienta SHALL guardar el identificador de cada lote enviado antes de esperar su resultado, y cada resultado
correcto en cuanto lo reciba. Al relanzar el mismo comando MUST enviar solo las peticiones sin resultado correcto.

#### Scenario: Corte mientras se espera un lote
- **WHEN** el proceso se interrumpe con un lote enviado y se relanza
- **THEN** recupera ese lote y no lo envía de nuevo

#### Scenario: Saldo agotado a mitad
- **WHEN** de 5 peticiones 3 terminan bien y 2 fallan por falta de saldo, y se relanza tras recargar
- **THEN** envía solo las 2 que fallaron

### Requirement: Generación paralela en 7 idiomas
Cada frase generada SHALL tener texto en `es-ES`, `pt-PT`, `en-GB`, `fr-FR`, `de-DE`, `it-IT` y `ru-RU`, con un nivel y
un tema del guion del paquete. Las respuestas incompletas MUST descartarse y contar como pendientes.

#### Scenario: Respuesta completa
- **WHEN** se generan 20 frases de un nivel y un tema
- **THEN** cada una tiene los 7 textos no vacíos y ese nivel y tema

#### Scenario: Falta un idioma
- **WHEN** una frase de la respuesta no tiene texto en `de-DE`
- **THEN** la frase se descarta y el recuento del paquete la muestra como pendiente

### Requirement: Generación solo de lo que falta
Cada frase aceptada SHALL recibir su id definitivo `<bloque>-<nivel>-<tema>-<nnn>`, con el número libre más bajo de su
bloque, nivel y tema. Al relanzar, la generación SHALL pedir por cada nivel y tema solo las frases que faltan hasta las
del guion, enviando las ya aceptadas para no repetirlas. Un nivel y tema completo MUST NOT volver a pedirse. Eliminar
una fila la convierte en pendiente.

#### Scenario: Falta una frase de un tema
- **GIVEN** un nivel y tema con 19 de 20 filas aceptadas
- **WHEN** se relanza la generación
- **THEN** envía una sola petición que pide 1 frase, y la aceptada recibe el número libre

### Requirement: Detección local de repeticiones
La comprobación local SHALL marcar las frases cuyo texto normalizado (NFC, minúsculas, sin puntuación Unicode,
espacios simples incluido el de no separación, conservando tildes) coincida con otra del mismo idioma, y las casi repetidas: similitud de caracteres de 0,85 o más en `es-ES` o `en-GB`.
Compara contra la base, todos los paquetes y las frases nuevas entre sí.

#### Scenario: Repetida salvo puntuación
- **WHEN** una frase nueva es `¿Me trae la cuenta?` y la base tiene `Me trae la cuenta.`
- **THEN** se marca como repetida con el id de la existente

#### Scenario: Casi repetida
- **WHEN** una frase nueva es `¿Me puede traer la cuenta, por favor?` y existe `¿Me puede traer la cuenta, por favor, señor?`
- **THEN** se marca como casi repetida

#### Scenario: Frases distintas
- **WHEN** una frase nueva es `La reunión empieza a las nueve.` y no hay ninguna parecida
- **THEN** no se marca

### Requirement: Comprobación local de forma
La comprobación local SHALL marcar: pregunta o exclamación de `es-ES` sin signo de apertura; `fr-FR` sin espacio antes
de `? ! : ;`; signo final distinto entre idiomas; texto `ru-RU` sin cirílico o cirílico en otro idioma; y `es-ES` con
más palabras que el máximo de su nivel (A1 10, A2 14, B1 18, B2 24, C1 30).

#### Scenario: Falta el signo de apertura
- **WHEN** el texto `es-ES` es `Dónde está el baño?`
- **THEN** se marca la frase e idioma

#### Scenario: Frase demasiado larga para su nivel
- **WHEN** una frase A1 tiene 11 palabras en `es-ES`
- **THEN** se marca

### Requirement: Validación que devuelve solo fallos
La validación SHALL revisar cada frase con sus 7 textos y devolver únicamente hallazgos, cada uno con id, idioma, tipo,
gravedad (`error` o `mejora`), texto propuesto y motivo. Una frase correcta MUST NOT producir hallazgos.

#### Scenario: Frase con un error
- **WHEN** la validación detecta un brasileñismo en `pt-PT`
- **THEN** el informe contiene un hallazgo con ese id, `pt-PT` y un texto propuesto

#### Scenario: Frase correcta
- **WHEN** la validación no detecta ningún problema en una frase
- **THEN** la frase no aparece en el informe y queda registrada como revisada

### Requirement: Memoria de lo revisado
La herramienta SHALL registrar en un fichero versionado cada frase revisada junto con la huella de sus 7 textos, y MUST
omitir las que no hayan cambiado. La calibración MUST NOT consultar ni modificar este registro.

#### Scenario: Segunda pasada sin cambios
- **WHEN** se valida un documento ya revisado y sin cambios
- **THEN** no envía ninguna petición

#### Scenario: Una frase cambió
- **WHEN** cambia el texto `it-IT` de una frase revisada
- **THEN** solo esa frase se vuelve a validar

### Requirement: Aplicación de correcciones
La herramienta SHALL aplicar los hallazgos `error` del informe (y los `mejora` solo si se pide) a las filas pendientes
de escribir o a los documentos del catálogo. MUST
conservar ids, orden y formato, regenerar la transliteración de los textos `ru-RU` cambiados y registrar el texto
resultante como revisado. Un hallazgo cuyo id o idioma no exista MUST abortar sin escribir nada.

#### Scenario: Corrección en ruso
- **WHEN** se aplica un hallazgo `error` sobre un texto `ru-RU`
- **THEN** cambian `target` y `romanization` de esa frase y ninguna otra

#### Scenario: Id inexistente
- **WHEN** el informe tiene un id que no está en las filas ni en el catálogo sobre los que se aplica
- **THEN** termina con error y no cambia nada

#### Scenario: Corrección de una fila aún no escrita
- **GIVEN** una fila aún no escrita, ya validada, con un hallazgo `error` en `pt-PT`
- **WHEN** se aplica el informe y se escribe el paquete completo
- **THEN** el documento `pt-PT` contiene el texto propuesto con el mismo id, y una validación posterior no envía esa frase

### Requirement: Hallazgos ligados al texto revisado
Cada hallazgo SHALL llevar la huella de los textos revisados, y MUST omitirse, informando del recuento, si los textos
actuales de la frase ya no tienen esa huella. Si dos hallazgos `error` proponen textos distintos para el mismo id e
idioma, la herramienta SHALL avisar y MUST NOT registrar la frase como revisada.

#### Scenario: Hallazgo de un texto que ya cambió
- **GIVEN** un hallazgo sobre una frase que después se editó o se regeneró con el mismo id
- **WHEN** se aplica el informe
- **THEN** la frase no cambia, no se registra como revisada y el resultado cuenta el hallazgo como obsoleto

### Requirement: Un paquete se escribe completo
La herramienta SHALL escribir los 7 documentos de un paquete solo cuando tenga las 500 frases de su guion, con ids
`<bloque>-<nivel>-<tema>-<nnn>`. MUST NOT sobrescribir un paquete ya escrito.

#### Scenario: Paquete ya escrito
- **GIVEN** un paquete cuyos documentos ya existen
- **WHEN** se intenta escribir de nuevo
- **THEN** termina con error y no cambia nada

#### Scenario: Paquete incompleto
- **WHEN** hay 480 de las 500 frases
- **THEN** no escribe ningún documento e indica cuántas faltan por nivel y tema

#### Scenario: Paquete completo
- **GIVEN** las 500 filas del bloque 2000
- **WHEN** se escribe el paquete
- **THEN** hay 7 documentos con los mismos 500 ids, todos empiezan por `2000-`, y todas las frases `ru-RU` tienen
  `romanization`

### Requirement: Calibración de la validación
La herramienta SHALL poder validar un juego de al menos 40 frases, de las que al menos 20 tienen un error conocido y al
menos 15 son correctas, e informar de cuántos errores detecta y cuántas frases correctas marca. Un error cuenta como
detectado si hay un hallazgo en esa frase y en el idioma esperado; una frase correcta cuenta como falsa alarma si tiene
algún hallazgo `error`.

#### Scenario: Informe de calibración
- **WHEN** la validación detecta 18 de 20 errores y marca 1 de 20 frases correctas
- **THEN** el informe muestra 90 % de detección y 5 % de falsas alarmas
