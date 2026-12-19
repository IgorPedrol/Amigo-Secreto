package br.com.amigosecreto.app.data.remote

import br.com.amigosecreto.app.domain.model.DrawSummary
import br.com.amigosecreto.app.domain.model.FailedDelivery
import br.com.amigosecreto.app.domain.model.Participant
import br.com.amigosecreto.app.domain.model.PreparedDraw
import br.com.amigosecreto.app.domain.model.PreparedInvite
import br.com.amigosecreto.app.domain.repository.DrawRepository
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

class RemoteDrawRepository(
    private val api: SecretSantaApi,
    private val gson: Gson
) : DrawRepository {

    override suspend fun prepareDraw(
        apiBaseUrl: String,
        eventName: String,
        suggestedBudget: String?,
        participants: List<Participant>
    ): Result<PreparedDraw> = withContext(Dispatchers.IO) {
        val cleanBase = apiBaseUrl.trim().trimEnd('/')
        val endpoint = "$cleanBase/api/v1/sorteios/preparar"

        val request = SorteioRequestDto(
            nomeEvento = eventName.trim(),
            valorSugerido = suggestedBudget?.trim()?.takeIf { it.isNotBlank() },
            participantes = participants.map {
                ParticipanteRequestDto(
                    nome = it.name.trim(),
                    telefone = it.phone?.trim()?.takeIf { tel -> tel.isNotBlank() }
                )
            }
        )

        try {
            val response = api.prepareDraw(endpoint, request)
            val body = response.body()

            if (response.isSuccessful && body != null) {
                Result.success(
                    PreparedDraw(
                        eventName = body.nomeEvento,
                        invites = body.convites.mapIndexed { index, item ->
                            PreparedInvite(
                                id = item.telefoneE164 ?: "manual-$index-${item.nomeParticipante}",
                                participantName = item.nomeParticipante,
                                phoneE164 = item.telefoneE164,
                                maskedPhone = item.telefoneMascarado,
                                revealLink = item.linkRevelacao,
                                whatsAppMessage = item.mensagemWhatsApp
                            )
                        }
                    )
                )
            } else {
                val message = parseErrorMessage(response.errorBody()?.string())
                    ?: "Não foi possível preparar o sorteio (HTTP ${response.code()})."
                Result.failure(IllegalStateException(message))
            }
        } catch (_: IOException) {
            Result.failure(
                IllegalStateException(
                    "Não foi possível conectar ao servidor ($cleanBase). Verifique a internet e tente novamente."
                )
            )
        } catch (ex: Exception) {
            Result.failure(
                IllegalStateException(ex.message ?: "Erro inesperado ao preparar o sorteio.")
            )
        }
    }

    override suspend fun dispatchDraw(
        apiBaseUrl: String,
        eventName: String,
        suggestedBudget: String?,
        participants: List<Participant>
    ): Result<DrawSummary> = withContext(Dispatchers.IO) {
        val cleanBase = apiBaseUrl.trim().trimEnd('/')
        val endpoint = "$cleanBase/api/v1/sorteios"

        val request = SorteioRequestDto(
            nomeEvento = eventName.trim(),
            valorSugerido = suggestedBudget?.trim()?.takeIf { it.isNotBlank() },
            participantes = participants.map {
                ParticipanteRequestDto(
                    nome = it.name.trim(),
                    telefone = it.phone?.trim()?.takeIf { tel -> tel.isNotBlank() }
                )
            }
        )

        try {
            val response = api.dispatchDraw(endpoint, request)
            val body = response.body()

            if ((response.isSuccessful || response.code() == 207) && body != null) {
                Result.success(body.toDomain())
            } else {
                val message = parseErrorMessage(response.errorBody()?.string())
                    ?: "Não foi possível realizar o sorteio (HTTP ${response.code()})."
                Result.failure(IllegalStateException(message))
            }
        } catch (_: IOException) {
            Result.failure(
                IllegalStateException(
                    "Não foi possível conectar ao servidor ($cleanBase). Verifique a URL da API e a rede."
                )
            )
        } catch (ex: Exception) {
            Result.failure(
                IllegalStateException(ex.message ?: "Erro inesperado ao realizar o sorteio.")
            )
        }
    }

    override suspend fun fetchWhatsAppProfileName(
        apiBaseUrl: String,
        phone: String
    ): String? = withContext(Dispatchers.IO) {
        val cleanBase = apiBaseUrl.trim().trimEnd('/')
        val endpoint = "$cleanBase/api/v1/contatos/perfil"

        try {
            val response = api.fetchProfile(endpoint, ContatoPerfilRequestDto(telefone = phone.trim()))
            if (response.isSuccessful) {
                response.body()?.nomeWhatsApp?.trim()?.takeIf { it.isNotBlank() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseErrorMessage(rawJson: String?): String? {
        if (rawJson.isNullOrBlank()) return null
        return try {
            val problem = gson.fromJson(rawJson, ProblemDetailDto::class.java)
            problem.erros?.firstOrNull() ?: problem.detail ?: problem.title
        } catch (_: Exception) {
            null
        }
    }

    private fun SorteioResponseDto.toDomain(): DrawSummary = DrawSummary(
        totalParticipants = totalParticipantes,
        sentSuccessfully = enviadosComSucesso,
        totalFailures = totalFalhas,
        failures = falhas.map {
            FailedDelivery(
                participantName = it.nomeParticipante,
                maskedPhone = it.telefoneMascarado,
                reason = it.motivo,
                fallbackLink = it.linkFallback
            )
        }
    )
}
