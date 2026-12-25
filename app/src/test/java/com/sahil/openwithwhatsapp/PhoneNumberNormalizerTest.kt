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
    fun `a local leading 0 is kept where it is part of the number`() {
        val cases = mapOf(
            "39" to ("06 1234 5678" to "390612345678"),
            "378" to ("0549 123456" to "3780549123456"),
            "225" to ("07 12 34 56 78" to "2250712345678"),
            "229" to ("01 90 12 34 56" to "2290190123456"),
            "242" to ("06 612 3456" to "242066123456")
        )
        cases.forEach { (code, case) ->
            val (raw, expected) = case
            assertEquals(PhoneNumberNormalizer.Result.Ok(expected, listOf("Added +$code")), normalize(raw, code))
        }
    }

    @Test
    fun `international numbers keep the 0 where it is part of the number`() {
        val cases = mapOf(
            "+39 06 1234 5678" to "Kept the country code",
            "0039 06 1234 5678" to "Changed 00 to international format",
            "39 06 1234 5678" to "Kept the country code"
        )
        cases.forEach { (raw, note) ->
            assertEquals(PhoneNumberNormalizer.Result.Ok("390612345678", listOf(note)), normalize(raw, "39"))
        }
        assertEquals("2250712345678", digitsOf("+225 07 12 34 56 78", code = "225"))
    }

    @Test
    fun `kept zero codes leave other numbers alone`() {
        assertEquals("393471234567", digitsOf("347 123 4567", code = "39"))
        assertEquals("447911123456", digitsOf("0044 7911 123456", code = "39"))
        assertEquals("390612345678", digitsOf("+39 (0) 06 1234 5678", code = "39"))
        assertEquals("390612345678", digitsOf("+39 06 1234 5678"))
    }

    @Test
    fun `bracketed zero is kept only where it is part of the number`() {
        listOf("39", "971").forEach { code ->
            assertEquals("390612345678", digitsOf("+39 (0)6 1234 5678", code))
            assertEquals("390612345678", digitsOf("0039 (0)6 1234 5678", code))
            assertEquals("39030123456", digitsOf("+39 (0)30 123456", code))
            assertEquals("393471234567", digitsOf("+39 (0) 347 123 4567", code))
            assertEquals("2250712345678", digitsOf("+225 (0)7 12 34 56 78", code))
            assertEquals("2252721234567", digitsOf("+225 (0) 27 21 23 45 67", code))
            assertEquals("2290195123456", digitsOf("+229 (0)1 95 12 34 56", code))
            assertEquals("22990123456", digitsOf("+229 (0) 90 12 34 56", code))
            assertEquals("242061234567", digitsOf("+242 (0)6 123 4567", code))
            assertEquals("242222123456", digitsOf("+242 (0) 222 12 34 56", code))
            assertEquals("3780549886377", digitsOf("+378 (0549) 886377", code))
            assertEquals("3780549886377", digitsOf("+378 (0)549 886377", code))
            assertEquals("37866661212", digitsOf("+378 (0) 66 66 12 12", code))
            assertEquals("447911123456", digitsOf("+44 (0) 7911 123456", code))
        }
        assertEquals("390612345678", digitsOf("(0)6 1234 5678", code = "39"))
        assertEquals("2252721234567", digitsOf("(0)27 21 23 45 67", code = "225"))
        assertEquals("971501234567", digitsOf("(0)50 123 4567"))
        assertEquals("242066123456", digitsOf("+242 06 612 3456", code = "242"))
    }

    @Test
    fun `typed country code keeps its digits without leading zeros`() {
        val cases = mapOf(
            "0044" to "44",
            "00971" to "971",
            "+44" to "44",
            "971" to "971",
            "000" to "",
            "" to ""
        )
        cases.forEach { (typed, expected) ->
            assertEquals(typed, expected, PhoneNumberNormalizer.cleanCountryCode(typed))
        }
        assertEquals("447911123456", digitsOf("07911 123456", code = "0044"))
        assertEquals("390612345678", digitsOf("06 1234 5678", code = "0039"))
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
