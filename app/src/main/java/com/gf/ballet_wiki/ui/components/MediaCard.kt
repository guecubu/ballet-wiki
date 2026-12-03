package com.gf.ballet_wiki.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gf.ballet_wiki.R
import com.gf.ballet_wiki.ui.theme.BodoniModaFontFamily
import com.gf.ballet_wiki.ui.theme.PlusJakartaSansFontFamily

enum class MediaCardType {
    STANDARD,
    HERO,
    LANDSCAPE
}

@Composable
fun MediaCard(
        title: String,
        composer: String,
        imageUrl: String?,
        modifier: Modifier = Modifier,
        originalTitle: String? = null,
        eraBadge: String? = null,
        actsText: String? = null,
        cardType: MediaCardType = MediaCardType.STANDARD,
        isFavorite: Boolean = false,
        onFavoriteToggle: (() -> Unit)? = null,
        onClick: () -> Unit = {}
             ) {
    val containerColor = when (cardType) {
        MediaCardType.HERO -> colorResource(id = R.color.ballet_rose_container)
        MediaCardType.LANDSCAPE -> colorResource(id = R.color.ballet_surface_container_lowest)
        MediaCardType.STANDARD -> colorResource(id = R.color.ballet_surface_container)
    }

    Card(
            modifier = modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClick),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, colorResource(id = R.color.ballet_stroke_outline)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor)
        ) {
        when (cardType) {
            MediaCardType.LANDSCAPE -> LandscapeCardContent(
                    title = title,
                    originalTitle = originalTitle,
                    composer = composer,
                    imageUrl = imageUrl,
                    eraBadge = eraBadge,
                    actsText = actsText,
                    onFavoriteToggle = onFavoriteToggle
                                                           )

            MediaCardType.HERO -> HeroCardContent(
                    title = title,
                    originalTitle = originalTitle,
                    composer = composer,
                    imageUrl = imageUrl,
                    eraBadge = eraBadge,
                    actsText = actsText,
                    onFavoriteToggle = onFavoriteToggle
                                                 )

            MediaCardType.STANDARD -> StandardCardContent(
                    title = title,
                    originalTitle = originalTitle,
                    composer = composer,
                    imageUrl = imageUrl,
                    eraBadge = eraBadge,
                    actsText = actsText,
                    onFavoriteToggle = onFavoriteToggle
                                                         )
        }
    }
}

@Composable
private fun StandardCardContent(
        title: String,
        originalTitle: String?,
        composer: String,
        imageUrl: String?,
        eraBadge: String?,
        actsText: String?,
        onFavoriteToggle: (() -> Unit)?
                               ) {
    val scrimCenter = colorResource(id = R.color.ballet_scrim_gradient_center)
    val scrimEnd = colorResource(id = R.color.ballet_scrim_gradient_end)

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
                modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.75f)
           ) {
            BalletAsyncImage(
                    model = imageUrl,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                            )

            // Scrim Overlay matching scrim_card_bottom.xml
            Box(
                    modifier = Modifier
                            .fillMaxSize()
                            .background(
                                    Brush.verticalGradient(
                                            colorStops = arrayOf(
                                                    0.0f to scrimCenter,
                                                    0.75f to scrimCenter,
                                                    1.0f to scrimEnd
                                                                )
                                                          )
                                       )
               )

            // Era Badge top-left
            if (!eraBadge.isNullOrBlank()) {
                Surface(
                        shape = CircleShape,
                        color = colorResource(id = R.color.ballet_badge_era_bg),
                        border = BorderStroke(
                                1.dp, colorResource(id = R.color.ballet_badge_era_stroke)
                                             ),
                        modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                       ) {
                    Text(
                            text = eraBadge,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.04.sp,
                            color = colorResource(id = R.color.ballet_badge_era_text)
                        )
                }
            }

            // Favorite button top-right
            if (onFavoriteToggle != null) {
                Surface(
                        shape = CircleShape,
                        color = colorResource(id = R.color.ballet_surface_variant),
                        border = BorderStroke(
                                1.dp, colorResource(id = R.color.ballet_stroke_outline)
                                             ),
                        modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(28.dp)
                                .clickable(onClick = onFavoriteToggle)
                       ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                                painter = painterResource(id = R.drawable.ic_filter_heart),
                                contentDescription = "Favorito / Selección",
                                tint = colorResource(id = R.color.ballet_gold_primary),
                                modifier = Modifier.size(14.dp)
                            )
                    }
                }
            }
        }

        // Text Content matching item_ballet.xml exactly
        Column(
                modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
              ) {
            Text(
                    text = title,
                    fontFamily = BodoniModaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = colorResource(id = R.color.ballet_text_high_emphasis),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

            if (!originalTitle.isNullOrBlank() && !originalTitle.equals(title, ignoreCase = true)) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                        text = originalTitle,
                        fontFamily = BodoniModaFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = 12.sp,
                        color = colorResource(id = R.color.ballet_text_medium_emphasis),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                    text = composer,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 11.sp,
                    color = colorResource(id = R.color.ballet_text_medium_emphasis),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = colorResource(id = R.color.ballet_stroke_outline))

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
               ) {
                Text(
                        text = actsText ?: "",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = colorResource(id = R.color.ballet_rose_accent)
                    )
                Icon(
                        painter = painterResource(id = R.drawable.ic_arrow_right),
                        contentDescription = null,
                        tint = colorResource(id = R.color.ballet_gold_primary),
                        modifier = Modifier.size(14.dp)
                    )
            }
        }
    }
}

@Composable
private fun HeroCardContent(
        title: String,
        originalTitle: String?,
        composer: String,
        imageUrl: String?,
        eraBadge: String?,
        actsText: String?,
        onFavoriteToggle: (() -> Unit)?
                           ) {
    val heroCenter = colorResource(id = R.color.ballet_scrim_gradient_hero_center)
    val heroEnd = colorResource(id = R.color.ballet_scrim_gradient_hero_end)

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
                modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
           ) {
            BalletAsyncImage(
                    model = imageUrl,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                            )

            // Scrim Overlay matching scrim_card_hero_bottom.xml
            Box(
                    modifier = Modifier
                            .fillMaxSize()
                            .background(
                                    Brush.verticalGradient(
                                            colorStops = arrayOf(
                                                    0.0f to Color.Transparent,
                                                    0.75f to heroCenter,
                                                    1.0f to heroEnd
                                                                )
                                                          )
                                       )
               )

            if (!eraBadge.isNullOrBlank()) {
                Surface(
                        shape = CircleShape,
                        color = colorResource(id = R.color.ballet_badge_era_bg),
                        border = BorderStroke(
                                1.dp, colorResource(id = R.color.ballet_badge_era_stroke)
                                             ),
                        modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                       ) {
                    Text(
                            text = eraBadge,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.04.sp,
                            color = colorResource(id = R.color.ballet_badge_era_text)
                        )
                }
            }

            if (onFavoriteToggle != null) {
                Surface(
                        shape = CircleShape,
                        color = colorResource(id = R.color.ballet_surface_variant),
                        border = BorderStroke(
                                1.dp, colorResource(id = R.color.ballet_stroke_outline)
                                             ),
                        modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .size(32.dp)
                                .clickable(onClick = onFavoriteToggle)
                       ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                                painter = painterResource(id = R.drawable.ic_filter_heart),
                                contentDescription = "Favorito / Selección",
                                tint = colorResource(id = R.color.ballet_gold_primary),
                                modifier = Modifier.size(16.dp)
                            )
                    }
                }
            }
        }

        Column(
                modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
              ) {
            Text(
                    text = title,
                    fontFamily = BodoniModaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = colorResource(id = R.color.ballet_text_high_emphasis),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

            if (!originalTitle.isNullOrBlank() && !originalTitle.equals(title, ignoreCase = true)) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                        text = originalTitle,
                        fontFamily = BodoniModaFontFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = 13.sp,
                        color = colorResource(id = R.color.ballet_text_medium_emphasis),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                    text = composer,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    color = colorResource(id = R.color.ballet_text_medium_emphasis),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = colorResource(id = R.color.ballet_stroke_outline))

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
               ) {
                Text(
                        text = actsText ?: "",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = colorResource(id = R.color.ballet_rose_accent)
                    )
                Icon(
                        painter = painterResource(id = R.drawable.ic_arrow_right),
                        contentDescription = null,
                        tint = colorResource(id = R.color.ballet_gold_primary),
                        modifier = Modifier.size(16.dp)
                    )
            }
        }
    }
}

@Composable
private fun LandscapeCardContent(
        title: String,
        originalTitle: String?,
        composer: String,
        imageUrl: String?,
        eraBadge: String?,
        actsText: String?,
        onFavoriteToggle: (() -> Unit)?
                                ) {
    Row(
            modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
       ) {
        Box(
                modifier = Modifier
                        .width(140.dp)
                        .fillMaxHeight()
           ) {
            BalletAsyncImage(
                    model = imageUrl,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                            )

            if (!eraBadge.isNullOrBlank()) {
                Surface(
                        shape = CircleShape,
                        color = colorResource(id = R.color.ballet_badge_era_bg),
                        border = BorderStroke(
                                1.dp, colorResource(id = R.color.ballet_badge_era_stroke)
                                             ),
                        modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                       ) {
                    Text(
                            text = eraBadge,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.04.sp,
                            color = colorResource(id = R.color.ballet_badge_era_text)
                        )
                }
            }
        }

        Column(
                modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
              ) {
            Column {
                Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                   ) {
                    Text(
                            text = title,
                            fontFamily = BodoniModaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = colorResource(id = R.color.ballet_text_high_emphasis),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                    if (onFavoriteToggle != null) {
                        Surface(
                                shape = CircleShape,
                                color = colorResource(id = R.color.ballet_surface_variant),
                                border = BorderStroke(
                                        1.dp, colorResource(
                                        id = R.color.ballet_stroke_outline
                                                           )
                                                     ),
                                modifier = Modifier
                                        .size(28.dp)
                                        .clickable(onClick = onFavoriteToggle)
                               ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                        painter = painterResource(id = R.drawable.ic_filter_heart),
                                        contentDescription = "Favorito / Selección",
                                        tint = colorResource(id = R.color.ballet_gold_primary),
                                        modifier = Modifier.size(14.dp)
                                    )
                            }
                        }
                    }
                }

                if (!originalTitle.isNullOrBlank() && !originalTitle.equals(
                                title, ignoreCase = true
                                                                           )
                ) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                            text = originalTitle,
                            fontFamily = BodoniModaFontFamily,
                            fontStyle = FontStyle.Italic,
                            fontSize = 12.sp,
                            color = colorResource(id = R.color.ballet_text_medium_emphasis),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                        text = composer,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 11.sp,
                        color = colorResource(id = R.color.ballet_text_medium_emphasis),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
            }

            Column {
                HorizontalDivider(color = colorResource(id = R.color.ballet_stroke_outline))
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                   ) {
                    Text(
                            text = actsText ?: "",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = colorResource(id = R.color.ballet_rose_accent)
                        )
                    Icon(
                            painter = painterResource(id = R.drawable.ic_arrow_right),
                            contentDescription = null,
                            tint = colorResource(id = R.color.ballet_gold_primary),
                            modifier = Modifier.size(14.dp)
                        )
                }
            }
        }
    }
}
