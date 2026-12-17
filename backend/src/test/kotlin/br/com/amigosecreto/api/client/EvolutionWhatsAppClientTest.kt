package br.com.amigosecreto.api.client

import br.com.amigosecreto.api.config.AmigoSecretoProperties
import br.com.amigosecreto.api.exception.EnvioWhatsAppException
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.content
import org.springframework.test.web.client.match.MockRestRequestMatchers.header
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient

class EvolutionWhatsAppClientTest {

    private val properties = AmigoSecretoProperties(
        whatsapp = AmigoSecretoProperties.WhatsAppProperties(
            provider = "evolution",
            evolution = AmigoSecretoProperties.EvolutionProperties(
                baseUrl = "http://localhost:8081",
                apiKey = "chave-teste-evolution",
                instance = "amigo-secreto"
            )
        )
    )

    private fun criarClientComMock(): Pair<EvolutionWhatsAppClient, MockRestServiceServer> {
        val builder = RestClient.builder()
            .baseUrl(properties.whatsapp.evolution.baseUrl)
            .defaultHeader("apikey", properties.whatsapp.evolution.apiKey)

        val mockServer = MockRestServiceServer.bindTo(builder).build()
        val client = EvolutionWhatsAppClient(builder.build(), properties)
        return client to mockServer
    }

    @Test
    fun `deve enviar requisicao corretamente para o endpoint sendText da Evolution API`() {
        val (client, mockServer) = criarClientComMock()

        mockServer.expect(requestTo("http://localhost:8081/message/sendText/amigo-secreto"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("apikey", "chave-teste-evolution"))
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(content().json("""{"number":"5511999990001","text":"Olá, Ana!"}"""))
            .andRespond(withSuccess("""{"key":{"id":"msg-1"}}""", MediaType.APPLICATION_JSON))

        client.enviarMensagem("5511999990001", "Olá, Ana!")

        mockServer.verify()
    }

    @Test
    fun `deve encapsular erro HTTP da Evolution API em EnvioWhatsAppException`() {
        val (client, mockServer) = criarClientComMock()

        mockServer.expect(requestTo("http://localhost:8081/message/sendText/amigo-secreto"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withBadRequest())

        assertThrows<EnvioWhatsAppException> {
            client.enviarMensagem("5511999990001", "Olá, Ana!")
        }

        mockServer.verify()
    }

    @Test
    fun `deve retornar nome do perfil do WhatsApp quando valido`() {
        val (client, mockServer) = criarClientComMock()

        mockServer.expect(requestTo("http://localhost:8081/chat/fetchProfile/amigo-secreto"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("apikey", "chave-teste-evolution"))
            .andExpect(content().json("""{"number":"5511999990001"}"""))
            .andRespond(withSuccess("""{"wuid":"5511999990001@s.whatsapp.net","name":"Maria Silva"}""", MediaType.APPLICATION_JSON))

        val nome = client.buscarNomePerfil("5511999990001")

        assertEquals("Maria Silva", nome)
        mockServer.verify()
    }

    @Test
    fun `deve retornar null quando perfil contem apenas simbolos ou falha na consulta`() {
        val (client, mockServer) = criarClientComMock()

        mockServer.expect(requestTo("http://localhost:8081/chat/fetchProfile/amigo-secreto"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess("""{"name":"🔥"}""", MediaType.APPLICATION_JSON))

        assertNull(client.buscarNomePerfil("5511999990001"))
        mockServer.verify()
    }
}
