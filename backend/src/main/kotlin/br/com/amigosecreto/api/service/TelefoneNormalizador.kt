package br.com.amigosecreto.api.service

import br.com.amigosecreto.api.exception.ValidacaoException
import org.springframework.stereotype.Component

/**
 * Normaliza números de telefone para o padrão E.164 (somente dígitos, ex: 5511999999999)
 * esperado pela Evolution API e pelo WhatsApp.
 */
@Component
class TelefoneNormalizador {

    companion object {
        private const val DDI_BRASIL = "55"
        private val APENAS_DIGITOS = Regex("\\D")
    }

    fun normalizar(telefoneBruto: String): String {
        var digitos = telefoneBruto.replace(APENAS_DIGITOS, "")

        // Remove zero à esquerda de discagem local (ex: 011999998888 -> 11999998888)
        if (digitos.startsWith("0") && digitos.length in 11..12) {
            digitos = digitos.substring(1)
        }

        // Adiciona DDI do Brasil (55) para números com DDD local (10 ou 11 dígitos)
        if (digitos.length in 10..11) {
            digitos = DDI_BRASIL + digitos
        }

        if (digitos.length !in 12..15) {
            throw ValidacaoException(
                "Número de telefone inválido. Informe DDD + número (ex: 11 99999-9999) ou com DDI."
            )
        }

        return digitos
    }

    fun mascarar(telefoneE164: String): String {
        if (telefoneE164.length <= 4) return "****"
        return "****${telefoneE164.takeLast(4)}"
    }
}
