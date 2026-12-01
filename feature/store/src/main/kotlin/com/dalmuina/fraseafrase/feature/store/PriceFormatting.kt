package com.dalmuina.fraseafrase.feature.store

import com.dalmuina.fraseafrase.core.domain.purchases.Price
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/** Formats the price in its own currency following the conventions of [locale]. */
internal fun Price.formatted(locale: Locale): String {
    val currency = Currency.getInstance(currencyCode)
    val format = NumberFormat.getCurrencyInstance(locale)
    format.currency = currency
    // Fixed to the currency's own decimals: 0 for JPY, 2 for EUR.
    format.minimumFractionDigits = currency.defaultFractionDigits
    format.maximumFractionDigits = currency.defaultFractionDigits
    return format.format(BigDecimal.valueOf(amountMicros, MICROS_SCALE))
}

// A micro is a millionth of the currency unit.
private const val MICROS_SCALE = 6
