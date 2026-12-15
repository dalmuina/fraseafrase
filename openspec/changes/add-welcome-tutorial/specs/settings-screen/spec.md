# Spec Delta

## ADDED Requirements

### Requirement: Acceso a Cómo funciona

La pantalla de ajustes MUST mostrar siempre la fila "Cómo funciona", justo encima de "Política de privacidad". Tocarla
MUST abrir "Cómo funciona" (`welcome`) con el destino de ajustes seleccionado en la barra de navegación inferior.

#### Scenario: Cómo funciona aparece sin paquetes

- **GIVEN** un registro de paquetes vacío
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la fila "Cómo funciona" aparece justo encima de la fila "Política de privacidad"

#### Scenario: Cómo funciona va debajo de la tienda

- **GIVEN** el registro con el paquete `p1`
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la fila "Cómo funciona" aparece entre "Paquetes de frases" y "Política de privacidad"

#### Scenario: Tocar la fila abre la explicación

- **GIVEN** la pantalla de ajustes abierta
- **WHEN** el usuario toca la fila "Cómo funciona"
- **THEN** se muestra la primera página de "Cómo funciona" y el destino de ajustes sigue seleccionado

#### Scenario: Cambiar de pestaña cierra la explicación

- **GIVEN** "Cómo funciona" abierto desde Ajustes
- **WHEN** el usuario selecciona Progreso y después Ajustes
- **THEN** se muestra la pantalla de ajustes

## MODIFIED Requirements

### Requirement: Acceso a la tienda de paquetes

La pantalla de ajustes MUST mostrar la fila "Paquetes de frases" si el registro de paquetes tiene al menos un paquete, y
MUST NOT mostrarla si está vacío. Tocar la fila MUST abrir la tienda de paquetes (`pack-store`).

#### Scenario: Registro vacío

- **GIVEN** un registro de paquetes vacío
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la fila "Paquetes de frases" no aparece

#### Scenario: Registro con paquetes

- **GIVEN** el registro con el paquete `p1`, sin ningún paquete desbloqueado
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la fila "Paquetes de frases" aparece

#### Scenario: Tocar la fila abre la tienda

- **GIVEN** la pantalla de ajustes con la fila "Paquetes de frases"
- **WHEN** el usuario toca la fila
- **THEN** se pide abrir la tienda de paquetes
