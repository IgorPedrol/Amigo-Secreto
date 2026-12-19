package br.com.amigosecreto.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun ManualParticipantDialog(
    initialName: String = "",
    initialPhone: String = "",
    phoneReviewNotice: String? = null,
    suggestedDdd: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, phone: String) -> Boolean
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }
    val isReviewing = phoneReviewNotice != null
    val isMissingDdd = phoneReviewNotice == "sem DDD"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    isMissingDdd -> "Conferir DDD do contato"
                    isReviewing -> "Conferir telefone do contato"
                    else -> "Adicionar participante"
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (isReviewing) {
                    val hintText = when {
                        isMissingDdd && suggestedDdd != null ->
                            "Este contato estava sem DDD na agenda. Preenchemos automaticamente com o DDD $suggestedDdd (mais comum na sua agenda) — confira se está correto antes de adicionar."
                        isMissingDdd ->
                            "Este contato está salvo sem DDD na agenda. Adicione o DDD (ex: 11) antes do número."
                        else ->
                            "Este contato possui um formato diferente do padrão do seu aparelho ($phoneReviewNotice). Deseja manter assim ou ajustar o número (com +DDI) antes de adicionar?"
                    }
                    Text(hintText)
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = {
                        Text(
                            if (isReviewing) "WhatsApp (com DDD ou +DDI)"
                            else "WhatsApp com DDD/+DDI (opcional)"
                        )
                    },
                    placeholder = { Text("+55 11 99999-8888") },
                    supportingText = if (!isReviewing) {
                        { Text("Aceita números de qualquer país (use +DDI para exterior) ou deixe em branco.") }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (onConfirm(name, phone)) {
                        onDismiss()
                    }
                }
            ) {
                Text(if (isReviewing) "Confirmar e adicionar" else "Adicionar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun EditParticipantNameDialog(
    currentName: String,
    phone: String?,
    onDismiss: () -> Unit,
    onConfirm: (newName: String) -> Boolean
) {
    var name by remember(currentName) { mutableStateOf(currentName) }
    val contatoInfo = if (!phone.isNullOrBlank()) " ($phone)" else ""

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar nome no sorteio") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Como o nome desta pessoa$contatoInfo deve aparecer para quem a tirar:")
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (onConfirm(name)) {
                        onDismiss()
                    }
                }
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
