package br.com.amigosecreto.app.ui.viewmodel

import br.com.amigosecreto.app.BuildConfig
import br.com.amigosecreto.app.domain.model.ContactItem
import br.com.amigosecreto.app.domain.model.DrawSummary
import br.com.amigosecreto.app.domain.model.Participant
import br.com.amigosecreto.app.domain.model.PreparedDraw

data class DrawUiState(
    val apiBaseUrl: String = BuildConfig.DEFAULT_API_BASE_URL.trimEnd('/'),
    val eventName: String = "Natal da Família",
    val suggestedBudget: String = "",
    val searchQuery: String = "",
    val hasContactsPermission: Boolean = false,
    val isLoadingContacts: Boolean = false,
    val contacts: List<ContactItem> = emptyList(),
    val selectedParticipants: List<Participant> = emptyList(),
    val isDispatching: Boolean = false,
    val errorMessage: String? = null,
    val drawSummary: DrawSummary? = null,
    val preparedDraw: PreparedDraw? = null,
    val pendingAutoMarkPhone: String? = null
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

    val canDispatch: Boolean
        get() = eventName.isNotBlank() &&
            selectedParticipants.size >= MIN_PARTICIPANTS &&
            !isDispatching

    /**
     * Infere em memória o DDD brasileiro mais frequente da agenda para pré-preencher
     * contatos salvos sem DDD, mantendo zero persistência em disco ou banco.
     */
    val mostCommonDdd: String?
        get() = contacts
            .mapNotNull { extractBrazilianDdd(it.normalizedDigits) }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key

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
