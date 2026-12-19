package br.com.amigosecreto.api.controller

import br.com.amigosecreto.api.dto.SorteioPreparadoResponse
import br.com.amigosecreto.api.dto.SorteioRequest
import br.com.amigosecreto.api.service.NotificacaoService
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/sorteios")
class SorteioController(
    private val notificacaoService: NotificacaoService
) {

    @PostMapping("/preparar")
    fun prepararSorteio(@Valid @RequestBody request: SorteioRequest): ResponseEntity<SorteioPreparadoResponse> {
        val preparado = notificacaoService.prepararSorteio(
            nomeEvento = request.nomeEvento,
            valorSugerido = request.valorSugerido,
            participantesEntrada = request.participantes.map { it.nome to it.telefone },
            codigoPais = request.codigoPais,
            exclusoesMutuas = request.exclusoes.map { it.participanteA to it.participanteB }
        )
        return ResponseEntity.ok(SorteioPreparadoResponse.from(preparado))
    }
}
