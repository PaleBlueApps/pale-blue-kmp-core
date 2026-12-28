package com.paleblueapps.kmpcore.formatters.number

import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.currentLocale
import platform.Foundation.NSLocale
import platform.Foundation.NSNumber


internal object IosNumberFormatter: NumberFormatter {
    override fun format(value: Double, localeCode: String?): String {
        val numberFormat = NSNumberFormatter().apply {
            numberStyle = NSNumberFormatterDecimalStyle
            locale = localeCode?.let {
                NSLocale(localeIdentifier = it)
            } ?: NSLocale.currentLocale()
        }

        val decimalNumber = NSNumber(double = value)

        return numberFormat.stringFromNumber(decimalNumber) ?: value.toString()
    }

    override fun format(value: Int, localeCode: String?): String {
        val numberFormat = NSNumberFormatter().apply {
            numberStyle = NSNumberFormatterDecimalStyle
            locale = localeCode?.let {
                NSLocale(localeIdentifier = it)
            } ?: NSLocale.currentLocale()
        }

        val decimalNumber = NSNumber(int = value)

        return numberFormat.stringFromNumber(decimalNumber) ?: value.toString()
    }

    override fun format(value: Long, localeCode: String?): String {
        val numberFormat = NSNumberFormatter().apply {
            numberStyle = NSNumberFormatterDecimalStyle
            locale = localeCode?.let {
                NSLocale(localeIdentifier = it)
            } ?: NSLocale.currentLocale()
        }

        val decimalNumber = NSNumber(long = value)

        return numberFormat.stringFromNumber(decimalNumber) ?: value.toString()
    }

    override fun parseAsDouble(text: String, localeCode: String?): Double? {
        return parse(text, localeCode)?.doubleValue
    }

    override fun parseAsInt(text: String, localeCode: String?): Int? {
        val number = parseAsLong(text, localeCode) ?: return null
        return if (number < Int.MIN_VALUE || number > Int.MAX_VALUE) null else number.toInt()
    }

    override fun parseAsLong(text: String, localeCode: String?): Long? {
        val number = parse(text, localeCode) ?: return null
        // longValue clamps on overflow. Long.MAX_VALUE.toDouble() rounds up to 2^63, the first
        // value that does not fit.
        return number.stringValue.toLongOrNull() ?: number.doubleValue
            .takeIf { it >= Long.MIN_VALUE.toDouble() && it < Long.MAX_VALUE.toDouble() }
            ?.toLong()
    }

    private fun parse(text: String, localeCode: String?): NSNumber? {
        val numberFormat = NSNumberFormatter().apply {
            numberStyle = NSNumberFormatterDecimalStyle
            locale = localeCode?.let {
                NSLocale(localeIdentifier = it)
            } ?: NSLocale.currentLocale()
        }
        val normalized = normalizeNumberText(
            text = text,
            decimalSeparator = numberFormat.decimalSeparator.first(),
            groupingSeparator = numberFormat.groupingSeparator.first(),
        ) ?: return null

        return numberFormat.numberFromString(normalized)?.takeIf { it.doubleValue.isFinite() }
    }
}

actual fun NumberFormatter(): NumberFormatter = IosNumberFormatter
