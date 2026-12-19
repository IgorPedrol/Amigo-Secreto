package br.com.amigosecreto.app.domain.model

data class ContactItem(
    val id: String,
    val name: String,
    val phoneDisplay: String,
    val normalizedDigits: String,
    val needsPhoneReview: Boolean = false,
    val phoneNotice: String? = null
)

data class Participant(
    val name: String,
    val phone: String? = null
) {
    val stableId: String
        get() = phone?.trim()?.takeIf { it.isNotBlank() } ?: "manual:${name.trim().lowercase()}"
}

/**
 * Representa uma exclusão mútua (A ⇄ B): A não tira B e B não tira A.
 */
data class MutualExclusion(
    val firstId: String,
    val secondId: String
) {
    companion object {
        fun of(idA: String, idB: String): MutualExclusion =
            if (idA <= idB) MutualExclusion(idA, idB) else MutualExclusion(idB, idA)
    }
}

data class PreparedInvite(
    val id: String,
    val participantName: String,
    val phoneE164: String?,
    val maskedPhone: String?,
    val revealLink: String,
    val whatsAppMessage: String,
    val isSent: Boolean = false
)

data class PreparedDraw(
    val eventName: String,
    val invites: List<PreparedInvite>
) {
    val totalCount: Int get() = invites.size
    val sentCount: Int get() = invites.count { it.isSent }
    val nextUnsent: PreparedInvite? get() = invites.firstOrNull { !it.isSent }
    val allSent: Boolean get() = invites.isNotEmpty() && sentCount == totalCount
    val progress: Float get() = if (totalCount == 0) 0f else sentCount.toFloat() / totalCount
}
