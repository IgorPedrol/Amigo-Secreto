package br.com.amigosecreto.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.amigosecreto.app.ui.screens.DrawResultScreen
import br.com.amigosecreto.app.ui.screens.DrawSetupScreen
import br.com.amigosecreto.app.ui.theme.AmigoSecretoTheme
import br.com.amigosecreto.app.ui.viewmodel.DrawViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as AmigoSecretoApp).container

        setContent {
            AmigoSecretoTheme {
                val viewModel: DrawViewModel = viewModel(
                    factory = DrawViewModel.provideFactory(
                        contactsRepository = container.contactsRepository,
                        drawRepository = container.drawRepository
                    )
                )

                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                AnimatedContent(
                    targetState = uiState.drawSummary,
                    label = "screen-transition"
                ) { summary ->
                    if (summary != null) {
                        DrawResultScreen(
                            summary = summary,
                            onStartNewDraw = viewModel::startNewDraw
                        )
                    } else {
                        DrawSetupScreen(
                            uiState = uiState,
                            onEventNameChange = viewModel::onEventNameChange,
                            onSuggestedBudgetChange = viewModel::onSuggestedBudgetChange,
                            onSearchQueryChange = viewModel::onSearchQueryChange,
                            onApiBaseUrlChange = viewModel::onApiBaseUrlChange,
                            onPermissionResult = viewModel::onContactsPermissionResult,
                            onToggleContact = viewModel::toggleContact,
                            onAddManualParticipant = viewModel::addManualParticipant,
                            onRenameParticipant = viewModel::renameParticipant,
                            onRemoveParticipant = viewModel::removeParticipant,
                            onDispatchDraw = viewModel::dispatchDraw,
                            onClearError = viewModel::clearError
                        )
                    }
                }
            }
        }
    }
}
