package com.gf.ballet_wiki.screens.catalog

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gf.ballet_wiki.R
import com.gf.ballet_wiki.data.remote.dto.BalletDto
import com.gf.ballet_wiki.screens.AppViewModelProvider
import com.gf.ballet_wiki.ui.components.AppBottomBar
import com.gf.ballet_wiki.ui.components.FilterChipRow
import com.gf.ballet_wiki.ui.components.MediaCard
import com.gf.ballet_wiki.ui.components.MediaCardType
import com.gf.ballet_wiki.ui.components.SearchBar
import com.gf.ballet_wiki.ui.theme.BodoniModaFontFamily
import com.gf.ballet_wiki.ui.theme.PlusJakartaSansFontFamily

/**
 * Parallax Animation Configuration Defaults for the Catalog Header.
 * Adjust these values to easily tweak collapse speed, thresholds, and mini-logo sizing.
 */
object CatalogHeaderAnimationDefaults {
    val MaxHeaderHeight: Dp = 108.dp        // Initial full height of top header container
    val MaxMiniLogoSize: Dp = 36.dp         // Max width & height of mini logo in search bar
    val MaxMiniLogoMarginEnd: Dp = 10.dp    // Margin between mini logo and search bar
    const val StartThreshold: Float =
            0.20f // Scroll threshold before mini logo starts appearing (20%)
    const val ScrollRangePx: Float =
            280f   // Scroll distance in pixels for full collapse transition
}

/**
 * Continuous scroll-driven state for the Header Parallax Animation.
 */
class CatalogHeaderState(
        private val gridState: LazyGridState
                        ) {
    /**
     * Raw collapse fraction between 0.0 (expanded) and 1.0 (collapsed).
     */
    val rawCollapseProgress: Float
        get() {
            if (gridState.firstVisibleItemIndex > 0) return 1.0f
            val offset = gridState.firstVisibleItemScrollOffset.toFloat()
            return (offset / CatalogHeaderAnimationDefaults.ScrollRangePx).coerceIn(0f, 1f)
        }

    /**
     * Smoothed progress applying the 20% start threshold (matches setupScrollParallaxMiniLogo).
     */
    val progress: Float
        get() {
            val raw = rawCollapseProgress
            val threshold = CatalogHeaderAnimationDefaults.StartThreshold
            return if (raw > threshold) {
                ((raw - threshold) / (1f - threshold)).coerceIn(0f, 1f)
            }
            else {
                0f
            }
        }

    val headerHeight: Dp
        get() = CatalogHeaderAnimationDefaults.MaxHeaderHeight * (1f - progress)

    val headerAlpha: Float
        get() = 1f - progress

    val miniLogoWidth: Dp
        get() = CatalogHeaderAnimationDefaults.MaxMiniLogoSize * progress

    val miniLogoMarginEnd: Dp
        get() = CatalogHeaderAnimationDefaults.MaxMiniLogoMarginEnd * progress

    val miniLogoAlpha: Float
        get() = progress

    val miniLogoScale: Float
        get() = progress
}

@Composable
fun rememberCatalogHeaderState(gridState: LazyGridState): CatalogHeaderState {
    return remember(gridState) {
        CatalogHeaderState(gridState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
        onBalletClick: (Int) -> Unit,
        onOpenNotesClick: () -> Unit,
        modifier: Modifier = Modifier,
        viewModel: CatalogViewModel = viewModel(factory = AppViewModelProvider.Factory)
                 ) {
    val state by viewModel.uiState.collectAsState()
    val gridState = rememberLazyGridState()
    val headerState = rememberCatalogHeaderState(gridState)

    Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                AppBottomBar(
                        isFavoritesFilterActive = state.filterOnlyFavorites,
                        onRepertoireClick = { viewModel.onFilterFavoritesToggled(false) },
                        onSelectionClick = { viewModel.onFilterFavoritesToggled(true) },
                        onNotesClick = onOpenNotesClick
                            )
            }
            ) { paddingValues ->
        Column(
                modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
              ) {
            // 1. COLLAPSIBLE TOP HEADER (Fades and collapses height continuously on scroll)
            if (headerState.headerHeight > 0.dp) {
                Box(
                        modifier = Modifier
                                .fillMaxWidth()
                                .height(headerState.headerHeight)
                                .clipToBounds()
                                .alpha(headerState.headerAlpha)
                   ) {
                    Row(
                            modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                       ) {
                        Image(
                                painter = painterResource(id = R.drawable.ic_ballet_logo),
                                contentDescription = "Logo En Pointe",
                                modifier = Modifier.size(72.dp)
                             )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                    text = "En Pointe",
                                    fontFamily = BodoniModaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 30.sp,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            Text(
                                    text = "Stories Behind the Steps",
                                    fontFamily = BodoniModaFontFamily,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                        }
                    }
                }
            }

            // 2. STICKY SEARCH ROW (Mini Logo continuously expands, fades & scales next to SearchBar)
            Row(
                    modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
               ) {
                if (headerState.miniLogoWidth > 0.dp) {
                    Image(
                            painter = painterResource(id = R.drawable.ic_ballet_logo),
                            contentDescription = "Mini Logo",
                            modifier = Modifier
                                    .width(headerState.miniLogoWidth)
                                    .height(CatalogHeaderAnimationDefaults.MaxMiniLogoSize)
                                    .alpha(headerState.miniLogoAlpha)
                                    .scale(headerState.miniLogoScale)
                                    .padding(end = headerState.miniLogoMarginEnd)
                         )
                }

                SearchBar(
                        searchQuery = state.searchQuery,
                        onQueryChange = viewModel::onSearchQueryChanged,
                        modifier = Modifier.weight(1f)
                         )
            }

            // 3. STICKY FILTER CHIPS ROW (Completely static and independent)
            FilterChipRow(
                    availableStyles = state.availableStyles,
                    selectedStyles = state.selectedStyles,
                    onStyleToggle = viewModel::onStyleToggled,
                    onClearStyles = viewModel::onClearStyleFilters,
                    modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                         )

            Spacer(modifier = Modifier.height(4.dp))

            // 4. CATALOG LIST GRID
            PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { viewModel.loadBallets(isRefresh = true) },
                    modifier = Modifier.fillMaxSize()
                            ) {
                when {
                    state.isLoading -> {
                        Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                           ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    state.isError -> {
                        Column(
                                modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                              ) {
                            Text(
                                    text = state.errorMessage
                                           ?: "Ocurrió un error al cargar la información.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = { viewModel.loadBallets() }) {
                                Text("Reintentar")
                            }
                        }
                    }

                    state.filteredBallets.isEmpty() -> {
                        Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                           ) {
                            Text(
                                    text = "No hay obras disponibles.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                        }
                    }

                    else -> {
                        LazyVerticalGrid(
                                state = gridState,
                                columns = GridCells.Fixed(2),
                                contentPadding = PaddingValues(
                                        start = 8.dp, end = 8.dp, top = 4.dp, bottom = 16.dp
                                                              ),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxSize()
                                        ) {
                            itemsIndexed(
                                    items = state.filteredBallets,
                                    key = { _, item -> item.id },
                                    span = { index, _ ->
                                        val cardType =
                                                getMediaCardType(index, state.filteredBallets)
                                        if (cardType == MediaCardType.HERO || cardType == MediaCardType.LANDSCAPE) {
                                            GridItemSpan(2)
                                        }
                                        else {
                                            GridItemSpan(1)
                                        }
                                    }
                                        ) { index, ballet ->
                                val cardType = getMediaCardType(index, state.filteredBallets)
                                val isFavorite = state.favoriteIds.contains(ballet.id)
                                val choreographer =
                                        ballet.originalChoreographer?.takeIf { it.isNotBlank() }
                                                ?.split(" ")?.last() ?: "Ballet"
                                val eraBadge = "${ballet.premiereYear} • $choreographer"

                                MediaCard(
                                        title = ballet.title,
                                        originalTitle = ballet.originalTitle,
                                        composer = ballet.composer,
                                        imageUrl = ballet.multimedia?.coverImageUrl,
                                        eraBadge = eraBadge,
                                        actsText = "${ballet.acts} Actos",
                                        cardType = cardType,
                                        isFavorite = isFavorite,
                                        onFavoriteToggle = {
                                            viewModel.onFavoriteToggle(
                                                    ballet.id
                                                                      )
                                        },
                                        onClick = { onBalletClick(ballet.id) },
                                        modifier = Modifier.padding(4.dp)
                                         )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun getMediaCardType(position: Int, ballets: List<BalletDto>): MediaCardType {
    if (position !in ballets.indices) return MediaCardType.STANDARD
    val ballet = ballets[position]
    val ratio = ballet.multimedia?.coverAspectRatio ?: 0.75

    if (ratio > 1.2) {
        return MediaCardType.HERO
    }

    if (isFullSpan(position, ballets)) {
        return MediaCardType.LANDSCAPE
    }

    return MediaCardType.STANDARD
}

private fun isFullSpan(position: Int, ballets: List<BalletDto>): Boolean {
    if (position !in ballets.indices) return false
    val ballet = ballets[position]
    val ratio = ballet.multimedia?.coverAspectRatio ?: 0.75

    if (ratio >= 0.9) return true

    var consecutiveStandards = 0
    var i = position
    while (i >= 0) {
        val r = ballets[i].multimedia?.coverAspectRatio ?: 0.75
        if (r >= 0.9 || (i < position && isPromotedByRule3(i, ballets))) break
        consecutiveStandards++
        i--
    }
    if (consecutiveStandards > 0 && consecutiveStandards % 3 == 0) return true

    var groupStart = position
    while (groupStart > 0) {
        val prevRatio = ballets[groupStart - 1].multimedia?.coverAspectRatio ?: 0.75
        if (prevRatio >= 0.9 || isPromotedByRule3(groupStart - 1, ballets)) break
        groupStart--
    }

    var groupSize = 0
    var idx = groupStart
    while (idx < ballets.size) {
        val r = ballets[idx].multimedia?.coverAspectRatio ?: 0.75
        if (r >= 0.9 || (idx > groupStart && isPromotedByRule3(idx, ballets))) break
        groupSize++
        idx++
    }

    val indexInGroup = position - groupStart
    return groupSize % 2 != 0 && indexInGroup == groupSize - 1
}

private fun isPromotedByRule3(position: Int, ballets: List<BalletDto>): Boolean {
    if (position !in ballets.indices) return false
    val ratio = ballets[position].multimedia?.coverAspectRatio ?: 0.75
    if (ratio >= 0.9) return false

    var consecutiveStandards = 0
    var i = position
    while (i >= 0) {
        val r = ballets[i].multimedia?.coverAspectRatio ?: 0.75
        if (r >= 0.9) break
        consecutiveStandards++
        i--
    }
    return consecutiveStandards > 0 && consecutiveStandards % 3 == 0
}
