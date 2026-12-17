package br.com.amigosecreto.app.domain.model

data class ContactItem(
    val id: String,
    val name: String,
    val phoneDisplay: String,
    val normalizedDigits: String
)

data class Participant(
    val name: String,
    val phone: String,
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
