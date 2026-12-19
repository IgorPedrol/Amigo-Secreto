package br.com.amigosecreto.api.service

import br.com.amigosecreto.api.client.WhatsAppClient
import br.com.amigosecreto.api.config.AmigoSecretoProperties
import br.com.amigosecreto.api.model.ConvitePreparado
import br.com.amigosecreto.api.model.EstiloMeia
import br.com.amigosecreto.api.model.Participante
import br.com.amigosecreto.api.model.PayloadRevelacao
import br.com.amigosecreto.api.model.ResultadoEnvio
import br.com.amigosecreto.api.model.ResumoEnvio
import br.com.amigosecreto.api.model.SorteioPreparado
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.security.SecureRandom
import java.time.Clock
import java.time.temporal.ChronoUnit

/**
 * Orquestra o fluxo completo de sorteio stateless:
 * - [prepararSorteio]: gera os convites criptografados Base62 v3 em RAM sem enviar,
 *   permitindo envio instantâneo via Fila Relâmpago pelo WhatsApp do organizador (Play Store).
 * - [sortearEEnviar]: gera os convites e dispara via [WhatsAppClient] com intervalo anti-spam.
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

    fun prepararSorteio(
        nomeEvento: String,
        valorSugerido: String?,
        participantesEntrada: List<Pair<String, String?>>,
        codigoPais: String? = null,
        exclusoesMutuas: List<Pair<Int, Int>> = emptyList()
    ): SorteioPreparado {
        val convites = gerarConvites(nomeEvento, valorSugerido, participantesEntrada, codigoPais, exclusoesMutuas)
        logger.info("Sorteio preparado em memória para {} participante(s).", convites.size)
        return SorteioPreparado(
            nomeEvento = nomeEvento.trim(),
            convites = convites
        )
    }

    fun sortearEEnviar(
        nomeEvento: String,
        valorSugerido: String?,
        participantesEntrada: List<Pair<String, String?>>,
        codigoPais: String? = null,
        exclusoesMutuas: List<Pair<Int, Int>> = emptyList()
    ): ResumoEnvio {
        val convites = gerarConvites(nomeEvento, valorSugerido, participantesEntrada, codigoPais, exclusoesMutuas)
        var sucessos = 0
        val falhas = mutableListOf<ResultadoEnvio.Falha>()

        logger.info("Iniciando disparo de {} convites de amigo secreto.", convites.size)

        convites.forEachIndexed { index, convite ->
            val telefone = convite.telefoneE164
            if (telefone == null) {
                falhas.add(
                    ResultadoEnvio.Falha(
                        nomeParticipante = convite.nomeParticipante,
                        telefoneMascarado = "sem número",
                        motivo = "Participante sem telefone informado — envie o link manualmente.",
                        linkFallback = convite.linkRevelacao
                    )
                )
                return@forEachIndexed
            }

            if (index > 0) {
                aguardarIntervaloAntiSpam()
            }

            try {
                whatsAppClient.enviarMensagem(telefone, convite.mensagemWhatsApp)
                sucessos++
            } catch (ex: Exception) {
                logger.warn(
                    "Falha ao enviar convite para destino {}: {}",
                    convite.telefoneMascarado ?: "sem-numero",
                    ex.javaClass.simpleName
                )
                falhas.add(
                    ResultadoEnvio.Falha(
                        nomeParticipante = convite.nomeParticipante,
                        telefoneMascarado = convite.telefoneMascarado ?: "sem número",
                        motivo = ex.message ?: "Falha ao enviar mensagem pelo WhatsApp.",
                        linkFallback = convite.linkRevelacao
                    )
                )
            }
        }

        logger.info("Disparo concluído: {} sucesso(s), {} falha(s).", sucessos, falhas.size)

        return ResumoEnvio(
            totalParticipantes = convites.size,
            enviadosComSucesso = sucessos,
            falhas = falhas
        )
    }

    private fun gerarConvites(
        nomeEvento: String,
        valorSugerido: String?,
        participantesEntrada: List<Pair<String, String?>>,
        codigoPais: String?,
        exclusoesMutuas: List<Pair<Int, Int>>
    ): List<ConvitePreparado> {
        val participantes = participantesEntrada.map { (nome, telefoneBruto) ->
            val telefoneNormalizado = telefoneBruto
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?.let { telefoneNormalizador.normalizar(it, codigoPais) }

            Participante(
                nome = nome.trim(),
                telefoneE164 = telefoneNormalizado
            )
        }

        val pares = sorteioService.sortear(participantes, exclusoesMutuas)
        val expiraEm = clock.instant()
            .plus(properties.reveal.expirationDays, ChronoUnit.DAYS)
            .epochSecond

        val baseUrl = normalizarBaseUrl(properties.reveal.baseUrl)
        val eventoLimpo = nomeEvento.trim()
        val valorLimpo = valorSugerido?.trim()?.takeIf { it.isNotBlank() }
        val estilos = EstiloMeia.entries

        return pares.map { par ->
            val payload = PayloadRevelacao(
                participante = par.doador.nome,
                amigoSecreto = par.sorteado.nome,
                nomeEvento = eventoLimpo,
                valorSugerido = valorLimpo,
                expiraEmEpochSeconds = expiraEm
            )

            val estiloMeia = estilos[secureRandom.nextInt(estilos.size)]
            val token = criptografiaService.criptografar(payload, estiloMeia)
            val linkRevelacao = "$baseUrl/$token"
            val mensagem = montarMensagem(
                nomeParticipante = par.doador.nome,
                nomeEvento = eventoLimpo,
                valorSugerido = valorLimpo,
                linkRevelacao = linkRevelacao
            )

            ConvitePreparado(
                nomeParticipante = par.doador.nome,
                telefoneE164 = par.doador.telefoneE164,
                telefoneMascarado = par.doador.telefoneE164?.let { telefoneNormalizador.mascarar(it) },
                linkRevelacao = linkRevelacao,
                mensagemWhatsApp = mensagem
            )
        }
    }

    private fun montarMensagem(
        nomeParticipante: String,
        nomeEvento: String,
        valorSugerido: String?,
        linkRevelacao: String
    ): String = buildString {
        appendLine("🎄 Olá, $nomeParticipante!")
        appendLine()
        appendLine("O sorteio do *$nomeEvento* foi realizado no *NoPeek - Secret Santa*! 🎁")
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
