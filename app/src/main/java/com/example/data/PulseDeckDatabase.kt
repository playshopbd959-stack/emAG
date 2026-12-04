package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [GameEntity::class, ProfileEntity::class],
    version = 1,
    exportSchema = false
)
abstract class PulseDeckDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
    abstract fun profileDao(): ProfileDao

    companion object {
        @Volatile
        private var INSTANCE: PulseDeckDatabase? = null

        fun getInstance(context: Context): PulseDeckDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PulseDeckDatabase::class.java,
                    "pulsedeck_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
