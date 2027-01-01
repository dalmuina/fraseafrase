package com.dalmuina.fraseafrase.core.data.catalog

import com.dalmuina.fraseafrase.core.domain.purchases.Pack
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.PhraseId
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AssetPackDataSourceTest {

    private fun registry(vararg ids: String) = ids.joinToString(prefix = "[", postfix = "]") { id ->
        """{ "id": "$id", "blocks": ["1000"], "productId": "$id", "nameKey": "name_$id", "descriptionKey": "d" }"""
    }

    private val textsRegistry =
        """[{ "id": "p1", "blocks": ["1000"], "productId": "p1",
            "nameKey": "pack_p1_name", "descriptionKey": "pack_p1_description" }]"""

    /** Data source over in-memory assets and strings. */
    private fun TestScope.dataSource(assets: Map<String, String>, strings: Map<String, String> = emptyMap()) =
        AssetPackDataSource(
            read = assets::get,
            resolveText = strings::get,
            dispatcher = UnconfinedTestDispatcher(testScheduler),
        )

    // Scenario: Opciones con un paquete desbloqueado (spec: phrase-sources), pack order and name
    @Test
    fun `given main and debug registries when listing packs then they keep registry order with resolved names`() =
        runTest {
            // Given
            val source = dataSource(
                assets = mapOf(
                    "catalog/packs.json" to registry("p2", "p1"),
                    "catalog/packs-debug.json" to registry("dbg"),
                ),
                strings = mapOf("name_p1" to "Travel", "name_p2" to "Work", "name_dbg" to "Debug"),
            )

            // When
            val packs = source.packs()

            // Then
            packs.shouldContainExactly(
                Pack(PackId("p2"), "Work"),
                Pack(PackId("p1"), "Travel"),
                Pack(PackId("dbg"), "Debug"),
            )
        }

    // Design D7: a name key without a string falls back to the pack id
    @Test
    fun `given a name key without a string when listing packs then the id is the name`() = runTest {
        // Given
        val source = dataSource(assets = mapOf("catalog/packs.json" to registry("p1")))

        // When
        val packs = source.packs()

        // Then
        packs.shouldContainExactly(Pack(PackId("p1"), "p1"))
    }

    // phrase-catalog: "Claves existentes"
    @Test
    fun `given existing name and description keys when listing packs then both texts are resolved`() = runTest {
        // Given
        val source = dataSource(
            assets = mapOf("catalog/packs.json" to textsRegistry),
            strings = mapOf("pack_p1_name" to "Viajes", "pack_p1_description" to "Aeropuertos y hoteles"),
        )

        // When
        val packs = source.packs()

        // Then
        packs.shouldContainExactly(Pack(PackId("p1"), "Viajes", description = "Aeropuertos y hoteles"))
    }

    // phrase-catalog: "Claves inexistentes"
    @Test
    fun `given missing name and description keys when listing packs then name is the id and description empty`() =
        runTest {
            // Given
            val source = dataSource(assets = mapOf("catalog/packs.json" to textsRegistry))

            // When
            val packs = source.packs()

            // Then
            packs.shouldContainExactly(Pack(PackId("p1"), "p1", description = ""))
        }

    // phrase-catalog: "Un paquete con muestras"
    @Test
    fun `given a pack with samples when listing packs then it exposes them in order`() = runTest {
        // Given
        val samples = """, "sampleIds": ["1000-a1-saludos-001", "1000-a1-familia-001"]}"""
        val source = dataSource(assets = mapOf("catalog/packs.json" to textsRegistry.replace("}", samples)))

        // When
        val packs = source.packs()

        // Then
        packs.single().sampleIds.shouldContainExactly(
            PhraseId("1000-a1-saludos-001"),
            PhraseId("1000-a1-familia-001"),
        )
    }

    // Design D7: an unreadable registry counts as empty
    @Test
    fun `given an unreadable registry when listing packs then there are none`() = runTest {
        // Given
        val source = dataSource(assets = mapOf("catalog/packs.json" to "[{ not json"))

        // When
        val packs = source.packs()

        // Then
        packs.shouldBeEmpty()
    }

    // Spec pack-purchases: "Paquete fuera del registro", only registry packs have a Play product
    @Test
    fun `given a registry with two packs when listing product ids then each pack maps to its product`() = runTest {
        // Given
        val products = registry("p1", "p2")
            .replace(""""productId": "p1"""", """"productId": "pack_p1"""")
            .replace(""""productId": "p2"""", """"productId": "pack_p2"""")
        val source = dataSource(assets = mapOf("catalog/packs.json" to products))

        // When
        val productIds = source.productIds()

        // Then
        productIds shouldBe mapOf(PackId("p1") to "pack_p1", PackId("p2") to "pack_p2")
    }

    // Spec pack-purchases: "Paquete fuera del registro"
    @Test
    fun `given an empty registry when listing product ids then there are none`() = runTest {
        // Given
        val source = dataSource(assets = mapOf("catalog/packs.json" to "[]"))

        // When
        val productIds = source.productIds()

        // Then
        productIds shouldBe emptyMap()
    }
}
