package br.com.amigosecreto.api.model

/**
 * Resultado operacional do envio para um participante, sem expor quem ele tirou (zero spoiler).
 */
sealed class ResultadoEnvio {
    abstract val nomeParticipante: String
    abstract val telefoneMascarado: String

    data class Sucesso(
        override val nomeParticipante: String,
        override val telefoneMascarado: String
    ) : ResultadoEnvio()

    /**
     * Em caso de falha no disparo automático, devolve o link criptografado de fallback
     * para o organizador reenviar manualmente sem ver o resultado do sorteio.
     */
    data class Falha(
        override val nomeParticipante: String,
        override val telefoneMascarado: String,
        val motivo: String,
        val linkFallback: String
    ) : ResultadoEnvio()
}

data class ResumoEnvio(
    val totalParticipantes: Int,
    val enviadosComSucesso: Int,
    val falhas: List<ResultadoEnvio.Falha>
) {
    val teveFalhaParcial: Boolean
        get() = falhas.isNotEmpty()
}
