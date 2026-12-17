package br.com.amigosecreto.api.service

import br.com.amigosecreto.api.config.AmigoSecretoProperties
import br.com.amigosecreto.api.exception.TokenExpiradoException
import br.com.amigosecreto.api.exception.TokenInvalidoException
import br.com.amigosecreto.api.model.EstiloMeia
import br.com.amigosecreto.api.model.PayloadRevelacao
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import tools.jackson.databind.json.JsonMapper
import java.security.SecureRandom
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.Base64
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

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
    fun `deve criptografar e descriptografar payload binario compacto preservando estilo da meia`() {
        val service = criarService()
        val expira = Instant.parse("2027-01-15T00:00:00Z").epochSecond
        val payload = PayloadRevelacao(
            participante = "João",
            amigoSecreto = "Maria",
            nomeEvento = "Natal da Família",
            valorSugerido = "R$ 100",
            expiraEmEpochSeconds = expira
        )

        val token = service.criptografar(payload, EstiloMeia.CANDY_CANE)
        val resultado = service.descriptografar(token)

        assertEquals(payload, resultado)
        assertTrue(token.length < 100, "Token binário compacto deveria ter menos de 100 chars, mas teve ${token.length}")

        val headerByte = Base64.getUrlDecoder().decode(token)[0].toInt() and 0xFF
        assertEquals(0x20 or EstiloMeia.CANDY_CANE.ordinal, headerByte)
    }

    @Test
    fun `deve rejeitar adulteracao no byte de cabecalho AAD`() {
        val service = criarService()
        val payload = PayloadRevelacao("João", "Maria", "Natal", null, agora.plusSeconds(86_400).epochSecond)
        val token = service.criptografar(payload, EstiloMeia.CLASSIC_RED)

        val bytes = Base64.getUrlDecoder().decode(token)
        bytes[0] = (0x20 or EstiloMeia.ROYAL_GOLD.ordinal).toByte()
        val tokenAdulterado = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

        assertThrows<TokenInvalidoException> {
            service.descriptografar(tokenAdulterado)
        }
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
            expiraEmEpochSeconds = agora.minusSeconds(86_400).epochSecond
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
