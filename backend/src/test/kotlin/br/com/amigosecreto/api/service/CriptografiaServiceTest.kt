package br.com.amigosecreto.api.service

import br.com.amigosecreto.api.config.AmigoSecretoProperties
import br.com.amigosecreto.api.exception.TokenExpiradoException
import br.com.amigosecreto.api.exception.TokenInvalidoException
import br.com.amigosecreto.api.model.PayloadRevelacao
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import tools.jackson.databind.json.JsonMapper
import java.security.SecureRandom
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class CriptografiaServiceTest {

    private val chaveValidaBase64 = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="
    private val agora = Instant.parse("2026-12-16T12:00:00Z")
    private val clock = Clock.fixed(agora, ZoneOffset.UTC)
    private val objectMapper = JsonMapper.builder().findAndAddModules().build()

    private fun criarService(chave: String = chaveValidaBase64, clockAtual: Clock = clock): CriptografiaService {
        val props = AmigoSecretoProperties(
            reveal = AmigoSecretoProperties.RevealProperties(secretKey = chave)
        )
        return CriptografiaService(
            properties = props,
            objectMapper = objectMapper,
            clock = clockAtual,
            secureRandom = SecureRandom()
        )
    }

    @Test
    fun `deve criptografar e descriptografar payload corretamente`() {
        val service = criarService()
        val payload = PayloadRevelacao(
            participante = "João",
            amigoSecreto = "Maria",
            nomeEvento = "Natal da Família",
            valorSugerido = "R$ 100",
            expiraEmEpochSeconds = agora.plusSeconds(3600).epochSecond
        )

        val token = service.criptografar(payload)
        val resultado = service.descriptografar(token)

        assertEquals(payload, resultado)
    }

    @Test
    fun `deve gerar tokens diferentes para o mesmo payload devido ao IV aleatorio`() {
        val service = criarService()
        val payload = PayloadRevelacao("João", "Maria", "Natal", null, agora.plusSeconds(3600).epochSecond)

        val token1 = service.criptografar(payload)
        val token2 = service.criptografar(payload)

        assertNotEquals(token1, token2)
    }

    @Test
    fun `deve rejeitar token adulterado pela autenticacao GCM`() {
        val service = criarService()
        val payload = PayloadRevelacao("João", "Maria", "Natal", null, agora.plusSeconds(3600).epochSecond)
        val token = service.criptografar(payload)

        val bytes = java.util.Base64.getUrlDecoder().decode(token)
        bytes[bytes.lastIndex] = (bytes.last().toInt() xor 0x01).toByte()
        val tokenAdulterado = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

        assertThrows<TokenInvalidoException> {
            service.descriptografar(tokenAdulterado)
        }
    }

    @Test
    fun `deve rejeitar token expirado`() {
        val service = criarService()
        val payloadExpirado = PayloadRevelacao(
            participante = "João",
            amigoSecreto = "Maria",
            nomeEvento = "Natal",
            valorSugerido = null,
            expiraEmEpochSeconds = agora.minusSeconds(1).epochSecond
        )

        val token = service.criptografar(payloadExpirado)

        assertThrows<TokenExpiradoException> {
            service.descriptografar(token)
        }
    }

    @Test
    fun `deve falhar ao inicializar com chave menor que 32 bytes`() {
        assertThrows<IllegalArgumentException> {
            criarService(chave = "Y2hhdmUtY3VydGE=")
        }
    }
}
