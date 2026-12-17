package br.com.amigosecreto.api.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class ContatoPerfilRequest(
    @field:NotBlank(message = "O telefone é obrigatório.")
    @field:Size(max = 25, message = "Telefone com tamanho inválido.")
    val telefone: String
)

data class ContatoPerfilResponse(
    val nomeWhatsApp: String?
)
