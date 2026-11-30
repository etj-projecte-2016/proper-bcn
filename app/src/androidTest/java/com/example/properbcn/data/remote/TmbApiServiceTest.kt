package com.example.properbcn.data.remote

import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test

class TmbApiServiceTest {
    @Test
    fun parsesNumericServiceCodeReturnedAsString() {
        val response = TmbApiService(
            client = OkHttpClient(),
            appId = "test-app-id",
            appKey = "test-app-key"
        ).parseResponse(
            """
            {
              "timestamp": 1700000000000,
              "linies": [
                {
                  "codi_linia": 5,
                  "nom_linia": "L5",
                  "estacions": [
                    {
                      "codi_estacio": 516,
                      "linies_trajectes": [
                        {
                          "desti_trajecte": "Vall d'Hebron",
                          "propers_trens": [
                            {
                              "codi_servei": "7",
                              "temps_arribada": 1700000123456
                            }
                          ]
                        }
                      ]
                    }
                  ]
                }
              ]
            }
            """.trimIndent()
        )

        val line = response.lines.single()
        val station = line.stations.single()
        val train = station.trajectories.single().arrivals.single()
        assertEquals(5, line.lineCode)
        assertEquals(516, station.stationCode)
        assertEquals(7, train.serviceCode)
        assertEquals(1700000123456L, train.arrivalTimestamp)
    }
}
