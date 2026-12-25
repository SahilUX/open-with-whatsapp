package com.sahil.openwithwhatsapp

/**
 * Turns whatever a `tel:` link happens to contain into the bare international
 * digit string WhatsApp expects (no `+`, no spaces, no leading zeros).
 *
 * A number that already carries a country code is never rewritten; the default
 * country code is only prepended to numbers that are clearly local.
 */
object PhoneNumberNormalizer {

    /** E.164 allows at most 15 digits; anything shorter than 8 is a short code. */
    private const val MIN_DIGITS = 8
    private const val MAX_DIGITS = 15

    /**
     * A bare number (no `+`, no `00`, no leading `0`) this long is taken as
     * already international, unless it matches a local mobile pattern below.
     */
    private const val BARE_INTERNATIONAL_LENGTH = 11

    /**
     * Mobile ranges from libphonenumber's PhoneNumberMetadata.xml. Only ranges in use are listed,
     * so most foreign numbers missing their `+` (a US 1415... or a Chilean 569...) don't match.
     */
    private val CHINA_MOBILE = Regex("""1(?:[38]\d|4[57]|[59][0-35-9]|6[25-7]|7[0-35-8])\d{8}""")
    private val BRAZIL_MOBILE = Regex("""(?:[14689][1-9]|2[12478]|3[1-578]|5[13-5]|7[13-579])9\d{8}""")

    /** Russia and Kazakhstan, written with the trunk prefix 8 in place of +7. */
    private val TRUNK_8_MOBILE = Regex("""8[79]\d{9}""")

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

        // "+971 (0) 50 123 4567" -- the bracketed trunk zero is not part of the number.
        val withoutBracketZero = input.replace(Regex("""\(\s*0\s*\)"""), "")
        if (withoutBracketZero != input) notes += "Removed the bracketed trunk zero"
        input = withoutBracketZero

        val isExplicitlyInternational = input.startsWith("+")
        val digits = input.filter(Char::isDigit)
        if (digits.isEmpty()) return Result.Invalid("no digits in \"$raw\"")

        val countryCode = defaultCountryCode.filter(Char::isDigit)

        val isLocalElevenDigitMobile =
            (countryCode == "86" && CHINA_MOBILE.matches(digits)) ||
                (countryCode == "55" && BRAZIL_MOBILE.matches(digits))

        val (international, note) = when {
            isExplicitlyInternational -> digits to "Kept the country code"
            digits.startsWith("00") -> digits.drop(2) to "Changed 00 to international format"
            digits.startsWith("0") ->
                countryCode + digits.drop(1) to "Swapped the leading 0 for +$countryCode"
            countryCode == "7" && TRUNK_8_MOBILE.matches(digits) ->
                countryCode + digits.drop(1) to "Swapped the leading 8 for +$countryCode"
            digits.length >= BARE_INTERNATIONAL_LENGTH && !isLocalElevenDigitMobile ->
                digits to "Kept the country code"
            else -> countryCode + digits to "Added +$countryCode"
        }
        notes += note

        // "+971 050 123 4567" -- a trunk zero survives the country code in the wild,
        // but E.164 never keeps it.
        val cleaned =
            if (countryCode.isNotEmpty() && international.startsWith("${countryCode}0")) {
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
}
