package com.gf.ballet_wiki.data.repository

import android.content.Context
import android.util.Log
import com.gf.ballet_wiki.BuildConfig
import com.gf.ballet_wiki.data.local.AppDatabase
import com.gf.ballet_wiki.data.local.ComposerDao
import com.gf.ballet_wiki.data.local.ComposerEntity
import com.gf.ballet_wiki.data.local.EuropeanaDao
import com.gf.ballet_wiki.data.local.EuropeanaEntity
import com.gf.ballet_wiki.data.local.MultimediaDao
import com.gf.ballet_wiki.data.local.NoteDao
import com.gf.ballet_wiki.data.local.NoteEntity
import com.gf.ballet_wiki.data.remote.api.BalletApiService
import com.gf.ballet_wiki.data.remote.api.EuropeanaApiService
import com.gf.ballet_wiki.data.remote.api.OpenOpusApiService
import com.gf.ballet_wiki.data.remote.api.RetrofitClient
import com.gf.ballet_wiki.data.remote.dto.BalletDto
import com.gf.ballet_wiki.data.remote.dto.EuropeanaItemDto
import com.gf.ballet_wiki.data.remote.dto.OpenOpusComposerDto
import com.gf.ballet_wiki.utils.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BalletRepository(
    private val balletApi: BalletApiService = RetrofitClient.balletApiService,
    private val europeanaApi: EuropeanaApiService = RetrofitClient.europeanaApiService,
    private val openOpusApi: OpenOpusApiService = RetrofitClient.openOpusApiService,
    private val noteDao: NoteDao,
    private val composerDao: ComposerDao,
    private val europeanaDao: EuropeanaDao,
    private val multimediaDao: MultimediaDao,
    private val sessionManager: SessionManager
) {

    private val searchedComposers = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    companion object {
        private const val RAW_TAG = "BALLET_API_RAW"

        @Volatile
        private var instance: BalletRepository? = null

        fun getInstance(context: Context): BalletRepository {
            return instance ?: synchronized(this) {
                val db = AppDatabase.getInstance(context)
                instance ?: BalletRepository(
                    balletApi = RetrofitClient.balletApiService,
                    europeanaApi = RetrofitClient.europeanaApiService,
                    openOpusApi = RetrofitClient.openOpusApiService,
                    noteDao = db.noteDao(),
                    composerDao = db.composerDao(),
                    europeanaDao = db.europeanaDao(),
                    multimediaDao = db.multimediaDao(),
                    sessionManager = SessionManager.getInstance(context)
                ).also { instance = it }
            }
        }
    }

    // --- Remote: Ballet API with Room Fallback ---

    suspend fun getBallets(): Result<List<BalletDto>> = withContext(Dispatchers.IO) {
        try {
            val list = balletApi.getBallets()
            val cacheMap = try {
                val allCached = europeanaDao.getAllRecords()
                allCached.groupBy { it.workId }
            }
            catch (e: Exception) {
                emptyMap()
            }

            val enrichedList = list.map { ballet ->
                if (ballet.multimedia?.coverImageUrl.isNullOrBlank()) {
                    val records = cacheMap[ballet.id] ?: emptyList()
                    val fallbackImg =
                            records.firstOrNull { !it.highResUrl.isNullOrBlank() }?.highResUrl
                            ?: records.firstOrNull { !it.previewUrl.isNullOrBlank() }?.previewUrl
                    if (!fallbackImg.isNullOrBlank()) {
                        ballet.copy() // TODO: aplicar el fallback en multimedia.coverImageUrl
                    }
                    else ballet
                }
                else {
                    ballet
                }
            }
            Result.success(enrichedList)
        } catch (e: Exception) {
            Log.e(RAW_TAG, "GET BALLETS ERROR: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun getBalletById(id: Int): Result<BalletDto> = withContext(Dispatchers.IO) {
        try {
            Log.d(RAW_TAG, "Fetching ballet by ID: $id")
            val item = try {
                balletApi.getBalletById(id)
            }
            catch (e: Exception) {
                Log.w(
                        RAW_TAG,
                        "getBalletById($id) failed: ${e.message}. Attempting fallback via getBallets()",
                        e
                     )
                val fullList = balletApi.getBallets()
                fullList.firstOrNull { it.id == id } ?: throw e
            }
            val enrichedItem = try {
                if (item.multimedia?.coverImageUrl.isNullOrBlank()) {
                    val cachedRecords = europeanaDao.getRecordsForWork(id)
                    val fallbackImg =
                            cachedRecords.firstOrNull { !it.highResUrl.isNullOrBlank() }?.highResUrl
                            ?: cachedRecords.firstOrNull { !it.previewUrl.isNullOrBlank() }?.previewUrl
                    if (!fallbackImg.isNullOrBlank()) {
                        item.copy()
                    }
                    else item
                }
                else {
                    item
                }
            }
            catch (e: Exception) {
                Log.w(RAW_TAG, "Error enriching ballet $id cover image: ${e.message}", e)
                item
            }
            Result.success(enrichedItem)
        } catch (e: Exception) {
            Log.e(RAW_TAG, "GET BALLET BY ID ERROR for ID $id: ${e.message}", e)
            Result.failure(e)
        }
    }

    // --- Remote + Local Room: Europeana API ---

    suspend fun getEuropeanaImages(
            searchTerm: String, workId: Int = -1
                                  ): Result<List<EuropeanaItemDto>> = withContext(Dispatchers.IO) {
        if (searchTerm.isBlank()) return@withContext Result.success(emptyList())

        val currentTime = System.currentTimeMillis()
        val cacheTtlMs = 24 * 60 * 60 * 1000L // 24 hours TTL
        val lastQueryTime =
                if (workId != -1) sessionManager.getEuropeanaLastQueryTime(workId) else 0L
        val cachedRecords =
                if (workId != -1) europeanaDao.getRecordsForWork(workId) else emptyList()

        // Cache hit: If query was already executed within TTL (24 hours), skip network call!
        if (workId != -1 && lastQueryTime > 0L && (currentTime - lastQueryTime) < cacheTtlMs) {
            return@withContext Result.success(emptyList())
        }

        try {
            val apiKey = BuildConfig.EUROPEANA_API_KEY
            val filteredQuery = "$searchTerm AND (TYPE:IMAGE OR TYPE:VIDEO OR TYPE:SOUND)"
            val response = europeanaApi.searchEuropeana(apiKey = apiKey, query = filteredQuery)
            if (response.success) {
                val items = response.items

                // Filter for usable and playable items, then update Room cache
                if (workId != -1) {
                    val existingRecords =
                            europeanaDao.getRecordsForWork(workId).associateBy { it.europeanaId }
                    val usefulEntities = mutableListOf<EuropeanaEntity>()
                    items.forEachIndexed { idx, item ->
                        val mediaType = (item.type ?: "IMAGE").uppercase().trim()
                        val directMedia =
                                item.isShownBy?.firstOrNull { it.isNotBlank() }?.trim()
                                ?: item.isShownAt?.firstOrNull { it.isNotBlank() }?.trim()
                                        .orEmpty()
                        val previewMedia =
                                item.edmPreview?.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                        val eurId = item.id.ifBlank { "eur_${workId}_$idx" }
                        val prevRecord = existingRecords[eurId]

                        when (mediaType) {
                            "SOUND", "AUDIO" -> {
                                if (isPlayableAudio(directMedia)) {
                                    val isStillPlayable =
                                            if (prevRecord != null && !prevRecord.isPlayable && prevRecord.highResUrl == directMedia) {
                                                false
                                            }
                                            else {
                                                true
                                            }
                                    usefulEntities.add(
                                            EuropeanaEntity(
                                                    europeanaId = eurId,
                                                    workId = workId,
                                                    title = item.title?.firstOrNull().orEmpty(),
                                                    creator = item.dcCreator?.firstOrNull(),
                                                    dataProvider = item.dataProvider?.firstOrNull()
                                                                   ?: item.provider?.firstOrNull(),
                                                    license = item.rights?.firstOrNull(),
                                                    sourceUrl = item.isShownAt?.firstOrNull(),
                                                    highResUrl = directMedia,
                                                    previewUrl = previewMedia.ifBlank { null },
                                                    mediaType = "SOUND",
                                                    year = item.year?.firstOrNull(),
                                                    country = item.country?.firstOrNull(),
                                                    europeanaPageUrl = item.guid,
                                                    isPlayable = isStillPlayable
                                                           )
                                                      )
                                }
                            }

                            "VIDEO" -> {
                                if (isPlayableVideo(directMedia)) {
                                    val isStillPlayable =
                                            if (prevRecord != null && !prevRecord.isPlayable && prevRecord.highResUrl == directMedia) {
                                                false
                                            }
                                            else {
                                                true
                                            }
                                    usefulEntities.add(
                                            EuropeanaEntity(
                                                    europeanaId = eurId,
                                                    workId = workId,
                                                    title = item.title?.firstOrNull().orEmpty(),
                                                    creator = item.dcCreator?.firstOrNull(),
                                                    dataProvider = item.dataProvider?.firstOrNull()
                                                                   ?: item.provider?.firstOrNull(),
                                                    license = item.rights?.firstOrNull(),
                                                    sourceUrl = item.isShownAt?.firstOrNull(),
                                                    highResUrl = directMedia,
                                                    previewUrl = previewMedia.ifBlank { null },
                                                    mediaType = "VIDEO",
                                                    year = item.year?.firstOrNull(),
                                                    country = item.country?.firstOrNull(),
                                                    europeanaPageUrl = item.guid,
                                                    isPlayable = isStillPlayable
                                                           )
                                                      )
                                }
                            }

                            "IMAGE" -> {
                                val highResImg = extractHighResImageUrl(item)
                                val previewImg = previewMedia.ifBlank { highResImg.orEmpty() }
                                if (!highResImg.isNullOrBlank() || previewImg.isNotBlank()) {
                                    usefulEntities.add(
                                            EuropeanaEntity(
                                                    europeanaId = eurId,
                                                    workId = workId,
                                                    title = item.title?.firstOrNull().orEmpty(),
                                                    creator = item.dcCreator?.firstOrNull(),
                                                    dataProvider = item.dataProvider?.firstOrNull()
                                                                   ?: item.provider?.firstOrNull(),
                                                    license = item.rights?.firstOrNull(),
                                                    sourceUrl = item.isShownAt?.firstOrNull(),
                                                    highResUrl = highResImg ?: previewImg,
                                                    previewUrl = previewImg.ifBlank { highResImg },
                                                    mediaType = "IMAGE",
                                                    year = item.year?.firstOrNull(),
                                                    country = item.country?.firstOrNull(),
                                                    europeanaPageUrl = item.guid,
                                                    isPlayable = true
                                                           )
                                                      )
                                }
                            }
                        }
                    }

                    europeanaDao.deleteRecordsForWork(workId)
                    if (usefulEntities.isNotEmpty()) {
                        europeanaDao.insertRecords(usefulEntities)
                    }
                    sessionManager.setEuropeanaLastQueryTime(workId, currentTime)
                }

                Result.success(items)
            } else {
                Result.success(emptyList())
            }
        } catch (e: Exception) {
            Log.e(RAW_TAG, "EUROPEANA FETCH ERROR: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun getCachedEuropeanaRecords(workId: Int): List<EuropeanaEntity> = withContext(
            Dispatchers.IO
                                                                                           ) {
        europeanaDao.getRecordsForWork(workId)
    }

    fun getEuropeanaRecordsFlow(workId: Int): kotlinx.coroutines.flow.Flow<List<EuropeanaEntity>> {
        return europeanaDao.getRecordsFlowForWork(workId)
    }

    fun isEuropeanaFetchCompleted(workId: Int): Boolean {
        return sessionManager.getEuropeanaLastQueryTime(workId) > 0L
    }

    suspend fun markEuropeanaRecordUnplayable(europeanaId: String) = withContext(Dispatchers.IO) {
        europeanaDao.markAsUnplayable(europeanaId)
    }

    suspend fun resetAudioPlayableState(workId: Int = -1) = withContext(Dispatchers.IO) {
        if (workId == -1) {
            europeanaDao.resetAllPlayable()
        }
        else {
            europeanaDao.resetPlayableForWork(workId)
        }
    }

    // --- Remote + Local Room: Open Opus API ---

    suspend fun searchComposer(composerName: String): Result<List<OpenOpusComposerDto>> = withContext(Dispatchers.IO) {
        if (composerName.isBlank()) return@withContext Result.success(emptyList())
        val names = composerName.split("/", "•", ",").map { it.trim() }.filter { it.isNotBlank() }
        if (names.isEmpty()) return@withContext Result.success(emptyList())

        val allComposers = mutableListOf<OpenOpusComposerDto>()
        for (name in names) {
            val normalizedName = name.lowercase().trim()
            try {
                val existing = composerDao.getComposerByName(name)
                if (existing != null) {
                    continue
                }
                if (searchedComposers.contains(normalizedName)) {
                    continue
                }
                searchedComposers.add(normalizedName)
                val response = openOpusApi.searchComposer(name)
                val composers = response.composers
                if (composers.isNotEmpty()) {
                    val comp = composers.first()
                    val entity = ComposerEntity(
                            composerId = comp.id,
                            name = comp.name,
                            completeName = comp.completeName,
                            birth = comp.birth,
                            death = comp.death,
                            epoch = comp.epoch,
                            portrait = comp.portrait
                                               )
                    composerDao.insertComposer(entity)
                    allComposers.add(comp)
                }
            }
            catch (e: Exception) {
                Log.e(RAW_TAG, "OPEN OPUS FETCH ERROR FOR $name: ${e.message}", e)
            }
        }
        Result.success(allComposers)
    }

    suspend fun getCachedComposers(composerName: String): List<ComposerEntity> = withContext(
            Dispatchers.IO
                                                                                            ) {
        if (composerName.isBlank()) return@withContext emptyList()
        val names = composerName.split("/", "•", ",").map { it.trim() }.filter { it.isNotBlank() }
        names.mapNotNull { name -> composerDao.getComposerByName(name) }
    }

    // --- Local: SessionManager (Favorites & Preferences) ---

    fun isFavorite(workId: Int): Boolean = sessionManager.isFavorite(workId)

    fun toggleFavorite(workId: Int): Boolean = sessionManager.toggleFavorite(workId)

    fun setFavorite(workId: Int, isFav: Boolean) = sessionManager.setFavorite(workId, isFav)

    fun getFavoriteIds(): Set<String> = sessionManager.getFavoriteIds()

    fun getLastViewedWorkId(): Int = sessionManager.getLastViewedWorkId()

    fun setLastViewedWorkId(workId: Int) = sessionManager.setLastViewedWorkId(workId)

    fun getSavedStyles(): Set<String> = sessionManager.getSavedStyles()

    fun saveStyles(styles: Set<String>) = sessionManager.saveStyles(styles)

    fun getStyleTranslations(): Map<String, String> = sessionManager.getStyleTranslations()

    fun getStyleTranslation(rawStyle: String): String = sessionManager.getStyleTranslation(rawStyle)

    fun saveStyleTranslation(
            rawStyle: String, translatedLabel: String
                            ) = sessionManager.saveStyleTranslation(rawStyle, translatedLabel)

    // --- Local: Room (Notes CRUD) ---

    suspend fun getNotesForWork(workId: Int): List<NoteEntity> = withContext(Dispatchers.IO) {
        if (workId == -1) noteDao.getAllNotes() else noteDao.getNotesForWork(workId)
    }

    suspend fun getNoteById(noteId: Long): NoteEntity? = withContext(Dispatchers.IO) {
        noteDao.getNoteById(noteId)
    }

    suspend fun insertNote(note: NoteEntity): Long = withContext(Dispatchers.IO) {
        noteDao.insertNote(note)
    }

    suspend fun updateNote(note: NoteEntity) = withContext(Dispatchers.IO) {
        noteDao.updateNote(note)
    }

    suspend fun deleteNote(note: NoteEntity) = withContext(Dispatchers.IO) {
        noteDao.deleteNote(note)
    }

    suspend fun deleteNoteById(noteId: Long) = withContext(Dispatchers.IO) {
        noteDao.deleteNoteById(noteId)
    }

    // --- Media Filtering & URL Extraction Helpers ---

    private fun isPlayableAudio(url: String): Boolean {
        if (url.isBlank()) return false
        val cleanUrl = url.substringBefore('?').lowercase().trim()
        val hasAudioExt = cleanUrl.endsWith(".mp3") || cleanUrl.endsWith(".m4a") ||
                          cleanUrl.endsWith(".wav") || cleanUrl.endsWith(".aac") ||
                          cleanUrl.endsWith(".ogg") || cleanUrl.endsWith(".oga") ||
                          cleanUrl.endsWith(".flac") || cleanUrl.endsWith(".opus") ||
                          cleanUrl.endsWith(".3gp") || cleanUrl.endsWith(".wma")
        val hasAudioQuery = url.contains("getAudio=true", ignoreCase = true) ||
                            url.contains("audio/mpeg", ignoreCase = true) ||
                            url.contains("audio/mp3", ignoreCase = true) ||
                            url.contains("format=audio", ignoreCase = true)
        val isHtml = cleanUrl.endsWith(".html") || cleanUrl.endsWith(".htm") ||
                     cleanUrl.endsWith(".php") || (cleanUrl.endsWith(".jsp") && !hasAudioQuery)
        return (hasAudioExt || hasAudioQuery) && !isHtml
    }

    private fun isPlayableVideo(url: String): Boolean {
        if (url.isBlank()) return false
        val cleanUrl = url.substringBefore('?').lowercase().trim()
        val hasVideoExt = cleanUrl.endsWith(".mp4") || cleanUrl.endsWith(".webm") ||
                          cleanUrl.endsWith(".mkv") || cleanUrl.endsWith(".m3u8") ||
                          cleanUrl.endsWith(".mpd") || cleanUrl.endsWith(".3gp") ||
                          cleanUrl.endsWith(".ts") || cleanUrl.endsWith(".ogv") ||
                          cleanUrl.endsWith(".mov")
        val hasVideoQuery = url.contains("getVideo=true", ignoreCase = true) ||
                            url.contains("video/mp4", ignoreCase = true) ||
                            url.contains("format=video", ignoreCase = true)
        val isHtml = cleanUrl.endsWith(".html") || cleanUrl.endsWith(".htm") ||
                     cleanUrl.endsWith(".php") || (cleanUrl.endsWith(".jsp") && !hasVideoQuery)
        return (hasVideoExt || hasVideoQuery) && !isHtml
    }

    private fun extractHighResImageUrl(item: EuropeanaItemDto): String? {
        val direct = item.isShownBy?.firstOrNull { it.isNotBlank() }?.trim()
        val preview = item.edmPreview?.firstOrNull { it.isNotBlank() }?.trim()

        if (!direct.isNullOrBlank()) {
            val cleanDirect = direct.substringBefore('?').lowercase()
            val isNonImage = cleanDirect.endsWith(".pdf") || cleanDirect.endsWith(".doc") ||
                             cleanDirect.endsWith(".docx") || cleanDirect.endsWith(
                    ".html"
                                                                                  ) || cleanDirect.endsWith(
                    ".htm"
                                                                                                           )
            if (!isNonImage) {
                if (direct.startsWith("http://gallica.bnf.fr", ignoreCase = true)) {
                    return direct.replace(
                            "http://gallica.bnf.fr", "https://gallica.bnf.fr", ignoreCase = true
                                         )
                }
                return direct
            }
        }

        if (!preview.isNullOrBlank()) {
            if (preview.contains("thumbnail/v2/url.json")) {
                val highResCdn = if (preview.contains("size=")) {
                    preview.replace(Regex("size=[a-zA-Z0-9]+"), "size=w800")
                }
                else {
                    "$preview&size=w800"
                }
                return highResCdn
            }
            return preview
        }

        return direct
    }
}
