package com.gf.ballet_wiki.screens.notes

import com.gf.ballet_wiki.data.local.NoteEntity

data class NotesState(
        val workId: Int = -1,
        val workTitle: String = "",
        val notes: List<NoteEntity> = emptyList(),
        val isLoading: Boolean = false,
        val isAddDialogOpen: Boolean = false,
        val noteToDelete: NoteEntity? = null
                     )
