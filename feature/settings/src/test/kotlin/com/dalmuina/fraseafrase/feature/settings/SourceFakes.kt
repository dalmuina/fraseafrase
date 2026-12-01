package com.dalmuina.fraseafrase.feature.settings

import com.dalmuina.fraseafrase.core.domain.purchases.PackRepository
import com.dalmuina.fraseafrase.core.testing.FakeEntitlementRepository
import com.dalmuina.fraseafrase.core.testing.FakePackRepository
import com.dalmuina.fraseafrase.core.testing.FakeSourceFilterRepository

/** Fakes de los puertos del filtro de fuentes; por defecto no hay paquetes desbloqueados ni exclusiones. */
internal class SourceFakes(
    val packs: PackRepository = FakePackRepository(),
    val entitlements: FakeEntitlementRepository = FakeEntitlementRepository(),
    val filter: FakeSourceFilterRepository = FakeSourceFilterRepository(),
)
