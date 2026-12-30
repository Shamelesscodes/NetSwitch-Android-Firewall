package org.netswitch.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val light = lightColorScheme(
    primary = Color(0xFF006B55),
    background = Color(0xFFF6FAF8),
    surface = Color(0xFFF6FAF8),
    surfaceContainer = Color(0xFFEAF2EE),
    secondaryContainer = Color(0xFFB3F1DB),
    onSecondaryContainer = Color(0xFF00382C),
)

private val dark = darkColorScheme(
    primary = Color(0xFF95F5D5),
    background = Color(0xFF101514),
    surface = Color(0xFF101514),
    surfaceContainer = Color(0xFF192421),
    secondaryContainer = Color(0xFF174E40),
    onSecondaryContainer = Color(0xFFB3F1DB),
)

@Composable
fun NetSwitchTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) dark else light, content = content)
}
