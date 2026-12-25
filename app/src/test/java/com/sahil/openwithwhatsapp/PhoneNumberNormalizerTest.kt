package com.sahil.openwithwhatsapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberNormalizerTest {

    private fun normalize(raw: String, code: String = "971") =
        PhoneNumberNormalizer.normalize(raw, code)

    private fun digitsOf(raw: String, code: String = "971"): String {
        val result = normalize(raw, code)
        assertTrue("expected $raw to normalize, got $result", result is PhoneNumberNormalizer.Result.Ok)
        return (result as PhoneNumberNormalizer.Result.Ok).digits
    }

    private fun assertInvalid(raw: String) {
        assertTrue("expected $raw to be rejected", normalize(raw) is PhoneNumberNormalizer.Result.Invalid)
    }

    @Test
    fun `local number gets the default country code`() {
        assertEquals("971501234567", digitsOf("0501234567"))
        assertEquals("971501234567", digitsOf("050 123 4567"))
        assertEquals("971501234567", digitsOf("050-123-4567"))
    }

    @Test
    fun `bare subscriber number gets the default country code`() {
        assertEquals("971501234567", digitsOf("501234567"))
    }

    @Test
    fun `existing country code is kept`() {
        assertEquals("971501234567", digitsOf("+971501234567"))
        assertEquals("971501234567", digitsOf("+971 50 123 4567"))
        assertEquals("971501234567", digitsOf("00971501234567"))
        assertEquals("971501234567", digitsOf("971501234567"))
    }

    @Test
    fun `foreign number is never rewritten to the default country code`() {
        assertEquals("447911123456", digitsOf("+44 7911 123456"))
        assertEquals("447911123456", digitsOf("0044 7911 123456"))
        // No plus sign, but too long to be a local number.
        assertEquals("447911123456", digitsOf("447911123456"))
        assertEquals("14155552671", digitsOf("+1 415 555 2671"))
    }

    @Test
    fun `trunk zero after the country code is dropped`() {
        assertEquals("971501234567", digitsOf("+971 (0) 50 123 4567"))
        assertEquals("971501234567", digitsOf("+971 050 123 4567"))
    }

    @Test
    fun `dtmf extension is stripped`() {
        assertEquals("97142223333", digitsOf("+971 4 222 3333,,101"))
        assertEquals("97142223333", digitsOf("+971 4 222 3333;101"))
    }

    @Test
    fun `country code is configurable`() {
        assertEquals("919876543210", digitsOf("09876543210", code = "91"))
        assertEquals("6591234567", digitsOf("91234567", code = "65"))
    }

    @Test
    fun `short codes and junk are rejected`() {
        assertInvalid("999")
        assertInvalid("*100#")
        assertInvalid("800")
        assertInvalid("")
        assertInvalid("not a number")
    }

    @Test
    fun `over-long input is rejected`() {
        assertInvalid("+1234567890123456789")
    }
    @Test
    fun `preview explains each conversion without changing its digits`() {
        val cases = mapOf(
            "050 123 4567" to "Swapped the leading 0 for +971",
            "501234567" to "Added +971",
            "+44 7700 900123" to "Kept the country code",
            "0044 7700 900123" to "Changed 00 to international format",
            "+971 (0) 50 123 4567" to "Removed the bracketed trunk zero",
            "+971 050 123 4567" to "Removed the trunk zero after +971",
            "+971 4 222 3333,,101" to "Dropped the extension",
            "+971 4 222 3333;101" to "Dropped the extension"
        )
        cases.forEach { (raw, expected) ->
            val result = normalize(raw)
            assertTrue(result is PhoneNumberNormalizer.Result.Ok)
            if (result is PhoneNumberNormalizer.Result.Ok) assertTrue("$raw: ${result.notes}", expected in result.notes)
        }
    }

    @Test
    fun `11 digit local mobiles get the default country code`() {
        assertEquals("8613812345678", digitsOf("13812345678", code = "86"))
        assertEquals("8613812345678", digitsOf("138 1234 5678", code = "86"))
        assertEquals("5511987654321", digitsOf("11987654321", code = "55"))
        assertEquals("5555987654321", digitsOf("55987654321", code = "55"))
        assertEquals("79121234567", digitsOf("89121234567", code = "7"))
        assertEquals("77011234567", digitsOf("87011234567", code = "7"))
    }

    @Test
    fun `numbers outside the 11 digit mobile patterns are unchanged`() {
        val cases = mapOf(
            "86" to listOf("8613812345678", "447911123456", "12812345678", "138123456789", "14155552671"),
            "55" to listOf("5511987654321", "11887654321", "10987654321", "119876543210", "56987654321"),
            "7" to listOf("79121234567", "88001234567", "891212345678"),
            "971" to listOf("13812345678", "11987654321", "89121234567")
        )
        cases.forEach { (code, numbers) ->
            numbers.forEach { assertEquals("$it with $code", it, digitsOf(it, code)) }
        }
    }

    @Test
    fun `plus and 00 numbers skip the 11 digit mobile patterns`() {
        assertEquals("13812345678", digitsOf("+13812345678", code = "86"))
        assertEquals("13812345678", digitsOf("0013812345678", code = "86"))
        assertEquals("11987654321", digitsOf("+11987654321", code = "55"))
        assertEquals("89121234567", digitsOf("+89121234567", code = "7"))
        assertEquals("89121234567", digitsOf("0089121234567", code = "7"))
    }

    @Test
    fun `preview notes explain the 11 digit mobile patterns`() {
        val cases = listOf(
            Triple("13812345678", "86", "Added +86"),
            Triple("11987654321", "55", "Added +55"),
            Triple("89121234567", "7", "Swapped the leading 8 for +7"),
            Triple("8613812345678", "86", "Kept the country code")
        )
        cases.forEach { (raw, code, expected) ->
            val result = normalize(raw, code)
            assertTrue(result is PhoneNumberNormalizer.Result.Ok)
            if (result is PhoneNumberNormalizer.Result.Ok) assertEquals(raw, listOf(expected), result.notes)
        }
    }

    @Test
    fun `preview notes use the edited country code`() {
        val result = normalize("050 123 4567", "966")
        assertTrue(result is PhoneNumberNormalizer.Result.Ok)
        if (result is PhoneNumberNormalizer.Result.Ok) {
            assertEquals("966501234567", result.digits)
            assertEquals(listOf("Swapped the leading 0 for +966"), result.notes)
        }
    }
}
