package br.com.amigosecreto.api.service

import br.com.amigosecreto.api.exception.ValidacaoException
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals

class TelefoneNormalizadorTest {

    private val normalizador = TelefoneNormalizador()

    @Test
    fun `deve normalizar celular brasileiro formatado adicionando DDI 55`() {
        assertEquals("5511999998888", normalizador.normalizar("(11) 99999-8888"))
        assertEquals("5521987654321", normalizador.normalizar("021 98765-4321"))
    }

    @Test
    fun `deve manter numero que ja possui DDI`() {
        assertEquals("5511999998888", normalizador.normalizar("+55 (11) 99999-8888"))
    }

    @Test
    fun `deve rejeitar telefone curto ou invalido`() {
        assertThrows<ValidacaoException> {
            normalizador.normalizar("11999")
        }
    }

    @Test
    fun `deve mascarar telefone preservando apenas os 4 ultimos digitos`() {
        assertEquals("****8888", normalizador.mascarar("5511999998888"))
        assertEquals("****", normalizador.mascarar("123"))
    }
}
