package com.gf.ballet_wiki.screens.catalog

import com.gf.ballet_wiki.data.remote.dto.BalletDto

data class CatalogState(
        val fullBallets: List<BalletDto> = emptyList(),
        val filteredBallets: List<BalletDto> = emptyList(),
        val availableStyles: Set<String> = emptySet(),
        val selectedStyles: Set<String> = emptySet(),
        val searchQuery: String = "",
        val filterOnlyFavorites: Boolean = false,
        val favoriteIds: Set<Int> = emptySet(),
        val isLoading: Boolean = false,
        val isRefreshing: Boolean = false,
        val isError: Boolean = false,
        val errorMessage: String? = null
                       )
