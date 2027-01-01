## ADDED Requirements

### Requirement: Traducción revelada transliterada

Si la frase revelada declara transliteración en el idioma destino, la pantalla MUST mostrar la transliteración como
traducción y MUST NOT mostrar su `target`. Si no la declara, MUST mostrar su `target`. El texto de origen no cambia.

#### Scenario: Revelar una frase rusa muestra la transliteración

- **GIVEN** `es-ES` como idioma de origen, `ru-RU` como idioma destino activo y la frase A de la tanda, con texto de
  origen "Buenas tardes", `target` "Добрый день!" y transliteración "Dobryy den'!", sin revelar
- **WHEN** el usuario revela la frase
- **THEN** la pantalla muestra "Dobryy den'!" junto a "Buenas tardes" y no muestra "Добрый день!"

#### Scenario: Revelar una frase sin transliteración muestra su texto destino

- **GIVEN** `es-ES` como idioma de origen, `pt-PT` como idioma destino activo y la frase A de la tanda, con texto de
  origen "Buenos días" y `target` "Bom dia", sin transliteración y sin revelar
- **WHEN** el usuario revela la frase
- **THEN** la pantalla muestra "Bom dia" junto a "Buenos días"

#### Scenario: Antes de revelar no se muestra la transliteración

- **GIVEN** la frase A de la tanda con transliteración "Dobryy den'!", sin revelar
- **WHEN** el usuario abre la pantalla de práctica
- **THEN** la pantalla no muestra "Dobryy den'!" ni "Добрый день!"
