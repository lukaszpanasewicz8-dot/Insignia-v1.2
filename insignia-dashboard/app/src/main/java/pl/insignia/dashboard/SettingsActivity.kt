package pl.insignia.dashboard

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    private lateinit var prefs: AppPrefs
    private lateinit var tvNotifStatus: TextView
    private lateinit var btnThemeRed: TextView
    private lateinit var btnThemeCyan: TextView
    private lateinit var btnThemeWhite: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        prefs = AppPrefs(this)
        tvNotifStatus = findViewById(R.id.tvNotifStatus)
        btnThemeRed = findViewById(R.id.btnThemeRed)
        btnThemeCyan = findViewById(R.id.btnThemeCyan)
        btnThemeWhite = findViewById(R.id.btnThemeWhite)

        findViewById<View>(R.id.btnSettingsBack).setOnClickListener { finish() }

        btnThemeRed.setOnClickListener { selectTheme(AccentTheme.OPC_RED) }
        btnThemeCyan.setOnClickListener { selectTheme(AccentTheme.ICE_CYAN) }
        btnThemeWhite.setOnClickListener { selectTheme(AccentTheme.MINIMAL_WHITE) }

        setupPicker(R.id.rowBindNav, AppLauncher.SLOT_NAV)
        setupPicker(R.id.rowBindYoutube, AppLauncher.SLOT_YOUTUBE)
        setupPicker(R.id.rowBindMusic, AppLauncher.SLOT_MUSIC)
        setupPicker(R.id.rowBindBt, AppLauncher.SLOT_BT)
        setupPicker(R.id.rowBindRadio, AppLauncher.SLOT_RADIO)

        findViewById<View>(R.id.rowRadioSearch).setOnClickListener {
            startActivity(Intent(this, RadioSearchActivity::class.java))
        }

        findViewById<View>(R.id.rowNotifAccess).setOnClickListener {
            try {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            } catch (_: Exception) {
                Toast.makeText(this, "Nie można otworzyć ustawień powiadomień", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<View>(R.id.rowResetTrip).setOnClickListener {
            prefs.tripResetRequested = true
            Toast.makeText(this, "Licznik trasy wyzerowany", Toast.LENGTH_SHORT).show()
        }

        findViewById<View>(R.id.rowAndroidSettings).setOnClickListener {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (_: Exception) {
            }
        }

        findViewById<View>(R.id.rowHomeSettings).setOnClickListener {
            try {
                startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            } catch (_: Exception) {
                try {
                    startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
                } catch (_: Exception) {
                }
            }
        }

        highlightTheme(prefs.theme)
    }

    override fun onResume() {
        super.onResume()
        val enabled = MediaNotificationListener.isEnabled(this)
        tvNotifStatus.text = if (enabled) "Włączone" else "Wyłączone"
        tvNotifStatus.setTextColor(
            getColor(if (enabled) R.color.accent_green else R.color.accent_amber)
        )
        refreshBindingLabels()
    }

    private fun selectTheme(theme: AccentTheme) {
        prefs.theme = theme
        highlightTheme(theme)
        Toast.makeText(this, "Motyw: ${theme.label}", Toast.LENGTH_SHORT).show()
    }

    private fun highlightTheme(active: AccentTheme) {
        btnThemeRed.alpha = if (active == AccentTheme.OPC_RED) 1f else 0.45f
        btnThemeCyan.alpha = if (active == AccentTheme.ICE_CYAN) 1f else 0.45f
        btnThemeWhite.alpha = if (active == AccentTheme.MINIMAL_WHITE) 1f else 0.45f
    }

    private fun setupPicker(viewId: Int, slotKey: String) {
        findViewById<View>(viewId).setOnClickListener {
            val intent = Intent(this, AppDrawerActivity::class.java)
                .putExtra(AppDrawerActivity.EXTRA_SELECT_FOR_SLOT, slotKey)
            startActivity(intent)
        }
    }

    private fun refreshBindingLabels() {
        setSubText(R.id.tvBindNavSub, AppLauncher.SLOT_NAV, "Auto (Yanosik / Waze / Maps)")
        setSubText(R.id.tvBindYoutubeSub, AppLauncher.SLOT_YOUTUBE, "Auto (SmartTube / NewPipe / YT)")
        setSubText(R.id.tvBindMusicSub, AppLauncher.SLOT_MUSIC, "Auto (Spotify / YT Music)")
        setSubText(R.id.tvBindBtSub, AppLauncher.SLOT_BT, "Auto (Fabryczny BT / CVD1810)")
        setSubText(R.id.tvBindRadioSub, AppLauncher.SLOT_RADIO, "Domyślnie: Wyszukiwarka Radio WWW")
    }

    private fun setSubText(tvId: Int, slotKey: String, fallback: String) {
        val pkg = prefs.getShortcutPackage(slotKey)
        val label = if (!pkg.isNullOrBlank()) {
            try {
                val info = packageManager.getApplicationInfo(pkg, 0)
                packageManager.getApplicationLabel(info).toString()
            } catch (_: Exception) {
                pkg
            }
        } else {
            fallback
        }
        findViewById<TextView>(tvId).text = label
    }
}
