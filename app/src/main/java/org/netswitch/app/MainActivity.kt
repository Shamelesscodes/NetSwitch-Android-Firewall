package org.netswitch.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.netswitch.app.ui.navigation.NetSwitchNavigation
import org.netswitch.app.ui.WelcomeScreen
import org.netswitch.app.ui.theme.NetSwitchTheme
import org.netswitch.app.data.UserPreferences
import org.netswitch.app.ui.settings.SettingsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val model = viewModel { SettingsViewModel(UserPreferences(applicationContext)) }
            val settings by model.settings.collectAsStateWithLifecycle()
            val saveFailed by model.saveFailed.collectAsStateWithLifecycle()
            val current = settings ?: return@setContent
            val dark = current.theme.isDark(isSystemInDarkTheme())
            LaunchedEffect(dark) {
                val bars = SystemBarStyle.auto(0, 0x66000000) { dark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            NetSwitchTheme(dark) {
                if (current.onboarded) {
                    NetSwitchNavigation(current, model::select, model::restoreOnBoot, saveFailed)
                } else {
                    WelcomeScreen(saveFailed, model::completeWelcome)
                }
            }
        }
    }
}
