package br.com.amigosecreto.app.data.remote

import com.google.gson.annotations.SerializedName

data class SorteioRequestDto(
    @SerializedName("nomeEvento")
    val nomeEvento: String,
    @SerializedName("valorSugerido")
    val valorSugerido: String?,
    @SerializedName("participantes")
    val participantes: List<ParticipanteRequestDto>
)

data class ParticipanteRequestDto(
    @SerializedName("nome")
    val nome: String,
    @SerializedName("telefone")
    val telefone: String? = null
)

data class SorteioResponseDto(
    @SerializedName("totalParticipantes")
    val totalParticipantes: Int,
    @SerializedName("enviadosComSucesso")
    val enviadosComSucesso: Int,
    @SerializedName("totalFalhas")
    val totalFalhas: Int,
    @SerializedName("falhas")
    val falhas: List<FalhaEnvioResponseDto>
)

data class FalhaEnvioResponseDto(
    @SerializedName("nomeParticipante")
    val nomeParticipante: String,
    @SerializedName("telefoneMascarado")
    val telefoneMascarado: String,
    @SerializedName("motivo")
    val motivo: String,
    @SerializedName("linkFallback")
    val linkFallback: String
)

data class ProblemDetailDto(
    @SerializedName("title")
    val title: String? = null,
    @SerializedName("detail")
    val detail: String? = null,
    @SerializedName("erros")
    val erros: List<String>? = null
)

data class ContatoPerfilRequestDto(
    @SerializedName("telefone")
    val telefone: String
)

data class ContatoPerfilResponseDto(
    @SerializedName("nomeWhatsApp")
    val nomeWhatsApp: String? = null
)

data class SorteioPreparadoResponseDto(
    @SerializedName("nomeEvento")
    val nomeEvento: String,
    @SerializedName("totalParticipantes")
    val totalParticipantes: Int,
    @SerializedName("convites")
    val convites: List<ConvitePreparadoResponseDto>
)

data class ConvitePreparadoResponseDto(
    @SerializedName("nomeParticipante")
    val nomeParticipante: String,
    @SerializedName("telefoneE164")
    val telefoneE164: String? = null,
    @SerializedName("telefoneMascarado")
    val telefoneMascarado: String? = null,
    @SerializedName("linkRevelacao")
    val linkRevelacao: String,
    @SerializedName("mensagemWhatsApp")
    val mensagemWhatsApp: String
)
