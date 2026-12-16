package com.chuhari.village.data

import androidx.compose.runtime.Immutable
import com.chuhari.village.model.BiText
import com.chuhari.village.model.bi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

@Immutable
data class VillageWeather(
    val temperatureC: Double,
    val humidityPercent: Int,
    val rainChancePercent: Int,
    val windKmh: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val condition: BiText
)

/**
 * Fetches live real-time weather for Chuhari, West Champaran, Bihar (26.8229° N, 84.5326° E)
 * from the free Open-Meteo API (no API key required).
 */
class WeatherRepository {

    suspend fun fetchChuhariWeather(): VillageWeather? = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL(CHUHARI_WEATHER_URL)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return@withContext null
            }
            val raw = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val current = JSONObject(raw).optJSONObject("current") ?: return@withContext null
            val temp = current.optDouble("temperature_2m", Double.NaN)
            if (temp.isNaN()) return@withContext null

            val humidity = current.optInt("relative_humidity_2m", 0)
            val rainChance = current.optInt("precipitation_probability", 0)
            val wind = current.optDouble("wind_speed_10m", 0.0)
            val code = current.optInt("weather_code", 0)
            val isDay = current.optInt("is_day", 1) == 1

            VillageWeather(
                temperatureC = temp,
                humidityPercent = humidity,
                rainChancePercent = rainChance,
                windKmh = wind,
                weatherCode = code,
                isDay = isDay,
                condition = weatherCodeToLabel(code, isDay)
            )
        }.getOrNull()
    }

    private fun weatherCodeToLabel(code: Int, isDay: Boolean): BiText = when (code) {
        0 -> if (isDay) bi("साफ आसमान", "Clear Sky") else bi("साफ रात", "Clear Night")
        1, 2 -> bi("हल्के बादल", "Partly Cloudy")
        3 -> bi("घने बादल", "Cloudy")
        45, 48 -> bi("कोहरा / धुंध", "Foggy")
        51, 53, 55, 56, 57 -> bi("हल्की फुहार", "Drizzle")
        61, 63, 65, 66, 67 -> bi("बारिश", "Rainy")
        80, 81, 82 -> bi("तेज़ बौछार", "Rain Showers")
        95, 96, 99 -> bi("आंधी व गरज", "Thunderstorm")
        else -> bi("सुहावना मौसम", "Pleasant Weather")
    }

    companion object {
        // Chuhari, West Champaran, Bihar coordinates
        private const val CHUHARI_WEATHER_URL =
            "https://api.open-meteo.com/v1/forecast?latitude=26.8229&longitude=84.5326" +
                "&current=temperature_2m,relative_humidity_2m,precipitation_probability,weather_code,wind_speed_10m,is_day" +
                "&timezone=Asia%2FKolkata"
    }
}
