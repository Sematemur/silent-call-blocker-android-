package com.gizliengelleyici.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CallLogCleanerTest {
    @Test
    fun `findMatchingCallIds matches all formatted variants of target number`() {
        val entries = listOf(
            1L to "+90 532 111 22 33",
            2L to "05321112233",
            3L to "05329999999",
            4L to null,
            5L to ""
        )

        val matched = CallLogMatcher.findMatchingCallIds(entries, "0532 111 22 33")
        assertEquals(listOf(1L, 2L), matched)
    }

    @Test
    fun `findMatchingCallIds returns empty for invalid target`() {
        val entries = listOf(1L to "05321112233")
        assertEquals(emptyList<Long>(), CallLogMatcher.findMatchingCallIds(entries, "12"))
    }
}
