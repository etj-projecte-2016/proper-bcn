package com.example.properbcn.data.repository

import com.example.properbcn.data.local.MetroLineEntity
import com.example.properbcn.data.local.MetroStationEntity
import com.example.properbcn.data.local.StationLineCrossRef
import com.example.properbcn.data.remote.dto.MetroCatalogDto

data class NormalizedCatalog(
    val stations: List<MetroStationEntity>,
    val lines: List<MetroLineEntity>,
    val relations: List<StationLineCrossRef>,
    val discardedDuplicateCount: Int,
    val interchangeCount: Int
)

object MetroCatalogNormalizer {
    fun normalize(catalog: MetroCatalogDto): NormalizedCatalog {
        if (catalog.lines.isEmpty() || catalog.stationLines.isEmpty()) {
            throw CatalogValidationException(CatalogValidationError.EmptyResponse)
        }

        val lines = catalog.lines
            .distinctBy { it.lineId }
            .map { line ->
                MetroLineEntity(
                    lineId = line.lineId,
                    name = line.name?.takeIf { it.isNotBlank() } ?: "L${line.lineId}",
                    colorHex = line.colorHex,
                    origin = line.origin,
                    destination = line.destination
                )
            }
        val lineIds = lines.map { it.lineId }.toSet()
        val uniqueRelations = catalog.stationLines.distinctBy {
            Triple(it.stationGroupId, it.lineId, it.lineStationCode)
        }
        val discardedDuplicateCount = catalog.stationLines.size - uniqueRelations.size
        if (!uniqueRelations.all { it.lineId in lineIds }) {
            throw CatalogValidationException(CatalogValidationError.PartialResponse)
        }

        val stations = uniqueRelations
            .groupBy { it.stationGroupId }
            .map { (stationId, records) ->
                val first = records.first()
                MetroStationEntity(
                    stationId = stationId,
                    name = first.name,
                    latitude = records.mapNotNull { it.latitude }.firstOrNull(),
                    longitude = records.mapNotNull { it.longitude }.firstOrNull(),
                    accessibility = records.mapNotNull { it.accessibility }.distinct().joinToString(" · ").ifBlank { null },
                    status = records.mapNotNull { it.status }.distinct().joinToString(" · ").ifBlank { null }
                )
            }
        val relations = uniqueRelations.map {
            StationLineCrossRef(
                stationId = it.stationGroupId,
                lineId = it.lineId,
                lineStationCode = it.lineStationCode,
                stationCode = it.stationId,
                stationOrder = it.order,
                serviceDescription = it.serviceDescription,
                origin = it.origin,
                destination = it.destination,
                accessibility = it.accessibility,
                status = it.status
            )
        }
        val interchangeCount = uniqueRelations
            .groupBy { it.stationGroupId }
            .count { (_, records) -> records.map { it.lineId }.distinct().size > 1 }
        return NormalizedCatalog(
            stations = stations,
            lines = lines,
            relations = relations,
            discardedDuplicateCount = discardedDuplicateCount,
            interchangeCount = interchangeCount
        )
    }
}

enum class CatalogValidationError {
    EmptyResponse,
    PartialResponse,
    InvalidResponse
}

class CatalogValidationException(val error: CatalogValidationError) : Exception()
