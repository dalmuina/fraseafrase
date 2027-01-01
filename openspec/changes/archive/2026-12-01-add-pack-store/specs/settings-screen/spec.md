# Spec Delta

## ADDED Requirements

### Requirement: Acceso a la tienda de paquetes

La pantalla de ajustes MUST mostrar la fila "Paquetes de frases" si el registro de paquetes tiene al menos un paquete, y
MUST NOT mostrarla si está vacío. Tocar la fila MUST abrir la tienda de paquetes (`pack-store`).

#### Scenario: Registro vacío

- **GIVEN** un registro de paquetes vacío, como en la build de publicación actual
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
