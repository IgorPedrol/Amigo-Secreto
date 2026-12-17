package br.com.amigosecreto.api.exception

/**
 * Hierarquia selada de exceções de domínio do Amigo Secreto.
 * Permite tratamento exaustivo e mapeamento seguro para HTTP sem vazar dados sensíveis.
 */
sealed class AmigoSecretoException(
    override val message: String,
    cause: Throwable? = null
) : RuntimeException(message, cause)

class ValidacaoException(message: String) : AmigoSecretoException(message)

class TokenInvalidoException(
    message: String = "Este convite de amigo secreto é inválido ou foi adulterado.",
    cause: Throwable? = null
) : AmigoSecretoException(message, cause)

class TokenExpiradoException(
    message: String = "Este convite de amigo secreto expirou."
) : AmigoSecretoException(message)

class EnvioWhatsAppException(
    message: String,
    cause: Throwable? = null
) : AmigoSecretoException(message, cause)
