package com.gf.ballet_wiki.utils

import android.content.Context
import android.widget.ImageView
import coil.ImageLoader
import coil.disk.DiskCache
import coil.dispose
import coil.load
import coil.memory.MemoryCache
import com.gf.ballet_wiki.R
import okhttp3.OkHttpClient

object CoilImageLoader {

    @Volatile
    private var imageLoader: ImageLoader? = null

    fun get(context: Context): ImageLoader {
        return imageLoader ?: synchronized(this) {
            imageLoader ?: run {
                val okHttpClient = OkHttpClient.Builder()
                        .followRedirects(true)
                        .followSslRedirects(true)
                        .addInterceptor { chain ->
                            val request = chain.request().newBuilder()
                                    .header(
                                            "User-Agent",
                                            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 BalletReference/1.0"
                                           )
                                    .build()
                            chain.proceed(request)
                        }
                        .build()

                ImageLoader.Builder(context.applicationContext)
                        .okHttpClient(okHttpClient)
                        .memoryCache {
                            MemoryCache.Builder(context.applicationContext)
                                    .maxSizePercent(0.25)
                                    .build()
                        }
                        .diskCache {
                            DiskCache.Builder()
                                    .directory(
                                            context.applicationContext.cacheDir.resolve(
                                                    "image_cache"
                                                                                       )
                                              )
                                    .maxSizeBytes(1024L * 1024L * 250L)
                                    .build()
                        }
                        .crossfade(true)
                        .build().also { imageLoader = it }
            }
        }
    }
}

fun ImageView.loadUrl(url: String?, placeholderResId: Int = R.drawable.bg_image_placeholder) {
    if (url.isNullOrBlank()) {
        this.dispose()
        setImageResource(placeholderResId)
        return
    }
    this.load(url, CoilImageLoader.get(context)) {
        crossfade(300)
        placeholder(placeholderResId)
        error(placeholderResId)
        placeholderMemoryCacheKey(url)
    }
}

fun ImageView.loadUrlWithThumbnail(
        highResUrl: String?,
        thumbnailUrl: String?,
        placeholderResId: Int = R.drawable.bg_image_placeholder
                                  ) {
    val primaryUrl = highResUrl?.takeIf { it.isNotBlank() } ?: thumbnailUrl
    if (primaryUrl.isNullOrBlank()) {
        this.dispose()
        setImageResource(placeholderResId)
        return
    }
    val fallbackUrl = thumbnailUrl?.takeIf { it.isNotBlank() && it != primaryUrl }
    this.load(primaryUrl, CoilImageLoader.get(context)) {
        crossfade(300)
        placeholder(placeholderResId)
        error(placeholderResId)
        if (!fallbackUrl.isNullOrBlank()) {
            placeholderMemoryCacheKey(fallbackUrl)
            listener(
                    onError = { _, _ ->
                        this@loadUrlWithThumbnail.load(fallbackUrl, CoilImageLoader.get(context)) {
                            crossfade(200)
                            placeholder(placeholderResId)
                            error(placeholderResId)
                        }
                    }
                    )
        }
    }
}
