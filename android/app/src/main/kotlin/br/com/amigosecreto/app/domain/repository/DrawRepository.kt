package br.com.amigosecreto.app.domain.repository

import br.com.amigosecreto.app.domain.model.Participant
import br.com.amigosecreto.app.domain.model.PreparedDraw

interface DrawRepository {
    suspend fun prepareDraw(
        apiBaseUrl: String,
        eventName: String,
        suggestedBudget: String?,
        countryCode: String,
        participants: List<Participant>,
        exclusions: List<Pair<Int, Int>> = emptyList()
    ): Result<PreparedDraw>
}
