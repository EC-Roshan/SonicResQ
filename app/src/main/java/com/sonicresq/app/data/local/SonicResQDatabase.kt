package com.sonicresq.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        EmergencyEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SonicResQDatabase : RoomDatabase() {

    abstract fun emergencyDao(): EmergencyDao

    companion object {

        @Volatile
        private var INSTANCE: SonicResQDatabase? = null

        fun getInstance(context: Context): SonicResQDatabase {

            return INSTANCE ?: synchronized(this) {

                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SonicResQDatabase::class.java,
                    "sonicresq_database"
                )
                    .build()
                    .also {
                        INSTANCE = it
                    }
            }
        }
    }
}