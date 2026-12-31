package pl.insignia.dashboard

import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors

data class RadioSearchResult(
    val name: String,
    val url: String,
    val country: String,
    val bitrate: Int,
    val tags: String
)

/**
 * Lekka wyszukiwarka stacji radiowych oparta o darmowe, otwarte Radio Browser API (>30 000 stacji).
 * Zero kluczy API, zero dodatkowych bibliotek. Automatycznie sprawdza kilka mirrorów.
 */
object RadioBrowserClient {
    private val executor = Executors.newSingleThreadExecutor()
    private val mirrors = listOf(
        "https://de1.api.radio-browser.info",
        "https://at1.api.radio-browser.info",
        "https://fr1.api.radio-browser.info"
    )

    fun search(
        query: String,
        onResult: (List<RadioSearchResult>, String?) -> Unit
    ) {
        val clean = query.trim()
        if (clean.isEmpty()) {
            onResult(emptyList(), "Wpisz nazwę stacji, np. elka")
            return
        }

        executor.execute {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            var lastError: String? = null

            for (base in mirrors) {
                var conn: HttpURLConnection? = null
                try {
                    val urlStr = "$base/json/stations/search?name=$encoded&hidebroken=true&order=votes&reverse=true&limit=25"
                    conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 7000
                        readTimeout = 7000
                        setRequestProperty("User-Agent", "InsigniaDashboard/1.2")
                    }
                    if (conn.responseCode == 200) {
                        val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                        val arr = JSONArray(body)
                        val results = mutableListOf<RadioSearchResult>()
                        val seenUrls = mutableSetOf<String>()
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            val name = obj.optString("name", "").trim()
                            val streamUrl = obj.optString("url_resolved", "")
                                .ifBlank { obj.optString("url", "") }
                                .trim()
                            if (name.isBlank() || streamUrl.isBlank()) continue
                            if (!seenUrls.add(streamUrl)) continue

                            results.add(
                                RadioSearchResult(
                                    name = name.take(40),
                                    url = streamUrl,
                                    country = obj.optString("countrycode", "").ifBlank { obj.optString("country", "") },
                                    bitrate = obj.optInt("bitrate", 0),
                                    tags = obj.optString("tags", "").split(",").take(2).joinToString(" · ")
                                )
                            )
                        }
                        onResult(results, null)
                        return@execute
                    } else {
                        lastError = "Serwer zwrócił kod ${conn.responseCode}"
                    }
                } catch (e: Exception) {
                    lastError = "Brak połączenia z wyszukiwarką stacji"
                } finally {
                    conn?.disconnect()
                }
            }

            onResult(emptyList(), lastError ?: "Nie udało się pobrać stacji")
        }
    }
}
