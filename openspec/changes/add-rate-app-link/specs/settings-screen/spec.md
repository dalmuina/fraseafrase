# Spec Delta

## ADDED Requirements

### Requirement: Acceso a valorar la app

La pantalla de ajustes MUST mostrar siempre la fila "Valorar la app", justo encima de "Política de privacidad". Tocar la
fila MUST pedir al dispositivo que abra `https://play.google.com/store/apps/details?id=com.dalmuina.fraseafrase` fuera de
la app. Si el dispositivo no tiene ninguna app que pueda abrirla, la app MUST NOT cerrarse y MUST seguir en la pantalla
de ajustes.

#### Scenario: Valorar la app aparece sin paquetes

- **GIVEN** un registro de paquetes vacío
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la fila "Valorar la app" aparece entre "Cómo funciona" y "Política de privacidad"

#### Scenario: Tocar la fila abre la ficha de Google Play

- **GIVEN** la pantalla de ajustes abierta
- **WHEN** el usuario toca la fila "Valorar la app"
- **THEN** se pide al dispositivo abrir `https://play.google.com/store/apps/details?id=com.dalmuina.fraseafrase` una sola
  vez

#### Scenario: Ninguna app puede abrir la ficha

- **GIVEN** un dispositivo sin ninguna app que pueda abrir la ficha de Google Play ni páginas web
- **WHEN** el usuario toca la fila "Valorar la app"
- **THEN** la app no se cierra y sigue en la pantalla de ajustes

## MODIFIED Requirements

### Requirement: Acceso a Cómo funciona

La pantalla de ajustes MUST mostrar siempre la fila "Cómo funciona", justo encima de "Valorar la app". Tocarla
MUST abrir "Cómo funciona" (`welcome`) con el destino de ajustes seleccionado en la barra de navegación inferior.

#### Scenario: Cómo funciona aparece sin paquetes

- **GIVEN** un registro de paquetes vacío
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la fila "Cómo funciona" aparece justo encima de la fila "Valorar la app"

#### Scenario: Cómo funciona va debajo de la tienda

- **GIVEN** el registro con el paquete `p1`
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la fila "Cómo funciona" aparece entre "Paquetes de frases" y "Valorar la app"

#### Scenario: Tocar la fila abre la explicación

- **GIVEN** la pantalla de ajustes abierta
- **WHEN** el usuario toca la fila "Cómo funciona"
- **THEN** se muestra la primera página de "Cómo funciona" y el destino de ajustes sigue seleccionado

#### Scenario: Cambiar de pestaña cierra la explicación

- **GIVEN** "Cómo funciona" abierto desde Ajustes
- **WHEN** el usuario selecciona Progreso y después Ajustes
- **THEN** se muestra la pantalla de ajustes
