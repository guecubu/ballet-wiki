package com.gf.ballet_wiki.screens.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gf.ballet_wiki.data.repository.BalletRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DetailViewModel(
        private val repository: BalletRepository
                     ) : ViewModel() {

    private val _uiState = MutableStateFlow(DetailState())
    val uiState: StateFlow<DetailState> = _uiState.asStateFlow()

    fun loadBalletDetail(workId: Int) {
        if (workId == -1) return

        repository.setLastViewedWorkId(workId)
        _uiState.update { it.copy(isLoading = true, isError = false) }

        viewModelScope.launch {
            val result = repository.getBalletById(workId)
            result.onSuccess { ballet ->
                val isFav = repository.isFavorite(workId)
                _uiState.update { state ->
                    state.copy(
                            ballet = ballet,
                            isFavorite = isFav,
                            isLoading = false,
                            isError = false
                              )
                }

                // Load Open Opus composer info
                loadComposerInfo(ballet.composer)

                // Load Europeana media info
                loadEuropeanaMedia(ballet.id)
            }.onFailure { error ->
                _uiState.update { state ->
                    state.copy(
                            isLoading = false,
                            isError = true,
                            errorMessage = error.localizedMessage
                              )
                }
            }
        }
    }

    fun toggleFavorite() {
        val currentBallet = uiState.value.ballet ?: return
        val isFavNow = repository.toggleFavorite(currentBallet.id)
        _uiState.update { it.copy(isFavorite = isFavNow) }
    }

    fun updateTranslatedTitle(translated: String) {
        _uiState.update { it.copy(translatedTitle = translated, isTranslating = false) }
    }

    fun setTranslating(translating: Boolean) {
        _uiState.update { it.copy(isTranslating = translating) }
    }

    private fun loadComposerInfo(composerName: String) {
        viewModelScope.launch {
            val composers = repository.getCachedComposers(composerName)
            val firstComposer = composers.firstOrNull()
            if (firstComposer != null) {
                _uiState.update { it.copy(composerInfo = firstComposer) }
            }
        }
    }

    private fun loadEuropeanaMedia(workId: Int) {
        viewModelScope.launch {
            val mediaList = repository.getCachedEuropeanaRecords(workId)
            _uiState.update { it.copy(europeanaMedia = mediaList) }
        }
    }
}
