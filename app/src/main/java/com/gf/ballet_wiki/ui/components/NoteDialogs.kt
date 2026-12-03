package com.gf.ballet_wiki.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AddNoteDialog(
        onDismiss: () -> Unit,
        onSave: (title: String, content: String) -> Unit
                 ) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }

    AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Text(
                        text = "Añadir Nota",
                        style = MaterialTheme.typography.titleLarge
                    )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Título") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                                     )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                            value = content,
                            onValueChange = { content = it },
                            label = { Text("Contenido de la nota") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                                     )
                }
            },
            confirmButton = {
                TextButton(
                        onClick = {
                            onSave(title, content)
                        }
                          ) {
                    Text("Guardar")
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
fun ConfirmDeleteNoteDialog(
        onDismiss: () -> Unit,
        onConfirm: () -> Unit
                           ) {
    AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Text(
                        text = "Eliminar Nota",
                        style = MaterialTheme.typography.titleLarge
                    )
            },
            text = {
                Text(
                        text = "¿Estás seguro de que deseas eliminar esta nota? Esta acción no se puede deshacer.",
                        style = MaterialTheme.typography.bodyMedium
                    )
            },
            confirmButton = {
                TextButton(onClick = onConfirm) {
                    Text(
                            text = "Eliminar",
                            color = MaterialTheme.colorScheme.error
                        )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar")
                }
            }
               )
}
