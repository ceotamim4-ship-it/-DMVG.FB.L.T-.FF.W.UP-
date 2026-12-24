package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CloneInstanceEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TwinSpaceDatabase : RoomDatabase() {
    abstract fun cloneInstanceDao(): CloneInstanceDao

    companion object {
        @Volatile
        private var INSTANCE: TwinSpaceDatabase? = null

        fun getInstance(context: Context): TwinSpaceDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TwinSpaceDatabase::class.java,
                    "twinspace_vault.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
