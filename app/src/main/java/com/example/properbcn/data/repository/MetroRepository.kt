package com.example.properbcn.data.repository

import com.example.properbcn.data.remote.MetroArrivalsDataSource
import com.example.properbcn.data.remote.TmbApiError
import com.example.properbcn.data.remote.TmbApiException
import com.example.properbcn.domain.model.MetroArrival
import com.example.properbcn.domain.model.MetroArrivalResult
import com.example.properbcn.domain.model.MetroJourney

class MetroRepository(
    private val dataSource: MetroArrivalsDataSource,
    private val clockMillis: () -> Long = System::currentTimeMillis
) {
    suspend fun getArrivals(journey: MetroJourney): MetroArrivalResult {
        val response = try {
            dataSource.getMetroArrivals(journey.stationCode)
        } catch (error: TmbApiException) {
            throw error.toRepositoryException()
        }
        val line = response.lines.firstOrNull { it.lineCode == journey.lineCode }
            ?: throw MetroRepositoryException(MetroRepositoryError.LineNotFound)
        val station = line.stations.firstOrNull { it.stationCode == journey.stationCode }
            ?: throw MetroRepositoryException(MetroRepositoryError.StationNotFound)
        val trajectory = station.trajectories.firstOrNull {
            it.destination.equals(journey.destination, ignoreCase = true)
        } ?: throw MetroRepositoryException(MetroRepositoryError.DestinationNotFound)

        val arrivals = trajectory.arrivals
            .asSequence()
            .filter { it.arrivalTimestamp >= clockMillis() }
            .map { MetroArrival(it.serviceCode, it.arrivalTimestamp) }
            .sortedBy { it.arrivalTimestamp }
            .toList()

        return MetroArrivalResult(
            stationCode = journey.stationCode,
            stationName = journey.stationName,
            lineCode = journey.lineCode,
            lineName = line.lineName ?: journey.lineName,
            destination = journey.destination,
            updatedAtMillis = response.timestamp,
            arrivals = arrivals
        )
    }
}

enum class MetroRepositoryError {
    Network,
    Authentication,
    Http,
    MalformedResponse,
    LineNotFound,
    StationNotFound,
    DestinationNotFound
}

class MetroRepositoryException(val error: MetroRepositoryError) : Exception()

fun TmbApiException.toRepositoryException() = MetroRepositoryException(
    when (error) {
        TmbApiError.Network -> MetroRepositoryError.Network
        TmbApiError.Authentication -> MetroRepositoryError.Authentication
        TmbApiError.Http -> MetroRepositoryError.Http
        TmbApiError.MalformedResponse -> MetroRepositoryError.MalformedResponse
    }
)
