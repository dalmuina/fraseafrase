# Spec Delta

## ADDED Requirements

### Requirement: Muestras de cada paquete en el registro

Cada paquete del registro MUST poder declarar la lista ordenada de los ids de sus frases de muestra (`sampleIds`). Un
paquete sin esa lista MUST leerse sin muestras, sin error y sin dejar de cargar el registro ni la base.

#### Scenario: Un paquete con muestras

- **GIVEN** el registro con el paquete `p1` y las muestras `1000-a1-saludos-001` y `1000-a1-familia-001`
- **WHEN** se carga el registro de paquetes
- **THEN** `p1` tiene las muestras `1000-a1-saludos-001` y `1000-a1-familia-001`, en ese orden

#### Scenario: Un paquete sin muestras

- **GIVEN** el registro con el paquete `p1` sin el campo `sampleIds`
- **WHEN** se carga el registro de paquetes
- **THEN** el registro contiene `p1` sin muestras

### Requirement: Nombre y descripción de cada paquete

Cada paquete del registro MUST exponer su nombre y su descripción en el idioma de la interfaz, a partir de sus claves de
texto. Si la clave del nombre no existe, el nombre MUST ser el id del paquete; si la de la descripción no existe, la
descripción MUST quedar vacía. Ninguno de los dos casos MUST lanzar un error.

#### Scenario: Claves existentes

- **GIVEN** el paquete `p1` con la clave de nombre `pack_p1_name` ("Viajes") y la de descripción `pack_p1_description`
  ("Aeropuertos y hoteles")
- **WHEN** se obtienen los paquetes del registro
- **THEN** `p1` tiene el nombre "Viajes" y la descripción "Aeropuertos y hoteles"

#### Scenario: Claves inexistentes

- **GIVEN** el paquete `p1` con claves de nombre y de descripción que no existen en los recursos
- **WHEN** se obtienen los paquetes del registro
- **THEN** `p1` tiene el nombre `p1` y la descripción vacía, sin error

### Requirement: Contrato de las muestras del registro

Un test de contrato MUST comprobar que cada paquete del registro tiene exactamente 2 muestras de cada nivel CEFR de A1
a C1 (10 en total), sin repetir, todas de los bloques del paquete y presentes, con ese nivel, en el documento de cada
idioma del paquete. MUST fallar indicando el paquete, la muestra o el nivel y el motivo.

#### Scenario: Muestras correctas

- **GIVEN** el paquete `p1` de bloque `1000` con 2 muestras de cada nivel de A1 a C1, todas en los documentos de `p1` de
  cada idioma con ese nivel
- **WHEN** se ejecuta el contrato de las muestras
- **THEN** la comprobación no devuelve ninguna violación

#### Scenario: Un nivel con una sola muestra incumple el contrato

- **GIVEN** el paquete `p1` con 1 muestra de A2 y 2 de cada uno de los demás niveles
- **WHEN** se ejecuta el contrato de las muestras
- **THEN** la comprobación devuelve `p1` con el nivel A2 y 1 muestra

#### Scenario: Una muestra de otro bloque incumple el contrato

- **GIVEN** el paquete `p1` de bloque `1000` con la muestra `0000-a1-saludos-001`
- **WHEN** se ejecuta el contrato de las muestras
- **THEN** la comprobación devuelve `p1` con la muestra `0000-a1-saludos-001` fuera de sus bloques

#### Scenario: Una muestra que falta en un idioma incumple el contrato

- **GIVEN** el paquete `p1` con la muestra `1000-a1-saludos-001`, presente en su documento de `pt-PT` y ausente del de
  `es-ES`
- **WHEN** se ejecuta el contrato de las muestras
- **THEN** la comprobación devuelve `p1` con la muestra `1000-a1-saludos-001` ausente en `es-ES`

#### Scenario: Una muestra repetida incumple el contrato

- **GIVEN** el paquete `p1` con la muestra `1000-a1-saludos-001` dos veces
- **WHEN** se ejecuta el contrato de las muestras
- **THEN** la comprobación devuelve `p1` con la muestra `1000-a1-saludos-001` repetida

### Requirement: Contrato de los textos de cada paquete

Un test de contrato MUST comprobar que la clave de nombre y la de descripción de cada paquete del registro existen en
los 7 ficheros de textos de la interfaz (el de por defecto y los de `es`, `pt`, `fr`, `de`, `it` y `ru`) de los
recursos que acompañan a ese registro. MUST fallar indicando el paquete, la clave y el idioma que falta.

#### Scenario: Textos completos

- **GIVEN** el paquete `p1` con sus dos claves presentes en los 7 ficheros de textos
- **WHEN** se ejecuta el contrato de los textos
- **THEN** la comprobación no devuelve ninguna violación

#### Scenario: Una clave que falta en un idioma incumple el contrato

- **GIVEN** el paquete `p1` con la clave de descripción `pack_p1_description` ausente del fichero de textos de `ru`
- **WHEN** se ejecuta el contrato de los textos
- **THEN** la comprobación devuelve `p1` con `pack_p1_description` ausente en `ru`

### Requirement: Los registros empaquetados cumplen el contrato de muestras y textos

El registro de publicación y el de depuración, con sus documentos y sus recursos de texto, MUST cumplir el contrato de
las muestras y el de los textos. El paquete `debug` MUST tener 2 muestras de cada nivel CEFR y su nombre y su
descripción traducidos a los 7 idiomas de la interfaz.

#### Scenario: El registro de publicación cumple el contrato

- **GIVEN** el registro, los documentos y los textos de la build de publicación
- **WHEN** se ejecutan los contratos de las muestras y de los textos
- **THEN** ninguno devuelve ninguna violación

#### Scenario: El registro de depuración cumple el contrato

- **GIVEN** el registro, los documentos y los textos de la build de depuración
- **WHEN** se ejecutan los contratos de las muestras y de los textos
- **THEN** ninguno devuelve ninguna violación y el paquete `debug` tiene 10 muestras
