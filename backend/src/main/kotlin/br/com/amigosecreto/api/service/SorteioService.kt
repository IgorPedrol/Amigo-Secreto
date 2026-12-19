package br.com.amigosecreto.api.service

import br.com.amigosecreto.api.config.AmigoSecretoProperties
import br.com.amigosecreto.api.exception.ValidacaoException
import br.com.amigosecreto.api.model.ParSorteado
import br.com.amigosecreto.api.model.Participante
import org.springframework.stereotype.Service
import java.security.SecureRandom
import java.util.Random

/**
 * Serviço de domínio responsável por validar participantes e executar o sorteio em memória.
 *
 * Utiliza o Algoritmo de Sattolo (O(n)), que garante matematicamente um único ciclo fechado
 * onde nenhum participante tira a si mesmo (derangement garantido sem retentativas).
 */
@Service
class SorteioService(
    private val properties: AmigoSecretoProperties,
    private val random: Random = SecureRandom()
) {

    fun sortear(participantes: List<Participante>): List<ParSorteado> {
        validarGrupo(participantes)

        val sorteados = participantes.toMutableList()
        for (i in sorteados.lastIndex downTo 1) {
            val j = random.nextInt(i) // 0 <= j < i (Algoritmo de Sattolo)
            val temp = sorteados[i]
            sorteados[i] = sorteados[j]
            sorteados[j] = temp
        }

        return participantes.indices.map { index ->
            ParSorteado(
                doador = participantes[index],
                sorteado = sorteados[index]
            )
        }
    }

    private fun validarGrupo(participantes: List<Participante>) {
        val min = properties.sorteio.minParticipantes
        val max = properties.sorteio.maxParticipantes

        if (participantes.size < min) {
            throw ValidacaoException("São necessários pelo menos $min participantes para o sorteio.")
        }
        if (participantes.size > max) {
            throw ValidacaoException("O limite máximo por sorteio é de $max participantes.")
        }

        val telefonesInformados = participantes.mapNotNull { it.telefoneE164 }
        if (telefonesInformados.toSet().size != telefonesInformados.size) {
            throw ValidacaoException("Existem números de telefone duplicados na lista de participantes.")
        }

        val nomesSemTelefone = participantes
            .filter { it.telefoneE164 == null }
            .map { it.nome.trim().lowercase() }
        if (nomesSemTelefone.toSet().size != nomesSemTelefone.size) {
            throw ValidacaoException("Existem participantes sem telefone com o mesmo nome. Diferencie os nomes (ex: João S.).")
        }
    }
}
