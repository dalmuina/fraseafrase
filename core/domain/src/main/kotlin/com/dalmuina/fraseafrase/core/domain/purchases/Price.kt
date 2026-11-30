package com.dalmuina.fraseafrase.core.domain.purchases

/**
 * Pack price in micro-units and ISO 4217 currency code.
 * It holds no formatted text: formatting belongs to the presentation layer.
 */
data class Price(
    val amountMicros: Long,
    val currencyCode: String,
)
