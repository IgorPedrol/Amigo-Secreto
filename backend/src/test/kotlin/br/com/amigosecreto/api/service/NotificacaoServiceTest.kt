package br.com.amigosecreto.api.service

import br.com.amigosecreto.api.client.WhatsAppClient
import br.com.amigosecreto.api.config.AmigoSecretoProperties
import br.com.amigosecreto.api.exception.EnvioWhatsAppException
import org.junit.jupiter.api.Test
import tools.jackson.databind.json.JsonMapper
import java.security.SecureRandom
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NotificacaoServiceTest {

    private val properties = AmigoSecretoProperties(
        reveal = AmigoSecretoProperties.RevealProperties(
            secretKey = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
            baseUrl = "https://amigosecreto.test/r",
            expirationDays = 30
        ),
        whatsapp = AmigoSecretoProperties.WhatsAppProperties(
            delayMinMs = 0,
            delayMaxMs = 0
        )
    )
    private val clock = Clock.fixed(Instant.parse("2026-12-16T12:00:00Z"), ZoneOffset.UTC)
    private val objectMapper = JsonMapper.builder().findAndAddModules().build()
    private val criptografiaService = CriptografiaService(properties, objectMapper, clock, SecureRandom())
    private val sorteioService = SorteioService(properties, SecureRandom())
    private val telefoneNormalizador = TelefoneNormalizador()

    @Test
    fun `deve enviar todos os convites sem falhas`() {
        val mensagensEnviadas = mutableListOf<Pair<String, String>>()
        val fakeClient = WhatsAppClient { telefone, mensagem ->
            mensagensEnviadas.add(telefone to mensagem)
        }

        val service = NotificacaoService(
            sorteioService = sorteioService,
            criptografiaService = criptografiaService,
            telefoneNormalizador = telefoneNormalizador,
            whatsAppClient = fakeClient,
            properties = properties,
            clock = clock,
            secureRandom = SecureRandom()
        )

        val resumo = service.sortearEEnviar(
            nomeEvento = "Natal da Família",
            valorSugerido = "R$ 100",
            participantesEntrada = listOf(
                "Ana" to "(11) 99999-0001",
                "Bruno" to "(11) 99999-0002",
                "Carla" to "(11) 99999-0003"
            )
        )

        assertEquals(3, resumo.totalParticipantes)
        assertEquals(3, resumo.enviadosComSucesso)
        assertFalse(resumo.teveFalhaParcial)
        assertEquals(3, mensagensEnviadas.size)
        assertTrue(mensagensEnviadas.all { it.second.contains("https://amigosecreto.test/r/") })
    }

    @Test
    fun `deve retornar link criptografado de fallback apenas para o contato que falhou`() {
        val fakeClient = WhatsAppClient { telefone, _ ->
            if (telefone == "5511999990002") {
                throw EnvioWhatsAppException("Número sem WhatsApp")
            }
        }

        val service = NotificacaoService(
            sorteioService = sorteioService,
            criptografiaService = criptografiaService,
            telefoneNormalizador = telefoneNormalizador,
            whatsAppClient = fakeClient,
            properties = properties,
            clock = clock,
            secureRandom = SecureRandom()
        )

        val resumo = service.sortearEEnviar(
            nomeEvento = "Natal da Firma",
            valorSugerido = null,
            participantesEntrada = listOf(
                "Ana" to "11999990001",
                "Bruno" to "11999990002",
                "Carla" to "11999990003"
            )
        )

        assertEquals(3, resumo.totalParticipantes)
        assertEquals(2, resumo.enviadosComSucesso)
        assertTrue(resumo.teveFalhaParcial)
        assertEquals(1, resumo.falhas.size)

        val falha = resumo.falhas.first()
        assertEquals("Bruno", falha.nomeParticipante)
        assertEquals("****0002", falha.telefoneMascarado)

        val tokenFallback = falha.linkFallback.substringAfterLast("/")
        assertFalse(falha.linkFallback.contains("?m="))
        val payloadRevelado = criptografiaService.descriptografar(tokenFallback)
        assertEquals("Bruno", payloadRevelado.participante)
        assertTrue(payloadRevelado.amigoSecreto in setOf("Ana", "Carla"))
    }

    @Test
    fun `deve preparar convites criptografados sem disparar WhatsAppClient e sem spoilers`() {
        var chamadasClient = 0
        val fakeClient = WhatsAppClient { _, _ -> chamadasClient++ }

        val service = NotificacaoService(
            sorteioService = sorteioService,
            criptografiaService = criptografiaService,
            telefoneNormalizador = telefoneNormalizador,
            whatsAppClient = fakeClient,
            properties = properties,
            clock = clock,
            secureRandom = SecureRandom()
        )

        val preparado = service.prepararSorteio(
            nomeEvento = "Natal da Família",
            valorSugerido = "R$ 80",
            participantesEntrada = listOf(
                "Ana" to "(11) 99999-0001",
                "Bruno" to null,
                "Carla" to "(11) 99999-0003"
            )
        )

        assertEquals(0, chamadasClient)
        assertEquals("Natal da Família", preparado.nomeEvento)
        assertEquals(3, preparado.convites.size)
        assertEquals(null, preparado.convites.first { it.nomeParticipante == "Bruno" }.telefoneE164)

        val sorteados = preparado.convites.map { convite ->
            val token = convite.linkRevelacao.substringAfterLast("/")
            assertTrue(token.matches(Regex("^3[0-5][0-9A-Za-z]+$")))
            val revelado = criptografiaService.descriptografar(token)
            assertEquals(convite.nomeParticipante, revelado.participante)
            assertFalse(convite.mensagemWhatsApp.contains(revelado.amigoSecreto))
            revelado.amigoSecreto
        }

        assertEquals(setOf("Ana", "Bruno", "Carla"), sorteados.toSet())
    }
}
