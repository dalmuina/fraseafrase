package com.dalmuina.fraseafrase.core.data.catalog

import com.dalmuina.fraseafrase.core.domain.purchases.Pack
import com.dalmuina.fraseafrase.core.domain.purchases.PackId
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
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

    /** Data source over in-memory assets and strings. */
    private fun TestScope.dataSource(assets: Map<String, String>, strings: Map<String, String> = emptyMap()) =
        AssetPackDataSource(
            read = assets::get,
            resolveName = strings::get,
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
}
