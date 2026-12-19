package br.com.amigosecreto.api.config

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ProblemDetail
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import tools.jackson.databind.ObjectMapper
import java.time.Clock
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Filtro HTTP de proteção para produção (custo R$ 0, 100% em memória):
 * 1. Bloqueia payloads JSON acima de [AmigoSecretoProperties.SecurityProperties.maxPayloadBytes] (HTTP 413).
 * 2. Aplica Rate Limiting por IP e por rota em janela de 1 minuto (HTTP 429 + Retry-After).
 * 3. Limpa automaticamente entradas expiradas para manter o uso de RAM controlado no Render Free.
 */
@Component
class ApiSecurityFilter(
    private val properties: AmigoSecretoProperties,
    private val clock: Clock,
    private val objectMapper: ObjectMapper
) : OncePerRequestFilter() {

    companion object {
        private const val JANELA_MS = 60_000L
        private const val LIMITE_ENTRADAS_EM_MEMORIA = 5_000
    }

    private data class JanelaContador(
        val inicioMs: Long,
        val contador: AtomicInteger = AtomicInteger(0)
    )

    private val contadores = ConcurrentHashMap<String, JanelaContador>()

    override fun shouldNotFilter(request: HttpServletRequest): Boolean {
        val path = request.requestURI ?: return true
        if (!path.startsWith("/api/")) return true
        // Não bloqueia preflight CORS do navegador
        return request.method.equals("OPTIONS", ignoreCase = true)
    }

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val maxBytes = properties.security.maxPayloadBytes
        if (request.contentLengthLong > maxBytes) {
            escreverErro(
                response = response,
                status = HttpStatus.CONTENT_TOO_LARGE,
                titulo = "Requisição muito grande",
                detalhe = "O tamanho máximo permitido da requisição é de ${maxBytes / 1024} KB."
            )
            return
        }

        val ip = extrairIpCliente(request)
        val rota = request.requestURI
        val limitePorMinuto = resolverLimite(rota)
        val agoraMs = clock.millis()

        limparExpiradosSeNecessario(agoraMs)

        val chave = "$ip:$rota"
        val janela = contadores.compute(chave) { _, atual ->
            if (atual == null || agoraMs - atual.inicioMs >= JANELA_MS) {
                JanelaContador(inicioMs = agoraMs)
            } else {
                atual
            }
        }!!

        val requisicoesNaJanela = janela.contador.incrementAndGet()
        if (requisicoesNaJanela > limitePorMinuto) {
            val segundosRestantes = ((JANELA_MS - (agoraMs - janela.inicioMs)) / 1000L)
                .coerceIn(1L, 60L)
            response.setHeader("Retry-After", segundosRestantes.toString())
            escreverErro(
                response = response,
                status = HttpStatus.TOO_MANY_REQUESTS,
                titulo = "Muitas requisições",
                detalhe = "Limite temporário atingido. Aguarde $segundosRestantes segundo(s) e tente novamente."
            )
            return
        }

        filterChain.doFilter(request, response)
    }

    private fun resolverLimite(rota: String): Int = when {
        rota.startsWith("/api/v1/sorteios/preparar") -> properties.security.rateLimitPrepararPorMinuto
        rota.startsWith("/api/v1/revelar") -> properties.security.rateLimitRevelarPorMinuto
        else -> properties.security.rateLimitPadraoPorMinuto
    }

    private fun extrairIpCliente(request: HttpServletRequest): String {
        val forwarded = request.getHeader("X-Forwarded-For")
            ?.split(",")
            ?.firstOrNull()
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        return forwarded ?: request.remoteAddr ?: "unknown"
    }

    private fun limparExpiradosSeNecessario(agoraMs: Long) {
        if (contadores.size < LIMITE_ENTRADAS_EM_MEMORIA) return
        contadores.entries.removeIf { agoraMs - it.value.inicioMs >= JANELA_MS }
    }

    private fun escreverErro(
        response: HttpServletResponse,
        status: HttpStatus,
        titulo: String,
        detalhe: String
    ) {
        val problem = ProblemDetail.forStatusAndDetail(status, detalhe).apply {
            title = titulo
        }
        response.status = status.value()
        response.contentType = MediaType.APPLICATION_PROBLEM_JSON_VALUE
        response.characterEncoding = Charsets.UTF_8.name()
        objectMapper.writeValue(response.writer, problem)
    }
}
