## ADDED Requirements

### Requirement: La caché de derechos queda fuera de la copia de seguridad
La caché de derechos de Play (`datastore/entitlements.preferences_pb`) es recreable, así que la app MUST excluirla de la
copia en la nube, de la transferencia entre dispositivos y de la copia completa (ADR-0031, ADR-0034). La exclusión
MUST NOT afectar al almacén de ajustes.

#### Scenario: Copia en la nube excluye la caché de derechos
- **GIVEN** las reglas de copia en la nube de Android 12 o superior
- **WHEN** se leen sus exclusiones
- **THEN** incluyen `datastore/entitlements.preferences_pb` en el dominio `file` y no excluyen el almacén de ajustes

#### Scenario: Transferencia entre dispositivos excluye la caché de derechos
- **GIVEN** las reglas de transferencia entre dispositivos de Android 12 o superior
- **WHEN** se leen sus exclusiones
- **THEN** incluyen `datastore/entitlements.preferences_pb` en el dominio `file` y no excluyen el almacén de ajustes

#### Scenario: Copia completa excluye la caché de derechos
- **GIVEN** las reglas de copia completa de Android 8 a 11
- **WHEN** se leen sus exclusiones
- **THEN** incluyen `datastore/entitlements.preferences_pb` en el dominio `file` y no excluyen el almacén de ajustes
