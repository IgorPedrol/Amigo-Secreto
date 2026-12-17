package br.com.amigosecreto.api.client

import br.com.amigosecreto.api.service.TelefoneNormalizador
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component

/**
 * Implementação de desenvolvimento que simula o envio no terminal.
 * Exibe apenas o telefone mascarado e a mensagem contendo o link criptografado (zero spoiler).
 */
@Component
@ConditionalOnProperty(
    name = ["amigo-secreto.whatsapp.provider"],
    havingValue = "console",
    matchIfMissing = true
)
class ConsoleWhatsAppClient(
    private val telefoneNormalizador: TelefoneNormalizador
) : WhatsAppClient {

    private val logger = LoggerFactory.getLogger(javaClass)

    override fun enviarMensagem(telefoneE164: String, mensagem: String) {
        val mascarado = telefoneNormalizador.mascarar(telefoneE164)
        logger.info("[MODO CONSOLE] Mensagem simulada para {}:\n{}", mascarado, mensagem)
    }
}
