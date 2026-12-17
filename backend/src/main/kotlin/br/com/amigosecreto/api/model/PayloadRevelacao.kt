package br.com.amigosecreto.api.model

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * Payload compacto criptografado dentro do token stateless (AES-256-GCM).
 * Chaves curtas mantêm a URL de revelação enxuta e amigável para WhatsApp.
 */
data class PayloadRevelacao(
    @JsonProperty("g")
    val participante: String,

    @JsonProperty("r")
    val amigoSecreto: String,

    @JsonProperty("e")
    val nomeEvento: String,

    @JsonProperty("b")
    val valorSugerido: String? = null,

    @JsonProperty("exp")
    val expiraEmEpochSeconds: Long
)
