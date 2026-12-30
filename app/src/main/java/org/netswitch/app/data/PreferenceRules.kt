package org.netswitch.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import org.netswitch.app.rules.RuleRepository
import org.netswitch.app.rules.Rules

private val Context.ruleStore by preferencesDataStore("rules")

class PreferenceRules(context: Context) : RuleRepository {
    private val store = context.applicationContext.ruleStore
    private val enabled = booleanPreferencesKey("enabled")
    private val wifi = stringSetPreferencesKey("wifi_denied")
    private val mobile = stringSetPreferencesKey("mobile_denied")

    private fun read(values: Preferences) = Rules(
        enabled = values[enabled] ?: false,
        wifiDenied = values[wifi].orEmpty(),
        mobileDenied = values[mobile].orEmpty(),
    )

    override val rules = store.data.map(::read)

    override suspend fun update(transform: (Rules) -> Rules) {
        store.edit { values ->
            val next = transform(read(values))
            values[enabled] = next.enabled
            values[wifi] = next.wifiDenied
            values[mobile] = next.mobileDenied
        }
    }
}
