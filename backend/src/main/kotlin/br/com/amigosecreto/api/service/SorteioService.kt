package br.com.amigosecreto.api.service

import br.com.amigosecreto.api.config.AmigoSecretoProperties
import br.com.amigosecreto.api.exception.ValidacaoException
import br.com.amigosecreto.api.model.ParSorteado
import br.com.amigosecreto.api.model.Participante
import org.springframework.stereotype.Service
import java.security.SecureRandom
import java.util.Random

/**
 * Serviço de domínio responsável por validar participantes, exclusões mútuas e executar o sorteio em memória.
 *
 * - Sem exclusões: utiliza o Algoritmo de Sattolo (O(n)), garantindo um único ciclo sem auto-sorteio.
 * - Com exclusões mútuas (A ⇄ B): utiliza Backtracking aleatorizado com heurística MRV
 *   (Minimum Remaining Values), resolvendo grupos de até 100 pessoas em < 1 ms e detectando
 *   exatamente quando as restrições tornam o sorteio matematicamente impossível.
 */
@Service
class SorteioService(
    private val properties: AmigoSecretoProperties,
    private val random: Random = SecureRandom()
) {

    fun sortear(
        participantes: List<Participante>,
        exclusoesMutuas: List<Pair<Int, Int>> = emptyList()
    ): List<ParSorteado> {
        validarGrupo(participantes)

        if (exclusoesMutuas.isEmpty()) {
            return sortearComSattolo(participantes)
        }

        val proibidos = montarMapaExclusoesMutuas(participantes.size, exclusoesMutuas)
        return sortearComExclusoes(participantes, proibidos)
    }

    private fun sortearComSattolo(participantes: List<Participante>): List<ParSorteado> {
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

    private fun sortearComExclusoes(
        participantes: List<Participante>,
        proibidos: Array<BooleanArray>
    ): List<ParSorteado> {
        val n = participantes.size
        val atribuicao = IntArray(n) { -1 }
        val usados = BooleanArray(n)
        val candidatosEmbaralhados = Array(n) { i ->
            (0 until n)
                .filter { j -> !proibidos[i][j] }
                .shuffled(random)
        }

        // Validação rápida: ninguém pode ficar sem nenhum candidato válido
        if (candidatosEmbaralhados.any { it.isEmpty() }) {
            throw ValidacaoException(
                "As exclusões escolhidas tornam o sorteio impossível. Remova uma restrição ou adicione mais participantes."
            )
        }

        val encontrou = resolverBacktrackingMrv(
            n = n,
            atribuicao = atribuicao,
            usados = usados,
            candidatos = candidatosEmbaralhados,
            restantes = n
        )

        if (!encontrou) {
            throw ValidacaoException(
                "As exclusões escolhidas tornam o sorteio impossível. Remova uma restrição ou adicione mais participantes."
            )
        }

        return (0 until n).map { i ->
            ParSorteado(
                doador = participantes[i],
                sorteado = participantes[atribuicao[i]]
            )
        }
    }

    private fun resolverBacktrackingMrv(
        n: Int,
        atribuicao: IntArray,
        usados: BooleanArray,
        candidatos: Array<List<Int>>,
        restantes: Int
    ): Boolean {
        if (restantes == 0) return true

        // Heurística MRV: escolhe o participante não atribuído com menos opções válidas disponíveis
        var escolhido = -1
        var menorOpcoes = Int.MAX_VALUE

        for (i in 0 until n) {
            if (atribuicao[i] != -1) continue
            var opcoesDisponiveis = 0
            for (cand in candidatos[i]) {
                if (!usados[cand]) opcoesDisponiveis++
            }
            if (opcoesDisponiveis == 0) return false
            if (opcoesDisponiveis < menorOpcoes) {
                menorOpcoes = opcoesDisponiveis
                escolhido = i
                if (menorOpcoes == 1) break
            }
        }

        for (cand in candidatos[escolhido]) {
            if (usados[cand]) continue
            atribuicao[escolhido] = cand
            usados[cand] = true

            if (resolverBacktrackingMrv(n, atribuicao, usados, candidatos, restantes - 1)) {
                return true
            }

            atribuicao[escolhido] = -1
            usados[cand] = false
        }

        return false
    }

    private fun montarMapaExclusoesMutuas(
        total: Int,
        exclusoesMutuas: List<Pair<Int, Int>>
    ): Array<BooleanArray> {
        val proibidos = Array(total) { i ->
            BooleanArray(total) { j -> i == j }
        }

        for ((a, b) in exclusoesMutuas) {
            if (a !in 0 until total || b !in 0 until total) {
                throw ValidacaoException("Exclusão contém índice de participante fora da lista.")
            }
            if (a == b) {
                throw ValidacaoException("Não é necessário criar exclusão de um participante consigo mesmo.")
            }
            // Exclusão mútua automática: A não tira B e B não tira A
            proibidos[a][b] = true
            proibidos[b][a] = true
        }

        return proibidos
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
