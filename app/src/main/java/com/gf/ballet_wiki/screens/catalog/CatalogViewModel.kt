package com.gf.ballet_wiki.screens.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gf.ballet_wiki.data.remote.dto.BalletDto
import com.gf.ballet_wiki.data.repository.BalletRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CatalogViewModel(
        private val repository: BalletRepository
                      ) : ViewModel() {

    private val _uiState = MutableStateFlow(CatalogState())
    val uiState: StateFlow<CatalogState> = _uiState.asStateFlow()

    init {
        val cachedStyles = repository.getSavedStyles()
        if (cachedStyles.isNotEmpty()) {
            _uiState.update { it.copy(availableStyles = cachedStyles) }
        }
        loadBallets()
    }

    fun loadBallets(isRefresh: Boolean = false) {
        if (isRefresh) {
            _uiState.update { it.copy(isRefreshing = true, isError = false) }
        }
        else {
            _uiState.update { it.copy(isLoading = true, isError = false) }
        }

        viewModelScope.launch {
            val result = repository.getBallets()
            result.onSuccess { ballets ->
                val extractedStyles = ballets.asSequence()
                        .mapNotNull { it.style?.trim() }
                        .filter { it.isNotBlank() }
                        .toSet()

                if (extractedStyles.isNotEmpty()) {
                    repository.saveStyles(extractedStyles)
                }

                val currentFavIds =
                        ballets.filter { repository.isFavorite(it.id) }.map { it.id }.toSet()

                _uiState.update { state ->
                    val updatedState = state.copy(
                            fullBallets = ballets,
                            availableStyles = if (extractedStyles.isNotEmpty()) extractedStyles else state.availableStyles,
                            favoriteIds = currentFavIds,
                            isLoading = false,
                            isRefreshing = false,
                            isError = false
                                                 )
                    updatedState.copy(filteredBallets = applyFilters(updatedState))
                }
            }.onFailure { error ->
                _uiState.update { state ->
                    state.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isError = true,
                            errorMessage = error.localizedMessage
                              )
                }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { state ->
            val updated = state.copy(searchQuery = query)
            updated.copy(filteredBallets = applyFilters(updated))
        }
    }

    fun onStyleToggled(style: String) {
        _uiState.update { state ->
            val newSelected = if (state.selectedStyles.contains(style)) {
                state.selectedStyles - style
            }
            else {
                state.selectedStyles + style
            }
            val updated = state.copy(selectedStyles = newSelected)
            updated.copy(filteredBallets = applyFilters(updated))
        }
    }

    fun onClearStyleFilters() {
        _uiState.update { state ->
            val updated = state.copy(selectedStyles = emptySet())
            updated.copy(filteredBallets = applyFilters(updated))
        }
    }

    fun onFilterFavoritesToggled(onlyFavorites: Boolean) {
        _uiState.update { state ->
            val updated = state.copy(filterOnlyFavorites = onlyFavorites)
            updated.copy(filteredBallets = applyFilters(updated))
        }
    }

    fun onFavoriteToggle(balletId: Int) {
        val isFav = repository.toggleFavorite(balletId)
        _uiState.update { state ->
            val newFavIds = if (isFav) {
                state.favoriteIds + balletId
            }
            else {
                state.favoriteIds - balletId
            }
            val updated = state.copy(favoriteIds = newFavIds)
            updated.copy(filteredBallets = applyFilters(updated))
        }
    }

    private fun applyFilters(state: CatalogState): List<BalletDto> {
        return state.fullBallets.filter { ballet ->
            val isFav = state.favoriteIds.contains(ballet.id)
            val matchesFav = !state.filterOnlyFavorites || isFav

            val query = state.searchQuery.trim()
            val matchesQuery = query.isEmpty() ||
                               ballet.title.contains(query, ignoreCase = true) ||
                               (!ballet.originalTitle.isNullOrBlank() && ballet.originalTitle.contains(
                                       query, ignoreCase = true
                                                                                                      )) ||
                               ballet.composer.contains(query, ignoreCase = true)

            val matchesStyle = state.selectedStyles.isEmpty() ||
                               state.selectedStyles.contains(ballet.style?.trim())

            matchesFav && matchesQuery && matchesStyle
        }
    }
}
