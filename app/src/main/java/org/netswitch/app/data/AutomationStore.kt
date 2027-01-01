package org.netswitch.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import org.netswitch.app.R
import org.netswitch.app.rules.Automation
import org.netswitch.app.rules.Profile
import org.netswitch.app.rules.RuleChoice
import org.netswitch.app.rules.Schedule
import org.netswitch.app.rules.TemporaryRule

private val Context.automationStore by preferencesDataStore("automation")
private val configuration = stringPreferencesKey("configuration")

internal class AutomationStore(context: Context) {
    private val app = context.applicationContext
    private val store = app.automationStore
    private val starters get() = Automation(profiles = listOf(
        Profile("focus", app.getString(R.string.starter_focus)),
        Profile("social", app.getString(R.string.starter_social)),
        Profile("data", app.getString(R.string.starter_data)),
        Profile("custom", app.getString(R.string.starter_custom)),
    ))

    val data = store.data.map { it[configuration]?.let(::decode) ?: starters }

    // Re-read inside the transaction so an old expiry never erases a replacement timer.
    suspend fun pruneExpired(now: Instant) {
        store.edit { values ->
            val current = values[configuration]?.let(::decode) ?: return@edit
            val remaining = current.temporary.filterValues { it.expiresAt > now }
            if (remaining.size != current.temporary.size) {
                values[configuration] = encode(current.copy(temporary = remaining)).toString()
            }
        }
    }

    suspend fun update(transform: (Automation) -> Automation) {
        store.edit { values ->
            val current = values[configuration]?.let(::decode) ?: starters
            val now = Instant.now()
            val clean = current.copy(temporary = current.temporary.filterValues { it.expiresAt > now })
            values[configuration] = encode(transform(clean)).toString()
        }
    }
}

private fun encode(value: Automation) = JSONObject().apply {
    put("active", value.activeProfile)
    put("profiles", JSONArray(value.profiles.map { profile ->
        JSONObject().put("id", profile.id).put("name", profile.name)
            .put("rules", JSONObject(profile.rules.mapValues { it.value.name }))
    }))
    put("schedules", JSONArray(value.schedules.map { schedule ->
        JSONObject().put("id", schedule.id).put("start", schedule.start.toString())
            .put("end", schedule.end.toString()).put("days", JSONArray(schedule.weekdays.map { it.value }))
            .put("apps", JSONArray(schedule.apps.toList())).put("profile", schedule.profileId)
    }))
    put("temporary", JSONObject(value.temporary.mapValues {
        JSONObject().put("choice", it.value.choice.name).put("until", it.value.expiresAt.toEpochMilli())
    }))
}

private fun decode(text: String): Automation {
    val json = JSONObject(text)
    val temporary = json.getJSONObject("temporary")
    return Automation(
        profiles = json.getJSONArray("profiles").objects().map { profile ->
            val rules = profile.getJSONObject("rules")
            Profile(profile.getString("id"), profile.getString("name"), rules.keys().asSequence().associateWith {
                RuleChoice.valueOf(rules.getString(it))
            })
        },
        activeProfile = json.optionalString("active"),
        schedules = json.getJSONArray("schedules").objects().map {
            val days = it.getJSONArray("days")
            val apps = it.getJSONArray("apps")
            Schedule(
                it.getString("id"), LocalTime.parse(it.getString("start")), LocalTime.parse(it.getString("end")),
                (0 until days.length()).map { index -> DayOfWeek.of(days.getInt(index)) }.toSet(),
                (0 until apps.length()).map { index -> apps.getString(index) }.toSet(),
                it.optionalString("profile"),
            )
        },
        temporary = temporary.keys().asSequence().associateWith { id ->
            val rule = temporary.getJSONObject(id)
            TemporaryRule(RuleChoice.valueOf(rule.getString("choice")), Instant.ofEpochMilli(rule.getLong("until")))
        },
    )
}

private fun JSONArray.objects() = (0 until length()).map(::getJSONObject)
private fun JSONObject.optionalString(key: String) = if (isNull(key)) null else getString(key)
