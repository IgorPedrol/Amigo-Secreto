package br.com.amigosecreto.api.client

/**
 * Contrato (Strategy Pattern) para envio de mensagens e consulta de perfil via WhatsApp.
 * Permite alternar entre modo local (console), Evolution API ou API oficial da Meta
 * sem alterar nenhuma regra de negócio.
 */
fun interface WhatsAppClient {
    fun enviarMensagem(telefoneE164: String, mensagem: String)

    /**
     * Consulta o nome público (pushName) registrado pela pessoa no WhatsApp.
     * Retorna null quando indisponível ou em provedores que não suportam consulta.
     */
    fun buscarNomePerfil(telefoneE164: String): String? = null
}
