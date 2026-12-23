package com.shruti.wanderstow.journey.data

internal const val MAX_JOURNEY_NAME_LENGTH = 200

internal fun normalizedJourneyName(input: String): String? {
    val name = input.trim()
    // The same title is displayed on one line of input and can be written to GPX XML.
    return name.takeIf {
        it.isNotEmpty() && it.codePointCount(0, it.length) <= MAX_JOURNEY_NAME_LENGTH &&
            it.none { character -> character.isISOControl() || character in "\u2028\u2029\uFFFE\uFFFF" }
    }
}
