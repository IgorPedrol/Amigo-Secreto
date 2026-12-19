package br.com.amigosecreto.app.ui.viewmodel

import br.com.amigosecreto.app.BuildConfig
import br.com.amigosecreto.app.domain.model.ContactItem
import br.com.amigosecreto.app.domain.model.MutualExclusion
import br.com.amigosecreto.app.domain.model.Participant
import br.com.amigosecreto.app.domain.model.PreparedDraw
import br.com.amigosecreto.app.domain.util.PhoneKeyUtils

enum class DrawStep {
    SETUP,
    EXCLUSIONS,
    DELIVERY_QUEUE
}

data class DrawUiState(
    val currentStep: DrawStep = DrawStep.SETUP,
    val apiBaseUrl: String = BuildConfig.DEFAULT_API_BASE_URL.trimEnd('/'),
    val deviceCountryCode: String = PhoneKeyUtils.defaultRegionCode(),
    val eventName: String = "Natal da Família",
    val suggestedBudget: String = "",
    val searchQuery: String = "",
    val hasContactsPermission: Boolean = false,
    val isLoadingContacts: Boolean = false,
    val contacts: List<ContactItem> = emptyList(),
    val selectedParticipants: List<Participant> = emptyList(),
    val exclusions: List<MutualExclusion> = emptyList(),
    val isDispatching: Boolean = false,
    val errorMessage: String? = null,
    val preparedDraw: PreparedDraw? = null,
    val pendingAutoMarkInviteId: String? = null
) {
    val filteredContacts: List<ContactItem>
        get() {
            val query = searchQuery.trim().lowercase()
            if (query.isEmpty()) return contacts
            return contacts.filter {
                it.name.lowercase().contains(query) ||
                    it.phoneDisplay.contains(query) ||
                    it.normalizedDigits.contains(query)
            }
        }

    val canProceedToExclusions: Boolean
        get() = eventName.isNotBlank() &&
            selectedParticipants.size >= MIN_PARTICIPANTS &&
            !isDispatching

    val canDispatch: Boolean
        get() = canProceedToExclusions

    /**
     * Infere em memória o DDD brasileiro mais frequente da agenda para pré-preencher
     * contatos salvos sem DDD (quando a região do aparelho for BR).
     */
    val mostCommonDdd: String?
        get() {
            if (deviceCountryCode != "BR") return null
            return contacts
                .mapNotNull { extractBrazilianDdd(it.normalizedDigits) }
                .groupingBy { it }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key
        }

    private fun extractBrazilianDdd(digits: String): String? {
        val candidate = when {
            digits.length in 10..11 -> digits.take(2)
            digits.length in 12..13 && digits.startsWith("55") -> digits.substring(2, 4)
            else -> return null
        }
        return candidate.takeIf { it.length == 2 && it[0] in '1'..'9' && it[1] in '1'..'9' }
    }

    companion object {
        const val MIN_PARTICIPANTS = 3
    }
}
