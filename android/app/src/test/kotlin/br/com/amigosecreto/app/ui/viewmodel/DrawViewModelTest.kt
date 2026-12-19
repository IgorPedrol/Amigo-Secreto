package br.com.amigosecreto.app.ui.viewmodel

import br.com.amigosecreto.app.domain.model.ContactItem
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

        viewModel.onOpenWhatsAppForInvite("5511999990001")
        viewModel.onResumeFromWhatsApp()

        val afterFirstSend = viewModel.uiState.value.preparedDraw!!
        assertEquals(1, afterFirstSend.sentCount)
        assertEquals("Bruno", afterFirstSend.nextUnsent?.participantName)
        assertFalse(afterFirstSend.allSent)
    }

    @Test
    fun `deve permitir editar o nome de um participante selecionado`() = runTest {
        val contato = ContactItem("1", "Amor ❤️", "(11) 99999-0001", "11999990001")
        val viewModel = criarViewModel(contacts = listOf(contato))

        viewModel.toggleContact(contato)
        val participante = viewModel.uiState.value.selectedParticipants.single()

        assertTrue(viewModel.renameParticipant(participante, "Maria"))
        assertEquals("Maria", viewModel.uiState.value.selectedParticipants.single().name)
    }

    @Test
    fun `deve gerenciar exclusoes mutuas e limpar quando participante e removido`() = runTest {
        val viewModel = criarViewModel()

        viewModel.addManualParticipant("Ana", "(11) 99999-0001")
        viewModel.addManualParticipant("Bruno", "(11) 99999-0002")
        viewModel.addManualParticipant("Carla", "(11) 99999-0003")
        viewModel.addManualParticipant("Diego", "(11) 99999-0004")

        viewModel.goToExclusionsStep()
        assertEquals(DrawStep.EXCLUSIONS, viewModel.uiState.value.currentStep)

        val ana = viewModel.uiState.value.selectedParticipants[0]
        val bruno = viewModel.uiState.value.selectedParticipants[1]

        viewModel.addMutualExclusion(ana.stableId, bruno.stableId)
        viewModel.addMutualExclusion(bruno.stableId, ana.stableId) // duplicata na ordem inversa
        assertEquals(1, viewModel.uiState.value.exclusions.size)

        viewModel.backToSetupStep()
        assertEquals(DrawStep.SETUP, viewModel.uiState.value.currentStep)

        viewModel.removeParticipant(ana)
        assertTrue(viewModel.uiState.value.exclusions.isEmpty())
    }

    @Test
    fun `deve aceitar telefones internacionais com DDI via libphonenumber`() = runTest {
        val viewModel = criarViewModel()

        assertTrue(viewModel.addManualParticipant("John", "+1 (415) 555-2671"))
        assertTrue(viewModel.addManualParticipant("Beatriz", "+351 912 345 678"))
        assertEquals(2, viewModel.uiState.value.selectedParticipants.size)
        assertEquals("14155552671", viewModel.uiState.value.selectedParticipants[0].phone)
        assertEquals("351912345678", viewModel.uiState.value.selectedParticipants[1].phone)
    }

    @Test
    fun `deve identificar o DDD mais comum da agenda corretamente`() {
        val state = DrawUiState(
            deviceCountryCode = "BR",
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
        prepareResult: Result<PreparedDraw> = Result.success(PreparedDraw("Natal", emptyList()))
    ): DrawViewModel {
        val fakeContacts = object : ContactsRepository {
            override suspend fun loadPhoneContacts(): List<ContactItem> = contacts
        }
        val fakeDraw = object : DrawRepository {
            override suspend fun prepareDraw(
                apiBaseUrl: String,
                eventName: String,
                suggestedBudget: String?,
                countryCode: String,
                participants: List<Participant>,
                exclusions: List<Pair<Int, Int>>
            ): Result<PreparedDraw> = prepareResult
        }
        return DrawViewModel(fakeContacts, fakeDraw, initialCountryCode = "BR")
    }
}
