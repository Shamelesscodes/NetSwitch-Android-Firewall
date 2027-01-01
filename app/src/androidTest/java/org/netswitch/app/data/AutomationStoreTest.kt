package org.netswitch.app.data

import androidx.test.platform.app.InstrumentationRegistry
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.netswitch.app.rules.Automation
import org.netswitch.app.rules.Profile
import org.netswitch.app.rules.RuleChoice
import org.netswitch.app.rules.RuleRepository
import org.netswitch.app.rules.Rules
import org.netswitch.app.rules.Schedule
import org.netswitch.app.rules.TemporaryRule
import org.netswitch.app.scheduling.policies

class AutomationStoreTest {
    @Test fun pruningRetiresExpiredAccessAndKeepsNewerTimersAcrossReload() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = AutomationStore(context)
        val original = store.data.first()
        val now = Instant.now().truncatedTo(ChronoUnit.MILLIS)
        try {
            store.update {
                Automation().setTemporary("old", RuleChoice.Allow, now, Duration.ofMinutes(5))
                    .setTemporary("new", RuleChoice.Block, now, Duration.ofHours(1))
            }
            store.pruneExpired(now.plusSeconds(300))
            val restored = AutomationStore(context).data.first()
            assertEquals(setOf("new"), restored.temporary.keys)
            val manual = Rules(setOf("old"), setOf("old"))
            assertEquals(setOf("old", "new"), restored.evaluate(manual, now, java.time.ZoneOffset.UTC).rules.fullyBlocked)
        } finally {
            store.update { original }
        }
    }

    @Test fun policyReappliesManualDenialWhenTemporaryAllowExpires() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = AutomationStore(context)
        val original = store.data.first()
        val id = "example.timer"
        val manual = object : RuleRepository {
            override val rules = flowOf(Rules(wifiDenied = setOf(id), mobileDenied = setOf(id)))
            override suspend fun update(transform: (Rules) -> Rules) = Unit
        }
        try {
            store.update { Automation().setTemporary(id, RuleChoice.Allow, Instant.now(), Duration.ofSeconds(6)) }
            val snapshots = withTimeout(30_000) { context.policies(manual).take(2).toList() }
            assertEquals(emptySet<String>(), snapshots.first().rules.fullyBlocked)
            assertEquals(setOf(id), snapshots.last().rules.fullyBlocked)
        } finally {
            store.update { original }
        }
    }

    @Test fun profilesSchedulesAndTemporaryOverridesRoundTrip() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = AutomationStore(context)
        val original = store.data.first()
        val expected = Automation(
            profiles = listOf(Profile("edited", "Focus changed", mapOf("example.app" to RuleChoice.Mobile))),
            activeProfile = "edited",
            schedules = listOf(
                Schedule("overnight", LocalTime.of(23, 0), LocalTime.of(7, 0), setOf(DayOfWeek.FRIDAY), profileId = "edited"),
                Schedule("apps", LocalTime.of(9, 0), LocalTime.of(10, 0), setOf(DayOfWeek.MONDAY), apps = setOf("example.app")),
            ),
            temporary = mapOf("example.app" to TemporaryRule(RuleChoice.Allow, Instant.now().truncatedTo(ChronoUnit.MILLIS).plusSeconds(900))),
        )
        try {
            store.update { expected }
            assertEquals(expected, AutomationStore(context).data.first())
        } finally {
            store.update { original }
        }
    }
}
