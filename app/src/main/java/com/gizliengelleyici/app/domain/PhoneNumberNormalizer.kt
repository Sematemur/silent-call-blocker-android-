package com.gizliengelleyici.app.domain

/**
 * Normalizes phone numbers to a canonical digit representation so formatting
 * and country-code prefixes (+90, 0090, 0) match reliably.
 */
object PhoneNumberNormalizer {
    private const val MIN_DIGIT_COUNT = 3
    private const val CANONICAL_SUFFIX_LENGTH = 10

    fun normalize(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val digits = raw.filter(Char::isDigit)
        if (digits.length < MIN_DIGIT_COUNT) return ""
        return if (digits.length > CANONICAL_SUFFIX_LENGTH) {
            digits.takeLast(CANONICAL_SUFFIX_LENGTH)
        } else {
            digits
        }
    }

    fun isValid(raw: String?): Boolean = normalize(raw).length >= MIN_DIGIT_COUNT

    fun matches(incomingRaw: String?, blockedNormalized: Set<String>): Boolean {
        val normalized = normalize(incomingRaw)
        if (normalized.isEmpty()) return false
        return normalized in blockedNormalized
    }
}
