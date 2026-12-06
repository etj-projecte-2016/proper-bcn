package com.example.properbcn.data.repository

import com.example.properbcn.data.local.CatalogMetadataEntity
import com.example.properbcn.data.local.FavoriteStationEntity
import com.example.properbcn.data.local.MetroCatalogDao
import com.example.properbcn.data.local.MetroStationLineRow
import com.example.properbcn.data.local.MetroStationEntity
import com.example.properbcn.data.remote.MetroCatalogDataSource
import com.example.properbcn.data.remote.TmbCatalogApiError
import com.example.properbcn.data.remote.TmbCatalogApiException
import com.example.properbcn.domain.model.MetroStation
import com.example.properbcn.domain.model.MetroLine
import com.example.properbcn.domain.model.StationLine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface MetroCatalogRepository {
    fun observeStations(): Flow<List<MetroStation>>
    fun searchStations(query: String): Flow<List<MetroStation>>
    fun observeStationsByLine(lineId: Int): Flow<List<MetroStation>>
    fun observeLines(): Flow<List<MetroLine>>
    fun observeLinesByStation(stationId: Int): Flow<List<MetroLine>>
    fun observeFavoriteStationIds(): Flow<Set<Int>>
    fun observeFavoriteStations(): Flow<List<MetroStation>>
    suspend fun setFavorite(stationId: Int, favorite: Boolean)
    suspend fun getStation(stationId: Int): MetroStation?
    suspend fun refreshCatalog(force: Boolean = false): CatalogSyncResult
}

class MetroCatalogRepositoryImpl(
    private val dao: MetroCatalogDao,
    private val dataSource: MetroCatalogDataSource,
    private val clockMillis: () -> Long = System::currentTimeMillis
) : MetroCatalogRepository {
    private val refreshMutex = Mutex()

    override fun observeStations(): Flow<List<MetroStation>> =
        dao.observeStationLines().map { it.toDomainList() }

    override fun searchStations(query: String): Flow<List<MetroStation>> =
        dao.searchStationLines(query.trim()).map { it.toDomainList() }

    override fun observeStationsByLine(lineId: Int): Flow<List<MetroStation>> =
        dao.observeStationLinesByLine(lineId).map { it.toDomainList() }

    override fun observeLines(): Flow<List<MetroLine>> =
        dao.observeLines().map { lines -> lines.map { it.toDomain() } }

    override fun observeLinesByStation(stationId: Int): Flow<List<MetroLine>> =
        dao.observeLinesByStation(stationId).map { lines -> lines.map { it.toDomain() } }

    override fun observeFavoriteStationIds(): Flow<Set<Int>> =
        dao.observeFavoriteStationIds().map { it.toSet() }

    override fun observeFavoriteStations(): Flow<List<MetroStation>> =
        combine(observeStations(), observeFavoriteStationIds()) { stations, favoriteIds ->
            stations.filter { it.id in favoriteIds }
        }

    override suspend fun setFavorite(stationId: Int, favorite: Boolean) {
        if (favorite) {
            dao.insertFavoriteStation(FavoriteStationEntity(stationId, clockMillis()))
        } else {
            dao.deleteFavoriteStation(stationId)
        }
    }

    override suspend fun getStation(stationId: Int): MetroStation? =
        dao.getStationLines(stationId).toDomainList().firstOrNull()

    override suspend fun refreshCatalog(force: Boolean): CatalogSyncResult = refreshMutex.withLock {
        val now = clockMillis()
        val previous = dao.getMetadata()
        if (!force && previous != null && now - previous.syncedAtMillis < CATALOG_MAX_AGE_MILLIS) {
            return@withLock CatalogSyncResult.AlreadyUpToDate(previous.syncedAtMillis)
        }

        try {
            val normalized = MetroCatalogNormalizer.normalize(dataSource.fetchCatalog())
            if (normalized.stations.isEmpty() || normalized.lines.isEmpty() || normalized.relations.isEmpty()) {
                return@withLock CatalogSyncResult.EmptyResponse
            }
            dao.replaceCatalog(
                stations = normalized.stations,
                lines = normalized.lines,
                relations = normalized.relations,
                metadata = CatalogMetadataEntity(
                    syncedAtMillis = now,
                    stationLineCount = normalized.relations.size
                )
            )
            CatalogSyncResult.Success(
                stationCount = normalized.stations.size,
                lineCount = normalized.lines.size,
                relationCount = normalized.relations.size,
                syncedAtMillis = now,
                discardedDuplicateCount = normalized.discardedDuplicateCount,
                interchangeCount = normalized.interchangeCount
            )
        } catch (error: TmbCatalogApiException) {
            error.toSyncResult()
        } catch (error: CatalogValidationException) {
            when (error.error) {
                CatalogValidationError.EmptyResponse -> CatalogSyncResult.EmptyResponse
                CatalogValidationError.PartialResponse -> CatalogSyncResult.PartialResponse
                CatalogValidationError.InvalidResponse -> CatalogSyncResult.InvalidResponse
            }
        } catch (_: Exception) {
            CatalogSyncResult.DatabaseError
        }
    }

    private fun TmbCatalogApiException.toSyncResult(): CatalogSyncResult = when (error) {
        TmbCatalogApiError.NotModified -> CatalogSyncResult.AlreadyUpToDate(null)
        TmbCatalogApiError.EmptyResponse -> CatalogSyncResult.EmptyResponse
        TmbCatalogApiError.NetworkError -> CatalogSyncResult.NetworkError
        TmbCatalogApiError.Timeout -> CatalogSyncResult.Timeout
        TmbCatalogApiError.Unauthorized -> CatalogSyncResult.Unauthorized
        TmbCatalogApiError.Forbidden -> CatalogSyncResult.Forbidden
        TmbCatalogApiError.NotFound -> CatalogSyncResult.InvalidResponse
        TmbCatalogApiError.RateLimited -> CatalogSyncResult.RateLimited
        TmbCatalogApiError.ServerError -> CatalogSyncResult.ServerError
        TmbCatalogApiError.InvalidResponse -> CatalogSyncResult.InvalidResponse
    }

    private fun List<MetroStationLineRow>.toDomainList(): List<MetroStation> =
        groupBy { it.stationId }.values.map { rows ->
            val first = rows.first()
            MetroStation(
                id = first.stationId,
                name = first.stationName,
                latitude = first.latitude,
                longitude = first.longitude,
                accessibility = first.stationAccessibility,
                status = first.stationStatus,
                lines = rows.map {
                    StationLine(
                        stationId = it.stationId,
                        lineId = it.lineId,
                        lineStationCode = it.lineStationCode,
                        stationCode = it.stationCode,
                        order = it.stationOrder,
                        serviceDescription = it.serviceDescription,
                        origin = it.relationOrigin,
                        destination = it.relationDestination,
                        accessibility = it.relationAccessibility,
                        status = it.relationStatus
                    )
                }
            )
        }

    private fun com.example.properbcn.data.local.MetroLineEntity.toDomain(): MetroLine = MetroLine(
        id = lineId,
        name = name,
        colorHex = colorHex,
        origin = origin,
        destination = destination
    )

    companion object {
        const val CATALOG_MAX_AGE_MILLIS = 7L * 24L * 60L * 60L * 1_000L
    }
}

sealed interface CatalogSyncResult {
    data class Success(
        val stationCount: Int,
        val lineCount: Int,
        val relationCount: Int,
        val syncedAtMillis: Long,
        val discardedDuplicateCount: Int,
        val interchangeCount: Int
    ) : CatalogSyncResult

    data class AlreadyUpToDate(val syncedAtMillis: Long?) : CatalogSyncResult
    data object NetworkError : CatalogSyncResult
    data object Timeout : CatalogSyncResult
    data object Unauthorized : CatalogSyncResult
    data object Forbidden : CatalogSyncResult
    data object RateLimited : CatalogSyncResult
    data object ServerError : CatalogSyncResult
    data object InvalidResponse : CatalogSyncResult
    data object EmptyResponse : CatalogSyncResult
    data object PartialResponse : CatalogSyncResult
    data object DatabaseError : CatalogSyncResult
}
