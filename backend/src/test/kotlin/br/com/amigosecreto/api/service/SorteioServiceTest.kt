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
}
