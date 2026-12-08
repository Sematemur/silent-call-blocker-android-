package com.gizliengelleyici.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class InMemoryKeyValueStore : KeyValueStore {
    private val map = mutableMapOf<String, Set<String>>()

    override fun getStringSet(key: String): Set<String> = map[key].orEmpty()

    override fun putStringSet(key: String, values: Set<String>) {
        map[key] = values.toSet()
    }
}

class BlocklistRepositoryTest {
    @Test
    fun `addNumber normalizes persists and rejects duplicates or invalid inputs`() {
        val repo = BlocklistRepository(InMemoryKeyValueStore())
        assertEquals(AddNumberResult.INVALID, repo.addNumber("12"))
        assertEquals(AddNumberResult.ADDED, repo.addNumber("+90 532 111 22 33"))
        assertEquals(AddNumberResult.DUPLICATE, repo.addNumber("05321112233"))
        assertEquals(listOf("5321112233"), repo.getBlockedNumbers())
    }

    @Test
    fun `removeNumber and isBlocked update persisted state`() {
        val repo = BlocklistRepository(InMemoryKeyValueStore())
        repo.addNumber("05321112233")
        assertTrue(repo.isBlocked("+905321112233"))
        assertFalse(repo.isBlocked(null))

        repo.removeNumber("5321112233")
        assertFalse(repo.isBlocked("05321112233"))
        assertEquals(emptyList<String>(), repo.getBlockedNumbers())
    }
}
