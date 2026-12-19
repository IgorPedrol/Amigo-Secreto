package br.com.amigosecreto.api.controller

import br.com.amigosecreto.api.dto.SorteioRequest
import br.com.amigosecreto.api.dto.SorteioResponse
import br.com.amigosecreto.api.service.NotificacaoService
import jakarta.validation.Valid
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Endpoint opcional de disparo automático via Evolution API.
 * Fica desativado em produção no Render (WHATSAPP_PROVIDER=console), evitando exposição
 * desnecessária de rotas com intervalo anti-spam (Thread.sleep).
 */
@RestController
@RequestMapping("/api/v1/sorteios")
@ConditionalOnProperty(
    name = ["amigo-secreto.whatsapp.provider"],
    havingValue = "evolution"
)
class SorteioDisparoController(
    private val notificacaoService: NotificacaoService
) {

    @PostMapping
    fun realizarSorteio(@Valid @RequestBody request: SorteioRequest): ResponseEntity<SorteioResponse> {
        val resumo = notificacaoService.sortearEEnviar(
            nomeEvento = request.nomeEvento,
            valorSugerido = request.valorSugerido,
            participantesEntrada = request.participantes.map { it.nome to it.telefone },
            codigoPais = request.codigoPais,
            exclusoesMutuas = request.exclusoes.map { it.participanteA to it.participanteB }
        )

        val status = if (resumo.teveFalhaParcial) HttpStatus.MULTI_STATUS else HttpStatus.OK
        return ResponseEntity.status(status).body(SorteioResponse.from(resumo))
    }
}
