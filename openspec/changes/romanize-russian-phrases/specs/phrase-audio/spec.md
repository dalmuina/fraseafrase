## ADDED Requirements

### Requirement: El audio lee el texto destino, no la transliteración

Al activar el control de escuchar, el sistema MUST reproducir el `target` de la frase revelada en su locale aunque la
frase declare transliteración y la pantalla la muestre.

#### Scenario: Escuchar una frase rusa transliterada reproduce el cirílico

- **GIVEN** una frase revelada con `target` "Добрый день!", transliteración "Dobryy den'!" y locale de destino `ru-RU`
- **WHEN** el usuario activa el control de escuchar
- **THEN** el sistema reproduce "Добрый день!" en el locale `ru-RU`
