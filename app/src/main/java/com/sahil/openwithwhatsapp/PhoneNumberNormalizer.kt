package com.sahil.openwithwhatsapp

import com.google.i18n.phonenumbers.NumberParseException
import com.google.i18n.phonenumbers.PhoneNumberUtil
import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberFormat
import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberType
import com.google.i18n.phonenumbers.Phonenumber.PhoneNumber
import com.google.i18n.phonenumbers.Phonenumber.PhoneNumber.CountryCodeSource

/**
 * Turns whatever a `tel:` link happens to contain into the bare international
 * digit string WhatsApp expects (no `+`, no spaces, no `00` prefix).
 *
 * A number that already carries a country code only ever loses a trunk zero; the
 * default country code is only added to numbers that read as local. Each country's
 * rules come from libphonenumber's metadata.
 */
object PhoneNumberNormalizer {

    /** E.164 allows at most 15 digits; anything shorter than 8 is a short code. */
    private const val MIN_DIGITS = 8
    private const val MAX_DIGITS = 15

    /**
     * A bare number (no `+`, no `00`, no leading `0`) this long may already have its
     * country code. Some local numbers are as long, such as Chinese and Brazilian mobiles,
     * so it is read as local only when it isn't a valid international number.
     */
    private const val BARE_INTERNATIONAL_LENGTH = 11

    private val BRACKETED_ZERO = Regex("""\(\s*0\s*\)""")

    private val phoneUtil = PhoneNumberUtil.getInstance()

    sealed interface Result {
        /** Digits only, ready to drop into a wa.me link. */
        data class Ok(val digits: String, val notes: List<String> = emptyList()) : Result
        data class Invalid(val reason: String) : Result
    }

    /** A typed country code as its digits without leading zeros; empty if none are left. */
    fun cleanCountryCode(typed: String): String = PhoneNumberUtil.normalizeDigitsOnly(typed).trimStart('0')

    fun normalize(raw: String, defaultCountryCode: String): Result {
        // Drop DTMF extensions: "+97142223333,,101" dials an extension we can't use.
        val notes = mutableListOf<String>()
        var input = raw.trim()
        val extension = input.indexOfFirst { it == ',' || it == ';' }
        if (extension >= 0) {
            input = input.substring(0, extension)
            notes += "Dropped the extension"
        }

        val withoutBracketZero = input.replace(BRACKETED_ZERO, "")
        if (withoutBracketZero.none(Char::isDigit)) return Result.Invalid("no digits in \"$raw\"")

        val country = Country(cleanCountryCode(defaultCountryCode))
        var converted = country.convert(withoutBracketZero)
        if (withoutBracketZero != input) {
            val withZero = country.convert(input.replace(BRACKETED_ZERO, "0"))
            if (needsBracketedZero(input, withZero.digits, converted.digits, country)) {
                converted = withZero
            } else {
                notes += "Removed the bracketed trunk zero"
            }
        }
        notes += converted.notes

        return when {
            converted.digits.length < MIN_DIGITS -> Result.Invalid("\"$raw\" is too short to be a mobile number")
            converted.digits.length > MAX_DIGITS -> Result.Invalid("\"$raw\" is too long to be a phone number")
            else -> Result.Ok(converted.digits, notes.toList())
        }
    }

    /**
     * "+971 (0) 50 123 4567" has a trunk zero, but the one in "+39 (0)6 1234 5678" is part of
     * the number. A number that starts with "(0)" is local, so without the zero it must not
     * turn into another country's number.
     */
    private fun needsBracketedZero(input: String, withZero: String, without: String, country: Country): Boolean {
        if (!isValidAsWritten(withZero)) return false
        val startsWithZero = BRACKETED_ZERO.find(input)?.range?.first?.let { zero ->
            input.take(zero).none { it.isDigit() || it == '+' }
        } == true
        return if (startsWithZero) {
            !isValidAsWritten(without) || !without.startsWith(country.code)
        } else {
            !isValidAsWritten(without) && PhoneNumberUtil.normalizeDigitsOnly(input).endsWith(withZero)
        }
    }

    private class Converted(val digits: String, vararg val notes: String)

    /** The chosen country. [region] is null for a code libphonenumber has no country for. */
    private class Country(val code: String) {
        private val region: String? = code.toIntOrNull()
            ?.let(phoneUtil::getRegionCodeForCountryCode)
            ?.takeUnless { it == "ZZ" || it == PhoneNumberUtil.REGION_CODE_FOR_NON_GEO_ENTITY }

        private val hasTrunkPrefix = region == null || phoneUtil.getNddPrefixForRegion(region, true) != null

        fun convert(input: String): Converted {
            val digits = PhoneNumberUtil.normalizeDigitsOnly(input)
            return when {
                hasPlus(input) -> international(digits, "Kept the country code")
                digits.startsWith("00") -> international(digits.drop(2), "Changed 00 to international format")
                digits.startsWith("0") -> leadingZero(digits)
                digits.length >= BARE_INTERNATIONAL_LENGTH -> bareLong(digits)
                else -> parseLocal(digits)?.let { local(digits, it) } ?: Converted(code + digits, "Added +$code")
            }
        }

        /** "+971 050 123 4567" -- a trunk zero survives the country code in the wild. */
        private fun international(digits: String, note: String): Converted {
            if (code.isEmpty() || !digits.startsWith("${code}0") || isValidAsWritten(digits)) return Converted(digits, note)
            val withoutZero = code + digits.drop(code.length + 1)
            return if (hasTrunkPrefix || isValidAsWritten(withoutZero)) {
                Converted(withoutZero, note, "Removed the trunk zero after +$code")
            } else {
                Converted(digits, note)
            }
        }

        private fun leadingZero(digits: String): Converted {
            parseLocal(digits)?.let { return local(digits, it) }
            val withoutZero = code + digits.drop(1)
            return if (hasTrunkPrefix || isValidAsWritten(withoutZero)) {
                Converted(withoutZero, "Swapped the leading 0 for +$code")
            } else {
                Converted(code + digits, "Added +$code")
            }
        }

        private fun bareLong(digits: String): Converted {
            val asWritten = international(digits, "Kept the country code")
            if (isValidAsWritten(asWritten.digits)) return asWritten
            val parsed = parseLocal(digits)?.takeIf {
                it.countryCodeSource == CountryCodeSource.FROM_DEFAULT_COUNTRY && readsAsLocal(digits, it)
            }
            return if (parsed != null) local(digits, parsed) else asWritten
        }

        /**
         * Landline patterns in countries such as Germany and Indonesia are loose enough to match
         * foreign numbers, so a landline counts only when it was written with its trunk prefix.
         */
        private fun readsAsLocal(digits: String, number: PhoneNumber): Boolean = when (phoneUtil.getNumberType(number)) {
            PhoneNumberType.MOBILE, PhoneNumberType.FIXED_LINE_OR_MOBILE -> true
            PhoneNumberType.FIXED_LINE -> e164(number) != code + digits
            else -> false
        }

        /** [digits] as a valid number of this country, or null. */
        private fun parseLocal(digits: String): PhoneNumber? {
            if (region == null) return null
            val number = try {
                phoneUtil.parseAndKeepRawInput(digits, region)
            } catch (_: NumberParseException) {
                return null
            }
            // The parser also reads the country's own exit code, such as 011 in the US.
            return number.takeIf {
                it.countryCodeSource != CountryCodeSource.FROM_NUMBER_WITH_IDD && phoneUtil.isValidNumber(it)
            }
        }

        private fun local(digits: String, number: PhoneNumber): Converted {
            val result = e164(number)
            val national = result.drop(code.length)
            val prefix = digits.removeSuffix(national)
            val note = when {
                result == digits -> "Kept the country code"
                prefix.isEmpty() -> "Added +$code"
                digits.endsWith(national) -> "Swapped the leading $prefix for +$code"
                else -> "Changed to the international format for +$code"
            }
            return Converted(result, note)
        }
    }

    private fun hasPlus(input: String) = '+' in input.takeWhile { !it.isDigit() }

    /** The parser silently drops trunk prefixes, so the number must also come back unchanged. */
    private fun isValidAsWritten(digits: String): Boolean = try {
        val number = phoneUtil.parse("+$digits", null)
        phoneUtil.isValidNumber(number) && e164(number) == digits
    } catch (_: NumberParseException) {
        false
    }

    private fun e164(number: PhoneNumber) = phoneUtil.format(number, PhoneNumberFormat.E164).drop(1)
}
