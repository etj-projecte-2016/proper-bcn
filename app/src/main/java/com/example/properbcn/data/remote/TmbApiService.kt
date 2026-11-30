package com.example.properbcn.data.remote

import android.util.Log
import com.example.properbcn.data.remote.dto.MetroArrivalsResponseDto
import com.example.properbcn.data.remote.dto.MetroLineDto
import com.example.properbcn.data.remote.dto.MetroStationDto
import com.example.properbcn.data.remote.dto.MetroTrainDto
import com.example.properbcn.data.remote.dto.MetroTrajectoryDto
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface MetroArrivalsDataSource {
    suspend fun getMetroArrivals(stationCode: Int): MetroArrivalsResponseDto
}

class TmbApiService(
    private val client: OkHttpClient,
    private val appId: String,
    private val appKey: String
) : MetroArrivalsDataSource {

    override suspend fun getMetroArrivals(stationCode: Int): MetroArrivalsResponseDto =
        withContext(Dispatchers.IO) {
            val url = "https://api.tmb.cat/v1/itransit/metro/estacions".toHttpUrl()
                .newBuilder()
                .addQueryParameter("estacions", stationCode.toString())
                .addQueryParameter("app_id", appId)
                .addQueryParameter("app_key", appKey)
                .build()

            val request = Request.Builder().url(url).get().build()
            try {
                client.newCall(request).execute().use { response ->
                    Log.d(TAG, "HTTP status ${response.code}")
                    if (response.code == 401 || response.code == 403) {
                        throw TmbApiException(TmbApiError.Authentication)
                    }
                    if (!response.isSuccessful) {
                        throw TmbApiException(TmbApiError.Http)
                    }
                    val body = response.body?.string()
                        ?: throw TmbApiException(TmbApiError.MalformedResponse)
                    parseResponse(body)
                }
            } catch (error: TmbApiException) {
                throw error
            } catch (_: IOException) {
                throw TmbApiException(TmbApiError.Network)
            } catch (_: Exception) {
                throw TmbApiException(TmbApiError.MalformedResponse)
            }
        }

    internal fun parseResponse(body: String): MetroArrivalsResponseDto {
        try {
            val root = JSONObject(body)
            val timestamp = root.requiredLong("timestamp")
            val linesJson = root.requiredArray("linies")
            val lines = buildList {
                for (lineIndex in 0 until linesJson.length()) {
                    val line = linesJson.getJSONObject(lineIndex)
                    val stationsJson = line.requiredArray("estacions")
                    val stations = buildList {
                        for (stationIndex in 0 until stationsJson.length()) {
                            val station = stationsJson.getJSONObject(stationIndex)
                            val trajectoriesJson = station.requiredArray("linies_trajectes")
                            val trajectories = buildList {
                                for (trajectoryIndex in 0 until trajectoriesJson.length()) {
                                    val trajectory = trajectoriesJson.getJSONObject(trajectoryIndex)
                                    val trainsJson = trajectory.requiredArray("propers_trens")
                                    val trains = buildList {
                                        for (trainIndex in 0 until trainsJson.length()) {
                                            val train = trainsJson.getJSONObject(trainIndex)
                                            add(
                                                MetroTrainDto(
                                                    serviceCode = train.requiredInt("codi_servei"),
                                                    arrivalTimestamp = train.requiredLong("temps_arribada")
                                                )
                                            )
                                        }
                                    }
                                    add(
                                        MetroTrajectoryDto(
                                            destination = trajectory.requiredString("desti_trajecte"),
                                            arrivals = trains
                                        )
                                    )
                                }
                            }
                            add(
                                MetroStationDto(
                                    stationCode = station.requiredInt("codi_estacio"),
                                    trajectories = trajectories
                                )
                            )
                        }
                    }
                    add(
                        MetroLineDto(
                            lineCode = line.requiredInt("codi_linia"),
                            lineName = line.optString("nom_linia").takeIf { it.isNotBlank() },
                            stations = stations
                        )
                    )
                }
            }
            return MetroArrivalsResponseDto(timestamp = timestamp, lines = lines)
        } catch (error: Exception) {
            throw TmbApiException(TmbApiError.MalformedResponse, error)
        }
    }

    private fun JSONObject.requiredString(name: String): String =
        if (has(name) && !isNull(name) && optString(name).isNotBlank()) optString(name)
        else throw IllegalArgumentException("Missing field")

    private fun JSONObject.requiredInt(name: String): Int {
        if (!has(name) || isNull(name)) throw IllegalArgumentException("Missing field")
        return when (val value = get(name)) {
            is Number -> value.toInt()
            is String -> value.toIntOrNull() ?: throw IllegalArgumentException("Invalid integer")
            else -> throw IllegalArgumentException("Invalid integer")
        }
    }

    private fun JSONObject.requiredLong(name: String): Long =
        if (has(name) && !isNull(name)) getLong(name) else throw IllegalArgumentException("Missing field")

    private fun JSONObject.requiredArray(name: String) =
        if (has(name) && !isNull(name)) getJSONArray(name) else throw IllegalArgumentException("Missing field")

    companion object {
        private const val TAG = "ProperBCN"
    }
}

enum class TmbApiError {
    Network,
    Authentication,
    Http,
    MalformedResponse
}

class TmbApiException(val error: TmbApiError, cause: Throwable? = null) : Exception(cause)
