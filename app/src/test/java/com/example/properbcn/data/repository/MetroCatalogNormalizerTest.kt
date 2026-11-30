package com.example.properbcn.data.repository

import com.example.properbcn.data.remote.dto.MetroCatalogDto
import com.example.properbcn.data.remote.dto.MetroCatalogLineDto
import com.example.properbcn.data.remote.dto.MetroCatalogStationLineDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetroCatalogNormalizerTest {
    @Test
    fun deduplicatesRelationsAndPreservesPhysicalStationIdentity() {
        val result = MetroCatalogNormalizer.normalize(
            MetroCatalogDto(
                lines = listOf(
                    MetroCatalogLineDto(5, "L5", "005A97", "Cornellà Centre", "Vall d'Hebron"),
                    MetroCatalogLineDto(91, "L9S", "FB712B", "Aeroport T1", "Zona Universitària")
                ),
                stationLines = listOf(
                    stationLine(5, 515, 515, "Collblanc"),
                    stationLine(5, 515, 515, "Collblanc"),
                    stationLine(91, 916, 9116, "Collblanc")
                )
            )
        )

        assertEquals(1, result.stations.size)
        assertEquals(2, result.relations.size)
        assertEquals(1, result.discardedDuplicateCount)
        assertEquals(1, result.interchangeCount)
        assertEquals(6660515, result.stations.single().stationId)
        assertTrue(result.relations.any { it.stationCode == 515 })
        assertTrue(result.relations.any { it.stationCode == 916 })
    }

    private fun stationLine(lineId: Int, stationCode: Int, lineStationCode: Int, name: String) =
        MetroCatalogStationLineDto(
            stationGroupId = 6660515,
            stationId = stationCode,
            lineStationCode = lineStationCode,
            lineId = lineId,
            name = name,
            latitude = 41.37,
            longitude = 2.11,
            order = 8,
            serviceDescription = null,
            origin = null,
            destination = null,
            accessibility = "Accessible",
            status = "Operatiu"
        )
}
