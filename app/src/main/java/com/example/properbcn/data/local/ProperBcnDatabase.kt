package com.example.properbcn.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MetroStationEntity::class,
        MetroLineEntity::class,
        StationLineCrossRef::class,
        CatalogMetadataEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class ProperBcnDatabase : RoomDatabase() {
    abstract fun metroCatalogDao(): MetroCatalogDao

    companion object {
        @Volatile
        private var instance: ProperBcnDatabase? = null

        fun getInstance(context: Context): ProperBcnDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ProperBcnDatabase::class.java,
                    "properbcn.db"
                ).build().also { instance = it }
            }
    }
}
