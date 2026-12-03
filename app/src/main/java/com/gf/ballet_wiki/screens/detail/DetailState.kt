package com.gf.ballet_wiki.screens.detail

import com.gf.ballet_wiki.data.local.ComposerEntity
import com.gf.ballet_wiki.data.local.EuropeanaEntity
import com.gf.ballet_wiki.data.remote.dto.BalletDto

data class DetailState(
        val ballet: BalletDto? = null,
        val isFavorite: Boolean = false,
        val translatedTitle: String? = null,
        val isTranslating: Boolean = false,
        val composerInfo: ComposerEntity? = null,
        val europeanaMedia: List<EuropeanaEntity> = emptyList(),
        val isLoading: Boolean = false,
        val isError: Boolean = false,
        val errorMessage: String? = null
                      )
