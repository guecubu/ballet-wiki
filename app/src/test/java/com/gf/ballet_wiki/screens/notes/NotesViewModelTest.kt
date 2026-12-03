package com.gf.ballet_wiki.screens.notes

import app.cash.turbine.test
import com.gf.ballet_wiki.data.local.NoteEntity
import com.gf.ballet_wiki.data.repository.BalletRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: BalletRepository = mockk(relaxed = true)

    private val sampleNotes = listOf(
            NoteEntity(id = 1, workId = 1, title = "Act 1 Note", content = "Watch posture"),
            NoteEntity(id = 2, workId = 1, title = "Act 2 Note", content = "Music speed")
                                    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { repository.getNotesForWork(1) } returns sampleNotes
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initNotes loads notes for workId`() = runTest {
        val viewModel = NotesViewModel(repository)
        viewModel.initNotes(1, "Swan Lake")

        viewModel.uiState.test {
            val state = awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()
            val loadedState = awaitItem()

            assertEquals(1, loadedState.workId)
            assertEquals("Swan Lake", loadedState.workTitle)
            assertEquals(2, loadedState.notes.size)
        }
    }

    @Test
    fun `onAddNote inserts note into repository`() = runTest {
        val viewModel = NotesViewModel(repository)
        viewModel.initNotes(1, "Swan Lake")
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAddNote("New Title", "New Content")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { repository.insertNote(any()) }
    }

    @Test
    fun `onRequestDeleteNote sets noteToDelete and confirm clears it`() = runTest {
        val viewModel = NotesViewModel(repository)
        val note = sampleNotes.first()

        viewModel.onRequestDeleteNote(note)
        assertEquals(note, viewModel.uiState.value.noteToDelete)

        viewModel.onConfirmDeleteNote()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.noteToDelete)
        coVerify { repository.deleteNote(note) }
    }
}
