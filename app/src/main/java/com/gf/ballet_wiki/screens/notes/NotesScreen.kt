package com.gf.ballet_wiki.screens.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gf.ballet_wiki.screens.AppViewModelProvider
import com.gf.ballet_wiki.ui.components.AddNoteDialog
import com.gf.ballet_wiki.ui.components.ConfirmDeleteNoteDialog
import com.gf.ballet_wiki.ui.theme.BodoniModaFontFamily
import com.gf.ballet_wiki.ui.theme.PlusJakartaSansFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
        workId: Int = -1,
        workTitle: String = "",
        onNavigateBack: (() -> Unit)? = null,
        modifier: Modifier = Modifier,
        viewModel: NotesViewModel = viewModel(factory = AppViewModelProvider.Factory)
               ) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(workId, workTitle) {
        viewModel.initNotes(workId, workTitle)
    }

    Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                        title = {
                            Column {
                                Text(
                                        text = "Notas de la Obra",
                                        fontFamily = BodoniModaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                if (state.workTitle.isNotBlank()) {
                                    Text(
                                            text = state.workTitle,
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                }
                            }
                        },
                        navigationIcon = {
                            if (onNavigateBack != null) {
                                IconButton(onClick = onNavigateBack) {
                                    Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Volver"
                                        )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                                                                  )
                         )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                        onClick = viewModel::onOpenAddNoteDialog,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(16.dp),
                        icon = {
                            Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Añadir Nota"
                                )
                        },
                        text = {
                            Text(
                                    text = "Añadir nota",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                        }
                                            )
            }
            ) { paddingValues ->
        Box(
                modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
           ) {
            when {
                state.isLoading -> {
                    CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = MaterialTheme.colorScheme.primary
                                             )
                }

                state.notes.isEmpty() -> {
                    Text(
                            text = "No hay notas registradas para esta obra.",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.Center)
                        )
                }

                else -> {
                    LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                              ) {
                        items(
                                items = state.notes,
                                key = { it.id }
                             ) { note ->
                            Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surface
                                                                    ),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                ) {
                                Column(
                                        modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp)
                                      ) {
                                    Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                       ) {
                                        Text(
                                                text = note.title,
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                        IconButton(
                                                onClick = { viewModel.onRequestDeleteNote(note) }) {
                                            Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Eliminar nota",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                        }
                                    }
                                    if (note.content.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                                text = note.content,
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Dialogs
            if (state.isAddDialogOpen) {
                AddNoteDialog(
                        onDismiss = viewModel::onCloseAddNoteDialog,
                        onSave = viewModel::onAddNote
                             )
            }

            if (state.noteToDelete != null) {
                ConfirmDeleteNoteDialog(
                        onDismiss = viewModel::onDismissDeleteNote,
                        onConfirm = viewModel::onConfirmDeleteNote
                                       )
            }
        }
    }
}
