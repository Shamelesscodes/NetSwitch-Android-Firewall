package org.netswitch.app.ui.theme

import android.os.Build
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val light = lightColorScheme(
    primary = Color(0xFF006B55),
    primaryContainer = Color(0xFFB3F1DB),
    onPrimaryContainer = Color(0xFF00382C),
    surfaceContainerLow = Color(0xFFEEF5F1),
    surfaceContainerHigh = Color(0xFFE1EEE8),
    background = Color(0xFFF6FAF8),
    surface = Color(0xFFF6FAF8),
    surfaceContainer = Color(0xFFEAF2EE),
    secondaryContainer = Color(0xFFB3F1DB),
    onSecondaryContainer = Color(0xFF00382C),
)

private val dark = darkColorScheme(
    primary = Color(0xFF95F5D5),
    onPrimary = Color(0xFF00382C),
    primaryContainer = Color(0xFF174E40),
    onPrimaryContainer = Color(0xFFB3F1DB),
    surfaceContainerLow = Color(0xFF15201D),
    surfaceContainerHigh = Color(0xFF24322E),
    background = Color(0xFF101514),
    surface = Color(0xFF101514),
    surfaceContainer = Color(0xFF192421),
    secondaryContainer = Color(0xFF174E40),
    onSecondaryContainer = Color(0xFFB3F1DB),
)

@Composable
fun NetSwitchTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val colors = if (Build.VERSION.SDK_INT >= 31) {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (darkTheme) dark else light
    MaterialTheme(colorScheme = colors, content = content)
}
