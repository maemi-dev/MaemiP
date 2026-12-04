package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MusicaEntity::class,
        PlaylistEntity::class,
        PlaylistMusicaCrossRef::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MaemiDatabase : RoomDatabase() {
    abstract fun musicaDao(): MusicaDao
    abstract fun playlistDao(): PlaylistDao

    companion object {
        @Volatile
        private var INSTANCE: MaemiDatabase? = null

        fun getInstance(context: Context): MaemiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MaemiDatabase::class.java,
                    "maemi_p_database"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
