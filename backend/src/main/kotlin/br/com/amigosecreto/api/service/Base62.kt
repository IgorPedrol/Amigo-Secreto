package br.com.amigosecreto.api.service

import java.math.BigInteger

/**
 * Codificação Base62 estritamente alfanumérica (0-9, A-Z, a-z).
 * Evita '_' e '-' do Base64URL, prevenindo que o parser de Markdown do WhatsApp (especialmente iOS)
 * interprete '_' como itálico e quebre o link clicável.
 */
object Base62 {

    private const val ALFABETO = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
    private val BASE = BigInteger.valueOf(62)

    fun encode(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""

        var numero = BigInteger(1, bytes)
        val sb = StringBuilder()

        while (numero > BigInteger.ZERO) {
            val (quociente, resto) = numero.divideAndRemainder(BASE)
            sb.append(ALFABETO[resto.toInt()])
            numero = quociente
        }

        // Preserva bytes 0x00 à esquerda
        for (b in bytes) {
            if (b.toInt() == 0) {
                sb.append(ALFABETO[0])
            } else {
                break
            }
        }

        return sb.reverse().toString()
    }

    fun decode(texto: String): ByteArray {
        require(texto.isNotEmpty()) { "Token Base62 vazio." }

        var numero = BigInteger.ZERO
        for (ch in texto) {
            val indice = ALFABETO.indexOf(ch)
            require(indice >= 0) { "Caractere inválido em Base62: '$ch'" }
            numero = numero.multiply(BASE).add(BigInteger.valueOf(indice.toLong()))
        }

        val zerosEsquerda = texto.takeWhile { it == ALFABETO[0] }.length
        val bruto = if (numero == BigInteger.ZERO) ByteArray(0) else numero.toByteArray()
        val semSinal = if (bruto.isNotEmpty() && bruto[0].toInt() == 0) {
            bruto.copyOfRange(1, bruto.size)
        } else {
            bruto
        }

        return ByteArray(zerosEsquerda) + semSinal
    }
}
