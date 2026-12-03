package com.gf.ballet_wiki.screens.detail

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.gf.ballet_wiki.ui.components.BalletAsyncImage
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import coil.request.ImageRequest
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.gf.ballet_wiki.R
import com.gf.ballet_wiki.data.local.EuropeanaEntity
import com.gf.ballet_wiki.screens.AppViewModelProvider
import com.gf.ballet_wiki.ui.components.MediaViewerSheet
import com.gf.ballet_wiki.ui.theme.BodoniModaFontFamily
import com.gf.ballet_wiki.ui.theme.PlusJakartaSansFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
        workId: Int,
        onNavigateBack: () -> Unit,
        onOpenNotes: (workId: Int, title: String) -> Unit,
        modifier: Modifier = Modifier,
        viewModel: DetailViewModel = viewModel(factory = AppViewModelProvider.Factory)
                ) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var selectedMediaForZoom by remember { mutableStateOf<EuropeanaEntity?>(null) }

    LaunchedEffect(workId) {
        viewModel.loadBalletDetail(workId)
    }

    Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                        title = {
                            Text(
                                    text = state.ballet?.title ?: "Detalle de la Obra",
                                    fontFamily = BodoniModaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                        },
                        navigationIcon = {
                            IconButton(onClick = onNavigateBack) {
                                Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Volver"
                                    )
                            }
                        },
                        actions = {
                            IconButton(onClick = viewModel::toggleFavorite) {
                                Icon(
                                        imageVector = if (state.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Favorito",
                                        tint = if (state.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                                                                  )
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

                state.isError || state.ballet == null -> {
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
                        Button(onClick = { viewModel.loadBalletDetail(workId) }) {
                            Text("Reintentar")
                        }
                    }
                }

                else -> {
                    val ballet = state.ballet!!
                    Column(
                            modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                          ) {
                        // 1. HERO PARALLAX COVER + BADGES
                        Box(
                                modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                           ) {
                            BalletAsyncImage(
                                    model = ballet.multimedia?.coverImageUrl,
                                    contentDescription = ballet.title,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                            )

                            // Scrim overlay matching scrim_hero_detail.xml
                            val scrimDetailCenter =
                                    colorResource(id = R.color.ballet_scrim_gradient_center_detail)
                            val scrimDetailEnd =
                                    colorResource(id = R.color.ballet_scrim_gradient_end_detail)

                            Box(
                                    modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                    Brush.verticalGradient(
                                                            colorStops = arrayOf(
                                                                    0.0f to Color.Transparent,
                                                                    0.50f to scrimDetailCenter,
                                                                    1.0f to scrimDetailEnd
                                                                                )
                                                                          )
                                                       )
                               )

                            // Floating Badges at bottom of cover
                            Row(
                                    modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                               ) {
                                if (!ballet.style.isNullOrBlank()) {
                                    Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                           ) {
                                        Text(
                                                text = ballet.style,
                                                modifier = Modifier.padding(
                                                        horizontal = 14.dp, vertical = 6.dp
                                                                           ),
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                    }
                                }

                                if (!ballet.epochPeriod.isNullOrBlank()) {
                                    Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                           ) {
                                        Text(
                                                text = ballet.epochPeriod,
                                                modifier = Modifier.padding(
                                                        horizontal = 12.dp, vertical = 6.dp
                                                                           ),
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                    }
                                }

                                if (!ballet.difficultyLevel.isNullOrBlank()) {
                                    Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                           ) {
                                        Text(
                                                text = ballet.difficultyLevel,
                                                modifier = Modifier.padding(
                                                        horizontal = 12.dp, vertical = 6.dp
                                                                           ),
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                    }
                                }
                            }
                        }

                        // 2. EDITORIAL SHEET CARD
                        Card(
                                modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                            ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                // Title Row
                                Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Bottom
                                   ) {
                                    Text(
                                            text = state.translatedTitle ?: ballet.title,
                                            fontFamily = BodoniModaFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 28.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                    Text(
                                            text = "${ballet.acts} Actos",
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(start = 12.dp)
                                        )
                                }

                                if (!ballet.originalTitle.isNullOrBlank() && !ballet.originalTitle.equals(
                                                ballet.title, ignoreCase = true
                                                                                                         )
                                ) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                            text = ballet.originalTitle,
                                            fontFamily = BodoniModaFontFamily,
                                            fontStyle = FontStyle.Italic,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                val choreographerText =
                                        ballet.originalChoreographer?.takeIf { it.isNotBlank() }
                                        ?: "Ballet"
                                Text(
                                        text = "${ballet.composer} • $choreographerText",
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                                // Box Premiere
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                            imageVector = Icons.Default.DateRange,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                                text = "Estreno: ${ballet.premiereYear}",
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        if (!ballet.premiereLocation.isNullOrBlank()) {
                                            Text(
                                                    text = ballet.premiereLocation,
                                                    fontFamily = PlusJakartaSansFontFamily,
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                        }
                                    }
                                }

                                // Box Genre / Traditions / Schools
                                val genreList = ballet.genre.orEmpty().filter { it.isNotBlank() }
                                val traditionsList =
                                        ballet.traditions.orEmpty().filter { it.isNotBlank() }
                                val schoolsList =
                                        ballet.schools.orEmpty().filter { it.isNotBlank() }

                                if (genreList.isNotEmpty() || traditionsList.isNotEmpty() || schoolsList.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    Spacer(modifier = Modifier.height(12.dp))

                                    if (genreList.isNotEmpty()) {
                                        Text(
                                                text = "Género: ${genreList.joinToString(" • ")}",
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }

                                    if (traditionsList.isNotEmpty()) {
                                        Text(
                                                text = "Tradición:",
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                                modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                           ) {
                                            traditionsList.forEach { tradition ->
                                                Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                                        modifier = Modifier.padding(bottom = 4.dp)
                                                       ) {
                                                    Text(
                                                            text = tradition,
                                                            modifier = Modifier.padding(
                                                                    horizontal = 8.dp,
                                                                    vertical = 4.dp
                                                                                       ),
                                                            fontFamily = PlusJakartaSansFontFamily,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }

                                    if (schoolsList.isNotEmpty()) {
                                        Text(
                                                text = "Escuelas:",
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                                modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                           ) {
                                            schoolsList.forEach { school ->
                                                Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                                        modifier = Modifier.padding(bottom = 4.dp)
                                                       ) {
                                                    Text(
                                                            text = school,
                                                            modifier = Modifier.padding(
                                                                    horizontal = 8.dp,
                                                                    vertical = 4.dp
                                                                                       ),
                                                            fontFamily = PlusJakartaSansFontFamily,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                                        )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Personal Notes Action Button
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(
                                        onClick = { onOpenNotes(ballet.id, ballet.title) },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary
                                                                            )
                                      ) {
                                    Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                            text = "Ver / Añadir Notas Personales",
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                }
                            }
                        }

                        // 3. SYNOPSIS & PLOT SECTION
                        if (!ballet.synopsis.isNullOrBlank()) {
                            DetailSectionCard(title = "Sinopsis y argumento") {
                                Text(
                                        text = ballet.synopsis,
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 14.sp,
                                        lineHeight = 22.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                            }
                        }

                        // 4. HISTORY & EVOLUTION SECTION
                        if (!ballet.historyAndEvolution.isNullOrBlank()) {
                            DetailSectionCard(title = "Historia y evolución") {
                                Text(
                                        text = ballet.historyAndEvolution,
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontSize = 14.sp,
                                        lineHeight = 22.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                            }
                        }

                        // 5. HISTORICAL PERFORMANCES TIMELINE
                        val performances = ballet.historicalPerformances.orEmpty()
                        if (performances.isNotEmpty()) {
                            DetailSectionCard(title = "Representaciones históricas") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    performances.forEachIndexed { index, perf ->
                                        val cardBg =
                                                if (index % 2 == 0) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer
                                        Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = cardBg,
                                                modifier = Modifier.fillMaxWidth()
                                               ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = MaterialTheme.colorScheme.primaryContainer
                                                           ) {
                                                        Text(
                                                                text = perf.year.toString(),
                                                                modifier = Modifier.padding(
                                                                        horizontal = 8.dp,
                                                                        vertical = 4.dp
                                                                                           ),
                                                                fontFamily = PlusJakartaSansFontFamily,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 12.sp,
                                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                                            )
                                                    }
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Text(
                                                            text = "${perf.company} • ${perf.theater}",
                                                            fontFamily = PlusJakartaSansFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 13.sp,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                }
                                                if (perf.choreographer.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Text(
                                                            text = "Coreografía: ${perf.choreographer}",
                                                            fontFamily = PlusJakartaSansFontFamily,
                                                            fontSize = 11.sp,
                                                            color = MaterialTheme.colorScheme.secondary
                                                        )
                                                }
                                                if (perf.relevance.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                            text = perf.relevance,
                                                            fontFamily = PlusJakartaSansFontFamily,
                                                            fontStyle = FontStyle.Italic,
                                                            fontSize = 12.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 6. PROMINENT COMPANIES (WITH URL LAUNCHER)
                        val companies = ballet.prominentCompanies.orEmpty()
                        if (companies.isNotEmpty()) {
                            DetailSectionCard(title = "Compañías prominentes") {
                                Column {
                                    companies.forEachIndexed { index, company ->
                                        Row(
                                                modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                           ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                        text = company.name,
                                                        fontFamily = PlusJakartaSansFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                Text(
                                                        text = company.country,
                                                        fontFamily = PlusJakartaSansFontFamily,
                                                        fontSize = 12.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                            }
                                            if (company.officialUrl.isNotBlank()) {
                                                IconButton(
                                                        onClick = {
                                                            val rawUrl = company.officialUrl.trim()
                                                            val validUrl = if (!rawUrl.startsWith(
                                                                            "http://"
                                                                                                 ) && !rawUrl.startsWith(
                                                                            "https://"
                                                                                                                        )
                                                            ) "https://$rawUrl"
                                                            else rawUrl
                                                            try {
                                                                context.startActivity(
                                                                        Intent(
                                                                                Intent.ACTION_VIEW,
                                                                                Uri.parse(validUrl)
                                                                              )
                                                                                     )
                                                            }
                                                            catch (_: Exception) {
                                                                Toast.makeText(
                                                                        context,
                                                                        "No se pudo abrir el sitio web",
                                                                        Toast.LENGTH_SHORT
                                                                              ).show()
                                                            }
                                                        }
                                                          ) {
                                                    Icon(
                                                            painter = painterResource(
                                                                    id = R.drawable.ic_open_in_new
                                                                                     ),
                                                            contentDescription = "Abrir sitio web",
                                                            tint = MaterialTheme.colorScheme.secondary,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                }
                                            }
                                        }
                                        if (index < companies.size - 1) {
                                            HorizontalDivider(
                                                    color = MaterialTheme.colorScheme.outline
                                                             )
                                        }
                                    }
                                }
                            }
                        }

                        // 7. CHARACTERS CHIPS SECTION
                        val chars = ballet.characters.orEmpty().filter { it.isNotBlank() }
                        if (chars.isNotEmpty()) {
                            DetailSectionCard(title = "Personajes principales") {
                                Row(
                                        modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                   ) {
                                    val chipColors = listOf(
                                            MaterialTheme.colorScheme.primaryContainer,
                                            MaterialTheme.colorScheme.secondaryContainer,
                                            MaterialTheme.colorScheme.surfaceVariant
                                                           )
                                    chars.forEachIndexed { index, character ->
                                        Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = chipColors[index % chipColors.size],
                                                modifier = Modifier.padding(bottom = 6.dp)
                                               ) {
                                            Text(
                                                    text = character,
                                                    modifier = Modifier.padding(
                                                            horizontal = 12.dp, vertical = 6.dp
                                                                               ),
                                                    fontFamily = PlusJakartaSansFontFamily,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                        }
                                    }
                                }
                            }
                        }

                        // 8. KEY VARIATIONS SECTION
                        val variations = ballet.keyVariations.orEmpty().filter { it.isNotBlank() }
                        if (variations.isNotEmpty()) {
                            DetailSectionCard(title = "Variaciones clave") {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    variations.forEach { variation ->
                                        Text(
                                                text = "• $variation",
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                    }
                                }
                            }
                        }

                        // 9. OPEN OPUS COMPOSER INFO CARD
                        state.composerInfo?.let { composer ->
                            DetailSectionCard(title = "Información del compositor (Open Opus)") {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!composer.portrait.isNullOrBlank()) {
                                        BalletAsyncImage(
                                                model = composer.portrait,
                                                contentDescription = composer.completeName,
                                                modifier = Modifier
                                                        .size(64.dp)
                                                        .clip(CircleShape),
                                                contentScale = ContentScale.Crop
                                                        )
                                        Spacer(modifier = Modifier.width(16.dp))
                                    }
                                    Column {
                                        Text(
                                                text = composer.completeName ?: composer.name,
                                                fontFamily = BodoniModaFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp
                                            )
                                        Text(
                                                text = "Vida: ${composer.birth ?: "?"} - ${composer.death ?: "?"}",
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        Text(
                                                text = "Época: ${composer.epoch ?: "Clásica"}",
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                    }
                                }
                            }
                        }

                        // 10. EUROPEANA DIGITAL COLLECTION GALLERY
                        if (state.europeanaMedia.isNotEmpty()) {
                            DetailSectionCard(title = "Colección digital (Europeana)") {
                                LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        contentPadding = PaddingValues(horizontal = 4.dp)
                                       ) {
                                    items(state.europeanaMedia) { item ->
                                        val imgUrl = item.previewUrl ?: item.highResUrl
                                        Card(
                                                modifier = Modifier
                                                        .size(130.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable { selectedMediaForZoom = item },
                                                elevation = CardDefaults.cardElevation(
                                                        defaultElevation = 2.dp
                                                                                      )
                                            ) {
                                            BalletAsyncImage(
                                                    model = imgUrl,
                                                    contentDescription = item.title,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }

            // Image Zoom / Media Viewer Sheet
            selectedMediaForZoom?.let { media ->
                MediaViewerSheet(
                        imageUrl = media.highResUrl ?: media.previewUrl,
                        title = media.title,
                        attribution = media.dataProvider ?: media.creator,
                        onDismiss = { selectedMediaForZoom = null }
                                )
            }
        }
    }
}

@Composable
private fun DetailSectionCard(
        title: String,
        content: @Composable () -> Unit
                             ) {
    Card(
            modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                    text = title,
                    fontFamily = BodoniModaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}
