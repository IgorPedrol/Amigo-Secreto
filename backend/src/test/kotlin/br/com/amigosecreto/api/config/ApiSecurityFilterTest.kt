package br.com.amigosecreto.api.config

import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockFilterChain
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import tools.jackson.databind.json.JsonMapper
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ApiSecurityFilterTest {

    private val objectMapper = JsonMapper.builder().findAndAddModules().build()

    private class MutableClock(var currentInstant: Instant) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
        override fun instant(): Instant = currentInstant
    }

    private fun criarFiltro(
        limitePreparar: Int = 2,
        maxBytes: Long = 1024,
        clock: Clock = MutableClock(Instant.parse("2026-12-19T12:00:00Z"))
    ): ApiSecurityFilter {
        val props = AmigoSecretoProperties(
            security = AmigoSecretoProperties.SecurityProperties(
                maxPayloadBytes = maxBytes,
                rateLimitPrepararPorMinuto = limitePreparar,
                rateLimitRevelarPorMinuto = 5
            )
        )
        return ApiSecurityFilter(props, clock, objectMapper)
    }

    @Test
    fun `deve bloquear com 429 apos exceder limite por IP e liberar apos 1 minuto`() {
        val clock = MutableClock(Instant.parse("2026-12-19T12:00:00Z"))
        val filtro = criarFiltro(limitePreparar = 2, clock = clock)

        repeat(2) {
            val req = MockHttpServletRequest("POST", "/api/v1/sorteios/preparar").apply {
                addHeader("X-Forwarded-For", "203.0.113.10")
            }
            val res = MockHttpServletResponse()
            filtro.doFilter(req, res, MockFilterChain())
            assertEquals(200, res.status)
        }

        // 3ª requisição no mesmo minuto deve retornar 429 + Retry-After
        val reqBloqueada = MockHttpServletRequest("POST", "/api/v1/sorteios/preparar").apply {
            addHeader("X-Forwarded-For", "203.0.113.10")
        }
        val resBloqueada = MockHttpServletResponse()
        filtro.doFilter(reqBloqueada, resBloqueada, MockFilterChain())

        assertEquals(429, resBloqueada.status)
        assertNotNull(resBloqueada.getHeader("Retry-After"))
        assertTrue(resBloqueada.contentAsString.contains("Muitas requisições"))

        // Outro IP continua liberado normalmente
        val reqOutroIp = MockHttpServletRequest("POST", "/api/v1/sorteios/preparar").apply {
            addHeader("X-Forwarded-For", "203.0.113.99")
        }
        val resOutroIp = MockHttpServletResponse()
        filtro.doFilter(reqOutroIp, resOutroIp, MockFilterChain())
        assertEquals(200, resOutroIp.status)

        // Após 61 segundos, o IP original volta a ser aceito
        clock.currentInstant = clock.currentInstant.plusSeconds(61)
        val reqLiberada = MockHttpServletRequest("POST", "/api/v1/sorteios/preparar").apply {
            addHeader("X-Forwarded-For", "203.0.113.10")
        }
        val resLiberada = MockHttpServletResponse()
        filtro.doFilter(reqLiberada, resLiberada, MockFilterChain())
        assertEquals(200, resLiberada.status)
    }

    @Test
    fun `deve rejeitar payload acima do limite com 413`() {
        val filtro = criarFiltro(maxBytes = 1024)
        val req = MockHttpServletRequest("POST", "/api/v1/sorteios/preparar").apply {
            setContent(ByteArray(2048))
        }
        val res = MockHttpServletResponse()

        filtro.doFilter(req, res, MockFilterChain())

        assertEquals(413, res.status)
        assertTrue(res.contentAsString.contains("Requisição muito grande"))
    }

    @Test
    fun `nao deve aplicar rate limit em OPTIONS nem em actuator health`() {
        val filtro = criarFiltro(limitePreparar = 1)

        repeat(5) {
            val resOptions = MockHttpServletResponse()
            filtro.doFilter(MockHttpServletRequest("OPTIONS", "/api/v1/revelar"), resOptions, MockFilterChain())
            assertEquals(200, resOptions.status)

            val resHealth = MockHttpServletResponse()
            filtro.doFilter(MockHttpServletRequest("GET", "/actuator/health"), resHealth, MockFilterChain())
            assertEquals(200, resHealth.status)
        }
    }
}
