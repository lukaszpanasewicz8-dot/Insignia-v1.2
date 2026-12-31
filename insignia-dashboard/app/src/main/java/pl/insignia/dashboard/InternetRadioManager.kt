package pl.insignia.dashboard

import android.media.AudioAttributes
import android.media.MediaPlayer
import org.json.JSONArray
import org.json.JSONObject

data class RadioStation(
    val name: String,
    val url: String
)

/**
 * Lekkie wbudowane radio internetowe (MediaPlayer, zero dodatkowych bibliotek).
 * Obsługuje własne zapisane stacje z wyszukiwarki Radio Browser API.
 */
object InternetRadioManager {

    val defaultStations = listOf(
        RadioStation("RMF FM", "https://rs6-krk2-cyfronet.rmfstream.pl/rmf_fm"),
        RadioStation("Radio ZET", "https://n-15-16.dcs.redcdn.pl/sc/o2/Eurozet/live/audio.livx?audio=5"),
        RadioStation("Eska", "https://ic1.smcdn.pl/2380-1.mp3"),
        RadioStation("Antyradio", "https://an.cdn.eurozet.pl/ant-waw.mp3"),
        RadioStation("Radio 357", "https://stream.radio357.pl/")
    )

    private var player: MediaPlayer? = null
    private var currentStation: RadioStation? = null
    private var isPreparing = false

    var onStateChanged: ((stationName: String?, isPlaying: Boolean, isLoading: Boolean, error: String?) -> Unit)? = null

    fun loadStations(prefs: AppPrefs): MutableList<RadioStation> {
        val raw = prefs.savedStationsJson
        if (raw.isNullOrBlank()) return defaultStations.toMutableList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<RadioStation>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val name = obj.optString("name", "").trim()
                val url = obj.optString("url", "").trim()
                if (name.isNotBlank() && url.isNotBlank()) {
                    list.add(RadioStation(name, url))
                }
            }
            if (list.isEmpty()) defaultStations.toMutableList() else list
        } catch (_: Exception) {
            defaultStations.toMutableList()
        }
    }

    fun saveStations(prefs: AppPrefs, list: List<RadioStation>) {
        val arr = JSONArray()
        for (st in list) {
            arr.put(
                JSONObject()
                    .put("name", st.name)
                    .put("url", st.url)
            )
        }
        prefs.savedStationsJson = arr.toString()
    }

    fun addStation(prefs: AppPrefs, station: RadioStation): Boolean {
        val list = loadStations(prefs)
        if (list.any { it.url == station.url || it.name.equals(station.name, ignoreCase = true) }) {
            return false
        }
        list.add(station)
        saveStations(prefs, list)
        return true
    }

    fun removeStation(prefs: AppPrefs, station: RadioStation) {
        val list = loadStations(prefs).filterNot { it.url == station.url && it.name == station.name }
        saveStations(prefs, list)
    }

    fun resetDefaults(prefs: AppPrefs) {
        saveStations(prefs, defaultStations)
    }

    fun isActive(): Boolean = currentStation != null && (player?.isPlaying == true || isPreparing)

    fun currentName(): String? = currentStation?.name

    fun toggleStation(station: RadioStation) {
        if (currentStation?.name == station.name && (player?.isPlaying == true || isPreparing)) {
            stop()
            return
        }
        play(station)
    }

    fun togglePlayPause(): Boolean {
        val station = currentStation ?: return false
        if (player?.isPlaying == true || isPreparing) {
            stop()
        } else {
            play(station)
        }
        return true
    }

    fun play(station: RadioStation) {
        stopInternal()
        currentStation = station
        isPreparing = true
        onStateChanged?.invoke(station.name, false, true, null)

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(station.url)
                setOnPreparedListener {
                    isPreparing = false
                    it.start()
                    onStateChanged?.invoke(station.name, true, false, null)
                }
                setOnErrorListener { _, _, _ ->
                    isPreparing = false
                    stopInternal()
                    onStateChanged?.invoke(station.name, false, false, "Błąd połączenia ze stacją")
                    true
                }
                prepareAsync()
            }
            player = mp
        } catch (_: Exception) {
            isPreparing = false
            stopInternal()
            onStateChanged?.invoke(station.name, false, false, "Nie udało się uruchomić strumienia")
        }
    }

    fun stop() {
        val last = currentStation?.name
        stopInternal()
        currentStation = null
        onStateChanged?.invoke(last, false, false, null)
    }

    private fun stopInternal() {
        isPreparing = false
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
    }
}
