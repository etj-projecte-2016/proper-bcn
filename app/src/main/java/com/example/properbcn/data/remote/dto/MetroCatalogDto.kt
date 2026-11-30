package com.example.properbcn.data.remote.dto

data class MetroCatalogDto(
    val lines: List<MetroCatalogLineDto>,
    val stationLines: List<MetroCatalogStationLineDto>
)

data class MetroCatalogLineDto(
    val lineId: Int,
    val name: String?,
    val colorHex: String?,
    val origin: String?,
    val destination: String?
)

data class MetroCatalogStationLineDto(
    val stationGroupId: Int,
    val stationId: Int,
    val lineStationCode: Int,
    val lineId: Int,
    val name: String,
    val latitude: Double?,
    val longitude: Double?,
    val order: Int?,
    val serviceDescription: String?,
    val origin: String?,
    val destination: String?,
    val accessibility: String?,
    val status: String?
)
