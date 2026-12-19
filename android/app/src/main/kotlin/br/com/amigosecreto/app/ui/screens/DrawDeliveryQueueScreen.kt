package br.com.amigosecreto.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import br.com.amigosecreto.app.domain.model.PreparedDraw
import br.com.amigosecreto.app.domain.model.PreparedInvite

/**
 * Fila Relâmpago de envio via WhatsApp do próprio organizador (custo R$ 0, 100% stateless).
 * Ao voltar do WhatsApp (ON_RESUME), marca o contato atual como enviado e avança automaticamente
 * para o próximo participante.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrawDeliveryQueueScreen(
    preparedDraw: PreparedDraw,
    onOpenWhatsApp: (String) -> Unit,
    onResumeFromWhatsApp: () -> Unit,
    onToggleSent: (String) -> Unit,
    onStartNewDraw: () -> Unit
) {
    val context = LocalContext.current
    var showLeaveDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = !preparedDraw.allSent) {
        showLeaveDialog = true
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onResumeFromWhatsApp()
    }

    val animatedProgress by animateFloatAsState(
        targetValue = preparedDraw.progress,
        label = "queue-progress"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Fila de Envio",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Etapa 3 de 3 · ${preparedDraw.eventName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.secondary
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 4.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                OutlinedButton(
                    onClick = onStartNewDraw,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp)
                        .height(50.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Fazer novo sorteio", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Progresso geral
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${preparedDraw.sentCount} de ${preparedDraw.totalCount} enviados",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${(preparedDraw.progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = MaterialTheme.colorScheme.tertiary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
            )

            Spacer(Modifier.height(16.dp))

            // Cartão de foco: próximo participante ou conclusão
            AnimatedContent(
                targetState = preparedDraw.nextUnsent,
                label = "next-invite-card"
            ) { nextInvite ->
                if (nextInvite != null) {
                    val stepNumber = preparedDraw.sentCount + 1
                    NextInviteFocusCard(
                        invite = nextInvite,
                        stepLabel = "Próximo envio ($stepNumber de ${preparedDraw.totalCount})",
                        onSendClick = {
                            onOpenWhatsApp(nextInvite.id)
                            openWhatsAppChat(context, nextInvite)
                        }
                    )
                } else {
                    AllSentCard(totalCount = preparedDraw.totalCount)
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = "Todos os participantes (toque para reenviar)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(6.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                itemsIndexed(preparedDraw.invites, key = { _, item -> item.id }) { _, invite ->
                    InviteQueueRow(
                        invite = invite,
                        onResend = {
                            onOpenWhatsApp(invite.id)
                            openWhatsAppChat(context, invite)
                        },
                        onToggleSent = { onToggleSent(invite.id) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                }
            }
        }
    }

    if (showLeaveDialog) {
        val restantes = preparedDraw.totalCount - preparedDraw.sentCount
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("Sair da fila de envio?") },
            text = {
                Text("Ainda faltam $restantes convite(s) para enviar. Como nenhum dado fica salvo, sair agora encerrará este sorteio.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLeaveDialog = false
                        onStartNewDraw()
                    }
                ) {
                    Text("Sair mesmo assim")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) {
                    Text("Continuar enviando")
                }
            }
        )
    }
}

@Composable
private fun NextInviteFocusCard(
    invite: PreparedInvite,
    stepLabel: String,
    onSendClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stepLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = invite.participantName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = invite.maskedPhone ?: "Sem número cadastrado",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(14.dp))

            val helperText = if (invite.phoneE164 != null) {
                "Ao tocar abaixo, o WhatsApp abre pronto com o link secreto. Envie e volte para avançar automaticamente."
            } else {
                "Sem número salvo: escolha no WhatsApp o contato ou amigo em comum para repassar o link de ${invite.participantName}."
            }
            Text(
                text = helperText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(18.dp))

            Button(
                onClick = onSendClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                val ctaLabel = if (invite.phoneE164 != null) {
                    "Enviar para ${invite.participantName}"
                } else {
                    "Compartilhar link de ${invite.participantName}"
                }
                Text(
                    text = ctaLabel,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AllSentCard(totalCount: Int) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(56.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Todos os convites enviados!",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Os $totalCount participantes já receberam seus links secretos sem spoilers.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun InviteQueueRow(
    invite: PreparedInvite,
    onResend: () -> Unit,
    onToggleSent: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClickLabel = "Enviar para ${invite.participantName}", onClick = onResend)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onToggleSent) {
            Icon(
                imageVector = if (invite.isSent) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = if (invite.isSent) "Enviado" else "Pendente",
                tint = if (invite.isSent) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = invite.participantName,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val phoneLabel = invite.maskedPhone ?: "Sem número"
            Text(
                text = if (invite.isSent) "$phoneLabel • Enviado" else "$phoneLabel • Pendente",
                style = MaterialTheme.typography.bodySmall,
                color = if (invite.isSent) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Send,
            contentDescription = "Abrir WhatsApp de ${invite.participantName}",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

private fun openWhatsAppChat(context: Context, invite: PreparedInvite) {
    val encodedMessage = Uri.encode(invite.whatsAppMessage)

    if (!invite.phoneE164.isNullOrBlank()) {
        val whatsAppUri = Uri.parse("https://api.whatsapp.com/send?phone=${invite.phoneE164}&text=$encodedMessage")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, whatsAppUri))
            return
        } catch (_: Exception) {
            // Fallback abaixo
        }
    } else {
        // Sem número cadastrado: abre o seletor de contatos do WhatsApp diretamente com a mensagem pronta
        val whatsAppShare = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("com.whatsapp")
            putExtra(Intent.EXTRA_TEXT, invite.whatsAppMessage)
        }
        try {
            context.startActivity(whatsAppShare)
            return
        } catch (_: Exception) {
            // Fallback para Share Sheet genérico se o WhatsApp padrão não estiver instalado
        }
    }

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, invite.whatsAppMessage)
    }
    context.startActivity(
        Intent.createChooser(shareIntent, "Enviar convite de ${invite.participantName}")
    )
}
