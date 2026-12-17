package br.com.amigosecreto.api.client

/**
 * Contrato (Strategy Pattern) para envio de mensagens via WhatsApp.
 * Permite alternar entre modo local (console), Evolution API ou API oficial da Meta
 * sem alterar nenhuma regra de negócio.
 */
fun interface WhatsAppClient {
    fun enviarMensagem(telefoneE164: String, mensagem: String)
}
