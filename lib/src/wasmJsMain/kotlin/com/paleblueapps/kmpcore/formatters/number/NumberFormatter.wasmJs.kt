@file:OptIn(ExperimentalWasmJsInterop::class)

package com.paleblueapps.kmpcore.formatters.number

@JsFun("(value, locale) => new Intl.NumberFormat(locale).format(value)")
private external fun jsFormatNumber(value: Double, locale: String): String

@JsFun("(locale) => new Intl.NumberFormat(locale).formatToParts(-1234567.89)")
private external fun jsGetNumberParts(locale: String): JsArray<JsAny>

@JsFun("(locale) => new Intl.NumberFormat(locale, { useGrouping: false }).format(1234567890)")
private external fun jsLocaleDigits(locale: String): String

@JsFun("(part) => part.type")
private external fun jsPartType(part: JsAny): String

@JsFun("(part) => part.value")
private external fun jsPartValue(part: JsAny): String

@JsFun("() => navigator.language || 'en-US'")
private external fun jsDefaultLocale(): String

internal object WasmJsNumberFormatter : NumberFormatter {

    override fun format(value: Double, localeCode: String?): String =
        jsFormatNumber(value, localeCode ?: jsDefaultLocale())

    override fun format(value: Int, localeCode: String?): String =
        jsFormatNumber(value.toDouble(), localeCode ?: jsDefaultLocale())

    override fun format(value: Long, localeCode: String?): String =
        jsFormatNumber(value.toDouble(), localeCode ?: jsDefaultLocale())

    override fun parseAsDouble(text: String, localeCode: String?): Double? =
        toPlainNumber(text, localeCode)?.toFiniteDoubleOrNull()

    override fun parseAsInt(text: String, localeCode: String?): Int? =
        parseAsLong(text, localeCode)?.let {
            if (it >= Int.MIN_VALUE && it <= Int.MAX_VALUE) it.toInt() else null
        }

    override fun parseAsLong(text: String, localeCode: String?): Long? {
        val number = toPlainNumber(text, localeCode) ?: return null
        // Long.MAX_VALUE.toDouble() rounds up to 2^63, the first value that does not fit.
        return number.toLongOrNull() ?: number.toFiniteDoubleOrNull()
            ?.takeIf { it >= Long.MIN_VALUE.toDouble() && it < Long.MAX_VALUE.toDouble() }
            ?.toLong()
    }
}

/** Kotlin also reads its own literal suffixes, such as "12f" and "12d", which are not numbers here. */
private fun String.toFiniteDoubleOrNull(): Double? =
    takeIf { it.lastOrNull()?.isLetter() != true }?.toDoubleOrNull()?.takeIf { it.isFinite() }

/** Marks that locales such as Arabic and Persian add around a number, which carry no value. */
private const val BIDI_MARKS = "\u061C\u200E\u200F"

private fun String.withoutBidiMarks(): String = filterNot { it in BIDI_MARKS }

/**
 * Returns [text] with 0-9 as digits, '-' as minus sign, '.' as decimal separator and no grouping,
 * or null if it is malformed.
 */
private fun toPlainNumber(text: String, localeCode: String?): String? {
    val locale = localeCode ?: jsDefaultLocale()
    val parts = jsGetNumberParts(locale)

    var decimalSep = "."
    var groupSep = ","
    var minusSign = "-"

    for (i in 0 until parts.length) {
        val part = parts[i] ?: continue
        when (jsPartType(part)) {
            "decimal"   -> decimalSep = jsPartValue(part)
            "group"     -> groupSep   = jsPartValue(part)
            "minusSign" -> minusSign  = jsPartValue(part)
        }
    }

    // Locales such as Arabic, Persian, Bengali, Burmese and Nepali write numbers with their own
    // digits, which Kotlin cannot read, so translate them back to 0-9 first. Digits are matched as
    // strings because some scripts (Adlam, Chakma) need two chars per digit.
    val localeDigits = jsLocaleDigits(locale)
    val withWesternDigits = localeDigits.chunked(localeDigits.length / 10)
        .foldIndexed(text.withoutBidiMarks()) { index, result, digit ->
            result.replace(digit, ((index + 1) % 10).toString())
        }

    val decimalSeparator = decimalSep.withoutBidiMarks().first()
    return normalizeNumberText(
        text = withWesternDigits.replace(minusSign.withoutBidiMarks(), "-"),
        decimalSeparator = decimalSeparator,
        groupingSeparator = groupSep.withoutBidiMarks().first(),
    )?.replace(decimalSeparator, '.')
}

actual fun NumberFormatter(): NumberFormatter = WasmJsNumberFormatter
