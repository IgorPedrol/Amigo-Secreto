package br.com.amigosecreto.app.domain.util

import com.google.i18n.phonenumbers.PhoneNumberUtil
import java.util.Locale

sealed class PhoneCheckResult {
    data class ValidLocal(val e164: String) : PhoneCheckResult()
    data class DifferentCountry(val regionCode: String, val countryCode: Int, val e164: String) : PhoneCheckResult()
    data object NeedsReview : PhoneCheckResult()
}

/**
 * Utilitário internacional de telefones baseado no Google libphonenumber.
 * Suporta qualquer país/DDI e identifica contatos que precisam de conferência visual.
 */
object PhoneKeyUtils {

    private val NON_DIGITS = Regex("\\D")
    private val phoneUtil: PhoneNumberUtil by lazy { PhoneNumberUtil.getInstance() }

    fun defaultRegionCode(): String {
        val country = Locale.getDefault().country.uppercase()
        return if (country.length == 2 && phoneUtil.supportedRegions.contains(country)) {
            country
        } else {
            "BR"
        }
    }

    fun digitsOnly(rawPhone: String): String = rawPhone.replace(NON_DIGITS, "")

    fun comparisonKey(rawPhone: String?): String? {
        if (rawPhone.isNullOrBlank()) return null
        val digits = digitsOnly(rawPhone)
        if (digits.isEmpty()) return null
        return digits.takeLast(minOf(digits.length, 10))
    }

    fun analyzePhone(rawPhone: String, defaultRegion: String = defaultRegionCode()): PhoneCheckResult {
        val trimmed = rawPhone.trim()
        if (trimmed.isBlank()) return PhoneCheckResult.NeedsReview

        return try {
            val parsed = phoneUtil.parse(trimmed, defaultRegion)
            if (!phoneUtil.isPossibleNumber(parsed) || !phoneUtil.isValidNumber(parsed)) {
                return PhoneCheckResult.NeedsReview
            }
            val e164 = phoneUtil.format(parsed, PhoneNumberUtil.PhoneNumberFormat.E164)
            val detectedRegion = phoneUtil.getRegionCodeForNumber(parsed) ?: defaultRegion

            if (!detectedRegion.equals(defaultRegion, ignoreCase = true)) {
                PhoneCheckResult.DifferentCountry(
                    regionCode = detectedRegion,
                    countryCode = parsed.countryCode,
                    e164 = e164
                )
            } else {
                PhoneCheckResult.ValidLocal(e164 = e164)
            }
        } catch (_: Exception) {
            PhoneCheckResult.NeedsReview
        }
    }
}
