package com.paleblueapps.kmpcore.formatters.number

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
        val number = parse(text, localeCode)?.toLong() ?: return null
        return if (number < Int.MIN_VALUE || number > Int.MAX_VALUE) null else number.toInt()
    }

    override fun parseAsLong(text: String, localeCode: String?): Long? {
        return parse(text, localeCode)?.toLong()
    }

    /**
     * Parses [text] and returns null unless the whole string is a valid number, so that partially
     * numeric input such as "12abc" is rejected instead of being silently read as 12.
     */
    private fun parse(text: String, localeCode: String?): Number? {
        val numberFormat = localeCode?.let {
            NumberFormat.getNumberInstance(Locale.forLanguageTag(it))
        } ?: NumberFormat.getNumberInstance()

        val position = ParsePosition(0)
        val number = numberFormat.parse(text, position)
        return if (number == null || position.index != text.length) null else number
    }
}

actual fun NumberFormatter(): NumberFormatter = AndroidNumberFormatter
