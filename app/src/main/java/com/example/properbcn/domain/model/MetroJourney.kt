package com.example.properbcn.domain.model

data class MetroJourney(
    val stationCode: Int,
    val stationName: String,
    val lineCode: Int,
    val lineName: String,
    val destination: String
)
