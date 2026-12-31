package pl.insignia.dashboard

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity(), LocationListener {

    private lateinit var prefs: AppPrefs
    private lateinit var audioManager: AudioManager
    private lateinit var locationManager: LocationManager

    private lateinit var rootContainer: View
    private lateinit var tvClock: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvBadge: TextView
    private lateinit var dotGps: View
    private lateinit var dotWifi: View
    private lateinit var dotBt: View

    private lateinit var tvWeatherTemp: TextView
    private lateinit var tvWeatherDesc: TextView

    private lateinit var tvSpeed: TextView
    private lateinit var tvDriveMode: TextView
    private lateinit var tvGpsPill: TextView
    private lateinit var speedArc: SpeedArcView
    private lateinit var tvTripDist: TextView
    private lateinit var tvTripTime: TextView
    private lateinit var tvTripAvg: TextView
    private lateinit var tvTripMax: TextView

    private lateinit var tvTrackTitle: TextView
    private lateinit var tvTrackArtist: TextView
    private lateinit var tvTrackSource: TextView
    private lateinit var ivMusicIcon: ImageView
    private lateinit var btnPlayPause: ImageButton
    private lateinit var radioStationsRow: LinearLayout
    private val radioPills = mutableMapOf<String, TextView>()

    private lateinit var seekBrightness: SeekBar
    private lateinit var btnNightMode: View
    private lateinit var tvNightLabel: TextView

    private lateinit var tileNav: View
    private lateinit var ivNavIcon: ImageView

    private val handler = Handler(Looper.getMainLooper())
    private val timeFormat = SimpleDateFormat("HH:mm", Locale("pl", "PL"))
    private val dateFormat = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("pl", "PL"))

    // Komputer pokładowy (Trip)
    private var lastLocation: Location? = null
    private var tripDistanceMeters = 0f
    private var tripMaxKmh = 0
    private var tripStartMs = 0L
    private var lastWeatherLat: Double? = null
    private var lastWeatherLon: Double? = null

    private val clockTick = object : Runnable {
        override fun run() {
            val now = Date()
            tvClock.text = timeFormat.format(now)
            val dateStr = dateFormat.format(now)
            tvDate.text = dateStr.replaceFirstChar { it.uppercase(Locale("pl", "PL")) }
            updateTripTimeUi()
            updateStatusDots()
            handler.postDelayed(this, 10_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = AppPrefs(this)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager

        tripStartMs = SystemClock.elapsedRealtime()

        bindViews()
        buildRadioStationPills()
        buildRadioStationPills()
        applyTheme(prefs.theme)
        applyBrightnessUi()
        restoreCachedWeather()
        setupClicks()
        requestGpsPermissionIfNeeded()
    }

    private fun bindViews() {
        rootContainer = findViewById(R.id.rootContainer)
        tvClock = findViewById(R.id.tvClock)
        tvDate = findViewById(R.id.tvDate)
        tvBadge = findViewById(R.id.tvBadge)
        dotGps = findViewById(R.id.dotGps)
        dotWifi = findViewById(R.id.dotWifi)
        dotBt = findViewById(R.id.dotBt)

        tvWeatherTemp = findViewById(R.id.tvWeatherTemp)
        tvWeatherDesc = findViewById(R.id.tvWeatherDesc)

        tvSpeed = findViewById(R.id.tvSpeed)
        tvDriveMode = findViewById(R.id.tvDriveMode)
        tvGpsPill = findViewById(R.id.tvGpsPill)
        speedArc = findViewById(R.id.speedArc)
        tvTripDist = findViewById(R.id.tvTripDist)
        tvTripTime = findViewById(R.id.tvTripTime)
        tvTripAvg = findViewById(R.id.tvTripAvg)
        tvTripMax = findViewById(R.id.tvTripMax)

        tvTrackTitle = findViewById(R.id.tvTrackTitle)
        tvTrackArtist = findViewById(R.id.tvTrackArtist)
        tvTrackSource = findViewById(R.id.tvTrackSource)
        ivMusicIcon = findViewById(R.id.ivMusicIcon)
        btnPlayPause = findViewById(R.id.btnPlayPause)
        radioStationsRow = findViewById(R.id.radioStationsRow)

        seekBrightness = findViewById(R.id.seekBrightness)
        btnNightMode = findViewById(R.id.btnNightMode)
        tvNightLabel = findViewById(R.id.tvNightLabel)

        tileNav = findViewById(R.id.tileNav)
        ivNavIcon = findViewById(R.id.ivNavIcon)
    }

    private fun buildRadioStationPills() {
        val density = resources.displayMetrics.density
        radioStationsRow.removeAllViews()
        radioPills.clear()

        val stations = InternetRadioManager.loadStations(prefs)
        for (station in stations) {
            val pill = TextView(this).apply {
                text = station.name
                textSize = 11f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(getColor(R.color.text_primary))
                setBackgroundResource(R.drawable.bg_pill)
                val hPad = (12 * density).toInt()
                val vPad = (6 * density).toInt()
                setPadding(hPad, vPad, hPad, vPad)
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = (8 * density).toInt()
                }
                setOnClickListener {
                    InternetRadioManager.toggleStation(station)
                }
            }
            radioPills[station.name] = pill
            radioStationsRow.addView(pill)
        }

        // Kafelek "+ Szukaj" na końcu paska stacji
        val addPill = TextView(this).apply {
            text = "+ Szukaj"
            textSize = 11f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(getColor(R.color.accent_cyan))
            setBackgroundResource(R.drawable.bg_pill)
            val hPad = (12 * density).toInt()
            val vPad = (6 * density).toInt()
            setPadding(hPad, vPad, hPad, vPad)
            isClickable = true
            isFocusable = true
            setOnClickListener {
                startActivity(Intent(this@MainActivity, RadioSearchActivity::class.java))
            }
        }
        radioStationsRow.addView(addPill)
    }

    private fun setupClicks() {
        tvBadge.setOnClickListener {
            val next = prefs.theme.next()
            prefs.theme = next
            applyTheme(next)
            Toast.makeText(this, "Motyw: ${next.label}", Toast.LENGTH_SHORT).show()
        }

        findViewById<View>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        findViewById<View>(R.id.cardWeather).setOnClickListener {
            val lat = lastWeatherLat
            val lon = lastWeatherLon
            if (lat != null && lon != null) {
                tvWeatherDesc.text = "Odświeżam..."
                WeatherClient.fetchIfNeeded(prefs, lat, lon, force = true) { w ->
                    runOnUiThread { showWeather(w) }
                }
            } else {
                Toast.makeText(this, "Oczekuję na pozycję GPS dla pogody", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<View>(R.id.btnTripReset).setOnClickListener {
            resetTrip()
            Toast.makeText(this, "Trasa wyzerowana", Toast.LENGTH_SHORT).show()
        }

        // Sterowanie muzyką (najpierw sprawdza wbudowane Radio WWW, potem globalne Media Keys)
        findViewById<ImageButton>(R.id.btnPrev).setOnClickListener {
            if (InternetRadioManager.isActive()) {
                switchRadioOffset(-1)
            } else {
                sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            }
        }
        btnPlayPause.setOnClickListener {
            if (!InternetRadioManager.togglePlayPause()) {
                sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            }
        }
        findViewById<ImageButton>(R.id.btnNext).setOnClickListener {
            if (InternetRadioManager.isActive()) {
                switchRadioOffset(1)
            } else {
                sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            }
        }

        // Jasność i Dzień/Noc (bez specjalnych uprawnień systemowych!)
        seekBrightness.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val pct = progress.coerceIn(10, 100)
                    prefs.brightnessPercent = pct
                    prefs.isNightMode = pct <= 28
                    applyWindowBrightness(pct)
                    updateNightButtonLabel()
                }
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        btnNightMode.setOnClickListener {
            val night = !prefs.isNightMode
            prefs.isNightMode = night
            val target = if (night) 18 else 85
            prefs.brightnessPercent = target
            seekBrightness.progress = target
            applyWindowBrightness(target)
            updateNightButtonLabel()
        }

        // Kafelki 3x2
        setupShortcutTile(R.id.tileNav, AppLauncher.SLOT_NAV, "Nawigacja")
        setupShortcutTile(R.id.tileYoutube, AppLauncher.SLOT_YOUTUBE, "YouTube")
        setupShortcutTile(R.id.tileMusic, AppLauncher.SLOT_MUSIC, "Spotify")
        setupShortcutTile(R.id.tileBt, AppLauncher.SLOT_BT, "Bluetooth")

        // Kafelek Radio WWW -> otwiera wyszukiwarkę stacji (chyba że użytkownik przypisał własną apkę)
        findViewById<View>(R.id.tileRadio).apply {
            setOnClickListener {
                val customPkg = prefs.getShortcutPackage(AppLauncher.SLOT_RADIO)
                if (!customPkg.isNullOrBlank()) {
                    AppLauncher.launchSlot(this@MainActivity, prefs, AppLauncher.SLOT_RADIO, "Radio WWW")
                } else {
                    startActivity(Intent(this@MainActivity, RadioSearchActivity::class.java))
                }
            }
            setOnLongClickListener {
                val intent = Intent(this@MainActivity, AppDrawerActivity::class.java)
                    .putExtra(AppDrawerActivity.EXTRA_SELECT_FOR_SLOT, AppLauncher.SLOT_RADIO)
                startActivity(intent)
                true
            }
        }

        findViewById<View>(R.id.tileApps).setOnClickListener {
            startActivity(Intent(this, AppDrawerActivity::class.java))
        }
    }

    private fun switchRadioOffset(delta: Int) {
        val list = InternetRadioManager.loadStations(prefs)
        if (list.isEmpty()) return
        val curName = InternetRadioManager.currentName()
        val idx = list.indexOfFirst { it.name == curName }.takeIf { it >= 0 } ?: 0
        val next = list[(idx + delta + list.size) % list.size]
        InternetRadioManager.play(next)
    }

    private fun setupShortcutTile(viewId: Int, slotKey: String, label: String) {
        val view = findViewById<View>(viewId)
        view.setOnClickListener {
            AppLauncher.launchSlot(this, prefs, slotKey, label)
        }
        view.setOnLongClickListener {
            val intent = Intent(this, AppDrawerActivity::class.java)
                .putExtra(AppDrawerActivity.EXTRA_SELECT_FOR_SLOT, slotKey)
            startActivity(intent)
            true
        }
    }

    private fun applyTheme(theme: AccentTheme) {
        // Subtelny gradient premium u góry ekranu dopasowany do motywu
        val bgGrad = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(theme.glowStartInt, Color.parseColor("#080A0F"), Color.parseColor("#07080C"))
        )
        rootContainer.background = bgGrad

        tvBadge.setTextColor(theme.colorInt)
        speedArc.setAccentColor(theme.colorInt)
        ivMusicIcon.imageTintList = ColorStateList.valueOf(theme.colorInt)
        ivNavIcon.imageTintList = ColorStateList.valueOf(theme.colorInt)
        seekBrightness.progressTintList = ColorStateList.valueOf(theme.colorInt)
        seekBrightness.thumbTintList = ColorStateList.valueOf(theme.colorInt)

        btnPlayPause.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(theme.colorInt)
        }

        tvGpsPill.background = GradientDrawable().apply {
            cornerRadius = 999f
            setColor(theme.softColorInt)
        }
        tvGpsPill.setTextColor(theme.colorInt)

        val density = resources.displayMetrics.density
        tileNav.background = GradientDrawable().apply {
            cornerRadius = 18f * density
            setColor(theme.softColorInt)
            setStroke((1f * density).toInt(), theme.colorInt)
        }

        highlightRadioPill(InternetRadioManager.currentName(), InternetRadioManager.isActive())
    }

    private fun highlightRadioPill(activeName: String?, isPlaying: Boolean) {
        val theme = prefs.theme
        for ((name, view) in radioPills) {
            if (isPlaying && name == activeName) {
                view.background = GradientDrawable().apply {
                    cornerRadius = 999f
                    setColor(theme.colorInt)
                }
                view.setTextColor(Color.parseColor("#0B0D12"))
            } else {
                view.setBackgroundResource(R.drawable.bg_pill)
                view.setTextColor(getColor(R.color.text_primary))
            }
        }
    }

    private fun applyBrightnessUi() {
        val pct = prefs.brightnessPercent
        seekBrightness.progress = pct
        applyWindowBrightness(pct)
        updateNightButtonLabel()
    }

    private fun applyWindowBrightness(pct: Int) {
        val lp = window.attributes
        lp.screenBrightness = (pct / 100f).coerceIn(0.08f, 1.0f)
        window.attributes = lp
    }

    private fun updateNightButtonLabel() {
        tvNightLabel.text = if (prefs.isNightMode) "Noc" else "Dzień"
    }

    private fun restoreCachedWeather() {
        if (prefs.lastWeatherTemp != Int.MIN_VALUE) {
            showWeather(WeatherInfo(prefs.lastWeatherTemp, prefs.lastWeatherCode))
        }
    }

    private fun showWeather(w: WeatherInfo) {
        tvWeatherTemp.text = "${w.tempC}°C"
        tvWeatherDesc.text = w.label
    }

    private fun resetTrip() {
        tripDistanceMeters = 0f
        tripMaxKmh = 0
        tripStartMs = SystemClock.elapsedRealtime()
        lastLocation = null
        tvTripDist.text = "0.0 km"
        tvTripTime.text = "00:00"
        tvTripAvg.text = "0 km/h"
        tvTripMax.text = "0 km/h"
    }

    private fun updateTripTimeUi() {
        val elapsedSec = ((SystemClock.elapsedRealtime() - tripStartMs) / 1000L).coerceAtLeast(1L)
        val hours = elapsedSec / 3600L
        val mins = (elapsedSec % 3600L) / 60L
        tvTripTime.text = String.format(Locale.US, "%02d:%02d", hours, mins)

        val km = tripDistanceMeters / 1000f
        tvTripDist.text = String.format(Locale.US, "%.1f km", km)
        val avgKmh = if (elapsedSec > 5L) (km / (elapsedSec / 3600f)).toInt() else 0
        tvTripAvg.text = "$avgKmh km/h"
        tvTripMax.text = "$tripMaxKmh km/h"
    }

    private fun updateStatusDots() {
        val green = Color.parseColor("#34D399")
        val dim = Color.parseColor("#475569")

        val gpsOn = try {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        } catch (_: Exception) { false }
        setDotColor(dotGps, if (gpsOn) green else dim)

        val netOn = isNetworkAvailable()
        setDotColor(dotWifi, if (netOn) green else dim)

        val btOn = try {
            @Suppress("DEPRECATION")
            BluetoothAdapter.getDefaultAdapter()?.isEnabled == true
        } catch (_: Exception) { false }
        setDotColor(dotBt, if (btOn) Color.parseColor("#38BDF8") else dim)
    }

    private fun setDotColor(view: View, color: Int) {
        view.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
        }
    }

    private fun isNetworkAvailable(): Boolean {
        return try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    private fun sendMediaKey(keyCode: Int) {
        val eventTime = SystemClock.uptimeMillis()
        audioManager.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, keyCode, 0))
    }

    private fun updateNowPlaying(info: NowPlayingInfo) {
        if (InternetRadioManager.isActive()) return
        tvTrackTitle.text = info.title
        tvTrackArtist.text = info.artist
        tvTrackSource.text = info.source
        btnPlayPause.setImageResource(
            if (info.isPlaying) R.drawable.ic_pause else R.drawable.ic_play
        )
    }

    private fun requestGpsPermissionIfNeeded() {
        val granted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                REQ_LOCATION
            )
        }
    }

    private fun startGps() {
        val granted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            tvGpsPill.text = "Brak GPS"
            return
        }
        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1000L,
                    0f,
                    this
                )
                tvGpsPill.text = "GPS OK"
                locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let { loc ->
                    lastWeatherLat = loc.latitude
                    lastWeatherLon = loc.longitude
                    WeatherClient.fetchIfNeeded(prefs, loc.latitude, loc.longitude) { w ->
                        runOnUiThread { showWeather(w) }
                    }
                }
            } else {
                tvGpsPill.text = "GPS WYŁ."
            }
        } catch (_: SecurityException) {
            tvGpsPill.text = "Brak GPS"
        }
    }

    private fun stopGps() {
        try {
            locationManager.removeUpdates(this)
        } catch (_: Exception) {
        }
    }

    override fun onLocationChanged(location: Location) {
        val kmh = if (location.hasSpeed()) location.speed * 3.6f else 0f
        val rounded = kmh.toInt().coerceAtLeast(0)
        tvSpeed.text = rounded.toString()
        speedArc.setSpeed(kmh)
        tvDriveMode.text = when {
            rounded < 3 -> "Postój"
            rounded < 60 -> "Miasto"
            rounded < 100 -> "Poza miastem"
            else -> "Autostrada"
        }

        if (rounded > tripMaxKmh) tripMaxKmh = rounded

        val prev = lastLocation
        if (prev != null) {
            val delta = prev.distanceTo(location)
            // Odrzucamy drobny szum GPS na postoju (<3 m) i nierealne skoki (>500 m/s)
            if (delta in 3f..500f && rounded >= 3) {
                tripDistanceMeters += delta
            }
        }
        lastLocation = location
        updateTripTimeUi()

        lastWeatherLat = location.latitude
        lastWeatherLon = location.longitude
        WeatherClient.fetchIfNeeded(prefs, location.latitude, location.longitude) { w ->
            runOnUiThread { showWeather(w) }
        }
    }

    override fun onResume() {
        super.onResume()
        if (prefs.tripResetRequested) {
            prefs.tripResetRequested = false
            resetTrip()
        }
        buildRadioStationPills()
        applyTheme(prefs.theme)
        applyBrightnessUi()
        updateStatusDots()
        handler.post(clockTick)
        startGps()

        InternetRadioManager.onStateChanged = { name, isPlaying, isLoading, error ->
            runOnUiThread {
                highlightRadioPill(name, isPlaying || isLoading)
                if (error != null) {
                    Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
                    tvTrackTitle.text = "Odtwarzacz gotowy"
                    tvTrackArtist.text = "Sprawdź internet i spróbuj ponownie"
                    tvTrackSource.text = "Audio"
                    btnPlayPause.setImageResource(R.drawable.ic_play)
                } else if (isLoading && name != null) {
                    tvTrackTitle.text = name
                    tvTrackArtist.text = "Łączenie ze stacją..."
                    tvTrackSource.text = "Radio WWW"
                    btnPlayPause.setImageResource(R.drawable.ic_pause)
                } else if (isPlaying && name != null) {
                    tvTrackTitle.text = name
                    tvTrackArtist.text = "Na żywo • Radio internetowe"
                    tvTrackSource.text = "LIVE"
                    btnPlayPause.setImageResource(R.drawable.ic_pause)
                } else if (!isPlaying && MediaNotificationListener.lastInfo != null) {
                    updateNowPlaying(MediaNotificationListener.lastInfo!!)
                } else {
                    btnPlayPause.setImageResource(R.drawable.ic_play)
                }
            }
        }

        MediaNotificationListener.listener = { info ->
            runOnUiThread { updateNowPlaying(info) }
        }
        if (!InternetRadioManager.isActive()) {
            MediaNotificationListener.lastInfo?.let { updateNowPlaying(it) }
        }
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(clockTick)
        stopGps()
        MediaNotificationListener.listener = null
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_LOCATION && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            startGps()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Launcher nie zamyka się po naciśnięciu "Wstecz"
    }

    companion object {
        private const val REQ_LOCATION = 1001
    }
}
