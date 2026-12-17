package br.com.amigosecreto.api.config

import org.springframework.context.annotation.Configuration
import org.springframework.web.servlet.config.annotation.CorsRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

@Configuration
class CorsConfig(
    private val properties: AmigoSecretoProperties
) : WebMvcConfigurer {

    override fun addCorsMappings(registry: CorsRegistry) {
        registry.addMapping("/api/**")
            .allowedOrigins(*properties.cors.allowedOrigins.toTypedArray())
            .allowedMethods("POST", "OPTIONS")
            .allowedHeaders("Content-Type", "Accept")
            .maxAge(3600)
    }
}
