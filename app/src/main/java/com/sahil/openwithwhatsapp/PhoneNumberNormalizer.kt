package com.sahil.openwithwhatsapp

/**
 * Turns whatever a `tel:` link happens to contain into the bare international
 * digit string WhatsApp expects (no `+`, no spaces, no `00` prefix).
 *
 * A number that already carries a country code is never rewritten; the default
 * country code is only prepended to numbers that are clearly local.
 */
object PhoneNumberNormalizer {

    /** E.164 allows at most 15 digits; anything shorter than 8 is a short code. */
    private const val MIN_DIGITS = 8
    private const val MAX_DIGITS = 15

    /**
     * A bare number (no `+`, no `00`, no leading `0`) this long is already
     * international -- local subscriber numbers don't reach 11 digits.
     */
    private const val BARE_INTERNATIONAL_LENGTH = 11

    /** No trunk prefix (libphonenumber metadata): a leading 0 is part of the number. */
    private val ZERO_IS_PART_OF_NUMBER = setOf("39", "378", "225", "229", "242")

    private val BRACKETED_ZERO = Regex("""\(\s*0\s*\)""")

    /** Italian mobiles never have a leading 0, but 03x landlines do. */
    private val ITALIAN_MOBILE = Regex("""3[2-9]\d{8}""")

    /** A typed country code as its digits without leading zeros; empty if none are left. */
    fun cleanCountryCode(typed: String): String = typed.filter(Char::isDigit).trimStart('0')

    sealed interface Result {
        /** Digits only, ready to drop into a wa.me link. */
        data class Ok(val digits: String, val notes: List<String> = emptyList()) : Result
        data class Invalid(val reason: String) : Result
    }

    fun normalize(raw: String, defaultCountryCode: String): Result {
        // Drop DTMF extensions: "+97142223333,,101" dials an extension we can't use.
        val notes = mutableListOf<String>()
        var input = raw.trim()
        val extension = input.indexOfFirst { it == ',' || it == ';' }
        if (extension >= 0) {
            input = input.substring(0, extension)
            notes += "Dropped the extension"
        }

        val countryCode = cleanCountryCode(defaultCountryCode)

        // "+971 (0) 50 123 4567" -- the bracketed zero is a trunk zero, except in "+39 (0)6 1234 5678".
        BRACKETED_ZERO.find(input)?.let { zero ->
            val before = input.substring(0, zero.range.first).filter(Char::isDigit).trimStart('0')
            val after = input.substring(zero.range.last + 1).filter(Char::isDigit)
            if (isBracketedZeroKept(before.ifEmpty { countryCode }, after)) {
                input = input.replaceRange(zero.range, "0")
            } else {
                input = input.replace(BRACKETED_ZERO, "")
                notes += "Removed the bracketed trunk zero"
            }
        }

        val isExplicitlyInternational = input.startsWith("+")
        val digits = input.filter(Char::isDigit)
        if (digits.isEmpty()) return Result.Invalid("no digits in \"$raw\"")

        val keepsZero = countryCode in ZERO_IS_PART_OF_NUMBER

        val (international, note) = when {
            isExplicitlyInternational -> digits to "Kept the country code"
            digits.startsWith("00") -> digits.drop(2) to "Changed 00 to international format"
            digits.startsWith("0") && keepsZero -> countryCode + digits to "Added +$countryCode"
            digits.startsWith("0") ->
                countryCode + digits.drop(1) to "Swapped the leading 0 for +$countryCode"
            digits.length >= BARE_INTERNATIONAL_LENGTH -> digits to "Kept the country code"
            else -> countryCode + digits to "Added +$countryCode"
        }
        notes += note

        // "+971 050 123 4567" -- a trunk zero survives the country code in the wild.
        val cleaned =
            if (countryCode.isNotEmpty() && !keepsZero && international.startsWith("${countryCode}0")) {
                notes += "Removed the trunk zero after +$countryCode"
                countryCode + international.drop(countryCode.length + 1)
            } else {
                international
            }

        return when {
            cleaned.length < MIN_DIGITS -> Result.Invalid("\"$raw\" is too short to be a mobile number")
            cleaned.length > MAX_DIGITS -> Result.Invalid("\"$raw\" is too long to be a phone number")
            else -> Result.Ok(cleaned, notes.toList())
        }
    }

    private fun isBracketedZeroKept(code: String, after: String): Boolean = when {
        code !in ZERO_IS_PART_OF_NUMBER || after.startsWith("0") -> false
        code == "39" -> !ITALIAN_MOBILE.matches(after)
        code == "378" -> after.startsWith("549") // Landlines only; San Marino mobiles have no 0.
        else -> true
    }
}
