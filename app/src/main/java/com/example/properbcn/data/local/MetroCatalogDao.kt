package com.example.properbcn.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class MetroStationLineRow(
    val stationId: Int,
    val stationName: String,
    val latitude: Double?,
    val longitude: Double?,
    val stationAccessibility: String?,
    val stationStatus: String?,
    val lineId: Int,
    val lineStationCode: Int,
    val stationCode: Int,
    val stationOrder: Int?,
    val serviceDescription: String?,
    val relationOrigin: String?,
    val relationDestination: String?,
    val relationAccessibility: String?,
    val relationStatus: String?
)

@Dao
abstract class MetroCatalogDao {
    @Query("SELECT * FROM metro_stations ORDER BY name COLLATE NOCASE")
    abstract fun observeStations(): Flow<List<MetroStationEntity>>

    @Query(
        """
        SELECT s.stationId AS stationId, s.name AS stationName, s.latitude AS latitude,
            s.longitude AS longitude, s.accessibility AS stationAccessibility,
            s.status AS stationStatus, r.lineId AS lineId,
            r.lineStationCode AS lineStationCode, r.stationCode AS stationCode,
            r.stationOrder AS stationOrder, r.serviceDescription AS serviceDescription,
            r.origin AS relationOrigin, r.destination AS relationDestination,
            r.accessibility AS relationAccessibility, r.status AS relationStatus
        FROM metro_stations s
        INNER JOIN station_line_cross_ref r ON r.stationId = s.stationId
        ORDER BY s.name COLLATE NOCASE, r.stationOrder IS NULL, r.stationOrder
        """
    )
    abstract fun observeStationLines(): Flow<List<MetroStationLineRow>>

    @Query("SELECT * FROM metro_stations WHERE name LIKE '%' || :query || '%' COLLATE NOCASE ORDER BY name COLLATE NOCASE")
    abstract fun searchStations(query: String): Flow<List<MetroStationEntity>>

    @Query(
        """
        SELECT s.stationId AS stationId, s.name AS stationName, s.latitude AS latitude,
            s.longitude AS longitude, s.accessibility AS stationAccessibility,
            s.status AS stationStatus, r.lineId AS lineId,
            r.lineStationCode AS lineStationCode, r.stationCode AS stationCode,
            r.stationOrder AS stationOrder, r.serviceDescription AS serviceDescription,
            r.origin AS relationOrigin, r.destination AS relationDestination,
            r.accessibility AS relationAccessibility, r.status AS relationStatus
        FROM metro_stations s
        INNER JOIN station_line_cross_ref r ON r.stationId = s.stationId
        WHERE s.name LIKE '%' || :query || '%' COLLATE NOCASE
        ORDER BY s.name COLLATE NOCASE, r.stationOrder IS NULL, r.stationOrder
        """
    )
    abstract fun searchStationLines(query: String): Flow<List<MetroStationLineRow>>

    @Query(
        """
        SELECT DISTINCT s.* FROM metro_stations s
        INNER JOIN station_line_cross_ref r ON r.stationId = s.stationId
        WHERE r.lineId = :lineId
        ORDER BY r.stationOrder IS NULL, r.stationOrder, s.name COLLATE NOCASE
        """
    )
    abstract fun observeStationsByLine(lineId: Int): Flow<List<MetroStationEntity>>

    @Query(
        """
        SELECT s.stationId AS stationId, s.name AS stationName, s.latitude AS latitude,
            s.longitude AS longitude, s.accessibility AS stationAccessibility,
            s.status AS stationStatus, r.lineId AS lineId,
            r.lineStationCode AS lineStationCode, r.stationCode AS stationCode,
            r.stationOrder AS stationOrder, r.serviceDescription AS serviceDescription,
            r.origin AS relationOrigin, r.destination AS relationDestination,
            r.accessibility AS relationAccessibility, r.status AS relationStatus
        FROM metro_stations s
        INNER JOIN station_line_cross_ref r ON r.stationId = s.stationId
        WHERE r.lineId = :lineId
        ORDER BY r.stationOrder IS NULL, r.stationOrder, s.name COLLATE NOCASE
        """
    )
    abstract fun observeStationLinesByLine(lineId: Int): Flow<List<MetroStationLineRow>>

    @Query("SELECT * FROM metro_stations WHERE stationId = :stationId LIMIT 1")
    abstract suspend fun getStation(stationId: Int): MetroStationEntity?

    @Query(
        """
        SELECT s.stationId AS stationId, s.name AS stationName, s.latitude AS latitude,
            s.longitude AS longitude, s.accessibility AS stationAccessibility,
            s.status AS stationStatus, r.lineId AS lineId,
            r.lineStationCode AS lineStationCode, r.stationCode AS stationCode,
            r.stationOrder AS stationOrder, r.serviceDescription AS serviceDescription,
            r.origin AS relationOrigin, r.destination AS relationDestination,
            r.accessibility AS relationAccessibility, r.status AS relationStatus
        FROM metro_stations s
        INNER JOIN station_line_cross_ref r ON r.stationId = s.stationId
        WHERE s.stationId = :stationId
        ORDER BY r.stationOrder IS NULL, r.stationOrder
        """
    )
    abstract suspend fun getStationLines(stationId: Int): List<MetroStationLineRow>

    @Query("SELECT * FROM metro_lines ORDER BY lineId")
    abstract suspend fun getLines(): List<MetroLineEntity>

    @Query("SELECT * FROM metro_lines ORDER BY lineId")
    abstract fun observeLines(): Flow<List<MetroLineEntity>>

    @Query(
        """
        SELECT l.* FROM metro_lines l
        INNER JOIN station_line_cross_ref r ON r.lineId = l.lineId
        WHERE r.stationId = :stationId
        ORDER BY l.lineId
        """
    )
    abstract fun observeLinesByStation(stationId: Int): Flow<List<MetroLineEntity>>

    @Query("SELECT stationId FROM favorite_stations ORDER BY savedAtMillis")
    abstract fun observeFavoriteStationIds(): Flow<List<Int>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertFavoriteStation(favorite: FavoriteStationEntity)

    @Query("DELETE FROM favorite_stations WHERE stationId = :stationId")
    abstract suspend fun deleteFavoriteStation(stationId: Int)

    @Query("SELECT * FROM station_line_cross_ref ORDER BY stationId, lineId, stationOrder")
    abstract suspend fun getRelations(): List<StationLineCrossRef>

    @Query("SELECT * FROM catalog_metadata WHERE id = 0 LIMIT 1")
    abstract suspend fun getMetadata(): CatalogMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertStations(stations: List<MetroStationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertLines(lines: List<MetroLineEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertRelations(relations: List<StationLineCrossRef>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertMetadata(metadata: CatalogMetadataEntity)

    @Query("DELETE FROM station_line_cross_ref")
    protected abstract suspend fun deleteRelations()

    @Query("DELETE FROM metro_stations")
    protected abstract suspend fun deleteStations()

    @Query("DELETE FROM metro_lines")
    protected abstract suspend fun deleteLines()

    @Transaction
    open suspend fun replaceCatalog(
        stations: List<MetroStationEntity>,
        lines: List<MetroLineEntity>,
        relations: List<StationLineCrossRef>,
        metadata: CatalogMetadataEntity
    ) {
        deleteRelations()
        deleteStations()
        deleteLines()
        insertStations(stations)
        insertLines(lines)
        insertRelations(relations)
        insertMetadata(metadata)
    }
}
