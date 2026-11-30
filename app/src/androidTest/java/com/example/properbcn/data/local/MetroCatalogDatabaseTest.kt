package com.example.properbcn.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MetroCatalogDatabaseTest {
    private val database: ProperBcnDatabase = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Context>(),
        ProperBcnDatabase::class.java
    ).allowMainThreadQueries().build()

    @After
    fun closeDatabase() = database.close()

    @Test
    fun replacesCatalogAndSupportsSearchAndLineQueries() = runBlocking {
        val dao = database.metroCatalogDao()
        dao.replaceCatalog(
            stations = listOf(
                MetroStationEntity(6660515, "Collblanc", 41.37, 2.11, "Accessible", "Operatiu"),
                MetroStationEntity(6660328, "Diagonal", 41.39, 2.16, "Accessible", "Operatiu")
            ),
            lines = listOf(MetroLineEntity(5, "L5", "005A97", "Cornellà Centre", "Vall d'Hebron")),
            relations = listOf(
                StationLineCrossRef(6660515, 5, 515, 515, 8, null, null, "Vall d'Hebron", "Accessible", "Operatiu"),
                StationLineCrossRef(6660328, 5, 521, 521, 14, null, null, "Vall d'Hebron", "Accessible", "Operatiu")
            ),
            metadata = CatalogMetadataEntity(syncedAtMillis = 100L, stationLineCount = 2)
        )

        assertEquals("Collblanc", dao.observeStations().first().first().name)
        assertEquals(2, dao.observeStationsByLine(5).first().size)
        assertEquals(1, dao.searchStations("coll").first().size)
        assertEquals(100L, dao.getMetadata()?.syncedAtMillis)
    }
}
