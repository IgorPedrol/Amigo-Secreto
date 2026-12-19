package br.com.amigosecreto.api.dto

import br.com.amigosecreto.api.model.SorteioPreparado

/**
 * Resposta do endpoint POST /api/v1/sorteios/preparar para envio pela Fila Relâmpago no app.
 * Contém apenas links criptografados Base62 v3 (zero spoiler no texto).
 */
data class SorteioPreparadoResponse(
    val nomeEvento: String,
    val totalParticipantes: Int,
    val convites: List<ConvitePreparadoResponse>
) {
    companion object {
        fun from(preparado: SorteioPreparado): SorteioPreparadoResponse = SorteioPreparadoResponse(
            nomeEvento = preparado.nomeEvento,
            totalParticipantes = preparado.convites.size,
            convites = preparado.convites.map { convite ->
                ConvitePreparadoResponse(
                    nomeParticipante = convite.nomeParticipante,
                    telefoneE164 = convite.telefoneE164,
                    telefoneMascarado = convite.telefoneMascarado,
                    linkRevelacao = convite.linkRevelacao,
                    mensagemWhatsApp = convite.mensagemWhatsApp
                )
            }
        )
    }
}

data class ConvitePreparadoResponse(
    val nomeParticipante: String,
    val telefoneE164: String?,
    val telefoneMascarado: String?,
    val linkRevelacao: String,
    val mensagemWhatsApp: String
)
