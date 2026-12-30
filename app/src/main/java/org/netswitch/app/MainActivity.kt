package org.netswitch.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val model: HomeViewModel = viewModel()
            val state by model.uiState.collectAsStateWithLifecycle()
            val colors = if (isSystemInDarkTheme()) {
                darkColorScheme(primary = Color(0xFF95F5D5), background = Color(0xFF101514))
            } else {
                lightColorScheme(primary = Color(0xFF006B55), background = Color(0xFFF6FAF8))
            }
            MaterialTheme(colorScheme = colors) {
                HomeScreen(state, model::toggleDetails)
            }
        }
    }
}

@Composable
private fun HomeScreen(state: HomeUiState, toggleDetails: () -> Unit) {
    Scaffold { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets)
                .verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(stringResource(R.string.status), style = MaterialTheme.typography.headlineLarge)
                Text(stringResource(R.string.summary))
                OutlinedButton(onClick = toggleDetails) {
                    val label = if (state.detailsVisible) R.string.hide_details else R.string.show_details
                    Text(stringResource(label))
                }
                if (state.detailsVisible) Text(stringResource(R.string.details))
            }
        }
    }
}
