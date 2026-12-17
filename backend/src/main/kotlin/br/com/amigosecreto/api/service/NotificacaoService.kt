package br.com.amigosecreto.api.service

import br.com.amigosecreto.api.client.WhatsAppClient
import br.com.amigosecreto.api.config.AmigoSecretoProperties
import br.com.amigosecreto.api.model.EstiloMeia
import br.com.amigosecreto.api.model.Participante
import br.com.amigosecreto.api.model.PayloadRevelacao
import br.com.amigosecreto.api.model.ResultadoEnvio
import br.com.amigosecreto.api.model.ResumoEnvio
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.security.SecureRandom
import java.time.Clock
import java.time.temporal.ChronoUnit

/**
 * Orquestra o fluxo completo de sorteio stateless:
 * 1. Normaliza telefones e monta participantes em memória
 * 2. Executa o sorteio (Algoritmo de Sattolo)
 * 3. Criptografa cada resultado em um link stateless (AES-256-GCM)
 * 4. Dispara mensagens via WhatsAppClient com intervalo anti-spam
 * 5. Retorna apenas resumo operacional (sem spoilers) + fallback criptografado para falhas
 */
@Service
class NotificacaoService(
    private val sorteioService: SorteioService,
    private val criptografiaService: CriptografiaService,
    private val telefoneNormalizador: TelefoneNormalizador,
    private val whatsAppClient: WhatsAppClient,
    private val properties: AmigoSecretoProperties,
    private val clock: Clock,
    private val secureRandom: SecureRandom
) {

    private val logger = LoggerFactory.getLogger(javaClass)

    fun sortearEEnviar(
        nomeEvento: String,
        valorSugerido: String?,
        participantesEntrada: List<Pair<String, String>>
    ): ResumoEnvio {
        val participantes = participantesEntrada.map { (nome, telefoneBruto) ->
            Participante(
                nome = nome.trim(),
                telefoneE164 = telefoneNormalizador.normalizar(telefoneBruto)
            )
        }

        val pares = sorteioService.sortear(participantes)
        val expiraEm = clock.instant()
            .plus(properties.reveal.expirationDays, ChronoUnit.DAYS)
            .epochSecond

        val baseUrl = normalizarBaseUrl(properties.reveal.baseUrl)
        var sucessos = 0
        val falhas = mutableListOf<ResultadoEnvio.Falha>()

        logger.info("Iniciando disparo de {} convites de amigo secreto.", pares.size)

        pares.forEachIndexed { index, par ->
            if (index > 0) {
                aguardarIntervaloAntiSpam()
            }

            val payload = PayloadRevelacao(
                participante = par.doador.nome,
                amigoSecreto = par.sorteado.nome,
                nomeEvento = nomeEvento.trim(),
                valorSugerido = valorSugerido?.trim()?.takeIf { it.isNotBlank() },
                expiraEmEpochSeconds = expiraEm
            )

            val estilos = EstiloMeia.entries
            val estiloMeia = estilos[secureRandom.nextInt(estilos.size)]
            val token = criptografiaService.criptografar(payload, estiloMeia)
            val linkRevelacao = "$baseUrl/$token"
            val mensagem = montarMensagem(
                nomeParticipante = par.doador.nome,
                nomeEvento = nomeEvento.trim(),
                valorSugerido = payload.valorSugerido,
                linkRevelacao = linkRevelacao
            )

            val telefoneMascarado = telefoneNormalizador.mascarar(par.doador.telefoneE164)

            try {
                whatsAppClient.enviarMensagem(par.doador.telefoneE164, mensagem)
                sucessos++
            } catch (ex: Exception) {
                logger.warn(
                    "Falha ao enviar convite para destino {}: {}",
                    telefoneMascarado,
                    ex.javaClass.simpleName
                )
                falhas.add(
                    ResultadoEnvio.Falha(
                        nomeParticipante = par.doador.nome,
                        telefoneMascarado = telefoneMascarado,
                        motivo = ex.message ?: "Falha ao enviar mensagem pelo WhatsApp.",
                        linkFallback = linkRevelacao
                    )
                )
            }
        }

        logger.info("Disparo concluído: {} sucesso(s), {} falha(s).", sucessos, falhas.size)

        return ResumoEnvio(
            totalParticipantes = pares.size,
            enviadosComSucesso = sucessos,
            falhas = falhas
        )
    }

    private fun montarMensagem(
        nomeParticipante: String,
        nomeEvento: String,
        valorSugerido: String?,
        linkRevelacao: String
    ): String = buildString {
        appendLine("🎄 Olá, $nomeParticipante!")
        appendLine()
        appendLine("O sorteio do *$nomeEvento* foi realizado! 🎁")
        if (!valorSugerido.isNullOrBlank()) {
            appendLine("💰 Valor sugerido: $valorSugerido")
        }
        appendLine()
        appendLine("Toque no link abaixo para descobrir quem você tirou (olhe ao redor antes de abrir 👀):")
        appendLine()
        append(linkRevelacao)
    }

    private fun normalizarBaseUrl(urlBruta: String): String {
        val limpa = urlBruta.trim().trimEnd('/')
        if (limpa.startsWith("https://", ignoreCase = true) || limpa.startsWith("http://", ignoreCase = true)) {
            return limpa
        }
        val ehLocal = limpa.startsWith("localhost", ignoreCase = true) ||
            limpa.startsWith("127.0.0.1") ||
            limpa.startsWith("192.168.") ||
            limpa.startsWith("10.")
        val protocolo = if (ehLocal) "http://" else "https://"
        return protocolo + limpa
    }

    private fun aguardarIntervaloAntiSpam() {
        val min = properties.whatsapp.delayMinMs
        val max = properties.whatsapp.delayMaxMs
        if (max <= 0L) return

        val intervalo = if (max > min) {
            min + secureRandom.nextLong(max - min + 1)
        } else {
            min
        }

        if (intervalo > 0L) {
            try {
                Thread.sleep(intervalo)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
    }
}
