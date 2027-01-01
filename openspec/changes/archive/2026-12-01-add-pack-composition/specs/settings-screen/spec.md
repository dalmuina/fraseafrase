## ADDED Requirements

### Requirement: Sección del filtro de fuentes

La pantalla de ajustes MUST mostrar la sección "Fuentes de frases" solo si hay al menos un paquete desbloqueado, con un
interruptor por cada opción del filtro de fuentes (`phrase-sources`) en su orden: la base con un nombre propio de la
interfaz y cada paquete con su nombre. Cada interruptor MUST reflejar si su fuente está activa.

#### Scenario: Sin paquetes desbloqueados no hay sección

- **GIVEN** ningún paquete desbloqueado
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la sección "Fuentes de frases" no aparece

#### Scenario: Con un paquete desbloqueado aparece la sección

- **GIVEN** el paquete `p1` desbloqueado con el nombre "Viajes" y un filtro sin exclusiones
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la sección muestra el interruptor de la base y después el de "Viajes", ambos activados

#### Scenario: Un paquete pendiente no aparece

- **GIVEN** el paquete `p1` desbloqueado y el paquete `p2` pendiente
- **WHEN** el usuario abre la pantalla de ajustes
- **THEN** la sección muestra solo los interruptores de la base y de `p1`

### Requirement: Cambiar un interruptor de fuente

Cambiar un interruptor MUST activar o desactivar su fuente de inmediato, sin botón de guardar, y la sección MUST
mostrar el filtro resultante. El interruptor de la única fuente activa MUST mostrarse deshabilitado.

#### Scenario: Desactivar la base

- **GIVEN** la sección con la base y `p1` activadas
- **WHEN** el usuario desactiva el interruptor de la base
- **THEN** el interruptor de la base queda desactivado, el de `p1` queda activado y deshabilitado, y la base queda
  excluida del filtro guardado

#### Scenario: Volver a activar la base

- **GIVEN** la sección con la base desactivada y `p1` activada y deshabilitada
- **WHEN** el usuario activa el interruptor de la base
- **THEN** ambos interruptores quedan activados y habilitados, y el filtro guardado no excluye ninguna fuente
