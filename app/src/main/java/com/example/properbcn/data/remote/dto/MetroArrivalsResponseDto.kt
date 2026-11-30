package com.example.properbcn.data.remote.dto

data class MetroArrivalsResponseDto(
    val timestamp: Long,
    val lines: List<MetroLineDto>
)

data class MetroLineDto(
    val lineCode: Int,
    val lineName: String?,
    val stations: List<MetroStationDto>
)

data class MetroStationDto(
    val stationCode: Int,
    val trajectories: List<MetroTrajectoryDto>
)

data class MetroTrajectoryDto(
    val destination: String,
    val arrivals: List<MetroTrainDto>
)

data class MetroTrainDto(
    val serviceCode: Int,
    val arrivalTimestamp: Long
)
