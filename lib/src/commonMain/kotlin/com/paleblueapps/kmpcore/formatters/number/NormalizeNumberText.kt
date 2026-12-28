package com.paleblueapps.kmpcore.formatters.number

/**
 * Trims [text] and removes its grouping separators, leaving the rest for the platform parser.
 *
 * Returns null when a separator is not where the locale puts it. Platform parsers skip such
 * separators, which silently changes the amount: "123.45" in de-DE would be read as 12345.
 */
internal fun normalizeNumberText(
    text: String,
    decimalSeparator: Char,
    groupingSeparator: Char,
): String? {
    fun Char.isApostrophe() = this == '\'' || this == '’'

    // Keyboards rarely offer the exact space or apostrophe a locale groups with, so accept any.
    fun Char.isGrouping() = this == groupingSeparator ||
        (isWhitespace() && groupingSeparator.isWhitespace()) ||
        (isApostrophe() && groupingSeparator.isApostrophe())

    fun Char.isSeparator() =
        this == '.' || this == ',' || isApostrophe() || isWhitespace() || isGrouping()

    val trimmed = text.trim()
    val integer = trimmed.substringBefore(decimalSeparator)
    val fraction = trimmed.substring(integer.length)
    if (fraction.drop(1).any { it.isSeparator() }) return null

    if (integer.any { it.isSeparator() }) {
        if (integer.any { it.isSeparator() && !it.isGrouping() }) return null

        // Groups have 3 digits, except in locales such as hi-IN: 12,34,567.
        // ponytail: fixed sizes; pass the locale's grouping size if one that ends in 2 is needed.
        val groupSizes = integer.map { if (it.isSeparator()) ' ' else it }
            .joinToString("")
            .split(' ')
            // Some scripts, such as Chakma, encode each digit as a surrogate pair.
            .map { group -> group.count { it.isDigit() || it.isHighSurrogate() } }
        val isValid = groupSizes.first() in 1..3 &&
            groupSizes.last() == 3 &&
            groupSizes.drop(1).dropLast(1).all { it in 2..3 }
        if (!isValid) return null
    }

    return integer.filterNot { it.isSeparator() } + fraction
}
