package com.gf.ballet_wiki.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface EuropeanaDao {

    @Query("SELECT * FROM europeana_records WHERE work_id = :workId")
    suspend fun getRecordsForWork(workId: Int): List<EuropeanaEntity>

    @Query("SELECT * FROM europeana_records WHERE work_id = :workId")
    fun getRecordsFlowForWork(workId: Int): kotlinx.coroutines.flow.Flow<List<EuropeanaEntity>>

    @Query("SELECT * FROM europeana_records WHERE work_id = :workId AND is_playable = 1")
    suspend fun getPlayableRecordsForWork(workId: Int): List<EuropeanaEntity>

    @Query("SELECT * FROM europeana_records")
    suspend fun getAllRecords(): List<EuropeanaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecords(records: List<EuropeanaEntity>)

    @Query("UPDATE europeana_records SET is_playable = 0 WHERE europeana_id = :europeanaId")
    suspend fun markAsUnplayable(europeanaId: String)

    @Query("UPDATE europeana_records SET is_playable = 1 WHERE work_id = :workId")
    suspend fun resetPlayableForWork(workId: Int)

    @Query("UPDATE europeana_records SET is_playable = 1")
    suspend fun resetAllPlayable()

    @Query("DELETE FROM europeana_records WHERE work_id = :workId")
    suspend fun deleteRecordsForWork(workId: Int)
}
