package org.netswitch.app.ui.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.netswitch.app.R
import org.netswitch.app.ui.ScreenContent

@Composable
internal fun HomeScreen(state: HomeUiState, toggleDetails: () -> Unit) {
    ScreenContent(R.string.app_name) {
        Text(
            stringResource(R.string.status),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(stringResource(R.string.summary))
        OutlinedButton(onClick = toggleDetails) {
            val label = if (state.detailsVisible) R.string.hide_details else R.string.show_details
            Text(stringResource(label))
        }
        if (state.detailsVisible) Text(stringResource(R.string.details))
    }
}
