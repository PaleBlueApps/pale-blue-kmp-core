package com.paleblueapps.kmpcore.formatters.number

import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.text.ParsePosition
import java.util.Locale

internal object AndroidNumberFormatter: NumberFormatter {

    override fun format(value: Double, localeCode: String?): String {
        val numberFormat = localeCode?.let {
            NumberFormat.getNumberInstance(Locale.forLanguageTag(it))
        } ?: NumberFormat.getNumberInstance()

        return numberFormat.format(value)
    }

    override fun format(value: Int, localeCode: String?): String {
        val numberFormat = localeCode?.let {
            NumberFormat.getNumberInstance(Locale.forLanguageTag(it))
        } ?: NumberFormat.getNumberInstance()

        return numberFormat.format(value)
    }

    override fun format(value: Long, localeCode: String?): String {
        val numberFormat = localeCode?.let {
            NumberFormat.getNumberInstance(Locale.forLanguageTag(it))
        } ?: NumberFormat.getNumberInstance()

        return numberFormat.format(value)
    }

    override fun parseAsDouble(text: String, localeCode: String?): Double? {
        return parse(text, localeCode)?.toDouble()
    }

    override fun parseAsInt(text: String, localeCode: String?): Int? {
        val number = parseAsLong(text, localeCode) ?: return null
        return if (number < Int.MIN_VALUE || number > Int.MAX_VALUE) null else number.toInt()
    }

    override fun parseAsLong(text: String, localeCode: String?): Long? {
        val number = parse(text, localeCode) ?: return null
        if (number is Long) return number
        // Long.MAX_VALUE.toDouble() rounds up to 2^63, the first value that does not fit.
        return number.toDouble()
            .takeIf { it >= Long.MIN_VALUE.toDouble() && it < Long.MAX_VALUE.toDouble() }
            ?.toLong()
    }

    /**
     * Parses [text] and returns null unless the whole string is a valid, finite number, so that
     * partially numeric input such as "12abc" is rejected instead of being silently read as 12.
     */
    private fun parse(text: String, localeCode: String?): Number? {
        val locale = localeCode?.let { Locale.forLanguageTag(it) }
            ?: Locale.getDefault(Locale.Category.FORMAT)
        val symbols = DecimalFormatSymbols.getInstance(locale)
        val normalized = normalizeNumberText(
            text = text,
            decimalSeparator = symbols.decimalSeparator,
            groupingSeparator = symbols.groupingSeparator,
        ) ?: return null

        val position = ParsePosition(0)
        val number = NumberFormat.getNumberInstance(locale).parse(normalized, position)
        return number?.takeIf { position.index == normalized.length && it.toDouble().isFinite() }
    }
}

actual fun NumberFormatter(): NumberFormatter = AndroidNumberFormatter
