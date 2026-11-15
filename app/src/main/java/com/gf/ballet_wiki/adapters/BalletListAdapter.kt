package com.gf.ballet_wiki.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.gf.ballet_wiki.R
import com.gf.ballet_wiki.data.remote.dto.BalletDto
import com.gf.ballet_wiki.databinding.ItemBalletBinding
import com.gf.ballet_wiki.databinding.ItemBalletHeroBinding
import com.gf.ballet_wiki.databinding.ItemBalletLandscapeBinding
import com.gf.ballet_wiki.utils.TranslationManager
import com.gf.ballet_wiki.utils.loadUrl

class BalletListAdapter(
    private val onBalletClick: (BalletDto) -> Unit,
    private val onFavoriteClick: (BalletDto) -> Unit,
    private val isFavoriteChecker: (Int) -> Boolean
                       ) : ListAdapter<BalletDto, RecyclerView.ViewHolder>(BalletDiffCallback()) {

    companion object {
        const val VIEW_TYPE_STANDARD = 0
        const val VIEW_TYPE_HERO = 1
        const val VIEW_TYPE_LANDSCAPE = 2
    }

    override fun getItemViewType(position: Int): Int {
        val ballet = getItem(position)
        val ratio = ballet.multimedia?.coverAspectRatio ?: 0.75

        if (ratio > 1.2) {
            return VIEW_TYPE_HERO
        }

        if (isFullSpan(position)) {
            return VIEW_TYPE_LANDSCAPE
        }

        return VIEW_TYPE_STANDARD
    }

    private fun isFullSpan(position: Int): Boolean {
        if (position !in 0 until itemCount) return false
        val ballet = getItem(position)
        val ratio = ballet.multimedia?.coverAspectRatio ?: 0.75

        // 1. Explicit Hero or Landscape (ratio >= 0.9)
        if (ratio >= 0.9) return true

        // 2. Anti-Boring Pacing Rule: Every 3rd consecutive Standard card
        var consecutiveStandards = 0
        var i = position
        while (i >= 0) {
            val r = getItem(i).multimedia?.coverAspectRatio ?: 0.75
            if (r >= 0.9 || (i < position && isPromotedByRule3(i))) break
            consecutiveStandards++
            i--
        }
        if (consecutiveStandards > 0 && consecutiveStandards % 3 == 0) return true

        // 3. Anti-Lonely-Standard Rule: Last item of an odd-sized standard group
        var groupStart = position
        while (groupStart > 0) {
            val prevRatio = getItem(groupStart - 1).multimedia?.coverAspectRatio ?: 0.75
            if (prevRatio >= 0.9 || isPromotedByRule3(groupStart - 1)) break
            groupStart--
        }

        var groupSize = 0
        var idx = groupStart
        while (idx < itemCount) {
            val r = getItem(idx).multimedia?.coverAspectRatio ?: 0.75
            if (r >= 0.9 || (idx > groupStart && isPromotedByRule3(idx))) break
            groupSize++
            idx++
        }

        val indexInGroup = position - groupStart
        if (groupSize % 2 != 0 && indexInGroup == groupSize - 1) return true

        return false
    }

    private fun isPromotedByRule3(position: Int): Boolean {
        if (position !in 0 until itemCount) return false
        val ratio = getItem(position).multimedia?.coverAspectRatio ?: 0.75
        if (ratio >= 0.9) return false

        var consecutiveStandards = 0
        var i = position
        while (i >= 0) {
            val r = getItem(i).multimedia?.coverAspectRatio ?: 0.75
            if (r >= 0.9) break
            consecutiveStandards++
            i--
        }
        return consecutiveStandards > 0 && consecutiveStandards % 3 == 0
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_HERO -> HeroViewHolder(ItemBalletHeroBinding.inflate(inflater, parent, false))
            VIEW_TYPE_LANDSCAPE -> LandscapeViewHolder(
                    ItemBalletLandscapeBinding.inflate(inflater, parent, false)
                                                      )
            else -> StandardViewHolder(ItemBalletBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val ballet = getItem(position)
        when (holder) {
            is StandardViewHolder -> holder.bind(ballet)
            is HeroViewHolder -> holder.bind(ballet)
            is LandscapeViewHolder -> holder.bind(ballet)
        }
    }

    private fun bindCommon(
            root: View,
            tvTitle: TextView,
            tvOriginalTitle: TextView?,
            tvComposer: TextView,
            tvActs: TextView,
            tvEraBadge: TextView,
            ivCover: android.widget.ImageView,
            btnFavorite: View,
            ballet: BalletDto
                          ) {
        val context = root.context

        // Title with translation (clean title in tvTitle, original in tvOriginalTitle always visible for uniform height)
        TranslationManager.translate(
                context = context,
                originalText = ballet.title,
                sourceLanguage = "en",
                onTranslating = {
                    tvTitle.text = context.getString(R.string.translating)
                },
                onTranslated = { translatedTitle ->
                    tvTitle.text = translatedTitle
                    val orig = ballet.originalTitle?.trim().orEmpty()
                    if (tvOriginalTitle != null) {
                        if (orig.isNotBlank() && !orig.equals(translatedTitle, ignoreCase = true)) {
                            tvOriginalTitle.text = orig
                            tvOriginalTitle.visibility = View.VISIBLE
                            tvOriginalTitle.updateLayoutParams {
                                height = ViewGroup.LayoutParams.WRAP_CONTENT
                            }
                        }
                        else {
                            tvOriginalTitle.visibility = View.GONE
                            tvOriginalTitle.updateLayoutParams {
                                height = 0
                            }
                        }
                    }
                }
                                    )

        tvComposer.text = ballet.composer
        tvActs.text = context.resources.getQuantityString(
                R.plurals.acts_plural,
                ballet.acts,
                ballet.acts
                                                         )

        // Era badge (e.g. 1877 • Petipa)
        val choreographer =
                ballet.originalChoreographer?.takeIf { it.isNotBlank() }?.split(" ")?.last()
                ?: "Ballet"
        tvEraBadge.text = "${ballet.premiereYear} • $choreographer"

        // Cover Image with Coil
        ivCover.loadUrl(ballet.multimedia?.coverImageUrl)

        // Favorite status & click
        val updateFavIcon = {
            val isFav = isFavoriteChecker(ballet.id)
            btnFavorite.visibility = if (isFav) View.VISIBLE else View.GONE
        }
        updateFavIcon()

        btnFavorite.setOnClickListener {
            onFavoriteClick(ballet)
            updateFavIcon()
        }

        // Cell click
        root.setOnClickListener {
            onBalletClick(ballet)
        }
    }

    inner class StandardViewHolder(private val binding: ItemBalletBinding) :
            RecyclerView.ViewHolder(binding.root) {
        fun bind(ballet: BalletDto) {
            bindCommon(
                    binding.root,
                    binding.tvTitle,
                    binding.tvOriginalTitle,
                    binding.tvComposer,
                    binding.tvActs,
                    binding.tvEraBadge,
                    binding.ivCover,
                    binding.btnFavorite,
                    ballet
                      )
        }

    }

    inner class HeroViewHolder(private val binding: ItemBalletHeroBinding) :
            RecyclerView.ViewHolder(binding.root) {
        fun bind(ballet: BalletDto) {
            bindCommon(
                    binding.root,
                    binding.tvTitle,
                    binding.tvOriginalTitle,
                    binding.tvComposer,
                    binding.tvActs,
                    binding.tvEraBadge,
                    binding.ivCover,
                    binding.btnFavorite,
                    ballet
                      )
        }
    }

    inner class LandscapeViewHolder(private val binding: ItemBalletLandscapeBinding) :
            RecyclerView.ViewHolder(binding.root) {
        fun bind(ballet: BalletDto) {
            bindCommon(
                    binding.root,
                    binding.tvTitle,
                    binding.tvOriginalTitle,
                    binding.tvComposer,
                    binding.tvActs,
                    binding.tvEraBadge,
                    binding.ivCover,
                    binding.btnFavorite,
                    ballet
                      )

            val ratio = ballet.multimedia?.coverAspectRatio ?: 0.75
            val context = binding.root.context

            val widthDp = if (ratio >= 1.0) 160f else 130f
            val boxRatio = if (ratio >= 1.0) "1:1" else "3:4"

            val widthPx = android.util.TypedValue.applyDimension(
                    android.util.TypedValue.COMPLEX_UNIT_DIP,
                    widthDp,
                    context.resources.displayMetrics
                                                                ).toInt()

            val lp =
                    binding.ivCover.layoutParams as androidx.constraintlayout.widget.ConstraintLayout.LayoutParams
            lp.width = widthPx
            lp.dimensionRatio = "H,$boxRatio"
            binding.ivCover.layoutParams = lp
        }
    }

    class BalletDiffCallback : DiffUtil.ItemCallback<BalletDto>() {
        override fun areItemsTheSame(oldItem: BalletDto, newItem: BalletDto): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: BalletDto, newItem: BalletDto): Boolean {
            return oldItem == newItem
        }
    }
}
