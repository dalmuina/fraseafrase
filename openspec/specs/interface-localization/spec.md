# interface-localization Specification

## Purpose

Define en qué idioma se muestran los textos de la interfaz, independientemente del idioma destino que se practica
y del idioma de origen de las frases.

## Requirements

### Requirement: Idioma de la interfaz según el dispositivo

La interfaz MUST mostrarse en español, portugués, inglés, francés, alemán, italiano o ruso según el idioma del
dispositivo, sea cual sea su región. Si ningún idioma del dispositivo está entre los siete, MUST mostrarse en inglés.

#### Scenario: Inglés de otra región

- **GIVEN** un dispositivo con `en-US` como único idioma
- **WHEN** se muestra Ajustes
- **THEN** el título es "Settings"

#### Scenario: Portugués de Brasil

- **GIVEN** un dispositivo con `pt-BR` como único idioma
- **WHEN** se muestra Ajustes
- **THEN** el título es "Definições"

#### Scenario: Idioma sin traducción

- **GIVEN** un dispositivo con `ja-JP` como único idioma
- **WHEN** se muestra Ajustes
- **THEN** el título es "Settings"

#### Scenario: Español de otra región

- **GIVEN** un dispositivo con `es-MX` como único idioma
- **WHEN** se muestra Ajustes
- **THEN** el título es "Ajustes"

### Requirement: Todos los textos de la interfaz traducidos

Cada texto visible y cada descripción de accesibilidad propia de la interfaz MUST existir en los siete idiomas.
El nombre de la app, los nombres de los idiomas del selector y los códigos CEFR MUST permanecer sin traducir.

#### Scenario: Ningún idioma tiene textos sin traducir

- **GIVEN** los textos de la interfaz de cada módulo
- **WHEN** se ejecuta el análisis estático de Android
- **THEN** no informa de ninguna traducción ausente

#### Scenario: Práctica en alemán

- **GIVEN** la interfaz en alemán y una frase sin revelar
- **WHEN** se muestra Practicar
- **THEN** el botón de revelar muestra "Übersetzung anzeigen"

#### Scenario: Ajustes en francés

- **GIVEN** la interfaz en francés
- **WHEN** se muestra Ajustes
- **THEN** la etiqueta del nivel es "Niveau CECRL"

#### Scenario: Progreso en italiano

- **GIVEN** la interfaz en italiano
- **WHEN** se muestra Progreso
- **THEN** la etiqueta del total es "Frasi disponibili"

#### Scenario: Navegación en inglés

- **GIVEN** la interfaz en inglés
- **WHEN** se muestra la barra de navegación
- **THEN** sus destinos son "Practice", "Progress" y "Settings"

#### Scenario: Los nombres de los idiomas no se traducen

- **GIVEN** la interfaz en alemán
- **WHEN** se muestra el selector de idioma destino
- **THEN** la opción de portugués muestra "Português (Portugal)"

### Requirement: Textos con cantidad en plural correcto

Los textos que incluyen una cantidad (aciertos que faltan y número de frases) MUST usar la forma plural que
corresponde a esa cantidad en el idioma de la interfaz.

#### Scenario: Falta un acierto en español

- **GIVEN** la interfaz en español y una frase a la que le falta 1 acierto para la insignia "Plata"
- **WHEN** se muestra Practicar
- **THEN** el aviso es "Te falta 1 acierto para la insignia Plata"

#### Scenario: Faltan varios aciertos en español

- **GIVEN** la interfaz en español y una frase a la que le faltan 2 aciertos para la insignia "Bronce"
- **WHEN** se muestra Practicar
- **THEN** el aviso es "Te faltan 2 aciertos para la insignia Bronce"

#### Scenario: Una sola frase en un nivel

- **GIVEN** la interfaz en español y un nivel de consolidación 1 con 1 frase
- **WHEN** se muestra Progreso
- **THEN** la fila indica "1 frase"

#### Scenario: Plural con un idioma de dispositivo sin traducción

- **GIVEN** un dispositivo con `ja-JP` como único idioma y un nivel de consolidación 1 con 1 frase
- **WHEN** se muestra Progreso
- **THEN** la fila indica "1 phrase"

#### Scenario: Formas plurales del ruso

- **GIVEN** la interfaz en ruso y niveles con 1, 2, 5 y 21 frases
- **WHEN** se muestra Progreso
- **THEN** las filas indican "1 фраза", "2 фразы", "5 фраз" y "21 фраза"

### Requirement: Cantidad e insignia destacadas en el aviso

En el aviso de aciertos que faltan, la cantidad y el nombre de la insignia MUST destacarse en los siete idiomas,
sea cual sea el orden en que aparezcan en la frase.

#### Scenario: Destacados según el orden de la traducción

- **GIVEN** un texto de aviso en el que el nombre de la insignia aparece antes que la cantidad
- **WHEN** se compone el aviso
- **THEN** se destacan exactamente el nombre de la insignia y la cantidad, y el texto completo no cambia
