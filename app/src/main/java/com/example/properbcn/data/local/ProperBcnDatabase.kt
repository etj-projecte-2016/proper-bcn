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
        CatalogMetadataEntity::class,
        FavoriteStationEntity::class
    ],
    version = 2,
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
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }

        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS favorite_stations " +
                        "(stationId INTEGER NOT NULL, savedAtMillis INTEGER NOT NULL, PRIMARY KEY(stationId))"
                )
            }
        }
    }
}
