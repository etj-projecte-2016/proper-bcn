package com.example.properbcn.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "metro_stations",
    indices = [Index(value = ["name"])]
)
data class MetroStationEntity(
    @androidx.room.PrimaryKey val stationId: Int,
    val name: String,
    val latitude: Double?,
    val longitude: Double?,
    val accessibility: String?,
    val status: String?
)

@Entity(tableName = "metro_lines")
data class MetroLineEntity(
    @androidx.room.PrimaryKey val lineId: Int,
    val name: String,
    val colorHex: String?,
    val origin: String?,
    val destination: String?
)

@Entity(
    tableName = "station_line_cross_ref",
    primaryKeys = ["stationId", "lineId", "lineStationCode"],
    foreignKeys = [
        ForeignKey(
            entity = MetroStationEntity::class,
            parentColumns = ["stationId"],
            childColumns = ["stationId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MetroLineEntity::class,
            parentColumns = ["lineId"],
            childColumns = ["lineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["lineId"]),
        Index(value = ["stationId"]),
        Index(value = ["stationCode"])
    ]
)
data class StationLineCrossRef(
    val stationId: Int,
    val lineId: Int,
    val lineStationCode: Int,
    val stationCode: Int,
    val stationOrder: Int?,
    val serviceDescription: String?,
    val origin: String?,
    val destination: String?,
    val accessibility: String?,
    val status: String?
)

@Entity(tableName = "catalog_metadata")
data class CatalogMetadataEntity(
    @androidx.room.PrimaryKey val id: Int = 0,
    val syncedAtMillis: Long,
    val stationLineCount: Int
)

@Entity(tableName = "favorite_stations")
data class FavoriteStationEntity(
    @androidx.room.PrimaryKey val stationId: Int,
    val savedAtMillis: Long
)
