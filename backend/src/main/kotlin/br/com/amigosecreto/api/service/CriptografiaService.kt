package br.com.amigosecreto.api.service

import br.com.amigosecreto.api.config.AmigoSecretoProperties
import br.com.amigosecreto.api.exception.TokenExpiradoException
import br.com.amigosecreto.api.exception.TokenInvalidoException
import br.com.amigosecreto.api.model.PayloadRevelacao
import org.springframework.stereotype.Service
import tools.jackson.databind.ObjectMapper
import java.security.SecureRandom
import java.time.Clock
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Criptografia autenticada (AEAD) usando AES-256-GCM para gerar tokens stateless.
 *
 * Formato do token: Base64URL_sem_padding(IV_12_bytes || ciphertext || tag_16_bytes).
 * Qualquer alteração em um único bit do token falha na verificação da tag GCM.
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
        private const val TAMANHO_IV_BYTES = 12    // 96 bits (padrão recomendado para GCM)
        private const val TAMANHO_TAG_BITS = 128   // 16 bytes
    }

    private val chaveSecreta: SecretKeySpec = inicializarChave(properties.reveal.secretKey)
    private val encoder = Base64.getUrlEncoder().withoutPadding()
    private val decoder = Base64.getUrlDecoder()

    fun criptografar(payload: PayloadRevelacao): String {
        val jsonBytes = objectMapper.writeValueAsBytes(payload)
        val iv = ByteArray(TAMANHO_IV_BYTES).also(secureRandom::nextBytes)

        val cipher = Cipher.getInstance(TRANSFORMACAO)
        cipher.init(Cipher.ENCRYPT_MODE, chaveSecreta, GCMParameterSpec(TAMANHO_TAG_BITS, iv))
        val textoCifrado = cipher.doFinal(jsonBytes)

        val combinado = ByteArray(iv.size + textoCifrado.size)
        System.arraycopy(iv, 0, combinado, 0, iv.size)
        System.arraycopy(textoCifrado, 0, combinado, iv.size, textoCifrado.size)

        return encoder.encodeToString(combinado)
    }

    fun descriptografar(token: String): PayloadRevelacao {
        if (token.isBlank()) {
            throw TokenInvalidoException()
        }

        val payload = try {
            val combinado = decoder.decode(token.trim())
            if (combinado.size <= TAMANHO_IV_BYTES + (TAMANHO_TAG_BITS / 8)) {
                throw TokenInvalidoException()
            }

            val iv = combinado.copyOfRange(0, TAMANHO_IV_BYTES)
            val textoCifrado = combinado.copyOfRange(TAMANHO_IV_BYTES, combinado.size)

            val cipher = Cipher.getInstance(TRANSFORMACAO)
            cipher.init(Cipher.DECRYPT_MODE, chaveSecreta, GCMParameterSpec(TAMANHO_TAG_BITS, iv))
            val jsonBytes = cipher.doFinal(textoCifrado)

            objectMapper.readValue(jsonBytes, PayloadRevelacao::class.java)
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
