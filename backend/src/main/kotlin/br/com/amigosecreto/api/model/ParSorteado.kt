package br.com.amigosecreto.api.model

/**
 * Representa um par sorteado em memória: [doador] tirou [sorteado].
 */
data class ParSorteado(
    val doador: Participante,
    val sorteado: Participante
) {
    init {
        require(doador.telefoneE164 != sorteado.telefoneE164) {
            "Um participante não pode tirar a si mesmo."
        }
    }
}
