package pl.insignia.dashboard

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.widget.Toast

object AppLauncher {

    const val SLOT_NAV = "nav"
    const val SLOT_YOUTUBE = "youtube"
    const val SLOT_MUSIC = "music"
    const val SLOT_BT = "bt"
    const val SLOT_RADIO = "radio"

    private val defaultCandidates = mapOf(
        SLOT_NAV to listOf(
            "pl.neptis.yanosik.mobi.android",
            "com.waze",
            "com.google.android.apps.maps",
            "app.organicmaps",
            "net.osmand",
            "cz.seznam.mapy",
            "com.tomtom.speedcams.android.map"
        ),
        SLOT_YOUTUBE to listOf(
            "com.teamsmart.videomanager.tv", // SmartTube
            "org.schabi.newpipe",            // NewPipe
            "app.revanced.android.youtube",
            "com.google.android.youtube"
        ),
        SLOT_MUSIC to listOf(
            "com.spotify.music",
            "com.google.android.apps.youtube.music",
            "com.maxmpz.audioplayer",
            "org.videolan.vlc"
        ),
        // Popularne pakiety fabrycznego Bluetooth na radiach CVD1810 / ZXDZ / SYU / XYGALA
        SLOT_BT to listOf(
            "com.syu.bt",
            "com.xygala.bt",
            "com.ts.bt",
            "com.autochips.bluetooth",
            "com.nwd.bt",
            "com.zxdz.bt",
            "com.goodocom.gocsdk",
            "com.android.bluetooth"
        ),
        // Popularne pakiety fabrycznego Radia FM
        SLOT_RADIO to listOf(
            "com.syu.radio",
            "com.xygala.radio",
            "com.ts.radio",
            "com.autochips.fmradio",
            "com.nwd.radio",
            "com.zxdz.radio",
            "com.android.fmradio",
            "com.caf.fmradio"
        )
    )

    fun launchSlot(context: Context, prefs: AppPrefs, slotKey: String, friendlyName: String) {
        val pm = context.packageManager

        // 1. Najpierw sprawdź ręcznie przypisaną aplikację (ustawioną długim kliknięciem)
        val savedPkg = prefs.getShortcutPackage(slotKey)
        if (!savedPkg.isNullOrBlank() && tryLaunch(context, pm, savedPkg)) {
            return
        }

        // 2. Sprawdź listę najpopularniejszych pakietów dla danego kafelka
        val candidates = defaultCandidates[slotKey].orEmpty()
        for (pkg in candidates) {
            if (tryLaunch(context, pm, pkg)) {
                return
            }
        }

        // 3. Fallback dla Bluetooth -> systemowe ustawienia Bluetooth
        if (slotKey == SLOT_BT) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                return
            } catch (_: Exception) {
            }
        }

        Toast.makeText(
            context,
            "Nie znaleziono aplikacji dla: $friendlyName (przytrzymaj kafelek, aby wybrać)",
            Toast.LENGTH_LONG
        ).show()
    }

    fun tryLaunch(context: Context, pm: PackageManager, packageName: String): Boolean {
        val intent = pm.getLaunchIntentForPackage(packageName) ?: return false
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
