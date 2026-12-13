# Spec Delta

## ADDED Requirements

### Requirement: Acceso a la política de privacidad

La pantalla de ajustes MUST mostrar, como último elemento, la fila "Política de privacidad", haya o no paquetes en el
registro. Tocar la fila MUST pedir al dispositivo que abra `https://dalmuina.github.io/fraseafrase-web/privacy/` fuera de
la app. Si el dispositivo no tiene ninguna app que pueda abrirla, la app MUST NOT cerrarse y MUST seguir en la pantalla
de ajustes.

#### Scenario: La fila aparece sin paquetes

- **GIVEN** un registro de paquetes vacío
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la fila "Política de privacidad" aparece

#### Scenario: La fila es la última

- **GIVEN** el registro con el paquete `p1`
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la fila "Política de privacidad" aparece debajo de la fila "Paquetes de frases"

#### Scenario: Tocar la fila abre la política

- **GIVEN** la pantalla de ajustes abierta
- **WHEN** el usuario toca la fila "Política de privacidad"
- **THEN** se pide al dispositivo abrir `https://dalmuina.github.io/fraseafrase-web/privacy/` una sola vez

#### Scenario: Ninguna app puede abrir la política

- **GIVEN** un dispositivo sin ninguna app que pueda abrir páginas web
- **WHEN** el usuario toca la fila "Política de privacidad"
- **THEN** la app no se cierra y sigue en la pantalla de ajustes
