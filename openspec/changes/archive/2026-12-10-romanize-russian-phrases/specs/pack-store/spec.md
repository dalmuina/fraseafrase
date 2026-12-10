## ADDED Requirements

### Requirement: Muestras transliteradas

Si una frase de muestra declara transliteración en el idioma destino activo, su muestra MUST mostrar la transliteración
en lugar de su `target`. La traducción en el idioma de origen no cambia.

#### Scenario: Muestra de un paquete en ruso

- **GIVEN** el idioma destino activo `ru-RU`, el idioma de origen `es-ES` y el paquete `p1` con la muestra
  `1000-a1-saludos-001` de `target` "Доброе утро", transliteración "Dobroye utro" y origen "Buenos días" como primera
- **WHEN** el usuario toca "Ver muestras" en `p1`
- **THEN** la primera muestra muestra el nivel A1, "Dobroye utro" y "Buenos días", y no muestra "Доброе утро"

#### Scenario: Muestra sin transliteración

- **GIVEN** el idioma destino activo `pt-PT`, el idioma de origen `es-ES` y el paquete `p1` con la muestra
  `1000-a1-saludos-001` ("Bom dia" / "Buenos días") sin transliteración como primera
- **WHEN** el usuario toca "Ver muestras" en `p1`
- **THEN** la primera muestra muestra el nivel A1, "Bom dia" y "Buenos días"
