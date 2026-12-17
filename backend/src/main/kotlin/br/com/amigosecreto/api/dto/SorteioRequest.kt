package br.com.amigosecreto.api.dto

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.Size

data class SorteioRequest(
    @field:NotBlank(message = "Informe o nome do evento (ex: Natal da Família).")
    @field:Size(max = 80, message = "O nome do evento deve ter no máximo 80 caracteres.")
    val nomeEvento: String,

    @field:Size(max = 40, message = "O valor sugerido deve ter no máximo 40 caracteres.")
    val valorSugerido: String? = null,

    @field:NotEmpty(message = "Informe a lista de participantes.")
    @field:Size(min = 3, max = 100, message = "O sorteio exige entre 3 e 100 participantes.")
    @field:Valid
    val participantes: List<ParticipanteRequest>
)

data class ParticipanteRequest(
    @field:NotBlank(message = "O nome do participante é obrigatório.")
    @field:Size(max = 60, message = "O nome do participante deve ter no máximo 60 caracteres.")
    val nome: String,

    @field:NotBlank(message = "O telefone do participante é obrigatório.")
    @field:Size(max = 25, message = "Telefone com tamanho inválido.")
    val telefone: String
)
