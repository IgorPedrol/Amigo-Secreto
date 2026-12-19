package br.com.amigosecreto.api.controller

import br.com.amigosecreto.api.dto.RevelacaoRequest
import br.com.amigosecreto.api.dto.RevelacaoResponse
import br.com.amigosecreto.api.service.CriptografiaService
import jakarta.validation.Valid
import org.springframework.http.CacheControl
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/revelar")
class RevelacaoController(
    private val criptografiaService: CriptografiaService
) {

    @PostMapping
    fun revelar(@Valid @RequestBody request: RevelacaoRequest): ResponseEntity<RevelacaoResponse> {
        val payload = criptografiaService.descriptografar(request.token)
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(RevelacaoResponse.from(payload))
    }
}
