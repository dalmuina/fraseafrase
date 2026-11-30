# Spec Delta

## ADDED Requirements

### Requirement: Las compras simuladas quedan fuera de la copia de seguridad
El almacén del sistema de compras simulado (`datastore/simulated_purchases.preferences_pb`, solo presente en la build
de depuración) es recreable, así que la app MUST excluirlo de la copia en la nube, de la transferencia entre
dispositivos y de la copia completa (ADR-0031, ADR-0034). La exclusión MUST NOT afectar al almacén de ajustes.

#### Scenario: Copia en la nube excluye las compras simuladas
- **GIVEN** las reglas de copia en la nube de Android 12 o superior
- **WHEN** se leen sus exclusiones
- **THEN** incluyen `datastore/simulated_purchases.preferences_pb` en el dominio `file`

#### Scenario: Transferencia entre dispositivos excluye las compras simuladas
- **GIVEN** las reglas de transferencia entre dispositivos de Android 12 o superior
- **WHEN** se leen sus exclusiones
- **THEN** incluyen `datastore/simulated_purchases.preferences_pb` en el dominio `file`

#### Scenario: Copia completa excluye las compras simuladas
- **GIVEN** las reglas de copia completa de Android 8 a 11
- **WHEN** se leen sus exclusiones
- **THEN** incluyen `datastore/simulated_purchases.preferences_pb` en el dominio `file`
