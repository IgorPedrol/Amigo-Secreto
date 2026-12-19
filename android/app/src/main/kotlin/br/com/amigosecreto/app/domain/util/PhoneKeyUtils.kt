package br.com.amigosecreto.app.domain.util

/**
 * Utilitário centralizado (DRY) para normalização e chave de comparação de telefones em memória.
 */
object PhoneKeyUtils {

    private val NON_DIGITS = Regex("\\D")

    fun digitsOnly(rawPhone: String): String = rawPhone.replace(NON_DIGITS, "")

    fun comparisonKey(rawPhone: String?): String? {
        if (rawPhone.isNullOrBlank()) return null
        val digits = digitsOnly(rawPhone)
        if (digits.isEmpty()) return null
        return digits.takeLast(minOf(digits.length, 10))
    }
}
