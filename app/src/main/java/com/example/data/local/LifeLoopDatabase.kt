package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ActiveLifeEntity::class, TimeSnapshotEntity::class, LegacyEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LifeLoopDatabase : RoomDatabase() {
    abstract fun lifeLoopDao(): LifeLoopDao

    companion object {
        @Volatile
        private var INSTANCE: LifeLoopDatabase? = null

        fun getInstance(context: Context): LifeLoopDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LifeLoopDatabase::class.java,
                    "lifeloop_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
