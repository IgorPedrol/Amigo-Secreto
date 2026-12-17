package br.com.amigosecreto.api.service

import br.com.amigosecreto.api.config.AmigoSecretoProperties
import br.com.amigosecreto.api.exception.TokenExpiradoException
import br.com.amigosecreto.api.exception.TokenInvalidoException
import br.com.amigosecreto.api.model.EstiloMeia
import br.com.amigosecreto.api.model.PayloadRevelacao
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
 * Formato v2 (binário compacto):
 *   Base64URL_sem_padding( [1 byte header: 0x20 | estiloMeia] || [12 bytes IV] || [ciphertext + 16 bytes tag GCM] )
 *
 * O byte de cabeçalho (que inclui o estilo visual da meia) é autenticado como AAD (Additional Authenticated Data),
 * eliminando o parâmetro `?m=...` da URL e reduzindo o tamanho do link em ~45% sem perder segurança.
 * Mantém compatibilidade de leitura com tokens legados (v1 JSON).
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
    }

    private val chaveSecreta: SecretKeySpec = inicializarChave(properties.reveal.secretKey)
    private val encoder = Base64.getUrlEncoder().withoutPadding()
    private val decoder = Base64.getUrlDecoder()

    fun criptografar(
        payload: PayloadRevelacao,
        estiloMeia: EstiloMeia = EstiloMeia.CLASSIC_RED
    ): String {
        val headerByte = (VERSAO_V2_PREFIX or (estiloMeia.ordinal and 0x0F)).toByte()
        val plaintext = serializarBinarioV2(payload)
        val iv = ByteArray(TAMANHO_IV_BYTES).also(secureRandom::nextBytes)

        val cipher = Cipher.getInstance(TRANSFORMACAO)
        cipher.init(Cipher.ENCRYPT_MODE, chaveSecreta, GCMParameterSpec(TAMANHO_TAG_BITS, iv))
        cipher.updateAAD(byteArrayOf(headerByte))
        val textoCifrado = cipher.doFinal(plaintext)

        val combinado = ByteArray(1 + iv.size + textoCifrado.size)
        combinado[0] = headerByte
        System.arraycopy(iv, 0, combinado, 1, iv.size)
        System.arraycopy(textoCifrado, 0, combinado, 1 + iv.size, textoCifrado.size)

        return encoder.encodeToString(combinado)
    }

    fun descriptografar(token: String): PayloadRevelacao {
        if (token.isBlank()) {
            throw TokenInvalidoException()
        }

        val payload = try {
            val combinado = decoder.decode(token.trim())
            if (combinado.size <= TAMANHO_IV_BYTES + TAMANHO_TAG_BYTES) {
                throw TokenInvalidoException()
            }

            val primeiroByte = combinado[0].toInt() and 0xFF
            if ((primeiroByte and VERSAO_V2_MASK) == VERSAO_V2_PREFIX) {
                descriptografarV2(combinado)
            } else {
                descriptografarLegadoJson(combinado)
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

    private fun descriptografarV2(combinado: ByteArray): PayloadRevelacao {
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

        return desserializarBinarioV2(plaintext)
    }

    private fun descriptografarLegadoJson(combinado: ByteArray): PayloadRevelacao {
        val iv = combinado.copyOfRange(0, TAMANHO_IV_BYTES)
        val textoCifrado = combinado.copyOfRange(TAMANHO_IV_BYTES, combinado.size)

        val cipher = Cipher.getInstance(TRANSFORMACAO)
        cipher.init(Cipher.DECRYPT_MODE, chaveSecreta, GCMParameterSpec(TAMANHO_TAG_BITS, iv))
        val jsonBytes = cipher.doFinal(textoCifrado)

        return objectMapper.readValue(jsonBytes, PayloadRevelacao::class.java)
    }

    private fun serializarBinarioV2(payload: PayloadRevelacao): ByteArray {
        val buffer = ByteArrayOutputStream()
        DataOutputStream(buffer).use { out ->
            // Armazena expiração como dias desde epoch em 2 bytes (suporta até o ano 2149)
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

    private fun desserializarBinarioV2(bytes: ByteArray): PayloadRevelacao {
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
        val bytes = try {
            Base64.getDecoder().decode(chaveBase64.trim())
        } catch (ex: IllegalArgumentException) {
            throw IllegalStateException("REVEAL_SECRET_KEY deve estar codificada em Base64 válido.", ex)
        }

        require(bytes.size == TAMANHO_CHAVE_BYTES) {
            "REVEAL_SECRET_KEY deve decodificar para exatamente 32 bytes (AES-256). Tamanho atual: ${bytes.size}."
        }

        return SecretKeySpec(bytes, ALGORITMO)
    }
}
