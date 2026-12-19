package br.com.amigosecreto.api.service

import br.com.amigosecreto.api.exception.ValidacaoException
import com.google.i18n.phonenumbers.NumberParseException
import com.google.i18n.phonenumbers.PhoneNumberUtil
import org.springframework.stereotype.Component

/**
 * Normaliza números de telefone de qualquer país para o padrão internacional E.164
 * (somente dígitos, ex: 5511999999999, 14155552671, 351912345678) usando Google libphonenumber.
 */
@Component
class TelefoneNormalizador {

    private val phoneUtil: PhoneNumberUtil = PhoneNumberUtil.getInstance()

    companion object {
        const val REGIAO_PADRAO = "BR"
    }

    fun normalizar(telefoneBruto: String, codigoPais: String? = null): String {
        val regiao = resolverRegiao(codigoPais)
        val entrada = telefoneBruto.trim()

        val parsed = try {
            phoneUtil.parse(entrada, regiao)
        } catch (_: NumberParseException) {
            throw ValidacaoException(
                "Número de telefone inválido. Verifique o código do país/DDD e o número informado."
            )
        }

        if (!phoneUtil.isPossibleNumber(parsed) || !phoneUtil.isValidNumber(parsed)) {
            throw ValidacaoException(
                "Número de telefone inválido para a região $regiao. Inclua o código do país (ex: +55, +1, +351) se for internacional."
            )
        }

        return phoneUtil.format(parsed, PhoneNumberUtil.PhoneNumberFormat.E164)
            .removePrefix("+")
    }

    fun mascarar(telefoneE164: String): String {
        if (telefoneE164.length <= 4) return "****"
        return "****${telefoneE164.takeLast(4)}"
    }

    private fun resolverRegiao(codigoPais: String?): String {
        val limpo = codigoPais?.trim()?.uppercase()
        return if (!limpo.isNullOrBlank() && limpo.length == 2 && phoneUtil.supportedRegions.contains(limpo)) {
            limpo
        } else {
            REGIAO_PADRAO
        }
    }
}
