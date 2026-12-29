package jp.komorebi.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL

data class CurrentWeather(
    val temperatureCelsius: Double,
    val relativeHumidityPercent: Int?,
    val windSpeedKmh: Double?,
    val weatherCode: Int,
    val observedAt: String?
)

object OpenMeteoRepository {
    suspend fun current(latitude: Double, longitude: Double): CurrentWeather = withContext(Dispatchers.IO) {
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0)
        val lat = URLEncoder.encode(latitude.toString(), Charsets.UTF_8.name())
        val lon = URLEncoder.encode(longitude.toString(), Charsets.UTF_8.name())
        val endpoint = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code&timezone=auto"
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("User-Agent", "KOMOREBI-Android/0.2")
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (code !in 200..299) error("Weather service unavailable (HTTP $code)")
            parseCurrent(body)
        } finally {
            connection.disconnect()
        }
    }

    internal fun parseCurrent(json: String): CurrentWeather {
        val current = JSONObject(json).getJSONObject("current")
        return CurrentWeather(
            temperatureCelsius = current.getDouble("temperature_2m"),
            relativeHumidityPercent = current.optInt("relative_humidity_2m").takeIf { current.has("relative_humidity_2m") },
            windSpeedKmh = current.optDouble("wind_speed_10m").takeIf { current.has("wind_speed_10m") },
            weatherCode = current.getInt("weather_code"),
            observedAt = current.optString("time").takeIf { it.isNotBlank() }
        )
    }
}
