package com.abamitbala.abbot.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PredictionDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(record: PredictionRecord)

    @Query("SELECT * FROM prediction_records ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<PredictionRecord>>

    @Query("UPDATE prediction_records SET outcome = :outcome WHERE id = :id")
    suspend fun setOutcome(id: String, outcome: String)
}
