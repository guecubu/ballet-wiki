package com.gf.ballet_wiki.activities

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.gf.ballet_wiki.R
import com.gf.ballet_wiki.adapters.MediaGalleryAdapter
import com.gf.ballet_wiki.data.local.ComposerEntity
import com.gf.ballet_wiki.data.local.EuropeanaEntity
import com.gf.ballet_wiki.data.remote.dto.BalletDto
import com.gf.ballet_wiki.data.repository.BalletRepository
import com.gf.ballet_wiki.databinding.ActivityDetailBinding
import com.gf.ballet_wiki.databinding.DialogImageZoomBinding
import com.gf.ballet_wiki.utils.DateStyle
import com.gf.ballet_wiki.utils.TranslationManager
import com.gf.ballet_wiki.utils.fixAllMaterialCardsRecursively
import com.gf.ballet_wiki.utils.loadUrl
import com.gf.ballet_wiki.utils.loadUrlWithThumbnail
import com.gf.ballet_wiki.utils.toLocalizedDate
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch
import kotlin.math.abs

class DetailActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_WORK_ID = "extra_work_id"
    }

    private lateinit var binding: ActivityDetailBinding
    private lateinit var repository: BalletRepository
    private var workId: Int = -1
    private var currentBallet: BalletDto? = null
    private var exoPlayer: ExoPlayer? = null
    private var videoExoPlayer: ExoPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.coordinatorDetail) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        binding.root.fixAllMaterialCardsRecursively()

        repository = BalletRepository.getInstance(this)
        workId = intent.getIntExtra(EXTRA_WORK_ID, -1)

        if (workId == -1) {
            finish()
            return
        }

        // Save last viewed work in SharedPreferences
        repository.setLastViewedWorkId(workId)

        setupToolbar()
        setupListeners()
        setupParallaxListener()
        loadBalletDetail()
    }

    private fun setupToolbar() {
        binding.toolbarDetail.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupListeners() {
        binding.btnDetailFavorite.setOnClickListener {
            val isNowFav = repository.toggleFavorite(workId)
            updateFavoriteIcon(isNowFav)
        }

        binding.btnOpenNotes.setOnClickListener {
            val intent = Intent(this, NotesActivity::class.java).apply {
                putExtra(NotesActivity.EXTRA_WORK_ID, workId)
                putExtra(NotesActivity.EXTRA_WORK_TITLE, currentBallet?.title ?: "")
            }
            startActivity(intent)
        }

        binding.btnDetailRetry.setOnClickListener {
            loadBalletDetail()
        }
    }

    private fun setupParallaxListener() {
        binding.appBarLayout.addOnOffsetChangedListener { appBarLayout, verticalOffset ->
            val totalScrollRange = appBarLayout.totalScrollRange.toFloat()
            if (totalScrollRange == 0f) return@addOnOffsetChangedListener

            // Progreso del colapso: 0.0 (arriba) a 1.0 (totalmente colapsado)
            val collapseProgress = abs(verticalOffset) / totalScrollRange

            // 1. Desvanecer los badges sobre la foto cuando la card empieza a cubrirla
            val badgeAlpha = (1f - (collapseProgress * 2f)).coerceIn(0f, 1f)
            binding.layoutHeroBadges.alpha =
                    badgeAlpha //            binding.tvPhotoCredit.alpha = badgeAlpha
        }
    }

    private fun loadBalletDetail() {
        showLoading()
        lifecycleScope.launch {
            // Reset playable state on detail entry to ensure testing of playback errors and buffering is always possible
            //repository.resetAudioPlayableState(workId)

            val result = repository.getBalletById(workId)
            result.onSuccess { ballet ->
                currentBallet = ballet
                showContent()
                bindBalletData(ballet)

                // Load extra composer info from Open Opus
                loadOpenOpusInfo(ballet.composer)

                // Load extra images and playable media from Europeana
                val europeanaTerm = ballet.multimedia?.europeanaSearchTerm
                if (!europeanaTerm.isNullOrBlank()) {
                    loadEuropeanaInfo(europeanaTerm)
                }
            }.onFailure {
                showError()
            }
        }
    }

    private fun bindBalletData(ballet: BalletDto) { // Translated title in editorial sheet
        TranslationManager.translate(
                context = this, originalText = ballet.title, sourceLanguage = "en",
                onTranslating = { binding.tvTitle.text = getString(R.string.translating) },
                onTranslated = { translatedTitle ->
                    binding.tvTitle.text = translatedTitle

                    // Original title as separate data field compared against actual translated title
                    val showOriginal =
                            !ballet.originalTitle.isNullOrBlank() && !ballet.originalTitle.equals(
                                    translatedTitle, ignoreCase = true
                                                                                                 )
                    binding.tvOriginalTitle.isVisible = showOriginal
                    binding.tvOriginalTitle.text = ballet.originalTitle
                })

        // Creators
        binding.tvCreators.text = getString(
                R.string.creators_format,
                ballet.composer,
                ballet.originalChoreographer.orEmpty()
                                           )

        // Floating Badges on photo (Optimized batch translation & repository cache)
        val styleLabel = if (!ballet.style.isNullOrBlank()) repository.getStyleTranslation(
                ballet.style
                                                                                          )
        else getString(R.string.style_classical)
        binding.tvBadgeStyle.text = styleLabel
        binding.tvActs.text =
                resources.getQuantityString(R.plurals.acts_plural, ballet.acts, ballet.acts)

        val epochRaw = ballet.epochPeriod.orEmpty()
        val diffRaw = ballet.difficultyLevel.orEmpty()

        binding.tvBadgeEpoch.isVisible = epochRaw.isNotBlank()
        binding.tvBadgeDifficulty.isVisible = diffRaw.isNotBlank()

        if (epochRaw.isNotBlank() || diffRaw.isNotBlank()) {
            val termsToTranslate = listOf(epochRaw, diffRaw).filter { it.isNotBlank() }
            TranslationManager.translateList(this, termsToTranslate) { translatedTerms ->
                if (epochRaw.isNotBlank()) {
                    binding.tvBadgeEpoch.text = translatedTerms.firstOrNull() ?: epochRaw
                }
                if (diffRaw.isNotBlank()) {
                    val diffIndex = if (epochRaw.isNotBlank() && translatedTerms.size > 1) 1 else 0
                    binding.tvBadgeDifficulty.text = translatedTerms.getOrNull(diffIndex) ?: diffRaw
                }
            }
        }

        // Photo credit
        //        val credit = ballet.multimedia?.attributionCover
        //        binding.tvPhotoCredit.text = credit ?: ""
        //        binding.tvPhotoCredit.isVisible = !credit.isNullOrBlank()

        // Modular Box 1: Genre (translated item by item)
        val rawGenres = ballet.genre.orEmpty().filter { it.isNotBlank() }
        binding.tvValueGenre.text = if (rawGenres.isNotEmpty()) rawGenres.joinToString(" • ")
        else (ballet.style ?: "Classical • Full-length")
        if (rawGenres.isNotEmpty()) {
            TranslationManager.translateList(this, rawGenres) { translatedGenres ->
                binding.tvValueGenre.text = translatedGenres.joinToString(" • ")
            }
        }

        // Modular Box 2: Tradition & Schools (Dynamic columns with inner pills, translated item by item)
        val traditionsList = ballet.traditions.orEmpty().filter { it.isNotBlank() }
        val schoolsList = ballet.schools.orEmpty().filter { it.isNotBlank() }

        val density = resources.displayMetrics.density
        val padH = (8 * density).toInt()
        val padV = (6 * density).toInt()
        val marginTopItem = (6 * density).toInt()

        // Helper function to render pills into container
        fun renderPills(container: LinearLayout, items: List<String>) {
            container.removeAllViews()
            val listToRender = items.ifEmpty { listOf(getString(R.string.unavailable)) }
            for ((index, item) in listToRender.withIndex()) {
                val tv = TextView(this).apply {
                    text = item
                    setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11f)
                    setTextColor(getColor(R.color.ballet_text_high_emphasis))
                    setTypeface(null, android.graphics.Typeface.BOLD)
                    setBackgroundResource(R.drawable.bg_pill_item_inner)
                    setPadding(padH, padV, padH, padV)
                    layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                                                            ).apply {
                        if (index > 0) topMargin = marginTopItem
                    }
                }
                container.addView(tv)
            }
        }

        // Immediate initial render with original strings
        renderPills(binding.layoutTraditionItems, traditionsList)
        renderPills(binding.layoutSchoolsItems, schoolsList)

        // Populate Traditions asynchronously
        TranslationManager.translateList(this, traditionsList) { translatedTraditions ->
            renderPills(binding.layoutTraditionItems, translatedTraditions)
        }

        // Populate Schools asynchronously
        TranslationManager.translateList(this, schoolsList) { translatedSchools ->
            renderPills(binding.layoutSchoolsItems, translatedSchools)
        }

        // Modular Box 3: Premiere (location translated item by item splitting by comma)
        binding.tvLabelPremiere.text = getString(R.string.premiere_year_format, ballet.premiereYear)
        val rawLoc = ballet.premiereLocation.orEmpty()
        binding.tvValuePremiere.text = rawLoc
        if (rawLoc.isNotBlank()) {
            val locParts = rawLoc.split(",").map { it.trim() }.filter { it.isNotBlank() }
            TranslationManager.translateList(this, locParts) { translatedLocs ->
                binding.tvValuePremiere.text = translatedLocs.joinToString(", ")
            }
        }

        // Cover image & zoom click with Room fallback
        val primaryCover = ballet.multimedia?.coverImageUrl
        val coverAttribution = ballet.multimedia?.attributionCover
        if (!primaryCover.isNullOrBlank()) {
            binding.ivHeroCover.loadUrl(primaryCover)
            binding.ivHeroCover.tag = primaryCover
            binding.ivHeroCover.setOnClickListener {
                showImageZoomDialog(primaryCover, coverAttribution)
            }
        }
        else {
            lifecycleScope.launch {
                val cachedRecords = repository.getCachedEuropeanaRecords(workId)
                val fallbackImg =
                        cachedRecords.firstOrNull { !it.highResUrl.isNullOrBlank() }?.highResUrl
                        ?: cachedRecords.firstOrNull { !it.previewUrl.isNullOrBlank() }?.previewUrl
                binding.ivHeroCover.loadUrl(fallbackImg)
                binding.ivHeroCover.tag = fallbackImg
                binding.ivHeroCover.setOnClickListener {
                    showImageZoomDialog(fallbackImg, coverAttribution)
                }
            }
        }

        // Favorite icon in toolbar
        updateFavoriteIcon(repository.isFavorite(workId))

        // Immediate initial render for Synopsis & History
        val rawSynopsis = ballet.synopsis.orEmpty()
        binding.tvDetailSynopsis.text = rawSynopsis.ifBlank { getString(R.string.unavailable) }

        val historyContent = ballet.historyAndEvolution.orEmpty()
        binding.tvDetailHistory.text = historyContent.ifBlank { getString(R.string.unavailable) }

        // Translated Synopsis
        if (rawSynopsis.isNotBlank()) {
            TranslationManager.translate(
                    context = this, originalText = rawSynopsis, sourceLanguage = "en",
                    onTranslating = null,
                    onTranslated = { translatedSynopsis ->
                        binding.tvDetailSynopsis.text = translatedSynopsis
                    })
        }

        // Translated History
        if (historyContent.isNotBlank()) {
            TranslationManager.translate(
                    context = this, originalText = historyContent, sourceLanguage = "en",
                    onTranslating = null,
                    onTranslated = { translatedHistory ->
                        binding.tvDetailHistory.text = translatedHistory
                    })
        }

        // Historical Performances Card (Vertical Timeline with Alternating Item Backgrounds)
        val performances = ballet.historicalPerformances.orEmpty()
        if (performances.isNotEmpty()) {
            binding.cardPerformances.apply {
                cardElevation = 4f
                backgroundTintList = null
                foreground = null
                setCardBackgroundColor(getColor(R.color.ballet_surface_container))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 20f * resources.displayMetrics.density
                    setColor(getColor(R.color.ballet_surface_container))
                    setStroke(
                            (2 * resources.displayMetrics.density).toInt(), // 2dp de stroke
                            getColor(R.color.ballet_stroke_outline)
                             )
                }
            }
            binding.cardPerformances.isVisible = true

            val relevances = performances.map { it.relevance }
            TranslationManager.translateList(this, relevances) { translatedRelevances ->
                binding.layoutPerformancesContainer.removeAllViews()
                val density = resources.displayMetrics.density
                val padItem = (12 * density).toInt()
                val marginBetween = (10 * density).toInt()

                val alternatingBgs = listOf(
                        R.color.ballet_surface_variant, R.color.ballet_floating_chip_purple_light
                                           )

                performances.forEachIndexed { index, perf ->
                    val itemCard = com.google.android.material.card.MaterialCardView(this).apply {
                        setCardBackgroundColor(
                                getColor(alternatingBgs[index % alternatingBgs.size])
                                              )
                        radius = 12 * density
                        cardElevation = 0f
                        strokeWidth = 0
                        layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                                                                ).apply {
                            if (index > 0) topMargin = marginBetween
                        }
                    }

                    val itemLayout = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(padItem, padItem, padItem, padItem)
                    }

                    // Row 1: Year badge + Company
                    val topRow = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = android.view.Gravity.CENTER_VERTICAL
                    }

                    val tvYear = TextView(this).apply {
                        text = perf.year.toString()
                        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12f)
                        setTextColor(getColor(R.color.ballet_badge_era_text))
                        setTypeface(null, android.graphics.Typeface.BOLD)
                        setBackgroundResource(R.drawable.bg_badge_era)
                        setPadding(
                                (8 * density).toInt(), (4 * density).toInt(), (8 * density).toInt(),
                                (4 * density).toInt()
                                  )
                    }

                    val tvCompany = TextView(this).apply {
                        text = getString(R.string.creators_format, perf.company, perf.theater)
                        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13f)
                        setTextColor(getColor(R.color.ballet_text_high_emphasis))
                        setTypeface(null, android.graphics.Typeface.BOLD)
                        layoutParams = LinearLayout
                                .LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                                    marginStart = (10 * density).toInt()
                                }
                    }

                    topRow.addView(tvYear)
                    topRow.addView(tvCompany)
                    itemLayout.addView(topRow)

                    // Choreographer
                    if (perf.choreographer.isNotBlank()) {
                        val tvChoreo = TextView(this).apply {
                            text = getString(
                                    R.string.choreographer_prefix_format, perf.choreographer
                                            )
                            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11f)
                            setTextColor(getColor(R.color.ballet_gold_primary))
                            layoutParams = LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT,
                                    LinearLayout.LayoutParams.WRAP_CONTENT
                                                                    ).apply {
                                topMargin = (6 * density).toInt()
                            }
                        }
                        itemLayout.addView(tvChoreo)
                    }

                    // Relevance (translated)
                    val relText = translatedRelevances.getOrNull(index) ?: perf.relevance
                    if (relText.isNotBlank()) {
                        val tvRelevance = TextView(this).apply {
                            text = relText
                            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12f)
                            setTextColor(getColor(R.color.ballet_text_medium_emphasis))
                            setTypeface(null, android.graphics.Typeface.ITALIC)
                            layoutParams = LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT,
                                    LinearLayout.LayoutParams.WRAP_CONTENT
                                                                    ).apply {
                                topMargin = (6 * density).toInt()
                            }
                        }
                        itemLayout.addView(tvRelevance)
                    }

                    itemCard.addView(itemLayout)
                    binding.layoutPerformancesContainer.addView(itemCard)
                }
            }
        }
        else {
            binding.cardPerformances.isVisible = false
        }

        // Prominent Companies Card with Browser URL Launcher
        val companies = ballet.prominentCompanies.orEmpty()
        if (companies.isNotEmpty()) {
            binding.cardCompanies.isVisible = true
            binding.layoutCompaniesContainer.removeAllViews()
            val density = resources.displayMetrics.density
            val padV = (8 * density).toInt()

            companies.forEachIndexed { index, company ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    setPadding(0, padV, 0, padV)
                }

                val infoCol = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams =
                            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }

                val tvName = TextView(this).apply {
                    text = company.name
                    setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
                    setTextColor(getColor(R.color.ballet_text_high_emphasis))
                    setTypeface(null, android.graphics.Typeface.BOLD)
                }

                val tvCountry = TextView(this).apply {
                    text = company.country
                    setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12f)
                    setTextColor(getColor(R.color.ballet_text_medium_emphasis))
                }

                infoCol.addView(tvName)
                infoCol.addView(tvCountry)

                val btnUrl = android.widget.ImageButton(this).apply {
                    setImageResource(R.drawable.ic_open_in_new)
                    setBackgroundResource(R.drawable.bg_box_tradition)
                    setPadding(
                            (8 * density).toInt(), (8 * density).toInt(), (8 * density).toInt(),
                            (8 * density).toInt()
                              )
                    contentDescription = getString(R.string.open_website_desc)
                    setOnClickListener {
                        val rawUrl = company.officialUrl.trim()
                        if (rawUrl.isNotBlank()) {
                            try {
                                val validUrl =
                                        if (!rawUrl.startsWith("http://") && !rawUrl.startsWith(
                                                        "https://"
                                                                                               )
                                        ) {
                                            "https://$rawUrl"
                                        }
                                        else rawUrl
                                startActivity(Intent(Intent.ACTION_VIEW, validUrl.toUri()))
                            }
                            catch (_: Exception) {
                                Toast.makeText(
                                        this@DetailActivity, getString(R.string.error_opening_url),
                                        Toast.LENGTH_SHORT
                                              ).show()
                            }
                        }
                    }
                }

                row.addView(infoCol)
                row.addView(btnUrl)

                binding.layoutCompaniesContainer.addView(row)

                if (index < companies.size - 1) {
                    val divider = com.google.android.material.divider.MaterialDivider(this).apply {
                        layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, 1
                                                                ).apply {
                            topMargin = (4 * density).toInt()
                            bottomMargin = (4 * density).toInt()
                        }
                    }
                    binding.layoutCompaniesContainer.addView(divider)
                }
            }
        }
        else {
            binding.cardCompanies.isVisible = false
        }

        // Characters & Key Variations (translated item by item, separated into 2 distinct cards)
        val chars = ballet.characters.orEmpty().filter { it.isNotBlank() }
        val variations = ballet.keyVariations.orEmpty().filter { it.isNotBlank() }

        TranslationManager.translateList(this, chars) { translatedChars ->
            binding.chipGroupCharacters.removeAllViews()
            val chipBackgroundsColors = listOf(
                    R.color.ballet_floating_chip_rose, R.color.ballet_floating_chip_purple_light,
                    R.color.ballet_floating_chip_rose_light, R.color.ballet_floating_chip_gold
                                              )
            val chipTextColors = listOf(
                    getColor(R.color.ballet_floating_chip_rose_text),
                    getColor(R.color.ballet_floating_chip_purple_light_text),
                    getColor(R.color.ballet_floating_chip_rose_light_text),
                    getColor(R.color.ballet_floating_chip_gold_text)
                                       )

            if (translatedChars.isNotEmpty()) {
                translatedChars.forEachIndexed { index, characterName ->
                    val chip = Chip(this).apply {
                        text = characterName
                        isClickable = false
                        isCheckable = false

                        setChipBackgroundColorResource(
                                chipBackgroundsColors[index % chipBackgroundsColors.size]
                                                      )
                        setTextColor(chipTextColors[index % chipTextColors.size])
                        textSize = 12f
                    }
                    binding.chipGroupCharacters.addView(chip)
                }
            }
            else {
                val chip = Chip(this).apply {
                    text = getString(R.string.unavailable)
                    isClickable = false
                    setBackgroundResource(R.drawable.bg_badge_light)
                    setTextColor(getColor(R.color.ballet_floating_chip_light_text))
                    textSize = 12f
                }
                binding.chipGroupCharacters.addView(chip)
            }
        }

        TranslationManager.translateList(this, variations) { translatedVariations ->
            binding.tvDetailVariations.text = buildString {
                if (translatedVariations.isNotEmpty()) {
                    append(translatedVariations.joinToString("\n") { "• $it" })
                }
                else {
                    append(getString(R.string.unavailable))
                }
            }
        }
    }

    private fun loadOpenOpusInfo(composerName: String) {
        lifecycleScope.launch {
            val localComposers = repository.getCachedComposers(composerName)
            if (localComposers.isNotEmpty()) {
                displayComposerInfo(localComposers)
            }

            repository.searchComposer(composerName)
            val updatedComposers = repository.getCachedComposers(composerName)
            if (updatedComposers.isNotEmpty() && updatedComposers != localComposers) {
                displayComposerInfo(updatedComposers)
            }
            else if (updatedComposers.isEmpty()) {
                binding.groupComposer.visibility = View.GONE
            }
        }
    }

    private fun displayComposerInfo(cachedComposers: List<ComposerEntity>) {
        if (cachedComposers.isNotEmpty()) {
            binding.groupComposer.visibility = View.VISIBLE
            val primaryComposer = cachedComposers.firstOrNull { !it.portrait.isNullOrBlank() }
                                  ?: cachedComposers.first()
            if (cachedComposers.size == 1) {
                val comp = cachedComposers.first()
                binding.tvOpenOpusHeader.text = comp.completeName
                val b = comp.birth.toLocalizedDate(DateStyle.YEAR_ONLY)
                val d = comp.death.toLocalizedDate(DateStyle.YEAR_ONLY)
                binding.tvOpenOpusInfo.text = when {
                    b.isNotBlank() && d.isNotBlank() -> "$b - $d"
                    b.isNotBlank() -> b
                    else -> ""
                }
                binding.ivComposer.loadUrl(comp.portrait)
            }
            else {
                val names = cachedComposers.joinToString(", ") { it.name }
                binding.tvOpenOpusHeader.text = names
                binding.tvOpenOpusInfo.text =
                        getString(R.string.compiled_music_format, cachedComposers.size)
                binding.ivComposer.loadUrl(primaryComposer.portrait)
            }
        }
        else {
            binding.groupComposer.visibility = View.GONE
        }
    }

    private fun loadEuropeanaInfo(searchTerm: String) {
        lifecycleScope.launch {
            val localRecords = repository.getCachedEuropeanaRecords(workId)
            if (localRecords.isNotEmpty()) {
                binding.cardEuropeanaStatus.visibility = View.GONE
                displayEuropeanaRecords(localRecords)
            }
            else {
                binding.tvEuropeanaHeader.visibility = View.VISIBLE
                binding.cardEuropeanaStatus.alpha = 1f
                binding.cardEuropeanaStatus.visibility = View.VISIBLE
            }

            repository.getEuropeanaImages(searchTerm, workId)
            val updatedRecords = repository.getCachedEuropeanaRecords(workId)
            if (updatedRecords.isNotEmpty()) {
                binding.cardEuropeanaStatus.animate()
                        .alpha(0f)
                        .setDuration(300L)
                        .withEndAction {
                            binding.cardEuropeanaStatus.visibility = View.GONE
                            displayEuropeanaRecords(updatedRecords)
                        }
                        .start()
            }
            else {
                binding.cardEuropeanaStatus.animate()
                        .alpha(0f)
                        .setDuration(300L)
                        .withEndAction {
                            binding.cardEuropeanaStatus.visibility = View.GONE
                            binding.tvEuropeanaHeader.visibility = View.GONE
                            displayEuropeanaRecords(emptyList())
                        }
                        .start()
            }
        }
    }

    private fun displayEuropeanaRecords(cachedRecords: List<EuropeanaEntity>) {
        if (cachedRecords.isNotEmpty()) {
            val images =
                    cachedRecords.filter { it.mediaType.equals("IMAGE", ignoreCase = true) }
            val sounds = cachedRecords.filter {
                (it.mediaType.equals("SOUND", ignoreCase = true) || it.mediaType.equals(
                        "AUDIO", ignoreCase = true
                                                                                       )) && it.isPlayable
            }
            val videos =
                    cachedRecords.filter {
                        it.mediaType.equals(
                                "VIDEO", ignoreCase = true
                                           ) && it.isPlayable
                    }

            val hasImages = images.isNotEmpty()
            val playableSounds = sounds.filter { sound ->
                val url = sound.highResUrl?.lowercase()?.trim().orEmpty()
                url.endsWith(".mp3") || url.endsWith(".m4a") ||
                url.endsWith(".wav") || url.endsWith(".aac") ||
                url.endsWith(".ogg") || url.endsWith(".oga") ||
                url.endsWith(".flac") || url.endsWith(".opus") ||
                url.endsWith(".3gp") || url.endsWith(".wma") ||
                url.contains("getaudio=true") || url.contains(".mp3?")
            }
            val playableVideos = videos.filter { video ->
                val url = video.highResUrl?.lowercase()?.trim().orEmpty()
                url.endsWith(".mp4") || url.endsWith(".webm") ||
                url.endsWith(".mkv") || url.endsWith(".m3u8") ||
                url.endsWith(".mpd") || url.endsWith(".3gp") ||
                url.endsWith(".ts") || url.endsWith(".ogv") ||
                url.endsWith(".mov") || url.contains("getvideo=true")
            }
            val hasAudio = playableSounds.isNotEmpty()
            val hasVideos = playableVideos.isNotEmpty()

            val hasAnyMedia = hasImages || hasAudio || hasVideos
            binding.tvEuropeanaHeader.isVisible = hasAnyMedia

            if (hasImages) {
                binding.tvImageGalleryHeader.visibility = View.VISIBLE
                binding.rvMediaGallery.visibility = View.VISIBLE
                val adapter = MediaGalleryAdapter { item ->
                    val zoomUrl = item.highResUrl ?: item.previewUrl
                    showImageZoomDialog(zoomUrl, europeanaItem = item)
                }
                binding.rvMediaGallery.adapter = adapter
                adapter.submitList(images)
            }
            else {
                binding.tvImageGalleryHeader.visibility = View.GONE
                binding.rvMediaGallery.visibility = View.GONE
            }

            if (hasAudio) {
                binding.layoutAudioSection.visibility = View.VISIBLE
                binding.cardAudioPlayer.visibility = View.VISIBLE
                setupAudioPlayer(playableSounds)
            }
            else {
                binding.layoutAudioSection.visibility = View.GONE
                binding.cardAudioPlayer.visibility = View.GONE
            }

            if (hasVideos) {
                binding.layoutVideoSection.visibility = View.VISIBLE
                setupVideoPlayer(playableVideos)
            }
            else {
                binding.layoutVideoSection.visibility = View.GONE
            }
        }
        else {
            binding.tvEuropeanaHeader.visibility = View.GONE
            binding.tvImageGalleryHeader.visibility = View.GONE
            binding.rvMediaGallery.visibility = View.GONE
            binding.layoutAudioSection.visibility = View.GONE
            binding.cardAudioPlayer.visibility = View.GONE
            binding.layoutVideoSection.visibility = View.GONE
        }
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun setupAudioPlayer(playableSounds: List<EuropeanaEntity>) {
        if (playableSounds.isEmpty()) {
            binding.layoutAudioSection.visibility = View.GONE
            binding.cardAudioPlayer.visibility = View.GONE
            return
        }

        if (exoPlayer == null) {
            val httpDataSourceFactory = DefaultHttpDataSource.Factory()
                    .setUserAgent(
                            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 BalletReference/1.0"
                                 )
                    .setAllowCrossProtocolRedirects(true)
                    .setConnectTimeoutMs(20000)
                    .setReadTimeoutMs(20000)

            val mediaSourceFactory = DefaultMediaSourceFactory(this)
                    .setDataSourceFactory(httpDataSourceFactory)

            exoPlayer = ExoPlayer.Builder(this)
                    .setMediaSourceFactory(mediaSourceFactory)
                    .build().apply {
                addListener(object : Player.Listener {
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        val currentIdx = currentMediaItemIndex
                        if (currentIdx in playableSounds.indices) {
                            val track = playableSounds[currentIdx]
                            binding.tvAudioCurrentTrack.text = getString(
                                    R.string.audio_track_format, currentIdx + 1,
                                    playableSounds.size, track.title
                                                                        )
                            binding.tvAudioProvider.text = track.dataProvider ?: getString(
                                    R.string.europeana_sounds_default
                                                                                          )
                            binding.ivAudioThumbnail.loadUrl(track.previewUrl)
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        when (playbackState) {
                            Player.STATE_BUFFERING -> {
                                binding.tvAudioStatus.text = getString(R.string.audio_buffering)
                                binding.tvAudioStatus.isVisible = true
                                binding.btnAudioPlayPause.isEnabled = false
                                binding.btnAudioPlayPause.alpha = 0.5f
                                binding.btnAudioPlayPause.setImageResource(
                                        android.R.drawable.ic_menu_rotate
                                                                          )
                            }

                            Player.STATE_READY -> {
                                binding.tvAudioStatus.isVisible = false
                                binding.btnAudioPlayPause.isEnabled = true
                                binding.btnAudioPlayPause.alpha = 1.0f
                                val isPlaying = exoPlayer?.isPlaying == true
                                binding.btnAudioPlayPause.setImageResource(
                                        if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
                                                                          )
                            }

                            Player.STATE_ENDED -> {
                                binding.tvAudioStatus.isVisible = false
                                binding.btnAudioPlayPause.isEnabled = true
                                binding.btnAudioPlayPause.alpha = 1.0f
                                binding.btnAudioPlayPause.setImageResource(
                                        android.R.drawable.ic_media_play
                                                                          )
                            }

                            else -> {}
                        }
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (exoPlayer?.playbackState != Player.STATE_BUFFERING) {
                            binding.btnAudioPlayPause.setImageResource(
                                    if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
                                                                      )
                        }
                        if (isPlaying && videoExoPlayer?.isPlaying == true) {
                            videoExoPlayer?.pause()
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        val causeMsg = error.cause?.message ?: "unknown"
                        Log.e(
                                "BALLET_API_RAW",
                                "Audio Player Error on track $currentMediaItemIndex: code=${error.errorCodeName}(${error.errorCode}), msg=${error.message}, cause=$causeMsg",
                                error
                             )
                        binding.tvAudioStatus.text = getString(R.string.audio_track_unavailable)
                        binding.tvAudioStatus.isVisible = true

                        val isHttp404 = causeMsg.contains("404") ||
                                        error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ||
                                        causeMsg.contains("Not Found", ignoreCase = true)

                        val failedIdx = currentMediaItemIndex
                        if (isHttp404 && failedIdx in playableSounds.indices) {
                            val failedTrack = playableSounds[failedIdx]
                            lifecycleScope.launch {
                                repository.markEuropeanaRecordUnplayable(failedTrack.europeanaId)
                            }
                        }

                        if (hasNextMediaItem()) {
                            seekToNextMediaItem()
                            prepare()
                            play()
                        }
                        else {
                            stop()
                            binding.btnAudioPlayPause.isEnabled = false
                            binding.btnAudioPlayPause.alpha = 0.5f
                            binding.btnAudioPlayPause.setImageResource(
                                    android.R.drawable.ic_media_play
                                                                      )
                            binding.tvAudioStatus.text = getString(R.string.audio_playback_failed)
                            binding.tvAudioStatus.isVisible = true
                        }
                    }
                })
            }
        }

        exoPlayer?.let { player ->
            player.stop()
            player.clearMediaItems()

            val mediaItems = playableSounds.mapNotNull {
                val url = it.highResUrl ?: it.previewUrl
                url?.takeIf { u -> u.isNotBlank() }?.let { u ->
                    val builder = MediaItem.Builder().setUri(u.toUri())
                    if (u.contains("getAudio=true", ignoreCase = true) || u.contains(
                                    "audio/mp3", ignoreCase = true
                                                                                    )
                    ) {
                        builder.setMimeType(MimeTypes.AUDIO_MPEG)
                    }
                    builder.build()
                }
            }

            if (mediaItems.isNotEmpty()) {
                player.setMediaItems(mediaItems)
                player.prepare()
            }

            if (playableSounds.isNotEmpty()) {
                val firstTrack = playableSounds[0]
                binding.tvAudioCurrentTrack.text = getString(
                        R.string.audio_track_format, 1, playableSounds.size, firstTrack.title
                                                            )
                binding.tvAudioProvider.text =
                        firstTrack.dataProvider ?: getString(R.string.europeana_sounds_default)
                binding.ivAudioThumbnail.loadUrl(firstTrack.previewUrl)
            }
        }

        binding.btnAudioPlayPause.setOnClickListener {
            exoPlayer?.let { player ->
                if (player.isPlaying) {
                    player.pause()
                    binding.btnAudioPlayPause.setImageResource(android.R.drawable.ic_media_play)
                }
                else {
                    player.play()
                    binding.btnAudioPlayPause.setImageResource(android.R.drawable.ic_media_pause)
                }
            }
        }

        binding.btnAudioPrev.setOnClickListener {
            exoPlayer?.let { player ->
                if (player.mediaItemCount > 0) {
                    val currentIdx = player.currentMediaItemIndex
                    val targetIdx =
                            if (currentIdx > 0) currentIdx - 1 else player.mediaItemCount - 1
                    binding.tvAudioStatus.text = getString(R.string.audio_buffering)
                    binding.tvAudioStatus.isVisible = true
                    binding.btnAudioPlayPause.isEnabled = false
                    binding.btnAudioPlayPause.alpha = 0.5f
                    binding.btnAudioPlayPause.setImageResource(android.R.drawable.ic_menu_rotate)
                    player.seekTo(targetIdx, 0)
                    player.prepare()
                    player.play()
                }
            }
        }

        binding.btnAudioNext.setOnClickListener {
            exoPlayer?.let { player ->
                if (player.mediaItemCount > 0) {
                    val currentIdx = player.currentMediaItemIndex
                    val targetIdx =
                            if (currentIdx < player.mediaItemCount - 1) currentIdx + 1 else 0
                    binding.tvAudioStatus.text = getString(R.string.audio_buffering)
                    binding.tvAudioStatus.isVisible = true
                    binding.btnAudioPlayPause.isEnabled = false
                    binding.btnAudioPlayPause.alpha = 0.5f
                    binding.btnAudioPlayPause.setImageResource(android.R.drawable.ic_menu_rotate)
                    player.seekTo(targetIdx, 0)
                    player.prepare()
                    player.play()
                }
            }
        }
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private fun setupVideoPlayer(playableVideos: List<EuropeanaEntity>) {
        if (playableVideos.isEmpty()) {
            binding.layoutVideoSection.visibility = View.GONE
            return
        }

        if (videoExoPlayer == null) {
            val httpDataSourceFactory = DefaultHttpDataSource.Factory()
                    .setUserAgent(
                            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 BalletReference/1.0"
                                 )
                    .setAllowCrossProtocolRedirects(true)
                    .setConnectTimeoutMs(20000)
                    .setReadTimeoutMs(20000)

            val mediaSourceFactory = DefaultMediaSourceFactory(this)
                    .setDataSourceFactory(httpDataSourceFactory)

            videoExoPlayer = ExoPlayer.Builder(this)
                    .setMediaSourceFactory(mediaSourceFactory)
                    .build().apply {
                        addListener(object : Player.Listener {
                            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                                val currentIdx = currentMediaItemIndex
                                if (currentIdx in playableVideos.indices) {
                                    val video = playableVideos[currentIdx]
                                    binding.tvVideoTitle.text = if (playableVideos.size > 1) {
                                        getString(
                                                R.string.audio_track_format, currentIdx + 1,
                                                playableVideos.size, video.title
                                                 )
                                    }
                                    else {
                                        video.title
                                    }
                                    binding.tvVideoProvider.text = video.dataProvider ?: getString(
                                            R.string.europeana_archive_default
                                                                                                  )
                                }
                            }

                            override fun onIsPlayingChanged(isPlaying: Boolean) {
                                if (isPlaying && exoPlayer?.isPlaying == true) {
                                    exoPlayer?.pause()
                                }
                            }

                            override fun onPlayerError(error: PlaybackException) {
                                val causeMsg = error.cause?.message ?: "unknown"
                                Log.e(
                                        "BALLET_API_RAW",
                                        "Video Player Error on track $currentMediaItemIndex: code=${error.errorCodeName}(${error.errorCode}), msg=${error.message}, cause=$causeMsg",
                                        error
                                     )

                                val isHttp404 = causeMsg.contains("404") ||
                                                error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ||
                                                causeMsg.contains("Not Found", ignoreCase = true)

                                val failedIdx = currentMediaItemIndex
                                if (isHttp404 && failedIdx in playableVideos.indices) {
                                    val failedVideo = playableVideos[failedIdx]
                                    lifecycleScope.launch {
                                        repository.markEuropeanaRecordUnplayable(
                                                failedVideo.europeanaId
                                                                                )
                                    }
                                }
                                if (hasNextMediaItem()) {
                                    seekToNextMediaItem()
                                    prepare()
                                    play()
                                }
                            }
                        })
                    }
            binding.playerViewVideo.player = videoExoPlayer
        }

        videoExoPlayer?.let { player ->
            player.stop()
            player.clearMediaItems()

            val mediaItems = playableVideos.mapNotNull { video ->
                val url = video.highResUrl ?: video.previewUrl
                url?.takeIf { u -> u.isNotBlank() }?.let { u ->
                    val builder = MediaItem.Builder().setUri(u.toUri())
                    val cleanUrl = u.substringBefore('?').lowercase()
                    when {
                        cleanUrl.endsWith(".mpd") -> builder.setMimeType(MimeTypes.APPLICATION_MPD)
                        cleanUrl.endsWith(".m3u8") -> builder.setMimeType(
                                MimeTypes.APPLICATION_M3U8
                                                                         )

                        cleanUrl.endsWith(".mp4") -> builder.setMimeType(MimeTypes.VIDEO_MP4)
                        cleanUrl.endsWith(".webm") -> builder.setMimeType(MimeTypes.VIDEO_WEBM)
                    }
                    builder.build()
                }
            }

            if (mediaItems.isNotEmpty()) {
                try {
                    player.setMediaItems(mediaItems)
                    player.prepare()
                }
                catch (e: Exception) {
                    Log.e(
                            "BALLET_API_RAW",
                            "CRITICAL: Exception during video player preparation: ${e.message}", e
                         )
                }
            }

            if (playableVideos.isNotEmpty()) {
                val firstVideo = playableVideos[0]
                binding.tvVideoTitle.text = if (playableVideos.size > 1) {
                    getString(R.string.audio_track_format, 1, playableVideos.size, firstVideo.title)
                }
                else {
                    firstVideo.title
                }
                binding.tvVideoProvider.text =
                        firstVideo.dataProvider ?: getString(R.string.europeana_archive_default)
            }

            if (playableVideos.size > 1) {
                binding.layoutVideoControls.visibility = View.VISIBLE
                binding.btnVideoPrev.setOnClickListener { player.seekToPrevious() }
                binding.btnVideoNext.setOnClickListener { player.seekToNext() }
            }
            else {
                binding.layoutVideoControls.visibility = View.GONE
            }
        }
    }

    private fun showImageZoomDialog(
            imageUrl: String?, attribution: String? = null, europeanaItem: EuropeanaEntity? = null
                                   ) {
        if (imageUrl.isNullOrBlank()) return
        val dialogBinding = DialogImageZoomBinding.inflate(LayoutInflater.from(this))
        val dialog = android.app.Dialog(this, R.style.Theme_Ballet_ZoomDialog)
        dialog.setContentView(dialogBinding.root)
        dialog.window?.setLayout(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT
                                )

        dialogBinding.photoViewZoom.scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
        try {
            dialogBinding.photoViewZoom.setScaleLevels(1.0f, 3.0f, 8.0f)
        }
        catch (e: Exception) {
            Log.e("BALLET_API_RAW", "PhotoView scale error: ${e.message}", e)
        }
        dialogBinding.photoViewZoom.loadUrlWithThumbnail(
                highResUrl = europeanaItem?.highResUrl ?: imageUrl,
                thumbnailUrl = europeanaItem?.previewUrl ?: imageUrl
                                                        )

        if (europeanaItem != null) {
            dialogBinding.tvZoomTitle.text =
                    europeanaItem.title.ifBlank { getString(R.string.app_name) }
            dialogBinding.tvZoomTitle.visibility =
                    if (europeanaItem.title.isNotBlank()) View.VISIBLE else View.GONE

            if (!europeanaItem.creator.isNullOrBlank()) {
                dialogBinding.tvZoomCreator.text = "Creator: ${europeanaItem.creator}"
                dialogBinding.tvZoomCreator.visibility = View.VISIBLE
            }
            else {
                dialogBinding.tvZoomCreator.visibility = View.GONE
            }

            val provider =
                    europeanaItem.dataProvider ?: getString(R.string.europeana_archive_default)
            val yearStr =
                    if (!europeanaItem.year.isNullOrBlank()) " (${europeanaItem.year})" else ""
            dialogBinding.tvZoomProvider.text = "Provider: $provider$yearStr"
            dialogBinding.tvZoomProvider.visibility = View.VISIBLE

            if (!europeanaItem.license.isNullOrBlank()) {
                dialogBinding.tvZoomLicense.text = "Rights: ${europeanaItem.license}"
                dialogBinding.tvZoomLicense.visibility = View.VISIBLE
            }
            else {
                dialogBinding.tvZoomLicense.visibility = View.GONE
            }

            dialogBinding.tvPhotoCredit.visibility = View.GONE
            dialogBinding.layoutPhotoInfo.visibility = View.VISIBLE
        }
        else if (!attribution.isNullOrBlank()) {
            dialogBinding.tvZoomTitle.visibility = View.GONE
            dialogBinding.tvZoomCreator.visibility = View.GONE
            dialogBinding.tvZoomProvider.visibility = View.GONE
            dialogBinding.tvZoomLicense.visibility = View.GONE

            dialogBinding.tvPhotoCredit.text = attribution
            dialogBinding.tvPhotoCredit.visibility = View.VISIBLE
            dialogBinding.layoutPhotoInfo.visibility = View.VISIBLE
        }
        else {
            dialogBinding.layoutPhotoInfo.visibility = View.GONE
        }

        dialogBinding.btnCloseZoom.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun updateFavoriteIcon(isFavorite: Boolean) {
        binding.btnDetailFavorite.setImageResource(
                if (isFavorite) R.drawable.ic_favorite_filled else R.drawable.ic_favorite_border
                                                  )
    }

    private fun showLoading() {
        binding.detailProgressBar.visibility = View.VISIBLE
        binding.nestedScrollContent.visibility = View.GONE
        binding.detailLayoutError.visibility = View.GONE
    }

    private fun showContent() {
        binding.detailProgressBar.visibility = View.GONE
        binding.detailLayoutError.visibility = View.GONE
        binding.nestedScrollContent.visibility = View.VISIBLE
    }

    private fun showError() {
        binding.detailProgressBar.visibility = View.GONE
        binding.nestedScrollContent.visibility = View.GONE
        binding.detailLayoutError.visibility = View.VISIBLE
    }

    override fun onPause() {
        super.onPause()
        videoExoPlayer?.pause()
    }

    override fun onStop() {
        super.onStop()
        exoPlayer?.release()
        exoPlayer = null
        videoExoPlayer?.release()
        videoExoPlayer = null
    }

    override fun onDestroy() {
        super.onDestroy()
        exoPlayer?.release()
        exoPlayer = null
        videoExoPlayer?.release()
        videoExoPlayer = null
    }
}
