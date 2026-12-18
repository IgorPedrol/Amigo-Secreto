package br.com.amigosecreto.app.domain.repository

import br.com.amigosecreto.app.domain.model.DrawSummary
import br.com.amigosecreto.app.domain.model.Participant
import br.com.amigosecreto.app.domain.model.PreparedDraw

interface DrawRepository {
    suspend fun prepareDraw(
        apiBaseUrl: String,
        eventName: String,
        suggestedBudget: String?,
        participants: List<Participant>
    ): Result<PreparedDraw>

    suspend fun dispatchDraw(
        apiBaseUrl: String,
        eventName: String,
        suggestedBudget: String?,
        participants: List<Participant>
    ): Result<DrawSummary>

    suspend fun fetchWhatsAppProfileName(
        apiBaseUrl: String,
        phone: String
    ): String? = null
}
