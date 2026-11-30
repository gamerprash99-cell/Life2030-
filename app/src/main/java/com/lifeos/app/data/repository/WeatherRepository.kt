package com.lifeos.app.data.repository

import com.lifeos.app.domain.model.DiaryAttachment
import com.lifeos.app.domain.model.DiaryWeather
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/**
 * Resolves real-time weather for a geographic place (Home header & Diary entries).
 */
interface WeatherRepository {
    suspend fun weatherFor(place: DiaryAttachment.Place?): DiaryWeather
}

/** A real source of current weather observations. */
interface DiaryWeatherSource {
    /** True when this source can perform live weather lookups. */
    val isAvailable: Boolean

    /** Human-readable explanation shown when [isAvailable] is false. */
    val unavailableReason: DiaryWeather.UnavailableReason

    /** Performs a lookup for [latitude], [longitude] when [isAvailable] is true. */
    suspend fun fetchCurrentWeather(latitude: Double, longitude: Double): DiaryWeather =
        DiaryWeather.Unavailable(unavailableReason)
}

/**
 * Offline-only weather source preserved for unit tests and offline configurations.
 * Never fabricates readings.
 */
class OfflineOnlyWeatherSource : DiaryWeatherSource {
    override val isAvailable: Boolean = false
    override val unavailableReason: DiaryWeather.UnavailableReason =
        DiaryWeather.UnavailableReason.NO_SOURCE_OFFLINE_ONLY
}

/**
 * Real-time, zero-API-key weather source powered by the Open-Meteo public forecast API.
 *
 * Uses coordinate-rounded 15-minute in-memory caching so Home and Diary refreshes stay
 * responsive and respectful of network bandwidth, and returns honest
 * [DiaryWeather.UnavailableReason.NETWORK_UNAVAILABLE] when offline or timed out.
 */
class OpenMeteoWeatherSource(
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val cacheTtlMillis: Long = DEFAULT_CACHE_TTL_MILLIS,
    private val fetcher: suspend (String) -> String? = ::defaultHttpGet
) : DiaryWeatherSource {

    override val isAvailable: Boolean = true
    override val unavailableReason: DiaryWeather.UnavailableReason =
        DiaryWeather.UnavailableReason.NETWORK_UNAVAILABLE

    private data class CachedReading(
        val weather: DiaryWeather.Available,
        val fetchedAtMillis: Long
    )

    private val cache = ConcurrentHashMap<String, CachedReading>()

    override suspend fun fetchCurrentWeather(latitude: Double, longitude: Double): DiaryWeather {
        val now = clockMillis()
        val key = cacheKey(latitude, longitude)
        cache[key]?.let { cached ->
            if (now - cached.fetchedAtMillis in 0..cacheTtlMillis) {
                return cached.weather
            }
        }

        val url = buildForecastUrl(latitude, longitude)
        val body = runCatching { fetcher(url) }.getOrNull()
            ?: return DiaryWeather.Unavailable(DiaryWeather.UnavailableReason.NETWORK_UNAVAILABLE)

        val parsed = OpenMeteoParser.parseCurrentWeather(body, now)
            ?: return DiaryWeather.Unavailable(DiaryWeather.UnavailableReason.NETWORK_UNAVAILABLE)

        cache[key] = CachedReading(parsed, now)
        return parsed
    }

    companion object {
        private const val DEFAULT_CACHE_TTL_MILLIS = 15L * 60L * 1000L
        private const val CONNECT_TIMEOUT_MS = 6_000
        private const val READ_TIMEOUT_MS = 6_000

        internal fun cacheKey(latitude: Double, longitude: Double): String {
            val latBucket = (latitude * 100.0).roundToInt()
            val lonBucket = (longitude * 100.0).roundToInt()
            return "$latBucket,$lonBucket"
        }

        internal fun buildForecastUrl(latitude: Double, longitude: Double): String =
            String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code&timezone=auto",
                latitude,
                longitude
            )

        private suspend fun defaultHttpGet(urlString: String): String? = withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "LifeOS-Android/1.0")
                }
                if (connection.responseCode !in 200..299) return@withContext null
                connection.inputStream.bufferedReader().use { it.readText() }
            } catch (_: Exception) {
                null
            } finally {
                connection?.disconnect()
            }
        }
    }
}

/**
 * Pure-Kotlin parser and WMO weather-code mapper for Open-Meteo current forecast JSON.
 * Dependency-free so it executes identically on Android and pure JVM unit tests.
 */
object OpenMeteoParser {

    private val currentBlockRegex = Regex("\"current\"\\s*:\\s*\\{([^}]*)\\}")
    private val tempRegex = Regex("\"temperature_2m\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)")
    private val codeRegex = Regex("\"weather_code\"\\s*:\\s*(\\d+)")

    fun parseCurrentWeather(json: String, observedAtEpochMillis: Long): DiaryWeather.Available? {
        val currentBlock = currentBlockRegex.find(json)?.groupValues?.getOrNull(1) ?: return null
        val temp = tempRegex.find(currentBlock)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: return null
        val code = codeRegex.find(currentBlock)?.groupValues?.getOrNull(1)?.toIntOrNull()
        return DiaryWeather.Available(
            temperatureCelsius = temp,
            condition = conditionForWmoCode(code),
            observedAtEpochMillis = observedAtEpochMillis
        )
    }

    fun conditionForWmoCode(code: Int?): String = when (code) {
        0 -> "Clear sky"
        1 -> "Mainly clear"
        2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Drizzle"
        56, 57 -> "Freezing drizzle"
        61 -> "Light rain"
        63 -> "Rain"
        65 -> "Heavy rain"
        66, 67 -> "Freezing rain"
        71 -> "Light snow"
        73 -> "Snow"
        75 -> "Heavy snow"
        77 -> "Snow grains"
        80, 81, 82 -> "Rain showers"
        85, 86 -> "Snow showers"
        95 -> "Thunderstorm"
        96, 99 -> "Storm & hail"
        else -> "Fair"
    }
}

class WeatherRepositoryImpl(
    private val source: DiaryWeatherSource
) : WeatherRepository {

    override suspend fun weatherFor(place: DiaryAttachment.Place?): DiaryWeather = when {
        place == null -> DiaryWeather.Unavailable(DiaryWeather.UnavailableReason.NO_LOCATION)
        place.placeName.isEmpty() && place.latitude == 0.0 && place.longitude == 0.0 ->
            DiaryWeather.Unavailable(DiaryWeather.UnavailableReason.LOCATION_UNAVAILABLE)
        !source.isAvailable -> DiaryWeather.Unavailable(source.unavailableReason)
        else -> source.fetchCurrentWeather(place.latitude, place.longitude)
    }
}
