package br.com.amigosecreto.app.ui.viewmodel

import br.com.amigosecreto.app.domain.model.ContactItem
import br.com.amigosecreto.app.domain.model.DrawSummary
import br.com.amigosecreto.app.domain.model.Participant
import br.com.amigosecreto.app.domain.model.PreparedDraw
import br.com.amigosecreto.app.domain.model.PreparedInvite
import br.com.amigosecreto.app.domain.repository.ContactsRepository
import br.com.amigosecreto.app.domain.repository.DrawRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DrawViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `deve exigir pelo menos 3 participantes para habilitar o sorteio`() = runTest {
        val viewModel = criarViewModel()

        assertFalse(viewModel.uiState.value.canDispatch)

        assertTrue(viewModel.addManualParticipant("Ana", "(11) 99999-0001"))
        assertTrue(viewModel.addManualParticipant("Bruno", "(11) 99999-0002"))
        assertFalse(viewModel.uiState.value.canDispatch)

        assertTrue(viewModel.addManualParticipant("Carla", "(11) 99999-0003"))
        assertTrue(viewModel.uiState.value.canDispatch)
    }

    @Test
    fun `deve impedir adicao de telefone duplicado`() = runTest {
        val viewModel = criarViewModel()

        assertTrue(viewModel.addManualParticipant("Ana", "(11) 99999-0001"))
        assertFalse(viewModel.addManualParticipant("Outra Ana", "5511999990001"))
        assertEquals(1, viewModel.uiState.value.selectedParticipants.size)
        assertNotNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `deve sanitizar entrada numerica do valor sugerido mantendo ate 2 casas decimais`() = runTest {
        val viewModel = criarViewModel()

        viewModel.onSuggestedBudgetChange("R$ 80.509abc")
        assertEquals("80,50", viewModel.uiState.value.suggestedBudget)

        viewModel.onSuggestedBudgetChange("100")
        assertEquals("100", viewModel.uiState.value.suggestedBudget)
    }

    @Test
    fun `deve permitir adicionar participante manual sem telefone e impedir nome duplicado sem telefone`() = runTest {
        val viewModel = criarViewModel()

        assertTrue(viewModel.addManualParticipant("Amigo do Bruno", ""))
        assertEquals(1, viewModel.uiState.value.selectedParticipants.size)
        assertEquals(null, viewModel.uiState.value.selectedParticipants.first().phone)

        assertFalse(viewModel.addManualParticipant("amigo do bruno", ""))
        assertEquals(1, viewModel.uiState.value.selectedParticipants.size)
    }

    @Test
    fun `deve preparar fila relampago e avancar automaticamente ao voltar do WhatsApp`() = runTest {
        val convites = listOf(
            PreparedInvite("5511999990001", "Ana", "5511999990001", "****0001", "https://app/r/30abc", "Oi Ana"),
            PreparedInvite("manual-1-Bruno", "Bruno", null, null, "https://app/r/31def", "Oi Bruno"),
            PreparedInvite("5511999990003", "Carla", "5511999990003", "****0003", "https://app/r/32ghi", "Oi Carla")
        )
        val viewModel = criarViewModel(
            prepareResult = Result.success(PreparedDraw("Natal da Família", convites))
        )

        viewModel.addManualParticipant("Ana", "11999990001")
        viewModel.addManualParticipant("Bruno", "")
        viewModel.addManualParticipant("Carla", "11999990003")

        viewModel.dispatchDraw()
        advanceUntilIdle()

        val afterPrepare = viewModel.uiState.value
        assertTrue(afterPrepare.selectedParticipants.isEmpty())
        assertEquals("Ana", afterPrepare.preparedDraw?.nextUnsent?.participantName)
        assertEquals(0, afterPrepare.preparedDraw?.sentCount)

        // Simula abrir WhatsApp para Ana e voltar ao app
        viewModel.onOpenWhatsAppForInvite("5511999990001")
        viewModel.onResumeFromWhatsApp()

        val afterFirstSend = viewModel.uiState.value.preparedDraw!!
        assertEquals(1, afterFirstSend.sentCount)
        assertEquals("Bruno", afterFirstSend.nextUnsent?.participantName)
        assertFalse(afterFirstSend.allSent)
    }

    @Test
    fun `deve atualizar nome automaticamente pelo perfil do WhatsApp e permitir edicao manual`() = runTest {
        val contato = ContactItem("1", "Amor ❤️", "(11) 99999-0001", "11999990001")
        val viewModel = criarViewModel(
            contacts = listOf(contato),
            whatsAppNames = mapOf("(11) 99999-0001" to "Maria Silva")
        )

        viewModel.toggleContact(contato)
        advanceUntilIdle()

        val participante = viewModel.uiState.value.selectedParticipants.single()
        assertEquals("Maria Silva", participante.name)

        assertTrue(viewModel.renameParticipant(participante, "Maria"))
        assertEquals("Maria", viewModel.uiState.value.selectedParticipants.single().name)
    }

    @Test
    fun `deve identificar o DDD mais comum da agenda corretamente`() {
        val state = DrawUiState(
            contacts = listOf(
                ContactItem("1", "Ana", "(19) 99999-0001", "19999990001"),
                ContactItem("2", "Bruno", "+55 19 98888-0002", "5519988880002"),
                ContactItem("3", "Carla", "(11) 97777-0003", "11977770003"),
                ContactItem("4", "Sem DDD", "96666-0004", "966660004")
            )
        )

        assertEquals("19", state.mostCommonDdd)
    }

    private fun criarViewModel(
        contacts: List<ContactItem> = emptyList(),
        drawResult: Result<DrawSummary> = Result.success(DrawSummary(0, 0, 0, emptyList())),
        prepareResult: Result<PreparedDraw> = Result.success(PreparedDraw("Natal", emptyList())),
        whatsAppNames: Map<String, String> = emptyMap()
    ): DrawViewModel {
        val fakeContacts = object : ContactsRepository {
            override suspend fun loadPhoneContacts(): List<ContactItem> = contacts
        }
        val fakeDraw = object : DrawRepository {
            override suspend fun prepareDraw(
                apiBaseUrl: String,
                eventName: String,
                suggestedBudget: String?,
                participants: List<Participant>
            ): Result<PreparedDraw> = prepareResult

            override suspend fun dispatchDraw(
                apiBaseUrl: String,
                eventName: String,
                suggestedBudget: String?,
                participants: List<Participant>
            ): Result<DrawSummary> = drawResult

            override suspend fun fetchWhatsAppProfileName(apiBaseUrl: String, phone: String): String? =
                whatsAppNames[phone]
        }
        return DrawViewModel(fakeContacts, fakeDraw)
    }
}
