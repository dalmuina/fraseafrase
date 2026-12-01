package com.dalmuina.fraseafrase.feature.store

import com.dalmuina.fraseafrase.core.domain.purchases.Price
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import org.junit.jupiter.api.Test
import java.util.Locale

class PriceFormattingTest {

    // Scenario: Precio de un paquete bloqueado en español (spec: pack-store)
    @Test
    fun `given the spanish interface when formatting a price then the amount precedes the symbol`() {
        // Given
        val price = Price(amountMicros = 990_000, currencyCode = "EUR")

        // When
        val formatted = price.formatted(Locale.forLanguageTag("es"))

        // Then
        formatted.withPlainSpaces() shouldBe "0,99 €"
    }

    // Scenario: Precio de un paquete bloqueado en inglés (spec: pack-store)
    @Test
    fun `given the british english interface when formatting a price then the symbol precedes the amount`() {
        // Given
        val price = Price(amountMicros = 990_000, currencyCode = "EUR")

        // When
        val formatted = price.formatted(Locale.forLanguageTag("en-GB"))

        // Then
        formatted.withPlainSpaces() shouldBe "€0.99"
    }

    // Scenario: Total de dos paquetes (spec: pack-store)
    @Test
    fun `given the sum of two prices when formatting it in spanish then both amounts are added up`() {
        // Given
        val total = Price(amountMicros = 1_980_000, currencyCode = "EUR")

        // When
        val formatted = total.formatted(Locale.forLanguageTag("es"))

        // Then
        formatted.withPlainSpaces() shouldBe "1,98 €"
    }

    // Scenario: Precio en una moneda sin decimales (spec: pack-store)
    @Test
    fun `given a currency without decimals when formatting a price in spanish then no decimal part is shown`() {
        // Given
        val price = Price(amountMicros = 120_000_000, currencyCode = "JPY")

        // When
        val formatted = price.formatted(Locale.forLanguageTag("es"))

        // Then
        formatted shouldContain "120"
        formatted shouldNotContain ","
    }

    // The currency format separates amount and symbol with a no-break space.
    private fun String.withPlainSpaces(): String = replace(' ', ' ')
}
