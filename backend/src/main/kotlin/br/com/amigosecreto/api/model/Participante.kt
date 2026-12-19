package br.com.amigosecreto.api.model

/**
 * Representa um participante validado e normalizado em memória.
 * O telefone é opcional no fluxo de preparação (Fila Relâmpago no app Android).
 * Nunca é persistido em banco de dados ou disco.
 */
data class Participante(
    val nome: String,
    val telefoneE164: String? = null
) {
    init {
        require(nome.isNotBlank()) { "O nome do participante não pode estar em branco." }
        if (telefoneE164 != null) {
            require(telefoneE164.matches(Regex("^\\d{10,15}$"))) {
                "O telefone deve estar normalizado apenas com dígitos no padrão E.164 (sem '+')."
            }
        }
    }
}
