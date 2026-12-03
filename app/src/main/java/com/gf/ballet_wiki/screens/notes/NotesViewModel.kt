package com.gf.ballet_wiki.screens.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gf.ballet_wiki.data.local.NoteEntity
import com.gf.ballet_wiki.data.repository.BalletRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class NotesViewModel(
        private val repository: BalletRepository
                    ) : ViewModel() {

    private val _uiState = MutableStateFlow(NotesState())
    val uiState: StateFlow<NotesState> = _uiState.asStateFlow()

    fun initNotes(workId: Int, workTitle: String) {
        val finalWorkId = if (workId == -1) 1 else workId
        _uiState.update { it.copy(workId = finalWorkId, workTitle = workTitle) }
        loadNotes()
    }

    fun loadNotes() {
        val currentWorkId = uiState.value.workId.let { if (it == -1) 1 else it }
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val notes = repository.getNotesForWork(currentWorkId)
            _uiState.update { it.copy(notes = notes, isLoading = false) }
        }
    }

    fun onOpenAddNoteDialog() {
        _uiState.update { it.copy(isAddDialogOpen = true) }
    }

    fun onCloseAddNoteDialog() {
        _uiState.update { it.copy(isAddDialogOpen = false) }
    }

    fun onAddNote(title: String, content: String) {
        val trimmedTitle = title.trim()
        val trimmedContent = content.trim()

        if (trimmedTitle.isBlank() && trimmedContent.isBlank()) {
            return
        }

        val targetWorkId = if (uiState.value.workId == -1) 1 else uiState.value.workId
        val note = NoteEntity(
                workId = targetWorkId,
                title = trimmedTitle.ifBlank { "Nota sin título" },
                content = trimmedContent
                             )

        viewModelScope.launch {
            repository.insertNote(note)
            onCloseAddNoteDialog()
            loadNotes()
        }
    }

    fun onRequestDeleteNote(note: NoteEntity) {
        _uiState.update { it.copy(noteToDelete = note) }
    }

    fun onDismissDeleteNote() {
        _uiState.update { it.copy(noteToDelete = null) }
    }

    fun onConfirmDeleteNote() {
        val note = uiState.value.noteToDelete ?: return
        viewModelScope.launch {
            repository.deleteNote(note)
            onDismissDeleteNote()
            loadNotes()
        }
    }
}
