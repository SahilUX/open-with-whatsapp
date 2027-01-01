package com.sahil.openwithwhatsapp

import com.google.i18n.phonenumbers.PhoneNumberUtil
import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberFormat
import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberType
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
    fun `preview notes use the edited country code`() {
        val result = normalize("050 123 4567", "966")
        assertTrue(result is PhoneNumberNormalizer.Result.Ok)
        if (result is PhoneNumberNormalizer.Result.Ok) {
            assertEquals("966501234567", result.digits)
            assertEquals(listOf("Swapped the leading 0 for +966"), result.notes)
        }
    }

    private fun assertConverted(raw: String, code: String, digits: String, vararg notes: String) =
        assertEquals("$raw with $code", PhoneNumberNormalizer.Result.Ok(digits, notes.toList()), normalize(raw, code))

    @Test
    fun `trunk 8 is swapped for the country code in Russia and Kazakhstan`() {
        assertConverted("89121234567", "7", "79121234567", "Swapped the leading 8 for +7")
        assertConverted("8 (912) 123-45-67", "7", "79121234567", "Swapped the leading 8 for +7")
        assertConverted("87011234567", "7", "77011234567", "Swapped the leading 8 for +7")
    }

    @Test
    fun `trunk 8 rule leaves every other number alone`() {
        val cases = mapOf(
            "7" to listOf("79121234567", "84912345678", "8613812345678", "891212345678", "14155552671", "870772001234"),
            "971" to listOf("89121234567", "87011234567")
        )
        cases.forEach { (code, numbers) ->
            numbers.forEach { assertConverted(it, code, it, "Kept the country code") }
        }
        assertEquals("89121234567", digitsOf("+89121234567", code = "7"))
        assertEquals("89121234567", digitsOf("0089121234567", code = "7"))
    }

    @Test
    fun `long bare number that is only valid locally gets the country code`() {
        assertConverted("138 1234 5678", "86", "8613812345678", "Added +86")
        assertConverted("18612345678", "86", "8618612345678", "Added +86")
        assertConverted("11987654321", "55", "5511987654321", "Added +55")
        assertConverted("55987654321", "55", "5555987654321", "Added +55")
        assertConverted("15112345678", "49", "4915112345678", "Added +49")
        assertConverted("80291234567", "375", "375291234567", "Swapped the leading 80 for +375")
    }

    @Test
    fun `long bare number that is also valid abroad is left alone`() {
        assertConverted("131 0555 1234", "86", "13105551234", "Kept the country code")
        assertConverted("51987654321", "55", "51987654321", "Kept the country code")
        assertConverted("15123456789", "49", "15123456789", "Kept the country code")
        assertConverted("8 (495) 123-45-67", "7", "84951234567", "Kept the country code")
    }

    @Test
    fun `long bare number is not taken for a landline of the chosen country`() {
        val cases = mapOf(
            "49" to listOf("553187654321", "5215512345678", "447700900123", "491511234567"),
            "43" to listOf("551187654321", "5215512345678"),
            "62" to listOf("62183240346")
        )
        cases.forEach { (code, numbers) ->
            numbers.forEach { assertConverted(it, code, it, "Kept the country code") }
        }
        assertConverted("8 (812) 123-45-67", "7", "78121234567", "Swapped the leading 8 for +7")
    }

    @Test
    fun `a local leading 0 is kept where it is part of the number`() {
        val cases = mapOf(
            "39" to ("06 1234 5678" to "390612345678"),
            "378" to ("0549 123456" to "3780549123456"),
            "225" to ("07 12 34 56 78" to "2250712345678"),
            "229" to ("01 90 12 34 56" to "2290190123456"),
            "242" to ("06 612 3456" to "242066123456"),
            "226" to ("01 23 45 67" to "22601234567")
        )
        cases.forEach { (code, case) -> assertConverted(case.first, code, case.second, "Added +$code") }
        // Not in the metadata, but the country has no trunk prefix.
        assertConverted("09 99 99 99", "226", "22609999999", "Added +226")
        assertConverted("+226 09 99 99 99", "226", "22609999999", "Kept the country code")
    }

    @Test
    fun `international numbers keep the 0 where it is part of the number`() {
        assertConverted("+39 06 1234 5678", "39", "390612345678", "Kept the country code")
        assertConverted("0039 06 1234 5678", "39", "390612345678", "Changed 00 to international format")
        assertConverted("39 06 1234 5678", "39", "390612345678", "Kept the country code")
        assertEquals("2250712345678", digitsOf("+225 07 12 34 56 78", code = "225"))
        assertEquals("242066123456", digitsOf("+242 06 612 3456", code = "242"))
        assertEquals("22601234567", digitsOf("+226 01 23 45 67", code = "226"))
    }

    @Test
    fun `codes that keep a 0 leave other numbers alone`() {
        assertEquals("393471234567", digitsOf("347 123 4567", code = "39"))
        assertConverted("0347 123 4567", "39", "393471234567", "Swapped the leading 0 for +39")
        assertEquals("447911123456", digitsOf("0044 7911 123456", code = "39"))
        assertEquals("390612345678", digitsOf("+39 (0) 06 1234 5678", code = "39"))
        assertEquals("390612345678", digitsOf("+39 06 1234 5678"))
        assertEquals("22670123456", digitsOf("70 12 34 56", code = "226"))
    }

    @Test
    fun `bracketed zero is kept only where it is part of the number`() {
        listOf("39", "971").forEach { code ->
            assertConverted("+39 (0)6 1234 5678", code, "390612345678", "Kept the country code")
            assertEquals("390612345678", digitsOf("0039 (0)6 1234 5678", code))
            assertEquals("39030123456", digitsOf("+39 (0)30 123456", code))
            assertEquals("393471234567", digitsOf("+39 (0) 347 123 4567", code))
            assertEquals("393471234567", digitsOf("0039 (0) 347 123 4567", code))
            assertConverted("+39 (0) 335 123456", code, "39335123456", "Removed the bracketed trunk zero", "Kept the country code")
            assertEquals("2250712345678", digitsOf("+225 (0)7 12 34 56 78", code))
            assertEquals("2252721234567", digitsOf("+225 (0) 27 21 23 45 67", code))
            assertEquals("2290195123456", digitsOf("+229 (0)1 95 12 34 56", code))
            assertEquals("22990123456", digitsOf("+229 (0) 90 12 34 56", code))
            assertEquals("242061234567", digitsOf("+242 (0)6 123 4567", code))
            assertEquals("242222123456", digitsOf("+242 (0) 222 12 34 56", code))
            assertEquals("22601234567", digitsOf("+226 (0)1 23 45 67", code))
            assertEquals("3780549886377", digitsOf("+378 (0549) 886377", code))
            assertEquals("3780549886377", digitsOf("+378 (0)549 886377", code))
            assertEquals("37866661212", digitsOf("+378 (0) 66 66 12 12", code))
            assertEquals("447911123456", digitsOf("+44 (0) 7911 123456", code))
        }
        assertEquals("390612345678", digitsOf("(0)6 1234 5678", code = "39"))
        assertEquals("2252721234567", digitsOf("(0)27 21 23 45 67", code = "225"))
        assertConverted("(0)50 123 4567", "971", "971501234567", "Removed the bracketed trunk zero", "Added +971")
        assertEquals("97150031234", digitsOf("500 (0) 31234"))
    }

    @Test
    fun `a number starting with a bracketed zero stays local`() {
        assertConverted("(0)51 98765 4321", "55", "5551987654321", "Swapped the leading 0 for +55")
        assertConverted("(0)11 98765 4321", "55", "5511987654321", "Removed the bracketed trunk zero", "Added +55")
        assertInvalid("(0)")
    }

    @Test
    fun `local prefixes other than a single 0 are replaced`() {
        assertConverted("06 20 123 4567", "36", "36201234567", "Swapped the leading 06 for +36")
        assertConverted("0 15 11 98765 4321", "55", "5511987654321", "Swapped the leading 015 for +55")
        assertConverted("011 15 2345 6789", "54", "5491123456789", "Changed to the international format for +54")
    }

    @Test
    fun `short bare number with the country code does not get it twice`() {
        assertConverted("6591234567", "65", "6591234567", "Kept the country code")
        assertConverted("9718001234", "971", "9718001234", "Kept the country code")
    }

    @Test
    fun `plus inside brackets still marks the country code`() {
        assertConverted("(+65) 9123 4567", "971", "6591234567", "Kept the country code")
        assertConverted("(+1) 381 234 5678", "86", "13812345678", "Kept the country code")
    }

    @Test
    fun `arabic digits become plain digits`() {
        assertConverted("٠٥٠١٢٣٤٥٦٧", "971", "971501234567", "Swapped the leading 0 for +971")
    }

    @Test
    fun `code without a country in the metadata follows the plain rules`() {
        assertConverted("0876 555 1234", "1876", "18768765551234", "Swapped the leading 0 for +1876")
        assertConverted("876 555 1234", "1876", "18768765551234", "Added +1876")
        assertConverted("13812345678", "1876", "13812345678", "Kept the country code")
        assertEquals("302101234567", digitsOf("+30 210 123 4567", code = "3"))
    }

    @Test
    fun `valid international numbers are never altered`() {
        val util = PhoneNumberUtil.getInstance()
        val codes = util.supportedCallingCodes.map(Int::toString)
        val examples = util.supportedRegions.flatMap { region ->
            listOf(PhoneNumberType.MOBILE, PhoneNumberType.FIXED_LINE).mapNotNull { util.getExampleNumberForType(region, it) }
        }.map { util.format(it, PhoneNumberFormat.E164).drop(1) }.filter { it.length >= 8 }.distinct()
        assertTrue(examples.size > 200)
        for (number in examples) for (code in codes) {
            assertConverted("+$number", code, number, "Kept the country code")
            assertConverted("00$number", code, number, "Changed 00 to international format")
            if (number.length >= 11) assertConverted(number, code, number, "Kept the country code")
        }
    }

    @Test
    fun `typed country code keeps its digits without leading zeros`() {
        val cases = mapOf("0044" to "44", "00971" to "971", "+44" to "44", "971" to "971", "000" to "", "" to "")
        cases.forEach { (typed, expected) ->
            assertEquals(typed, expected, PhoneNumberNormalizer.cleanCountryCode(typed))
        }
        assertEquals("447911123456", digitsOf("07911 123456", code = "0044"))
        assertEquals("390612345678", digitsOf("06 1234 5678", code = "0039"))
    }
}
