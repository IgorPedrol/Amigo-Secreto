package br.com.amigosecreto.api.service

import br.com.amigosecreto.api.exception.ValidacaoException
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals

class TelefoneNormalizadorTest {

    private val normalizador = TelefoneNormalizador()

    @Test
    fun `deve normalizar celular brasileiro formatado adicionando DDI 55`() {
        assertEquals("5511999998888", normalizador.normalizar("(11) 99999-8888", "BR"))
        assertEquals("5521987654321", normalizador.normalizar("021 98765-4321", "BR"))
    }

    @Test
    fun `deve normalizar numeros internacionais de diferentes paises corretamente`() {
        // EUA (10 dígitos locais com região US)
        assertEquals("14155552671", normalizador.normalizar("(415) 555-2671", "US"))
        // Portugal (9 dígitos locais com região PT)
        assertEquals("351912345678", normalizador.normalizar("912 345 678", "PT"))
        // Internacional explícito com '+' independente da região padrão
        assertEquals("4915123456789", normalizador.normalizar("+49 151 23456789", "BR"))
        assertEquals("5511999998888", normalizador.normalizar("+55 (11) 99999-8888", "US"))
    }

    @Test
    fun `deve rejeitar telefone curto ou invalido`() {
        assertThrows<ValidacaoException> {
            normalizador.normalizar("11999", "BR")
        }
    }

    @Test
    fun `deve mascarar telefone preservando apenas os 4 ultimos digitos`() {
        assertEquals("****8888", normalizador.mascarar("5511999998888"))
        assertEquals("****", normalizador.mascarar("123"))
    }
}
