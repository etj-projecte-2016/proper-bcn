package com.example.properbcn.domain.model

data class MetroArrivalResult(
    val stationCode: Int,
    val stationName: String,
    val lineCode: Int,
    val lineName: String,
    val destination: String,
    val updatedAtMillis: Long,
    val arrivals: List<MetroArrival>
)
