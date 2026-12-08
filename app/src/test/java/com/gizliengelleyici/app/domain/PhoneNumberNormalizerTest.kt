package com.gizliengelleyici.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberNormalizerTest {
    @Test
    fun `normalize unifies Turkish and formatted numbers to last 10 digits`() {
        assertEquals("5321234567", PhoneNumberNormalizer.normalize("+90 532 123 45 67"))
        assertEquals("5321234567", PhoneNumberNormalizer.normalize("00905321234567"))
        assertEquals("5321234567", PhoneNumberNormalizer.normalize("0532-123-4567"))
        assertEquals("5321234567", PhoneNumberNormalizer.normalize("5321234567"))
    }

    @Test
    fun `normalize returns empty for null blank or too-short inputs`() {
        assertEquals("", PhoneNumberNormalizer.normalize(null))
        assertEquals("", PhoneNumberNormalizer.normalize("   "))
        assertEquals("", PhoneNumberNormalizer.normalize("12"))
        assertEquals("", PhoneNumberNormalizer.normalize("abc"))
    }

    @Test
    fun `isValid requires at least 3 normalized digits`() {
        assertFalse(PhoneNumberNormalizer.isValid(""))
        assertFalse(PhoneNumberNormalizer.isValid("12"))
        assertTrue(PhoneNumberNormalizer.isValid("155"))
        assertTrue(PhoneNumberNormalizer.isValid("05321234567"))
    }

    @Test
    fun `matches checks normalized incoming number and rejects null or blank`() {
        val blocked = setOf("5321234567")
        assertTrue(PhoneNumberNormalizer.matches("+905321234567", blocked))
        assertTrue(PhoneNumberNormalizer.matches("0532 123 45 67", blocked))
        assertFalse(PhoneNumberNormalizer.matches(null, blocked))
        assertFalse(PhoneNumberNormalizer.matches("", blocked))
        assertFalse(PhoneNumberNormalizer.matches("05329999999", blocked))
    }
}
