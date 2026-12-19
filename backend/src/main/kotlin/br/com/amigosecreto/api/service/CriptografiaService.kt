package br.com.amigosecreto.api.service

import br.com.amigosecreto.api.config.AmigoSecretoProperties
import br.com.amigosecreto.api.exception.TokenExpiradoException
import br.com.amigosecreto.api.exception.TokenInvalidoException
import br.com.amigosecreto.api.model.EstiloMeia
import br.com.amigosecreto.api.model.PayloadRevelacao
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import tools.jackson.databind.ObjectMapper
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.security.SecureRandom
import java.time.Clock
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Criptografia autenticada (AEAD) usando AES-256-GCM para gerar tokens stateless compactos.
 *
 * Formato v3 (Base62 alfanumérico — 100% compatível com links no WhatsApp iOS e Android):
 *   "3" + <digitoEstiloMeia 0..5> + Base62( [12 bytes IV] || [ciphertext binário + 16 bytes tag GCM] )
 *
 * O prefixo de 2 caracteres ("30".."35") é autenticado como AAD (Additional Authenticated Data),
 * impedindo adulteração do estilo da meia e eliminando '_' e '-' que quebravam links no WhatsApp iOS.
 * Mantém compatibilidade de leitura com tokens legados v2 (binário Base64URL) e v1 (JSON Base64URL).
 */
@Service
class CriptografiaService(
    properties: AmigoSecretoProperties,
    private val objectMapper: ObjectMapper,
    private val clock: Clock,
    private val secureRandom: SecureRandom
) {

    companion object {
        private const val ALGORITMO = "AES"
        private const val TRANSFORMACAO = "AES/GCM/NoPadding"
        private const val TAMANHO_CHAVE_BYTES = 32 // 256 bits
        private const val TAMANHO_IV_BYTES = 12    // 96 bits
        private const val TAMANHO_TAG_BITS = 128   // 16 bytes
        private const val TAMANHO_TAG_BYTES = TAMANHO_TAG_BITS / 8
        private const val VERSAO_V2_MASK = 0xF0
        private const val VERSAO_V2_PREFIX = 0x20
        private const val SEGUNDOS_POR_DIA = 86_400L
        private const val CHAVE_DEV_PADRAO = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="
        private val PADRAO_V3_BASE62 = Regex("^3[0-5][0-9A-Za-z]+$")
    }

    private val logger = LoggerFactory.getLogger(javaClass)
    private val chaveSecreta: SecretKeySpec = inicializarChave(properties.reveal.secretKey)
    private val base64Decoder = Base64.getUrlDecoder()

    fun criptografar(
        payload: PayloadRevelacao,
        estiloMeia: EstiloMeia = EstiloMeia.CLASSIC_RED
    ): String {
        val prefixo = "3${estiloMeia.ordinal}"
        val plaintext = serializarBinario(payload)
        val iv = ByteArray(TAMANHO_IV_BYTES).also(secureRandom::nextBytes)

        val cipher = Cipher.getInstance(TRANSFORMACAO)
        cipher.init(Cipher.ENCRYPT_MODE, chaveSecreta, GCMParameterSpec(TAMANHO_TAG_BITS, iv))
        cipher.updateAAD(prefixo.toByteArray(Charsets.US_ASCII))
        val textoCifrado = cipher.doFinal(plaintext)

        val combinado = ByteArray(iv.size + textoCifrado.size)
        System.arraycopy(iv, 0, combinado, 0, iv.size)
        System.arraycopy(textoCifrado, 0, combinado, iv.size, textoCifrado.size)

        return prefixo + Base62.encode(combinado)
    }

    fun descriptografar(token: String): PayloadRevelacao {
        val limpo = token.trim()
        if (limpo.isBlank()) {
            throw TokenInvalidoException()
        }

        val payload = try {
            if (PADRAO_V3_BASE62.matches(limpo)) {
                runCatching { descriptografarV3Base62(limpo) }
                    .getOrElse { descriptografarLegadoBase64(limpo) }
            } else {
                descriptografarLegadoBase64(limpo)
            }
        } catch (ex: TokenInvalidoException) {
            throw ex
        } catch (ex: Exception) {
            throw TokenInvalidoException(cause = ex)
        }

        if (clock.instant().epochSecond > payload.expiraEmEpochSeconds) {
            throw TokenExpiradoException()
        }

        return payload
    }

    private fun descriptografarV3Base62(token: String): PayloadRevelacao {
        val prefixo = token.substring(0, 2)
        val combinado = Base62.decode(token.substring(2))
        if (combinado.size <= TAMANHO_IV_BYTES + TAMANHO_TAG_BYTES) {
            throw TokenInvalidoException()
        }

        val iv = combinado.copyOfRange(0, TAMANHO_IV_BYTES)
        val textoCifrado = combinado.copyOfRange(TAMANHO_IV_BYTES, combinado.size)

        val cipher = Cipher.getInstance(TRANSFORMACAO)
        cipher.init(Cipher.DECRYPT_MODE, chaveSecreta, GCMParameterSpec(TAMANHO_TAG_BITS, iv))
        cipher.updateAAD(prefixo.toByteArray(Charsets.US_ASCII))
        val plaintext = cipher.doFinal(textoCifrado)

        return desserializarBinario(plaintext)
    }

    private fun descriptografarLegadoBase64(token: String): PayloadRevelacao {
        val combinado = base64Decoder.decode(token)
        if (combinado.size <= TAMANHO_IV_BYTES + TAMANHO_TAG_BYTES) {
            throw TokenInvalidoException()
        }

        val primeiroByte = combinado[0].toInt() and 0xFF
        return if ((primeiroByte and VERSAO_V2_MASK) == VERSAO_V2_PREFIX) {
            descriptografarV2Base64(combinado)
        } else {
            descriptografarV1Json(combinado)
        }
    }

    private fun descriptografarV2Base64(combinado: ByteArray): PayloadRevelacao {
        if (combinado.size <= 1 + TAMANHO_IV_BYTES + TAMANHO_TAG_BYTES) {
            throw TokenInvalidoException()
        }

        val headerByte = combinado[0]
        val iv = combinado.copyOfRange(1, 1 + TAMANHO_IV_BYTES)
        val textoCifrado = combinado.copyOfRange(1 + TAMANHO_IV_BYTES, combinado.size)

        val cipher = Cipher.getInstance(TRANSFORMACAO)
        cipher.init(Cipher.DECRYPT_MODE, chaveSecreta, GCMParameterSpec(TAMANHO_TAG_BITS, iv))
        cipher.updateAAD(byteArrayOf(headerByte))
        val plaintext = cipher.doFinal(textoCifrado)

        return desserializarBinario(plaintext)
    }

    private fun descriptografarV1Json(combinado: ByteArray): PayloadRevelacao {
        val iv = combinado.copyOfRange(0, TAMANHO_IV_BYTES)
        val textoCifrado = combinado.copyOfRange(TAMANHO_IV_BYTES, combinado.size)

        val cipher = Cipher.getInstance(TRANSFORMACAO)
        cipher.init(Cipher.DECRYPT_MODE, chaveSecreta, GCMParameterSpec(TAMANHO_TAG_BITS, iv))
        val jsonBytes = cipher.doFinal(textoCifrado)

        return objectMapper.readValue(jsonBytes, PayloadRevelacao::class.java)
    }

    private fun serializarBinario(payload: PayloadRevelacao): ByteArray {
        val buffer = ByteArrayOutputStream()
        DataOutputStream(buffer).use { out ->
            val expiraEmDias = ((payload.expiraEmEpochSeconds + SEGUNDOS_POR_DIA - 1) / SEGUNDOS_POR_DIA)
                .coerceIn(0L, 65_535L)
                .toInt()
            out.writeShort(expiraEmDias)
            writeCompactUtf8(out, payload.participante)
            writeCompactUtf8(out, payload.amigoSecreto)
            writeCompactUtf8(out, payload.nomeEvento)
            writeCompactUtf8(out, payload.valorSugerido.orEmpty())
        }
        return buffer.toByteArray()
    }

    private fun desserializarBinario(bytes: ByteArray): PayloadRevelacao {
        DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            val expiraEmDias = input.readUnsignedShort().toLong()
            val participante = readCompactUtf8(input)
            val amigoSecreto = readCompactUtf8(input)
            val nomeEvento = readCompactUtf8(input)
            val valorSugerido = readCompactUtf8(input).takeIf { it.isNotBlank() }

            return PayloadRevelacao(
                participante = participante,
                amigoSecreto = amigoSecreto,
                nomeEvento = nomeEvento,
                valorSugerido = valorSugerido,
                expiraEmEpochSeconds = expiraEmDias * SEGUNDOS_POR_DIA
            )
        }
    }

    private fun writeCompactUtf8(out: DataOutputStream, text: String) {
        val utf8 = text.toByteArray(Charsets.UTF_8)
        require(utf8.size <= 255) { "Campo excede o limite de 255 bytes no token compacto." }
        out.writeByte(utf8.size)
        out.write(utf8)
    }

    private fun readCompactUtf8(input: DataInputStream): String {
        val length = input.readUnsignedByte()
        val utf8 = ByteArray(length)
        input.readFully(utf8)
        return String(utf8, Charsets.UTF_8)
    }

    private fun inicializarChave(chaveBase64: String): SecretKeySpec {
        val limpa = chaveBase64.trim()
        if (limpa == CHAVE_DEV_PADRAO) {
            logger.warn("REVEAL_SECRET_KEY está usando a chave padrão de desenvolvimento. Defina uma chave exclusiva em produção.")
        }

        val bytes = try {
            Base64.getDecoder().decode(limpa)
        } catch (ex: IllegalArgumentException) {
            throw IllegalStateException("REVEAL_SECRET_KEY deve estar codificada em Base64 válido.", ex)
        }

        require(bytes.size == TAMANHO_CHAVE_BYTES) {
            "REVEAL_SECRET_KEY deve decodificar para exatamente 32 bytes (AES-256). Tamanho atual: ${bytes.size}."
        }

        return SecretKeySpec(bytes, ALGORITMO)
    }
}
