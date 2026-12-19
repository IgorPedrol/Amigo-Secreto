package br.com.amigosecreto.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import br.com.amigosecreto.app.domain.model.ContactItem
import br.com.amigosecreto.app.domain.model.Participant
import br.com.amigosecreto.app.domain.repository.ContactsRepository
import br.com.amigosecreto.app.domain.repository.DrawRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DrawViewModel(
    private val contactsRepository: ContactsRepository,
    private val drawRepository: DrawRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DrawUiState())
    val uiState: StateFlow<DrawUiState> = _uiState.asStateFlow()

    companion object {
        private val NON_DIGITS = Regex("\\D")

        fun provideFactory(
            contactsRepository: ContactsRepository,
            drawRepository: DrawRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DrawViewModel(contactsRepository, drawRepository) as T
            }
        }
    }

    fun onEventNameChange(value: String) {
        _uiState.update { it.copy(eventName = value, errorMessage = null) }
    }

    fun onSuggestedBudgetChange(value: String) {
        val sanitized = sanitizeCurrencyInput(value)
        _uiState.update { it.copy(suggestedBudget = sanitized) }
    }

    private fun sanitizeCurrencyInput(raw: String): String {
        val filtered = buildString {
            var hasDecimalSeparator = false
            var decimalDigits = 0
            for (ch in raw) {
                when {
                    ch.isDigit() -> {
                        if (hasDecimalSeparator) {
                            if (decimalDigits < 2) {
                                append(ch)
                                decimalDigits++
                            }
                        } else {
                            append(ch)
                        }
                    }
                    (ch == ',' || ch == '.') && !hasDecimalSeparator && isNotEmpty() -> {
                        append(',')
                        hasDecimalSeparator = true
                    }
                }
            }
        }
        return filtered.take(10)
    }

    fun onSearchQueryChange(value: String) {
        _uiState.update { it.copy(searchQuery = value) }
    }

    fun onContactsPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasContactsPermission = granted) }
        if (granted) {
            loadContacts()
        }
    }

    fun loadContacts() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingContacts = true, errorMessage = null) }
            runCatching { contactsRepository.loadPhoneContacts() }
                .onSuccess { list ->
                    _uiState.update {
                        it.copy(
                            contacts = list,
                            isLoadingContacts = false,
                            hasContactsPermission = true
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isLoadingContacts = false,
                            errorMessage = "Não foi possível ler os contatos da agenda."
                        )
                    }
                }
        }
    }

    fun toggleContact(contact: ContactItem) {
        var addedPhone: String? = null

        _uiState.update { current ->
            val key = contact.normalizedDigits.takeLast(10)
            val exists = current.selectedParticipants.any {
                it.phone?.replace(NON_DIGITS, "")?.takeLast(10) == key
            }

            val updated = if (exists) {
                current.selectedParticipants.filterNot {
                    it.phone?.replace(NON_DIGITS, "")?.takeLast(10) == key
                }
            } else {
                addedPhone = contact.phoneDisplay
                current.selectedParticipants + Participant(
                    name = contact.name,
                    phone = contact.phoneDisplay
                )
            }

            current.copy(selectedParticipants = updated, errorMessage = null)
        }

        addedPhone?.let { phone ->
            resolveWhatsAppNameAsync(phone)
        }
    }

    fun renameParticipant(participant: Participant, newName: String): Boolean {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(errorMessage = "O nome do participante não pode ficar vazio.") }
            return false
        }

        val targetKey = participant.phone?.replace(NON_DIGITS, "")?.takeLast(10)
        _uiState.update { current ->
            current.copy(
                selectedParticipants = current.selectedParticipants.map { item ->
                    val matches = if (targetKey != null) {
                        item.phone?.replace(NON_DIGITS, "")?.takeLast(10) == targetKey
                    } else {
                        item.phone == null && item.name == participant.name
                    }
                    if (matches) {
                        item.copy(name = trimmed, isEditedManually = true)
                    } else {
                        item
                    }
                },
                errorMessage = null
            )
        }
        return true
    }

    private fun resolveWhatsAppNameAsync(phone: String) {
        val baseUrl = _uiState.value.apiBaseUrl
        val targetKey = phone.replace(NON_DIGITS, "").takeLast(10)

        viewModelScope.launch {
            val whatsAppName = drawRepository.fetchWhatsAppProfileName(baseUrl, phone) ?: return@launch

            _uiState.update { current ->
                current.copy(
                    selectedParticipants = current.selectedParticipants.map { item ->
                        val samePhone = item.phone?.replace(NON_DIGITS, "")?.takeLast(10) == targetKey
                        if (samePhone && !item.isEditedManually) {
                            item.copy(name = whatsAppName)
                        } else {
                            item
                        }
                    }
                )
            }
        }
    }

    fun addManualParticipant(name: String, phone: String): Boolean {
        val trimmedName = name.trim()
        val trimmedPhone = phone.trim()

        if (trimmedName.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Informe o nome do participante.")
            }
            return false
        }

        if (trimmedPhone.isBlank()) {
            val duplicatedName = _uiState.value.selectedParticipants.any {
                it.phone == null && it.name.equals(trimmedName, ignoreCase = true)
            }
            if (duplicatedName) {
                _uiState.update {
                    it.copy(errorMessage = "Já existe um participante sem número com esse nome. Diferencie (ex: $trimmedName S.).")
                }
                return false
            }

            _uiState.update { current ->
                current.copy(
                    selectedParticipants = current.selectedParticipants + Participant(
                        name = trimmedName,
                        phone = null
                    ),
                    errorMessage = null
                )
            }
            return true
        }

        val digits = trimmedPhone.replace(NON_DIGITS, "")
        if (digits.length < 10) {
            _uiState.update {
                it.copy(errorMessage = "Se informar telefone, inclua o DDD (ex: 11 99999-8888) ou deixe vazio.")
            }
            return false
        }

        val key = digits.takeLast(10)
        val duplicated = _uiState.value.selectedParticipants.any {
            it.phone?.replace(NON_DIGITS, "")?.takeLast(10) == key
        }
        if (duplicated) {
            _uiState.update {
                it.copy(errorMessage = "Este telefone já foi adicionado ao sorteio.")
            }
            return false
        }

        _uiState.update { current ->
            current.copy(
                selectedParticipants = current.selectedParticipants + Participant(
                    name = trimmedName,
                    phone = trimmedPhone
                ),
                errorMessage = null
            )
        }
        resolveWhatsAppNameAsync(trimmedPhone)
        return true
    }

    fun removeParticipant(participant: Participant) {
        _uiState.update { current ->
            current.copy(
                selectedParticipants = current.selectedParticipants - participant,
                errorMessage = null
            )
        }
    }

    fun dispatchDraw() {
        val current = _uiState.value
        if (!current.canDispatch) return

        viewModelScope.launch {
            _uiState.update { it.copy(isDispatching = true, errorMessage = null) }

            val formattedBudget = current.suggestedBudget
                .trim()
                .trimEnd(',')
                .takeIf { it.isNotBlank() }
                ?.let { "R$ $it" }

            val result = drawRepository.prepareDraw(
                apiBaseUrl = current.apiBaseUrl,
                eventName = current.eventName,
                suggestedBudget = formattedBudget,
                participants = current.selectedParticipants
            )

            result
                .onSuccess { prepared ->
                    // Limpa seleção da tela anterior e inicia a Fila Relâmpago em memória
                    _uiState.update {
                        it.copy(
                            isDispatching = false,
                            preparedDraw = prepared,
                            selectedParticipants = emptyList(),
                            pendingAutoMarkPhone = null
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isDispatching = false,
                            errorMessage = error.message ?: "Erro ao preparar o sorteio."
                        )
                    }
                }
        }
    }

    fun onOpenWhatsAppForInvite(inviteId: String) {
        _uiState.update { it.copy(pendingAutoMarkPhone = inviteId) }
    }

    fun onResumeFromWhatsApp() {
        val pendingId = _uiState.value.pendingAutoMarkPhone ?: return
        _uiState.update { current ->
            val draw = current.preparedDraw ?: return@update current.copy(pendingAutoMarkPhone = null)
            current.copy(
                preparedDraw = draw.copy(
                    invites = draw.invites.map { invite ->
                        if (invite.id == pendingId) invite.copy(isSent = true) else invite
                    }
                ),
                pendingAutoMarkPhone = null
            )
        }
    }

    fun toggleInviteSent(inviteId: String) {
        _uiState.update { current ->
            val draw = current.preparedDraw ?: return@update current
            current.copy(
                preparedDraw = draw.copy(
                    invites = draw.invites.map { invite ->
                        if (invite.id == inviteId) invite.copy(isSent = !invite.isSent) else invite
                    }
                )
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun startNewDraw() {
        _uiState.update { current ->
            current.copy(
                drawSummary = null,
                preparedDraw = null,
                pendingAutoMarkPhone = null,
                selectedParticipants = emptyList(),
                searchQuery = "",
                errorMessage = null
            )
        }
    }
}
