# Spec Delta

## ADDED Requirements

### Requirement: Insignia de cada nivel de consolidación

El sistema MUST asociar a cada nivel de consolidación de 0 a 4 (ADR-0037) una insignia: nivel 0
MUST mostrar la insignia "sin rango"; nivel 1 MUST mostrar la insignia "Bronce"; nivel 2 MUST
mostrar "Plata"; nivel 3 MUST mostrar "Oro"; nivel 4 MUST mostrar "Diamante". Cada insignia, incluida la de nivel 0, MUST mostrar un icono y una etiqueta de texto con
su nombre en el idioma de la interfaz; los nombres citados aquí son los de la interfaz en español.

#### Scenario: Nivel 0 muestra la insignia sin rango

- **GIVEN** una frase con nivel de consolidación 0
- **WHEN** se pinta su insignia
- **THEN** se muestra un icono y la etiqueta "sin rango"

#### Scenario: Nivel 1 muestra Bronce

- **GIVEN** una frase con nivel de consolidación 1
- **WHEN** se pinta su insignia
- **THEN** se muestra un icono y la etiqueta "Bronce"

#### Scenario: Nivel 2 muestra Plata

- **GIVEN** una frase con nivel de consolidación 2
- **WHEN** se pinta su insignia
- **THEN** se muestra un icono y la etiqueta "Plata"

#### Scenario: Nivel 3 muestra Oro

- **GIVEN** una frase con nivel de consolidación 3
- **WHEN** se pinta su insignia
- **THEN** se muestra un icono y la etiqueta "Oro"

#### Scenario: Nivel 4 muestra Diamante

- **GIVEN** una frase con nivel de consolidación 4
- **WHEN** se pinta su insignia
- **THEN** se muestra un icono y la etiqueta "Diamante"

#### Scenario: Insignia en el idioma de la interfaz

- **GIVEN** la interfaz en inglés y una frase con nivel de consolidación 2
- **WHEN** se pinta su insignia
- **THEN** se muestra un icono y la etiqueta "Silver"

## MODIFIED Requirements

### Requirement: Insignias visualmente distintas

Las cinco insignias de nivel 0 a 4 MUST ser distinguibles entre sí por icono o color, además de la
etiqueta de texto.

#### Scenario: Oro y Plata no comparten representación

- **GIVEN** las insignias de nivel 2 (Plata) y nivel 3 (Oro)
- **WHEN** se pintan ambas
- **THEN** usan un icono o un color distinto entre sí

#### Scenario: Sin rango y Bronce no comparten representación

- **GIVEN** las insignias de nivel 0 (sin rango) y nivel 1 (Bronce)
- **WHEN** se pintan ambas
- **THEN** usan un icono o un color distinto entre sí

## REMOVED Requirements

### Requirement: Insignia por nivel de consolidación

**Reason**: se retira la insignia "Platino" y "Diamante" pasa del nivel 5 al 4 (ADR-0037).

**Migration**: lo sustituye el requisito "Insignia de cada nivel de consolidación". El progreso guardado lo convierte `practice-persistence`.
