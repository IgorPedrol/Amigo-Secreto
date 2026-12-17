package br.com.amigosecreto.api.exception

import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/**
 * Tratamento global de exceções no padrão RFC 7807 (ProblemDetail).
 * Garante que nenhum dado pessoal (nomes/telefones) ou stack trace seja vazado na resposta HTTP.
 */
@RestControllerAdvice
class GlobalExceptionHandler {

    private val logger = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(ValidacaoException::class)
    fun handleValidacao(ex: ValidacaoException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, ex.message).apply {
            title = "Erro de validação do sorteio"
        }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleBeanValidation(ex: MethodArgumentNotValidException): ProblemDetail {
        val erros = ex.bindingResult.fieldErrors
            .map { "${it.field}: ${it.defaultMessage ?: "valor inválido"}" }
            .distinct()

        return ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            "Os dados enviados na requisição são inválidos."
        ).apply {
            title = "Requisição inválida"
            setProperty("erros", erros)
        }
    }

    @ExceptionHandler(TokenInvalidoException::class)
    fun handleTokenInvalido(ex: TokenInvalidoException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.message).apply {
            title = "Convite inválido"
        }

    @ExceptionHandler(TokenExpiradoException::class)
    fun handleTokenExpirado(ex: TokenExpiradoException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.GONE, ex.message).apply {
            title = "Convite expirado"
        }

    @ExceptionHandler(EnvioWhatsAppException::class)
    fun handleEnvioWhatsApp(ex: EnvioWhatsAppException): ProblemDetail {
        logger.error("Falha na comunicação com o provedor de WhatsApp: {}", ex.message)
        return ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_GATEWAY,
            "Não foi possível enviar as mensagens pelo WhatsApp no momento."
        ).apply {
            title = "Falha no envio via WhatsApp"
        }
    }

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(ex: Exception): ProblemDetail {
        logger.error("Erro inesperado ao processar requisição: {}", ex.javaClass.simpleName)
        return ProblemDetail.forStatusAndDetail(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Ocorreu um erro interno inesperado. Tente novamente."
        ).apply {
            title = "Erro interno"
        }
    }
}
