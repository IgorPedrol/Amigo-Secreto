package br.com.amigosecreto.api.client

import br.com.amigosecreto.api.config.AmigoSecretoProperties
import br.com.amigosecreto.api.exception.EnvioWhatsAppException
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException

/**
 * Implementação de produção/integração que dispara mensagens via Evolution API (v2).
 * Endpoint padrão: POST /message/sendText/{instance}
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

    private data class EvolutionTextMessageRequest(
        val number: String,
        val text: String
    )
}
