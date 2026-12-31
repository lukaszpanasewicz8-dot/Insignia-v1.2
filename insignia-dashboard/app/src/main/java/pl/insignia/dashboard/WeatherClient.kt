package pl.insignia.dashboard

import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import kotlin.math.roundToInt

data class WeatherInfo(
    val tempC: Int,
    val code: Int
) {
    val label: String
        get() = weatherLabel(code)

    companion object {
        fun weatherLabel(code: Int): String = when (code) {
            0 -> "Bezchmurnie"
            1, 2 -> "Lekkie chmury"
            3 -> "Pochmurno"
            45, 48 -> "Mgła"
            51, 53, 55, 56, 57 -> "Mżawka"
            61, 63, 65, 66, 67, 80, 81, 82 -> "Deszcz"
            71, 73, 75, 77, 85, 86 -> "Śnieg"
            95, 96, 99 -> "Burza"
            else -> "Brak danych"
        }
    }
}

/**
 * Lekki klient pogody Open-Meteo (darmowy, bez klucza API).
 * Zero dodatkowych bibliotek — korzysta z wbudowanego HttpURLConnection i JSONObject.
 */
object WeatherClient {
    private val executor = Executors.newSingleThreadExecutor()
    private const val CACHE_TTL_MS = 20L * 60L * 1000L // 20 min

    fun fetchIfNeeded(
        prefs: AppPrefs,
        lat: Double,
        lon: Double,
        force: Boolean = false,
        onResult: (WeatherInfo) -> Unit
    ) {
        val now = System.currentTimeMillis()
        if (!force && prefs.lastWeatherTemp != Int.MIN_VALUE && (now - prefs.lastWeatherTimeMs) < CACHE_TTL_MS) {
            onResult(WeatherInfo(prefs.lastWeatherTemp, prefs.lastWeatherCode))
            return
        }

        executor.execute {
            var conn: HttpURLConnection? = null
            try {
                val urlStr = "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=$lat&longitude=$lon&current_weather=true&timezone=auto"
                conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6000
                    readTimeout = 6000
                }
                if (conn.responseCode == 200) {
                    val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                    val current = JSONObject(body).getJSONObject("current_weather")
                    val temp = current.getDouble("temperature").roundToInt()
                    val code = current.getInt("weathercode")
                    prefs.lastWeatherTemp = temp
                    prefs.lastWeatherCode = code
                    prefs.lastWeatherTimeMs = System.currentTimeMillis()
                    onResult(WeatherInfo(temp, code))
                }
            } catch (_: Exception) {
                // Brak internetu w aucie — cicho ignorujemy, zostawiamy ostatnią zapisaną pogodę
            } finally {
                conn?.disconnect()
            }
        }
    }
}
