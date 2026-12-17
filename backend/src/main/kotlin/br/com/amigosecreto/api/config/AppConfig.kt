package br.com.amigosecreto.api.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.web.client.RestClient
import java.net.http.HttpClient
import java.security.SecureRandom
import java.time.Clock
import java.time.Duration

@Configuration
class AppConfig {

    companion object {
        private val CONNECT_TIMEOUT: Duration = Duration.ofSeconds(5)
        private val READ_TIMEOUT: Duration = Duration.ofSeconds(15)
    }

    @Bean
    fun clock(): Clock = Clock.systemUTC()

    @Bean
    fun secureRandom(): SecureRandom = SecureRandom()

    @Bean
    fun evolutionRestClient(properties: AmigoSecretoProperties): RestClient {
        val evolution = properties.whatsapp.evolution
        val httpClient = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .build()
        val requestFactory = JdkClientHttpRequestFactory(httpClient).apply {
            setReadTimeout(READ_TIMEOUT)
        }

        return RestClient.builder()
            .baseUrl(evolution.baseUrl)
            .requestFactory(requestFactory)
            .defaultHeader("apikey", evolution.apiKey)
            .build()
    }
}
