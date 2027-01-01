package org.netswitch.app.rules

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test
import org.netswitch.app.network.DefaultTransport

class AutomationTest {
    private val utc = ZoneId.of("UTC")
    private val monday = Instant.parse("2026-01-05T10:00:00Z")
    private val weekdays = setOf(DayOfWeek.MONDAY)
    private fun window(id: String, profile: String? = null, start: Int = 9, end: Int = 11) =
        Schedule(id, LocalTime.of(start, 0), LocalTime.of(end, 0), weekdays,
            apps = if (profile == null) setOf("app") else emptySet(), profileId = profile)

    @Test fun allOverlappingChoicesRespectTransportAndGlobalGate() {
        for (left in RuleChoice.entries) for (right in RuleChoice.entries) {
            val profiles = listOf(Profile("a", "A", mapOf("app" to left)),
                Profile("b", "B", mapOf("app" to right)))
            val config = Automation(profiles, schedules = listOf(window("1", "a"), window("2", "b")))
            val policy = config.evaluate(Rules(), monday, utc)
            val wifi = !left.wifi || !right.wifi
            val mobile = !left.mobile || !right.mobile
            for (network in DefaultTransport.entries) {
                val expected = when (network) {
                    DefaultTransport.Wifi -> wifi
                    DefaultTransport.Cellular -> mobile
                    else -> wifi && mobile
                }
                assertEquals(expected, "app" in policy.deniedOn(network, true))
                assertTrue(policy.deniedOn(network, false).isEmpty())
            }
            assertEquals(policy, config.copy(schedules = config.schedules.reversed()).evaluate(Rules(), monday, utc))
        }
    }

    @Test fun removingScheduledProfileDuringTimerRevealsUpdatedManualRuleAtExpiry() {
        val original = Automation().save(Profile("p", "P", mapOf("app" to RuleChoice.Mobile)))
            .save(window("once", "p")).setTemporary("app", RuleChoice.Allow, monday, Duration.ofMinutes(15))
        val after = original.deleteProfile("p")
        val manual = Rules(wifiDenied = setOf("app"))
        val expiry = monday.plusSeconds(900)
        assertFalse(after.evaluate(manual, expiry.minusNanos(1), utc).rules.hasDenials)
        assertEquals(manual, after.evaluate(manual, expiry, utc).rules)
        assertNull(after.nextBoundary(expiry, utc))
    }

    @Test fun overnightBelongsToStartWeekdayAndEndIsExclusive() {
        val overnight = window("overnight", start = 22, end = 6)
        assertFalse(overnight.active(Instant.parse("2026-01-05T05:00:00Z"), utc))
        assertTrue(overnight.active(Instant.parse("2026-01-05T22:00:00Z"), utc))
        val tuesday = Instant.parse("2026-01-06T05:59:59Z")
        assertTrue(overnight.active(tuesday, utc))
        assertEquals(Instant.parse("2026-01-06T06:00:00Z"), overnight.nextBoundary(tuesday, utc))
        assertFalse(overnight.active(Instant.parse("2026-01-06T06:00:00Z"), utc))
    }

    @Test fun changingZoneReinterpretsLocalTimesAndSpringGapUsesZoneRules() {
        val newYork = ZoneId.of("America/New_York")
        val sameInstant = Instant.parse("2026-01-05T10:00:00Z")
        assertTrue(window("weekly").active(sameInstant, utc))
        assertFalse(window("weekly").active(sameInstant, newYork))
        val spring = Schedule("spring", LocalTime.of(2, 15), LocalTime.of(4, 0),
            setOf(DayOfWeek.SUNDAY), apps = setOf("app"))
        assertEquals(Instant.parse("2026-03-08T07:15:00Z"),
            spring.nextBoundary(Instant.parse("2026-03-08T06:00:00Z"), newYork))
    }

    @Test fun fallBackUsesFirstOccurrenceOfAmbiguousLocalBoundary() {
        val newYork = ZoneId.of("America/New_York")
        val schedule = Schedule("fall", LocalTime.of(1, 30), LocalTime.of(2, 0),
            setOf(DayOfWeek.SUNDAY), apps = setOf("app"))
        val start = Instant.parse("2026-11-01T05:30:00Z")
        assertEquals(start, schedule.nextBoundary(start.minusSeconds(1), newYork))
        assertTrue(schedule.active(Instant.parse("2026-11-01T06:15:00Z"), newYork))
        assertFalse(schedule.active(Instant.parse("2026-11-01T07:00:00Z"), newYork))
    }

    @Test fun schedulesMergeDenialsAndAnExpiringOverrideRevealsCurrentRule() {
        val manual = Rules(wifiDenied = setOf("app", "manual"))
        val active = Profile("active", "Active", mapOf("app" to RuleChoice.Allow))
        val wifi = Profile("wifi", "Wi-Fi", mapOf("app" to RuleChoice.Wifi))
        val mobile = Profile("mobile", "Mobile", mapOf("app" to RuleChoice.Mobile))
        val expiry = monday.plusSeconds(5400)
        val settings = Automation(listOf(active, wifi, mobile), active.id,
            listOf(window("one", wifi.id), window("two", mobile.id, end = 12)),
            mapOf("app" to TemporaryRule(RuleChoice.Allow, expiry)))
        assertEquals(Access.Allowed, settings.evaluate(manual, monday, utc).rules["app"].access)
        assertEquals(Access.Blocked, settings.copy(temporary = emptyMap()).evaluate(manual, monday, utc).rules["app"].access)
        val after = settings.evaluate(manual, expiry, utc)
        assertEquals(setOf("app"), after.deniedOn(DefaultTransport.Cellular, enabled = true))
        assertEquals(emptySet<String>(), after.deniedOn(DefaultTransport.Cellular, enabled = false))
        assertEquals(setOf("manual"), after.rules.wifiDenied)
        assertEquals(Access.Allowed, settings.evaluate(manual, monday.plusSeconds(7200), utc).rules["app"].access)
    }

    @Test fun scheduleCanExplicitlyAllowAndAFutureBlockKeepsSessionAvailable() {
        val allow = Profile("allow", "Allow", mapOf("app" to RuleChoice.Allow))
        val rules = Rules(setOf("app"), setOf("app"))
        val config = Automation(profiles = listOf(allow), schedules = listOf(window("allow", allow.id)))
        assertEquals(Access.Allowed, config.evaluate(rules, monday, utc).rules["app"].access)
        val upcoming = Automation(schedules = listOf(window("later", start = 14, end = 15)))
        assertTrue(upcoming.evaluate(Rules(), monday, utc).canEnable)
        assertFalse(upcoming.evaluate(Rules(), monday, utc).rules.hasDenials)
        assertEquals(Instant.parse("2026-01-05T14:00:00Z"), upcoming.nextBoundary(monday, utc))
    }

    @Test fun aNewTimerReplacesTheOldOneAndExpiresAtItsOwnBoundary() {
        val first = Automation().setTemporary("app", RuleChoice.Block, monday, Duration.ofHours(1))
        val updated = first.setTemporary("app", RuleChoice.Allow, monday, Duration.ofMinutes(15))
        val manual = Rules(wifiDenied = setOf("app"))
        val expiry = monday.plusSeconds(900)
        assertEquals(expiry, updated.nextBoundary(monday, utc))
        assertEquals(Access.Allowed, updated.evaluate(manual, expiry.minusSeconds(1), utc).rules["app"].access)
        assertEquals(Access.Partial, updated.evaluate(manual, expiry, utc).rules["app"].access)
    }

    @Test fun createRenameEditDuplicateAndDeleteProfileKeepReferencesConsistent() {
        val created = Automation().save(Profile("a", "  Focus  "))
        val changed = created.save(Profile("a", "Renamed", mapOf("app" to RuleChoice.Block)))
        val duplicate = changed.duplicate("a", "b", "Copy")
        assertEquals("Focus", created.profiles.single().name)
        assertEquals(mapOf("app" to RuleChoice.Block), duplicate.profiles.last().rules)
        val active = duplicate.copy(activeProfile = "a").save(window("uses-a", "a"))
        val after = active.deleteProfile("a")
        assertNull(after.activeProfile)
        assertTrue(after.schedules.isEmpty())
        assertEquals(listOf("b"), after.profiles.map { it.id })
    }

    @Test(expected = IllegalArgumentException::class)
    fun profileNamesAreUniqueIgnoringCase() {
        Automation().save(Profile("a", "Focus")).save(Profile("b", " focus "))
    }
}
