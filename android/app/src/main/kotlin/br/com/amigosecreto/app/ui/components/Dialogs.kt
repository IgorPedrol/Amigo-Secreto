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
    missingDddHint: Boolean = false,
    suggestedDdd: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, phone: String) -> Boolean
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (missingDddHint) "Conferir DDD do contato" else "Adicionar participante") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (missingDddHint) {
                    val hintText = if (suggestedDdd != null) {
                        "Este contato estava sem DDD na agenda. Preenchemos automaticamente com o DDD $suggestedDdd (mais comum na sua agenda) — confira se está correto antes de adicionar."
                    } else {
                        "Este contato está salvo sem DDD na agenda. Adicione o DDD (ex: 11) antes do número."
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
                    label = { Text("WhatsApp (com DDD)") },
                    placeholder = { Text("(11) 99999-8888") },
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
                Text("Adicionar")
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
fun ApiUrlDialog(
    currentUrl: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var url by remember(currentUrl) { mutableStateOf(currentUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Servidor da API") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Informe a URL do seu back-end Spring Boot (ex: http://10.0.2.2:8080 no emulador ou http://192.168.0.10:8080 no Wi-Fi).")
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL Base") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(url)
                    onDismiss()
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

@Composable
fun EditParticipantNameDialog(
    currentName: String,
    phone: String,
    onDismiss: () -> Unit,
    onConfirm: (newName: String) -> Boolean
) {
    var name by remember(currentName) { mutableStateOf(currentName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar nome no sorteio") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Como o nome desta pessoa ($phone) deve aparecer para quem a tirar:")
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
