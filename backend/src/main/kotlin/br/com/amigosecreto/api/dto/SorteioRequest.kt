package br.com.amigosecreto.api.dto

import jakarta.validation.Valid
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.Size

data class SorteioRequest(
    @field:NotBlank(message = "Informe o nome do evento (ex: Natal da Família).")
    @field:Size(max = 80, message = "O nome do evento deve ter no máximo 80 caracteres.")
    val nomeEvento: String,

    @field:Size(max = 40, message = "O valor sugerido deve ter no máximo 40 caracteres.")
    val valorSugerido: String? = null,

    /**
     * Código ISO 3166-1 alpha-2 do país padrão para interpretar telefones locais (ex: "BR", "US", "PT").
     */
    @field:Size(min = 2, max = 2, message = "Código do país deve ter 2 letras (ex: BR, US, PT).")
    val codigoPais: String? = null,

    @field:NotEmpty(message = "Informe a lista de participantes.")
    @field:Size(min = 3, max = 100, message = "O sorteio exige entre 3 e 100 participantes.")
    @field:Valid
    val participantes: List<ParticipanteRequest>,

    /**
     * Pares de índices (base 0) que não podem se sortear mutuamente (A ⇄ B).
     */
    @field:Size(max = 500, message = "Número máximo de exclusões excedido.")
    @field:Valid
    val exclusoes: List<ExclusaoRequest> = emptyList()
)

data class ParticipanteRequest(
    @field:NotBlank(message = "O nome do participante é obrigatório.")
    @field:Size(max = 60, message = "O nome do participante deve ter no máximo 60 caracteres.")
    val nome: String,

    @field:Size(max = 25, message = "Telefone com tamanho inválido.")
    val telefone: String? = null
)

data class ExclusaoRequest(
    @field:Min(0, message = "Índice de participante inválido.")
    val participanteA: Int,

    @field:Min(0, message = "Índice de participante inválido.")
    val participanteB: Int
)
