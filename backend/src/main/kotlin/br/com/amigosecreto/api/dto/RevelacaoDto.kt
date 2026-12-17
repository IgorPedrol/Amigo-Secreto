package br.com.amigosecreto.api.dto

import br.com.amigosecreto.api.model.PayloadRevelacao
import jakarta.validation.constraints.NotBlank

data class RevelacaoRequest(
    @field:NotBlank(message = "O token de revelação é obrigatório.")
    val token: String
)

data class RevelacaoResponse(
    val participante: String,
    val amigoSecreto: String,
    val nomeEvento: String,
    val valorSugerido: String?
) {
    companion object {
        fun from(payload: PayloadRevelacao): RevelacaoResponse = RevelacaoResponse(
            participante = payload.participante,
            amigoSecreto = payload.amigoSecreto,
            nomeEvento = payload.nomeEvento,
            valorSugerido = payload.valorSugerido
        )
    }
}
