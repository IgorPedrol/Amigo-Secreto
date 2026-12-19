package br.com.amigosecreto.api.config

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.validation.annotation.Validated

@Validated
@ConfigurationProperties(prefix = "amigo-secreto")
data class AmigoSecretoProperties(
    val reveal: RevealProperties = RevealProperties(),
    val sorteio: SorteioProperties = SorteioProperties(),
    val whatsapp: WhatsAppProperties = WhatsAppProperties(),
    val cors: CorsProperties = CorsProperties(),
    val security: SecurityProperties = SecurityProperties()
) {
    data class SecurityProperties(
        @field:Min(1024)
        val maxPayloadBytes: Long = 65_536,
        @field:Min(1)
        val rateLimitPrepararPorMinuto: Int = 10,
        @field:Min(1)
        val rateLimitRevelarPorMinuto: Int = 30,
        @field:Min(1)
        val rateLimitPadraoPorMinuto: Int = 20
    )

    data class CorsProperties(
        val allowedOrigins: List<String> = listOf("http://localhost:5173")
    )
    data class RevealProperties(
        @field:NotBlank
        val secretKey: String = "",
        @field:NotBlank
        val baseUrl: String = "http://localhost:8080/r",
        @field:Min(1)
        @field:Max(365)
        val expirationDays: Long = 30
    )

    data class SorteioProperties(
        @field:Min(3)
        val minParticipantes: Int = 3,
        @field:Max(500)
        val maxParticipantes: Int = 100
    )

    data class WhatsAppProperties(
        val provider: String = "console",
        @field:Min(0)
        val delayMinMs: Long = 1500,
        @field:Min(0)
        val delayMaxMs: Long = 3000,
        val evolution: EvolutionProperties = EvolutionProperties()
    )

    data class EvolutionProperties(
        val baseUrl: String = "http://localhost:8081",
        val apiKey: String = "",
        val instance: String = "amigo-secreto"
    )
}
