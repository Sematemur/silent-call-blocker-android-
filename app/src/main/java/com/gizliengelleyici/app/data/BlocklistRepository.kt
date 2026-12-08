package com.gizliengelleyici.app.data

import com.gizliengelleyici.app.domain.PhoneNumberNormalizer

enum class AddNumberResult {
    ADDED,
    INVALID,
    DUPLICATE
}

class BlocklistRepository(private val store: KeyValueStore) {
    fun getBlockedNumbers(): List<String> = store.getStringSet(KEY_BLOCKED_NUMBERS).sorted()

    fun addNumber(raw: String): AddNumberResult {
        val normalized = PhoneNumberNormalizer.normalize(raw)
        if (normalized.isEmpty()) return AddNumberResult.INVALID

        val current = store.getStringSet(KEY_BLOCKED_NUMBERS)
        if (normalized in current) return AddNumberResult.DUPLICATE

        store.putStringSet(KEY_BLOCKED_NUMBERS, current + normalized)
        return AddNumberResult.ADDED
    }

    fun removeNumber(normalizedNumber: String) {
        val current = store.getStringSet(KEY_BLOCKED_NUMBERS)
        if (normalizedNumber in current) {
            store.putStringSet(KEY_BLOCKED_NUMBERS, current - normalizedNumber)
        }
    }

    fun isBlocked(incomingRaw: String?): Boolean {
        return PhoneNumberNormalizer.matches(incomingRaw, store.getStringSet(KEY_BLOCKED_NUMBERS))
    }

    private companion object {
        const val KEY_BLOCKED_NUMBERS = "blocked_numbers"
    }
}
