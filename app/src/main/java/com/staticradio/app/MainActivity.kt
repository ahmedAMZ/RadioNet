package com.staticradio.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.fragment.app.FragmentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.staticradio.app.data.settings.AccentColor
import com.staticradio.app.data.settings.ThemeMode
import com.staticradio.app.ui.nav.StaticApp
import com.staticradio.app.ui.theme.StaticTheme
import com.staticradio.app.ui.theme.resolveDarkTheme

// FragmentActivity, not plain ComponentActivity — MediaRouteButton's built-in
// device-picker dialog (androidx.mediarouter.app) requires a FragmentManager
// to show its DialogFragment, and crashes with "The activity must be a
// subclass of FragmentActivity" otherwise. FragmentActivity is itself a
// ComponentActivity subclass, so this is a drop-in swap — setContent,
// registerForActivityResult etc. all still work unchanged.
class MainActivity : FragmentActivity() {

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* no-op either way — playback works without it, just no visible notification */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }


        val app = application as StaticRadioApp
        val stationDao = app.database.stationDao()
        setContent {
            val themeMode by app.settingsRepository.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            val accentColor by app.settingsRepository.accentColor.collectAsState(initial = AccentColor.REBAR)
            val darkTheme = resolveDarkTheme(themeMode, isSystemInDarkTheme())

            StaticTheme(themeMode = themeMode, accentColor = accentColor) {
                val statusBarColor = MaterialTheme.colorScheme.background.toArgb()
                val view = LocalView.current
                SideEffect {
                    window.statusBarColor = statusBarColor
                    window.navigationBarColor = statusBarColor
                    val insetsController = WindowCompat.getInsetsController(window, view)
                    // Dark theme -> light (white) status bar icons/text. Light theme -> dark icons.
                    insetsController.isAppearanceLightStatusBars = !darkTheme
                    insetsController.isAppearanceLightNavigationBars = !darkTheme
                }
                com.staticradio.app.i18n.Localized { StaticApp(stationDao = stationDao) }
            }
        }
    }
}
