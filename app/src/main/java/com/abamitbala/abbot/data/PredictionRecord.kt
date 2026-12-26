package com.abamitbala.abbot.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "prediction_records")
data class PredictionRecord(
    @PrimaryKey val id: String,
    val symbol: String,
    val sourceId: String,
    val marketType: String,
    val candleInterval: String,
    val horizonMinutes: Int,
    val direction: String,
    val heuristicScore: Int,
    val createdAt: Long,
    val outcome: String? = null
)
