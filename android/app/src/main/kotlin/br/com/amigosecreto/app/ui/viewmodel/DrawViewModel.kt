package br.com.amigosecreto.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import br.com.amigosecreto.app.domain.model.ContactItem
import br.com.amigosecreto.app.domain.model.MutualExclusion
import br.com.amigosecreto.app.domain.model.Participant
import br.com.amigosecreto.app.domain.repository.ContactsRepository
import br.com.amigosecreto.app.domain.repository.DrawRepository
import br.com.amigosecreto.app.domain.util.PhoneCheckResult
import br.com.amigosecreto.app.domain.util.PhoneKeyUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DrawViewModel(
    private val contactsRepository: ContactsRepository,
    private val drawRepository: DrawRepository,
    initialCountryCode: String = PhoneKeyUtils.defaultRegionCode()
) : ViewModel() {

    private val _uiState = MutableStateFlow(DrawUiState(deviceCountryCode = initialCountryCode))
    val uiState: StateFlow<DrawUiState> = _uiState.asStateFlow()

    companion object {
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
        _uiState.update { current ->
            val key = PhoneKeyUtils.comparisonKey(contact.normalizedDigits)
            val exists = key != null && current.selectedParticipants.any {
                PhoneKeyUtils.comparisonKey(it.phone) == key
            }

            val updated = if (exists) {
                current.selectedParticipants.filterNot {
                    PhoneKeyUtils.comparisonKey(it.phone) == key
                }
            } else {
                current.selectedParticipants + Participant(
                    name = contact.name,
                    phone = contact.phoneDisplay
                )
            }

            current.copy(
                selectedParticipants = updated,
                exclusions = pruneExclusions(current.exclusions, updated),
                errorMessage = null
            )
        }
    }

    fun renameParticipant(participant: Participant, newName: String): Boolean {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(errorMessage = "O nome do participante não pode ficar vazio.") }
            return false
        }

        val oldId = participant.stableId
        val targetKey = PhoneKeyUtils.comparisonKey(participant.phone)

        _uiState.update { current ->
            val updatedParticipants = current.selectedParticipants.map { item ->
                val matches = if (targetKey != null) {
                    PhoneKeyUtils.comparisonKey(item.phone) == targetKey
                } else {
                    item.phone == null && item.name == participant.name
                }
                if (matches) item.copy(name = trimmed) else item
            }

            val newId = participant.copy(name = trimmed).stableId
            val updatedExclusions = if (oldId != newId) {
                current.exclusions.map { ex ->
                    val a = if (ex.firstId == oldId) newId else ex.firstId
                    val b = if (ex.secondId == oldId) newId else ex.secondId
                    MutualExclusion.of(a, b)
                }
            } else {
                current.exclusions
            }

            current.copy(
                selectedParticipants = updatedParticipants,
                exclusions = updatedExclusions,
                errorMessage = null
            )
        }
        return true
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

        val region = _uiState.value.deviceCountryCode
        val check = PhoneKeyUtils.analyzePhone(trimmedPhone, region)
        if (check is PhoneCheckResult.NeedsReview) {
            _uiState.update {
                it.copy(errorMessage = "Telefone inválido para $region. Informe o DDD/código do país (ex: +55, +1) ou deixe vazio.")
            }
            return false
        }

        val normalizedE164 = when (check) {
            is PhoneCheckResult.ValidLocal -> check.e164
            is PhoneCheckResult.DifferentCountry -> check.e164
            PhoneCheckResult.NeedsReview -> trimmedPhone
        }

        val key = PhoneKeyUtils.comparisonKey(normalizedE164)
        val duplicated = key != null && _uiState.value.selectedParticipants.any {
            PhoneKeyUtils.comparisonKey(it.phone) == key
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
                    phone = normalizedE164
                ),
                errorMessage = null
            )
        }
        return true
    }

    fun removeParticipant(participant: Participant) {
        _uiState.update { current ->
            val updated = current.selectedParticipants - participant
            current.copy(
                selectedParticipants = updated,
                exclusions = pruneExclusions(current.exclusions, updated),
                errorMessage = null
            )
        }
    }

    fun goToExclusionsStep() {
        if (!_uiState.value.canProceedToExclusions) return
        _uiState.update { it.copy(currentStep = DrawStep.EXCLUSIONS, errorMessage = null) }
    }

    fun backToSetupStep() {
        _uiState.update { it.copy(currentStep = DrawStep.SETUP, errorMessage = null) }
    }

    fun addMutualExclusion(firstId: String, secondId: String) {
        if (firstId == secondId) return
        val pair = MutualExclusion.of(firstId, secondId)
        _uiState.update { current ->
            if (current.exclusions.contains(pair)) {
                current
            } else {
                current.copy(exclusions = current.exclusions + pair, errorMessage = null)
            }
        }
    }

    fun removeMutualExclusion(pair: MutualExclusion) {
        _uiState.update { current ->
            current.copy(exclusions = current.exclusions - pair, errorMessage = null)
        }
    }

    fun dispatchDraw() {
        val current = _uiState.value
        if (!current.canDispatch) return

        val indexById = current.selectedParticipants
            .mapIndexed { index, participant -> participant.stableId to index }
            .toMap()

        val exclusionIndices = current.exclusions.mapNotNull { pair ->
            val a = indexById[pair.firstId]
            val b = indexById[pair.secondId]
            if (a != null && b != null && a != b) a to b else null
        }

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
                countryCode = current.deviceCountryCode,
                participants = current.selectedParticipants,
                exclusions = exclusionIndices
            )

            result
                .onSuccess { prepared ->
                    _uiState.update {
                        it.copy(
                            currentStep = DrawStep.DELIVERY_QUEUE,
                            isDispatching = false,
                            preparedDraw = prepared,
                            selectedParticipants = emptyList(),
                            exclusions = emptyList(),
                            pendingAutoMarkInviteId = null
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
        _uiState.update { it.copy(pendingAutoMarkInviteId = inviteId) }
    }

    fun onResumeFromWhatsApp() {
        val pendingId = _uiState.value.pendingAutoMarkInviteId ?: return
        _uiState.update { current ->
            val draw = current.preparedDraw ?: return@update current.copy(pendingAutoMarkInviteId = null)
            current.copy(
                preparedDraw = draw.copy(
                    invites = draw.invites.map { invite ->
                        if (invite.id == pendingId) invite.copy(isSent = true) else invite
                    }
                ),
                pendingAutoMarkInviteId = null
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
                currentStep = DrawStep.SETUP,
                preparedDraw = null,
                pendingAutoMarkInviteId = null,
                selectedParticipants = emptyList(),
                exclusions = emptyList(),
                searchQuery = "",
                errorMessage = null
            )
        }
    }

    private fun pruneExclusions(
        exclusions: List<MutualExclusion>,
        participants: List<Participant>
    ): List<MutualExclusion> {
        val validIds = participants.map { it.stableId }.toSet()
        return exclusions.filter { it.firstId in validIds && it.secondId in validIds }
    }
}
