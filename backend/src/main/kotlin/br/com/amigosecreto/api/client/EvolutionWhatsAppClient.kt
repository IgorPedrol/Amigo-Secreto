package br.com.amigosecreto.api.client

import br.com.amigosecreto.api.config.AmigoSecretoProperties
import br.com.amigosecreto.api.exception.EnvioWhatsAppException
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException

/**
 * Implementação de produção/integração que dispara mensagens e consulta perfis via Evolution API (v2).
 * - Envio: POST /message/sendText/{instance}
 * - Perfil: POST /chat/fetchProfile/{instance}
 */
@Component
@ConditionalOnProperty(
    name = ["amigo-secreto.whatsapp.provider"],
    havingValue = "evolution"
)
class EvolutionWhatsAppClient(
    private val evolutionRestClient: RestClient,
    private val properties: AmigoSecretoProperties
) : WhatsAppClient {

    private val logger = LoggerFactory.getLogger(javaClass)

    companion object {
        private val CONTEM_LETRAS = Regex(".*\\p{L}{2,}.*")
    }

    override fun enviarMensagem(telefoneE164: String, mensagem: String) {
        val instance = properties.whatsapp.evolution.instance
        val body = EvolutionTextMessageRequest(
            number = telefoneE164,
            text = mensagem
        )

        try {
            evolutionRestClient.post()
                .uri("/message/sendText/{instance}", instance)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity()
        } catch (ex: RestClientException) {
            throw EnvioWhatsAppException(
                message = "Erro ao enviar mensagem pela Evolution API.",
                cause = ex
            )
        }
    }

    override fun buscarNomePerfil(telefoneE164: String): String? {
        val instance = properties.whatsapp.evolution.instance
        val body = EvolutionFetchProfileRequest(number = telefoneE164)

        return try {
            val response = evolutionRestClient.post()
                .uri("/chat/fetchProfile/{instance}", instance)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(EvolutionFetchProfileResponse::class.java)

            val nome = listOfNotNull(response?.name, response?.pushName)
                .map { it.trim() }
                .firstOrNull { it.isNotBlank() && CONTEM_LETRAS.matches(it) }
            nome
        } catch (ex: Exception) {
            logger.debug("Consulta de perfil WhatsApp indisponível: {}", ex.javaClass.simpleName)
            null
        }
    }

    private data class EvolutionTextMessageRequest(
        val number: String,
        val text: String
    )

    private data class EvolutionFetchProfileRequest(
        val number: String
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    private data class EvolutionFetchProfileResponse(
        val name: String? = null,
        val pushName: String? = null
    )
}
