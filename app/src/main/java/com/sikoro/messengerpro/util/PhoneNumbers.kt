package com.sikoro.messengerpro.util

/**
 * Phone normalization kept deliberately small and testable. The server remains
 * authoritative; this only prepares an E.164 candidate for Supabase Auth.
 */
object PhoneNumbers {
    private val E164 = Regex("^\\+[1-9]\\d{7,14}$")

    fun normalize(rawNumber: String, dialCode: String): String? {
        val raw = rawNumber.trim()
        if (raw.startsWith("+")) {
            val international = "+" + raw.filter(Char::isDigit)
            return international.takeIf(E164::matches)
        }

        val countryCode = dialCode.filter(Char::isDigit).trimStart('0')
        if (countryCode.isEmpty()) return null

        val digits = raw.filter(Char::isDigit).trimStart('0')
        if (digits.length !in 7..12) return null

        val candidate = "+$countryCode$digits"
        return candidate.takeIf(E164::matches)
    }

    fun isValidE164(value: String): Boolean = E164.matches(value)

    fun pretty(value: String): String {
        if (!value.startsWith("+")) return value
        val digits = value.drop(1)
        return when {
            digits.length <= 4 -> value
            digits.length <= 8 -> "+${digits.take(2)} ${digits.drop(2)}"
            else -> "+${digits.take(3)} ${digits.drop(3).chunked(3).joinToString(" ")}"
        }
    }
}
