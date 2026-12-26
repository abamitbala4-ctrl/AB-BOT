package com.abamitbala.abbot.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [PredictionRecord::class], version = 1, exportSchema = false)
abstract class ABBotDatabase : RoomDatabase() {
    abstract fun predictionDao(): PredictionDao
    companion object {
        @Volatile private var INSTANCE: ABBotDatabase? = null
        fun get(context: Context): ABBotDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, ABBotDatabase::class.java, "ab-bot.db")
                .build().also { INSTANCE = it }
        }
    }
}
