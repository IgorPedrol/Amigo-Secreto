package br.com.amigosecreto.api.dto

import br.com.amigosecreto.api.model.ResumoEnvio

/**
 * Resposta operacional do sorteio — nunca contém quem tirou quem (zero spoiler).
 */
data class SorteioResponse(
    val totalParticipantes: Int,
    val enviadosComSucesso: Int,
    val totalFalhas: Int,
    val falhas: List<FalhaEnvioResponse>
) {
    companion object {
        fun from(resumo: ResumoEnvio): SorteioResponse = SorteioResponse(
            totalParticipantes = resumo.totalParticipantes,
            enviadosComSucesso = resumo.enviadosComSucesso,
            totalFalhas = resumo.falhas.size,
            falhas = resumo.falhas.map { falha ->
                FalhaEnvioResponse(
                    nomeParticipante = falha.nomeParticipante,
                    telefoneMascarado = falha.telefoneMascarado,
                    motivo = falha.motivo,
                    linkFallback = falha.linkFallback
                )
            }
        )
    }
}

data class FalhaEnvioResponse(
    val nomeParticipante: String,
    val telefoneMascarado: String,
    val motivo: String,
    val linkFallback: String
)
