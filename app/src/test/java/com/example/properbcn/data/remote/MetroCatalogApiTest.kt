package com.example.properbcn.data.remote

import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class MetroCatalogApiTest {
    private val service = TmbCatalogApiService(OkHttpClient(), "id", "key")

    @Test
    fun parsesRealGeoJsonLineAndStationFields() {
        val lines = service.parseLinesResponse(
            """
            {"type":"FeatureCollection","features":[{"type":"Feature","geometry":{"type":"MultiLineString","coordinates":[]},"properties":{"CODI_LINIA":5,"NOM_LINIA":"L5","ORIGEN_LINIA":"Cornellà Centre","DESTI_LINIA":"Vall d'Hebron","COLOR_LINIA":"005A97"}}]}
            """.trimIndent()
        )
        val stations = service.parseStationsResponse(
            """
            {"type":"FeatureCollection","features":[{"type":"Feature","geometry":{"type":"Point","coordinates":[2.11839717,41.37605648]},"properties":{"CODI_GRUP_ESTACIO":6660515,"CODI_ESTACIO":515,"CODI_ESTACIO_LINIA":515,"CODI_LINIA":5,"NOM_ESTACIO":"Collblanc","ORDRE_ESTACIO":8,"DESC_SERVEI":"Cornellà Centre - Vall d'Hebron","ORIGEN_SERVEI":"Cornellà Centre","DESTI_SERVEI":"Vall d'Hebron","NOM_TIPUS_ACCESSIBILITAT":"Accessible","NOM_TIPUS_ESTAT":"Operatiu"}}]}
            """.trimIndent()
        )

        assertEquals(5, lines.single().lineId)
        assertEquals("005A97", lines.single().colorHex)
        assertEquals(6660515, stations.single().stationGroupId)
        assertEquals(515, stations.single().lineStationCode)
        assertEquals(41.37605648, stations.single().latitude!!, 0.00000001)
        assertEquals(2.11839717, stations.single().longitude!!, 0.00000001)
        assertNotNull(stations.single().accessibility)
    }

    @Test(expected = TmbCatalogApiException::class)
    fun rejectsNonFeatureCollection() {
        service.parseStationsResponse("{\"type\":\"Feature\",\"features\":[]}")
    }
}
