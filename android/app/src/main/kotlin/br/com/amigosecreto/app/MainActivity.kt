package br.com.amigosecreto.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.amigosecreto.app.ui.screens.DrawDeliveryQueueScreen
import br.com.amigosecreto.app.ui.screens.DrawSetupScreen
import br.com.amigosecreto.app.ui.theme.AmigoSecretoTheme
import br.com.amigosecreto.app.ui.viewmodel.DrawViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )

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
                    targetState = uiState.preparedDraw != null,
                    label = "screen-transition"
                ) { isInQueue ->
                    val preparedDraw = uiState.preparedDraw
                    if (isInQueue && preparedDraw != null) {
                        DrawDeliveryQueueScreen(
                            preparedDraw = preparedDraw,
                            onOpenWhatsApp = viewModel::onOpenWhatsAppForInvite,
                            onResumeFromWhatsApp = viewModel::onResumeFromWhatsApp,
                            onToggleSent = viewModel::toggleInviteSent,
                            onStartNewDraw = viewModel::startNewDraw
                        )
                    } else {
                        DrawSetupScreen(
                            uiState = uiState,
                            onEventNameChange = viewModel::onEventNameChange,
                            onSuggestedBudgetChange = viewModel::onSuggestedBudgetChange,
                            onSearchQueryChange = viewModel::onSearchQueryChange,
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
