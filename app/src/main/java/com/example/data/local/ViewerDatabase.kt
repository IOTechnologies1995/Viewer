package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.CueMarkerEntity
import com.example.data.model.TapeEntity

@Database(
    entities = [TapeEntity::class, CueMarkerEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ViewerDatabase : RoomDatabase() {
    abstract fun viewerDao(): ViewerDao

    companion object {
        @Volatile
        private var INSTANCE: ViewerDatabase? = null

        fun getInstance(context: Context): ViewerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ViewerDatabase::class.java,
                    "viewer_tapes.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
