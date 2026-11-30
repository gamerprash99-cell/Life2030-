package com.lifeos.app.data.repository

import com.lifeos.app.domain.model.DiaryAttachment
import com.lifeos.app.domain.model.DiaryWeather
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenMeteoWeatherTest {

    @Test
    fun `parser extracts current temperature and maps WMO weather code`() {
        val sampleJson = """
            {
              "latitude": 37.77,
              "longitude": -122.42,
              "current": {
                "time": "2026-11-30T10:15",
                "interval": 900,
                "temperature_2m": 18.6,
                "weather_code": 2
              }
            }
        """.trimIndent()

        val parsed = OpenMeteoParser.parseCurrentWeather(sampleJson, observedAtEpochMillis = 123456L)
        assertTrue(parsed != null)
        assertEquals(18.6, parsed!!.temperatureCelsius, 0.001)
        assertEquals("Partly cloudy", parsed.condition)
        assertEquals(123456L, parsed.observedAtEpochMillis)
    }

    @Test
    fun `parser returns null when current block is missing or malformed`() {
        assertNull(OpenMeteoParser.parseCurrentWeather("{}", observedAtEpochMillis = 0L))
        assertNull(OpenMeteoParser.parseCurrentWeather("""{"current":{"weather_code":0}}""", observedAtEpochMillis = 0L))
        assertNull(OpenMeteoParser.parseCurrentWeather("not json", observedAtEpochMillis = 0L))
    }

    @Test
    fun `WMO code table maps major conditions accurately`() {
        assertEquals("Clear sky", OpenMeteoParser.conditionForWmoCode(0))
        assertEquals("Foggy", OpenMeteoParser.conditionForWmoCode(45))
        assertEquals("Rain", OpenMeteoParser.conditionForWmoCode(63))
        assertEquals("Snow", OpenMeteoParser.conditionForWmoCode(73))
        assertEquals("Thunderstorm", OpenMeteoParser.conditionForWmoCode(95))
    }

    @Test
    fun `source caches live reading per rounded coordinate bucket for 15 minutes`() = runTest {
        var calls = 0
        var now = 1_000_000L
        val source = OpenMeteoWeatherSource(
            clockMillis = { now },
            fetcher = { _ ->
                calls++
                """{"current":{"temperature_2m":21.5,"weather_code":0}}"""
            }
        )

        val first = source.fetchCurrentWeather(37.7749, -122.4194)
        assertTrue(first is DiaryWeather.Available)
        assertEquals(1, calls)

        // Nearby coordinate inside same 2-decimal bucket within TTL hits cache.
        now += 5 * 60 * 1000L
        val second = source.fetchCurrentWeather(37.7711, -122.4211)
        assertTrue(second is DiaryWeather.Available)
        assertEquals(1, calls)

        // After 15 minutes TTL expires and re-fetches.
        now += 11 * 60 * 1000L
        val third = source.fetchCurrentWeather(37.7749, -122.4194)
        assertTrue(third is DiaryWeather.Available)
        assertEquals(2, calls)
    }

    @Test
    fun `source returns honest NETWORK_UNAVAILABLE when offline`() = runTest {
        val source = OpenMeteoWeatherSource(fetcher = { _ -> null })
        val result = source.fetchCurrentWeather(51.5074, -0.1278)
        assertEquals(
            DiaryWeather.Unavailable(DiaryWeather.UnavailableReason.NETWORK_UNAVAILABLE),
            result
        )
    }

    @Test
    fun `repository returns NO_LOCATION when place is null`() = runTest {
        val repo = WeatherRepositoryImpl(OpenMeteoWeatherSource(fetcher = { _ -> null }))
        assertEquals(
            DiaryWeather.Unavailable(DiaryWeather.UnavailableReason.NO_LOCATION),
            repo.weatherFor(null)
        )
    }

    @Test
    fun `repository resolves live weather for valid place`() = runTest {
        val repo = WeatherRepositoryImpl(
            OpenMeteoWeatherSource(fetcher = { _ -> """{"current":{"temperature_2m":14.0,"weather_code":61}}""" })
        )
        val place = DiaryAttachment.Place(latitude = 48.8566, longitude = 2.3522, placeName = "Paris")
        val weather = repo.weatherFor(place)
        assertTrue(weather is DiaryWeather.Available)
        assertEquals("Light rain", (weather as DiaryWeather.Available).condition)
        assertEquals(14.0, weather.temperatureCelsius, 0.001)
    }
}
