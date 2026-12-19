package br.com.amigosecreto.api.model

/**
 * Convite individual pronto para ser enviado pelo próprio WhatsApp do organizador
 * na Fila Relâmpago do app Android — nunca expõe quem foi sorteado (zero spoiler).
 */
data class ConvitePreparado(
    val nomeParticipante: String,
    val telefoneE164: String?,
    val telefoneMascarado: String?,
    val linkRevelacao: String,
    val mensagemWhatsApp: String
)

data class SorteioPreparado(
    val nomeEvento: String,
    val convites: List<ConvitePreparado>
)
