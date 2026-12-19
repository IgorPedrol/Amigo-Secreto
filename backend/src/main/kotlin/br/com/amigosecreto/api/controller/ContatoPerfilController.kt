package br.com.amigosecreto.api.controller

import br.com.amigosecreto.api.client.WhatsAppClient
import br.com.amigosecreto.api.dto.ContatoPerfilRequest
import br.com.amigosecreto.api.dto.ContatoPerfilResponse
import br.com.amigosecreto.api.service.TelefoneNormalizador
import jakarta.validation.Valid
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/contatos")
@ConditionalOnProperty(
    name = ["amigo-secreto.whatsapp.provider"],
    havingValue = "evolution"
)
class ContatoPerfilController(
    private val telefoneNormalizador: TelefoneNormalizador,
    private val whatsAppClient: WhatsAppClient
) {

    @PostMapping("/perfil")
    fun buscarPerfil(@Valid @RequestBody request: ContatoPerfilRequest): ResponseEntity<ContatoPerfilResponse> {
        val telefoneE164 = telefoneNormalizador.normalizar(request.telefone)
        val nomeWhatsApp = whatsAppClient.buscarNomePerfil(telefoneE164)
        return ResponseEntity.ok(ContatoPerfilResponse(nomeWhatsApp = nomeWhatsApp))
    }
}
