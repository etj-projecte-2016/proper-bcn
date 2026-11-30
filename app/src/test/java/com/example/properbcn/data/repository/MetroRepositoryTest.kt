package com.example.properbcn.data.repository

import com.example.properbcn.data.remote.MetroArrivalsDataSource
import com.example.properbcn.data.remote.dto.MetroArrivalsResponseDto
import com.example.properbcn.data.remote.dto.MetroLineDto
import com.example.properbcn.data.remote.dto.MetroStationDto
import com.example.properbcn.data.remote.dto.MetroTrainDto
import com.example.properbcn.data.remote.dto.MetroTrajectoryDto
import com.example.properbcn.domain.model.MetroJourney
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetroRepositoryTest {
    private val journey = MetroJourney(
        stationCode = 516,
        stationName = "Collblanc",
        lineCode = 5,
        lineName = "L5",
        destination = "Vall d'Hebron"
    )

    @Test
    fun `maps one upcoming train`() = runBlocking {
        val result = repositoryWith(listOf(train(1_100))).getArrivals(journey)

        assertEquals(1, result.arrivals.size)
        assertEquals(7, result.arrivals.single().serviceCode)
        assertEquals(1_100, result.arrivals.single().arrivalTimestamp)
    }

    @Test
    fun `keeps multiple upcoming trains`() = runBlocking {
        val result = repositoryWith(listOf(train(1_100), train(1_200), train(1_300)))
            .getArrivals(journey)

        assertEquals(3, result.arrivals.size)
    }

    @Test
    fun `sorts arrivals chronologically`() = runBlocking {
        val result = repositoryWith(listOf(train(1_300), train(1_100), train(1_200)))
            .getArrivals(journey)

        assertEquals(listOf(1_100L, 1_200L, 1_300L), result.arrivals.map { it.arrivalTimestamp })
    }

    @Test
    fun `returns empty arrivals when none are upcoming`() = runBlocking {
        val result = repositoryWith(listOf(train(900))).getArrivals(journey)

        assertTrue(result.arrivals.isEmpty())
    }

    @Test
    fun `throws when destination does not exist`() = runBlocking {
        val error = runCatching {
            repositoryWith(emptyList(), destination = "Cornellà Centre").getArrivals(journey)
        }.exceptionOrNull()

        assertEquals(MetroRepositoryError.DestinationNotFound, (error as MetroRepositoryException).error)
    }

    @Test
    fun `throws when line does not exist`() = runBlocking {
        val error = runCatching {
            repositoryWith(emptyList(), lineCode = 3).getArrivals(journey)
        }.exceptionOrNull()

        assertEquals(MetroRepositoryError.LineNotFound, (error as MetroRepositoryException).error)
    }

    private fun repositoryWith(
        arrivals: List<MetroTrainDto>,
        lineCode: Int = 5,
        destination: String = "Vall d'Hebron"
    ): MetroRepository {
        val dataSource = object : MetroArrivalsDataSource {
            override suspend fun getMetroArrivals(stationCode: Int) = response(
                lineCode = lineCode,
                destination = destination,
                arrivals = arrivals
            )
        }
        return MetroRepository(dataSource) { 1_000L }
    }

    private fun response(
        lineCode: Int,
        destination: String,
        arrivals: List<MetroTrainDto>
    ) = MetroArrivalsResponseDto(
        timestamp = 1_000L,
        lines = listOf(
            MetroLineDto(
                lineCode = lineCode,
                lineName = "L5",
                stations = listOf(
                    MetroStationDto(
                        stationCode = 516,
                        trajectories = listOf(
                            MetroTrajectoryDto(destination, arrivals)
                        )
                    )
                )
            )
        )
    )

    private fun train(timestamp: Long) = MetroTrainDto(7, timestamp)
}
