package com.dalmuina.fraseafrase.core.domain.purchases

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class PackIdTest {

    // Scenario: PackId rechaza valores en blanco (design D1)
    @ParameterizedTest
    @ValueSource(strings = ["", " ", "\t"])
    fun `given a blank value when building a pack id then throws IllegalArgumentException`(value: String) {
        // When / Then
        shouldThrow<IllegalArgumentException> {
            PackId(value)
        }
    }

    // Scenario: PackId acepta valores no vacíos (design D1)
    @Test
    fun `given a non blank value when building a pack id then the value is kept`() {
        // When
        val id = PackId("1000-pt-viajes")

        // Then
        id.value shouldBe "1000-pt-viajes"
    }
}
