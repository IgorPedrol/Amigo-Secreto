package br.com.amigosecreto.app.domain.model

data class ContactItem(
    val id: String,
    val name: String,
    val phoneDisplay: String,
    val normalizedDigits: String
)

data class Participant(
    val name: String,
    val phone: String? = null,
    val isEditedManually: Boolean = false
)

data class FailedDelivery(
    val participantName: String,
    val maskedPhone: String,
    val reason: String,
    val fallbackLink: String
)

data class DrawSummary(
    val totalParticipants: Int,
    val sentSuccessfully: Int,
    val totalFailures: Int,
    val failures: List<FailedDelivery>
) {
    val hasPartialFailure: Boolean
        get() = failures.isNotEmpty()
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
