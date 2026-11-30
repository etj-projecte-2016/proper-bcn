package com.example.properbcn.domain.model

data class MetroStation(
    val id: Int,
    val name: String,
    val latitude: Double?,
    val longitude: Double?,
    val accessibility: String?,
    val status: String?,
    val lines: List<StationLine> = emptyList()
)

data class MetroLine(
    val id: Int,
    val name: String,
    val colorHex: String?,
    val origin: String?,
    val destination: String?
)

data class StationLine(
    val stationId: Int,
    val lineId: Int,
    val lineStationCode: Int,
    val stationCode: Int,
    val order: Int?,
    val serviceDescription: String?,
    val origin: String?,
    val destination: String?,
    val accessibility: String?,
    val status: String?
)
