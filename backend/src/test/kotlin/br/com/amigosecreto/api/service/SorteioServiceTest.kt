package br.com.amigosecreto.api.service

import br.com.amigosecreto.api.config.AmigoSecretoProperties
import br.com.amigosecreto.api.exception.ValidacaoException
import br.com.amigosecreto.api.model.Participante
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.security.SecureRandom
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class SorteioServiceTest {

    private val service = SorteioService(
        properties = AmigoSecretoProperties(),
        random = SecureRandom()
    )

    private val grupo = listOf(
        Participante("Ana", "5511999990001"),
        Participante("Bruno", "5511999990002"),
        Participante("Carla", "5511999990003"),
        Participante("Diego", "5511999990004"),
        Participante("Elena", "5511999990005")
    )

    @Test
    fun `deve garantir em 10000 iteracoes que ninguem tira a si mesmo e todos participam exatamente uma vez`() {
        repeat(10_000) {
            val pares = service.sortear(grupo)

            assertEquals(grupo.size, pares.size)
            assertEquals(grupo.toSet(), pares.map { it.doador }.toSet())
            assertEquals(grupo.toSet(), pares.map { it.sorteado }.toSet())

            pares.forEach { par ->
                assertNotEquals(par.doador, par.sorteado)
            }
        }
    }

    @Test
    fun `deve rejeitar grupo com menos de 3 participantes`() {
        assertThrows<ValidacaoException> {
            service.sortear(grupo.take(2))
        }
    }

    @Test
    fun `deve rejeitar telefones duplicados`() {
        val duplicados = listOf(
            Participante("Ana", "5511999990001"),
            Participante("Bruno", "5511999990001"),
            Participante("Carla", "5511999990003")
        )

        assertThrows<ValidacaoException> {
            service.sortear(duplicados)
        }
    }

    @Test
    fun `deve respeitar exclusoes mutuas em 1000 iteracoes sem violar nenhuma regra`() {
        // Ana(0) ⇄ Bruno(1) e Carla(2) ⇄ Diego(3) não podem se tirar mutuamente
        val exclusoes = listOf(0 to 1, 2 to 3)

        repeat(1_000) {
            val pares = service.sortear(grupo, exclusoes)

            assertEquals(grupo.size, pares.size)
            assertEquals(grupo.toSet(), pares.map { it.doador }.toSet())
            assertEquals(grupo.toSet(), pares.map { it.sorteado }.toSet())

            pares.forEach { par ->
                assertNotEquals(par.doador, par.sorteado)
                val nomes = setOf(par.doador.nome, par.sorteado.nome)
                assertNotEquals(setOf("Ana", "Bruno"), nomes)
                assertNotEquals(setOf("Carla", "Diego"), nomes)
            }
        }
    }

    @Test
    fun `deve lancar ValidacaoException quando exclusoes tornam o sorteio matematicamente impossivel`() {
        val trio = grupo.take(3) // Ana(0), Bruno(1), Carla(2)
        // Se Ana ⇄ Bruno não podem se tirar, ambos só poderiam tirar Carla -> impossível!
        assertThrows<ValidacaoException> {
            service.sortear(trio, listOf(0 to 1))
        }
    }
}
