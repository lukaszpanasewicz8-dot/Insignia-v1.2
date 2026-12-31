package pl.insignia.dashboard

import android.content.Context
import android.graphics.Color

enum class AccentTheme(
    val id: String,
    val label: String,
    val colorInt: Int,
    val softColorInt: Int,
    val glowStartInt: Int
) {
    OPC_RED(
        id = "opc_red",
        label = "OPC Red",
        colorInt = Color.parseColor("#EF4444"),
        softColorInt = Color.parseColor("#2BEF4444"),
        glowStartInt = Color.parseColor("#33EF4444")
    ),
    ICE_CYAN(
        id = "ice_cyan",
        label = "Ice Cyan",
        colorInt = Color.parseColor("#38BDF8"),
        softColorInt = Color.parseColor("#2B38BDF8"),
        glowStartInt = Color.parseColor("#3038BDF8")
    ),
    MINIMAL_WHITE(
        id = "minimal_white",
        label = "Minimal White",
        colorInt = Color.parseColor("#E5E7EB"),
        softColorInt = Color.parseColor("#22FFFFFF"),
        glowStartInt = Color.parseColor("#22FFFFFF")
    );

    fun next(): AccentTheme {
        val values = entries
        return values[(ordinal + 1) % values.size]
    }

    companion object {
        fun fromId(id: String?): AccentTheme =
            entries.firstOrNull { it.id == id } ?: OPC_RED
    }
}

class AppPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("insignia_dash_prefs", Context.MODE_PRIVATE)

    var theme: AccentTheme
        get() = AccentTheme.fromId(prefs.getString("accent_theme", AccentTheme.OPC_RED.id))
        set(value) = prefs.edit().putString("accent_theme", value.id).apply()

    var brightnessPercent: Int
        get() = prefs.getInt("brightness_pct", 80).coerceIn(10, 100)
        set(value) = prefs.edit().putInt("brightness_pct", value.coerceIn(10, 100)).apply()

    var isNightMode: Boolean
        get() = prefs.getBoolean("night_mode", false)
        set(value) = prefs.edit().putBoolean("night_mode", value).apply()

    var lastWeatherTemp: Int
        get() = prefs.getInt("weather_temp", Int.MIN_VALUE)
        set(value) = prefs.edit().putInt("weather_temp", value).apply()

    var lastWeatherCode: Int
        get() = prefs.getInt("weather_code", -1)
        set(value) = prefs.edit().putInt("weather_code", value).apply()

    var lastWeatherTimeMs: Long
        get() = prefs.getLong("weather_time_ms", 0L)
        set(value) = prefs.edit().putLong("weather_time_ms", value).apply()

    var tripResetRequested: Boolean
        get() = prefs.getBoolean("trip_reset_req", false)
        set(value) = prefs.edit().putBoolean("trip_reset_req", value).apply()

    fun getShortcutPackage(slotKey: String): String? =
        prefs.getString("shortcut_$slotKey", null)

    fun setShortcutPackage(slotKey: String, packageName: String) {
        prefs.edit().putString("shortcut_$slotKey", packageName).apply()
    }

    var savedStationsJson: String?
        get() = prefs.getString("saved_radio_stations_json", null)
        set(value) = prefs.edit().putString("saved_radio_stations_json", value).apply()
}
