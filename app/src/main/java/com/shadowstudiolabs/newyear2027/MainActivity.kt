package com.shadowstudiolabs.newyear2027

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shadowstudiolabs.newyear2027.core.navigation.AppNavigation
import com.shadowstudiolabs.newyear2027.core.theme.NewYearTheme
import com.shadowstudiolabs.newyear2027.domain.AppTheme
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {

    private lateinit var container: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        container = (application as NewYearApplication).container
        container.musicManager.startSession()

        setContent {
            val selectedTheme by container.settingsDataStore.settings
                .map { it.theme }
                .collectAsStateWithLifecycle(initialValue = AppTheme.DEFAULT)
            NewYearTheme(theme = selectedTheme) {
                AppNavigation(container = container)
            }
        }

        // Consent first, then AdMob initialisation + rewarded preload.
        container.adsCoordinator.start(this)
    }

    override fun onStart() {
        super.onStart()
        container.musicManager.onForeground()
    }

    override fun onStop() {
        container.musicManager.onBackground()
        super.onStop()
    }

    override fun onDestroy() {
        if (isFinishing) {
            container.musicManager.release()
        }
        super.onDestroy()
    }
}
