package com.gf.ballet_wiki.screens.catalog

import app.cash.turbine.test
import com.gf.ballet_wiki.data.remote.dto.BalletDto
import com.gf.ballet_wiki.data.repository.BalletRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: BalletRepository = mockk(relaxed = true)

    private val sampleBallets = listOf(
            BalletDto(
                    id = 1, title = "Swan Lake", originalTitle = "Лебединое озеро",
                    composer = "Tchaikovsky", premiereYear = 1877, style = "Classical"
                     ),
            BalletDto(
                    id = 2, title = "Giselle", originalTitle = "Giselle", composer = "Adolphe Adam",
                    premiereYear = 1841, style = "Romantic"
                     )
                                      )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { repository.getSavedStyles() } returns setOf("Classical", "Romantic")
        coEvery { repository.getBallets() } returns Result.success(sampleBallets)
        every { repository.isFavorite(1) } returns true
        every { repository.isFavorite(2) } returns false
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadBallets updates uiState with ballets and styles`() = runTest {
        val viewModel = CatalogViewModel(repository)

        viewModel.uiState.test {
            val initialState = awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()

            val successState = awaitItem()
            assertEquals(2, successState.fullBallets.size)
            assertEquals("Swan Lake", successState.fullBallets.first().title)
            assertFalse(successState.isLoading)
        }
    }

    @Test
    fun `search query filters ballets correctly`() = runTest {
        val viewModel = CatalogViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onSearchQueryChanged("Swan")

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(1, state.filteredBallets.size)
            assertEquals("Swan Lake", state.filteredBallets.first().title)
        }
    }

    @Test
    fun `filtering by favorites returns only favorite ballets`() = runTest {
        val viewModel = CatalogViewModel(repository)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onFilterFavoritesToggled(true)

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(1, state.filteredBallets.size)
            assertTrue(state.filteredBallets.any { it.id == 1 })
        }
    }
}
