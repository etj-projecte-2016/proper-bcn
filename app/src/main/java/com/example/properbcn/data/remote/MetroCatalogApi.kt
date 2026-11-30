package com.example.properbcn.data.remote

import com.example.properbcn.data.remote.dto.MetroCatalogDto
import com.example.properbcn.data.remote.dto.MetroCatalogLineDto
import com.example.properbcn.data.remote.dto.MetroCatalogStationLineDto
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface MetroCatalogDataSource {
    suspend fun fetchCatalog(): MetroCatalogDto
}

class TmbCatalogApiService(
    private val client: OkHttpClient,
    private val appId: String,
    private val appKey: String
) : MetroCatalogDataSource {
    override suspend fun fetchCatalog(): MetroCatalogDto = withContext(Dispatchers.IO) {
        val linesBody = request("https://api.tmb.cat/v1/transit/linies/metro")
        val stationLinesBody = request("https://api.tmb.cat/v1/transit/linies/metro/estacions")
        try {
            MetroCatalogDto(
                lines = parseLinesResponse(linesBody),
                stationLines = parseStationsResponse(stationLinesBody)
            )
        } catch (error: TmbCatalogApiException) {
            throw error
        } catch (_: Exception) {
            throw TmbCatalogApiException(TmbCatalogApiError.InvalidResponse)
        }
    }

    private fun request(endpoint: String): String {
        val url = endpoint.toHttpUrl().newBuilder()
            .addQueryParameter("app_id", appId)
            .addQueryParameter("app_key", appKey)
            .build()
        return try {
            client.newCall(Request.Builder().url(url).get().build()).execute().use { response ->
                when {
                    response.code == 204 -> throw TmbCatalogApiException(TmbCatalogApiError.EmptyResponse)
                    response.code == 304 -> throw TmbCatalogApiException(TmbCatalogApiError.NotModified)
                    response.code == 401 -> throw TmbCatalogApiException(TmbCatalogApiError.Unauthorized)
                    response.code == 403 -> throw TmbCatalogApiException(TmbCatalogApiError.Forbidden)
                    response.code == 404 -> throw TmbCatalogApiException(TmbCatalogApiError.NotFound)
                    response.code == 429 -> throw TmbCatalogApiException(TmbCatalogApiError.RateLimited)
                    response.code in 500..599 -> throw TmbCatalogApiException(TmbCatalogApiError.ServerError)
                    !response.isSuccessful -> throw TmbCatalogApiException(TmbCatalogApiError.InvalidResponse)
                    else -> response.body?.string()
                        ?: throw TmbCatalogApiException(TmbCatalogApiError.InvalidResponse)
                }
            }
        } catch (error: TmbCatalogApiException) {
            throw error
        } catch (_: SocketTimeoutException) {
            throw TmbCatalogApiException(TmbCatalogApiError.Timeout)
        } catch (_: IOException) {
            throw TmbCatalogApiException(TmbCatalogApiError.NetworkError)
        } catch (_: Exception) {
            throw TmbCatalogApiException(TmbCatalogApiError.InvalidResponse)
        }
    }

    internal fun parseLinesResponse(body: String): List<MetroCatalogLineDto> = try {
        parseLinesResponseInternal(body)
    } catch (error: TmbCatalogApiException) {
        throw error
    } catch (error: Exception) {
        throw TmbCatalogApiException(TmbCatalogApiError.InvalidResponse, error)
    }

    private fun parseLinesResponseInternal(body: String): List<MetroCatalogLineDto> {
        val features = featureArray(body)
        return buildList {
            for (index in 0 until features.length()) {
                val properties = features.getJSONObject(index).getJSONObject("properties")
                add(
                    MetroCatalogLineDto(
                        lineId = properties.requiredInt("CODI_LINIA"),
                        name = properties.optionalString("NOM_LINIA"),
                        colorHex = properties.optionalString("COLOR_LINIA"),
                        origin = properties.optionalString("ORIGEN_LINIA"),
                        destination = properties.optionalString("DESTI_LINIA")
                    )
                )
            }
        }
    }

    internal fun parseStationsResponse(body: String): List<MetroCatalogStationLineDto> = try {
        parseStationsResponseInternal(body)
    } catch (error: TmbCatalogApiException) {
        throw error
    } catch (error: Exception) {
        throw TmbCatalogApiException(TmbCatalogApiError.InvalidResponse, error)
    }

    private fun parseStationsResponseInternal(body: String): List<MetroCatalogStationLineDto> {
        val features = featureArray(body)
        return buildList {
            for (index in 0 until features.length()) {
                val feature = features.getJSONObject(index)
                val properties = feature.getJSONObject("properties")
                    val coordinates = if (feature.has("geometry") && !feature.isNull("geometry")) {
                        val geometry = feature.getJSONObject("geometry")
                        if (geometry.has("coordinates") && !geometry.isNull("coordinates")) {
                            geometry.getJSONArray("coordinates")
                        } else {
                            null
                        }
                    } else {
                        null
                    }
                add(
                    MetroCatalogStationLineDto(
                        stationGroupId = properties.requiredInt("CODI_GRUP_ESTACIO"),
                        stationId = properties.requiredInt("CODI_ESTACIO"),
                        lineStationCode = properties.requiredInt("CODI_ESTACIO_LINIA"),
                        lineId = properties.requiredInt("CODI_LINIA"),
                        name = properties.requiredString("NOM_ESTACIO"),
                        latitude = coordinates?.valueAtOrNull(1),
                        longitude = coordinates?.valueAtOrNull(0),
                        order = properties.optionalInt("ORDRE_ESTACIO"),
                        serviceDescription = properties.optionalString("DESC_SERVEI"),
                        origin = properties.optionalString("ORIGEN_SERVEI"),
                        destination = properties.optionalString("DESTI_SERVEI"),
                        accessibility = properties.optionalString("NOM_TIPUS_ACCESSIBILITAT"),
                        status = properties.optionalString("NOM_TIPUS_ESTAT")
                    )
                )
            }
        }
    }

    private fun featureArray(body: String): JSONArray {
        val root = JSONObject(body)
        if (!root.has("type") || root.isNull("type") || root.get("type").toString() != "FeatureCollection") {
            throw TmbCatalogApiException(TmbCatalogApiError.InvalidResponse)
        }
        if (!root.has("features") || root.isNull("features")) {
            throw TmbCatalogApiException(TmbCatalogApiError.InvalidResponse)
        }
        return root.getJSONArray("features")
    }

    private fun JSONObject.requiredString(name: String): String =
        optionalString(name) ?: throw TmbCatalogApiException(TmbCatalogApiError.InvalidResponse)

    private fun JSONObject.optionalString(name: String): String? =
        if (!has(name) || isNull(name)) null
        else get(name).toString().takeIf { it.isNotBlank() }

    private fun JSONObject.requiredInt(name: String): Int =
        optionalInt(name) ?: throw TmbCatalogApiException(TmbCatalogApiError.InvalidResponse)

    private fun JSONObject.optionalInt(name: String): Int? = when {
        !has(name) || isNull(name) -> null
        else -> when (val value = get(name)) {
            is Number -> value.toInt()
            is String -> value.toIntOrNull()
            else -> null
        }
    }

    private fun JSONArray.valueAtOrNull(index: Int): Double? =
        if (index >= length() || isNull(index)) {
            null
        } else {
            when (val value = get(index)) {
                is Number -> value.toDouble().takeUnless { it.isNaN() }
                is String -> value.toDoubleOrNull()
                else -> null
            }
        }
}

enum class TmbCatalogApiError {
    NotModified,
    EmptyResponse,
    NetworkError,
    Timeout,
    Unauthorized,
    Forbidden,
    NotFound,
    RateLimited,
    ServerError,
    InvalidResponse
}

class TmbCatalogApiException(val error: TmbCatalogApiError, cause: Throwable? = null) : Exception(cause)
