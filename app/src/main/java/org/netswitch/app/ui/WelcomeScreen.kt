package org.netswitch.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.netswitch.app.R

@Composable
internal fun WelcomeScreen(failed: Boolean, onContinue: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Box(Modifier.safeDrawingPadding()) {
            ScreenContent(R.string.app_name) {
                Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer) {
                    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(painterResource(R.drawable.ic_shield), null, Modifier.size(36.dp))
                        Text(stringResource(R.string.welcome), style = MaterialTheme.typography.headlineSmall)
                        Text(stringResource(R.string.welcome_hint))
                    }
                }
                PrivacyNotes()
                if (failed) Text(stringResource(R.string.settings_error), color = MaterialTheme.colorScheme.error)
                Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(stringResource(R.string.welcome_action))
                }
            }
        }
    }
}

@Composable
internal fun PrivacyNotes() {
    Note(R.string.vpn_why, R.string.vpn_explanation)
    Note(R.string.privacy_title, R.string.privacy_body)
    Note(R.string.session_title, R.string.session_body)
}

@Composable
internal fun Note(title: Int, body: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        Text(stringResource(body), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
