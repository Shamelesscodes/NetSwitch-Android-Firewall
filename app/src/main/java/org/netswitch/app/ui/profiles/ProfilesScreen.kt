package org.netswitch.app.ui.profiles

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.netswitch.app.R
import org.netswitch.app.ui.ScreenContent

@Composable
internal fun ProfilesScreen() {
    ScreenContent(R.string.profiles) {
        Text(stringResource(R.string.profiles_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.profiles_hint))
    }
}
