package com.gf.ballet_wiki.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.gf.ballet_wiki.R
import com.gf.ballet_wiki.utils.CoilImageLoader

/**
 * Centralized, clean, reusable AsyncImage component for the entire application.
 * Encapsulates CoilImageLoader (with custom User-Agent for Wikimedia/Wikipedia CDN),
 * crossfade, and the full-bounds placeholder matching bg_image_placeholder.xml.
 */
@Composable
fun BalletAsyncImage(
        model: Any?,
        contentDescription: String?,
        modifier: Modifier = Modifier,
        contentScale: ContentScale = ContentScale.Crop
                    ) {
    val context = LocalContext.current
    val imageRequest = remember(model) {
        ImageRequest.Builder(context)
                .data(model)
                .crossfade(300)
                .build()
    }

    SubcomposeAsyncImage(
            model = imageRequest,
            imageLoader = CoilImageLoader.get(context),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            loading = {
                PlaceholderState()
            },
            error = {
                PlaceholderState()
            }
                        )
}

@Composable
private fun PlaceholderState() {
    Box(
            modifier = Modifier
                    .fillMaxSize()
                    .background(colorResource(id = R.color.ballet_logo_bg)),
            contentAlignment = Alignment.Center
       ) {
        Image(
                painter = painterResource(id = R.drawable.ic_ballet_logo),
                contentDescription = null,
                modifier = Modifier
                        .size(64.dp)
                        .alpha(0.5f),
                contentScale = ContentScale.Fit
             )
    }
}
