package org.netswitch.app.rules

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class RuleChoice {
    Allow, Wifi, Mobile, Block;

    val wifi: Boolean get() = this != Wifi && this != Block
    val mobile: Boolean get() = this != Mobile && this != Block

    fun combineDenials(other: RuleChoice): RuleChoice =
        entries.first { it.wifi == (wifi && other.wifi) && it.mobile == (mobile && other.mobile) }
}

data class Profile(val id: String, val name: String, val rules: Map<String, RuleChoice> = emptyMap())

data class Schedule(
    val id: String,
    val start: LocalTime,
    val end: LocalTime,
    val weekdays: Set<DayOfWeek>,
    val apps: Set<String> = emptySet(),
    val profileId: String? = null,
) {
    init {
        require(start != end && weekdays.isNotEmpty())
        require((profileId != null) xor apps.isNotEmpty())
    }

    private fun window(date: LocalDate, zone: ZoneId): Pair<Instant, Instant>? {
        if (date.dayOfWeek !in weekdays) return null
        val endDate = if (end < start) date.plusDays(1) else date
        val from = date.atTime(start).atZone(zone).toInstant()
        val until = endDate.atTime(end).atZone(zone).toInstant()
        return if (from < until) from to until else null
    }

    fun active(now: Instant, zone: ZoneId): Boolean {
        val today = now.atZone(zone).toLocalDate()
        return listOf(today.minusDays(1), today).any { date ->
            val (from, until) = window(date, zone) ?: return@any false
            now >= from && now < until
        }
    }

    fun nextBoundary(now: Instant, zone: ZoneId): Instant? {
        val today = now.atZone(zone).toLocalDate()
        return (-1L..8L).asSequence().mapNotNull { window(today.plusDays(it), zone) }
            .flatMap { sequenceOf(it.first, it.second) }.filter { it > now }.minOrNull()
    }
}

data class TemporaryRule(val choice: RuleChoice, val expiresAt: Instant)

data class Automation(
    val profiles: List<Profile> = emptyList(),
    val activeProfile: String? = null,
    val schedules: List<Schedule> = emptyList(),
    val temporary: Map<String, TemporaryRule> = emptyMap(),
) {
    fun save(profile: Profile): Automation {
        require(profile.name.isNotBlank())
        require(profiles.none { it.id != profile.id && it.name.equals(profile.name.trim(), ignoreCase = true) })
        return copy(profiles = profiles.upsert(profile.copy(name = profile.name.trim()), Profile::id))
    }

    fun duplicate(id: String, newId: String, name: String): Automation {
        require(profiles.none { it.id == newId })
        return save(profiles.first { it.id == id }.copy(id = newId, name = name))
    }

    fun deleteProfile(id: String) = copy(
        profiles = profiles.filterNot { it.id == id },
        activeProfile = activeProfile?.takeUnless { it == id },
        schedules = schedules.filterNot { it.profileId == id },
    )

    fun save(schedule: Schedule): Automation {
        require(schedule.profileId == null || profiles.any { it.id == schedule.profileId })
        return copy(schedules = schedules.upsert(schedule, Schedule::id))
    }

    fun setTemporary(id: String, choice: RuleChoice, now: Instant, duration: Duration): Automation {
        require(!duration.isNegative && !duration.isZero)
        return copy(temporary = temporary + (id to TemporaryRule(choice, now.plus(duration))))
    }

    fun nextBoundary(now: Instant, zone: ZoneId): Instant? =
        (schedules.mapNotNull { it.nextBoundary(now, zone) } +
            temporary.values.map { it.expiresAt }.filter { it > now }).minOrNull()

    fun evaluate(manual: Rules, now: Instant, zone: ZoneId): Policy {
        val byId = profiles.associateBy { it.id }
        val activeRules = byId[activeProfile]?.rules.orEmpty()
        fun Schedule.rules(): Map<String, RuleChoice> =
            profileId?.let { byId[it]?.rules.orEmpty() } ?: apps.associateWith { RuleChoice.Block }

        val scheduled = mutableMapOf<String, RuleChoice>()
        var futureDenial = false
        for (schedule in schedules) {
            val rules = schedule.rules()
            futureDenial = futureDenial || rules.values.any { it != RuleChoice.Allow }
            if (schedule.active(now, zone)) {
                for ((id, choice) in rules) {
                    scheduled[id] = scheduled[id]?.combineDenials(choice) ?: choice
                }
            }
        }
        val currentTemporary = temporary.filterValues { it.expiresAt > now }.mapValues { it.value.choice }
        val overrides = activeRules + scheduled + currentTemporary
        val effective = Rules(
            wifiDenied = (manual.wifiDenied - overrides.keys) + overrides.filterValues { !it.wifi }.keys,
            mobileDenied = (manual.mobileDenied - overrides.keys) + overrides.filterValues { !it.mobile }.keys,
        )
        return Policy(
            effective,
            manual.hasDenials || futureDenial ||
                activeRules.values.any { it != RuleChoice.Allow } ||
                currentTemporary.values.any { it != RuleChoice.Allow },
        )
    }
}

data class Policy(val rules: Rules, val canEnable: Boolean) {
    fun deniedOn(transport: org.netswitch.app.network.DefaultTransport, enabled: Boolean): Set<String> =
        if (enabled) rules.deniedOn(transport) else emptySet()
}

private fun <T> List<T>.upsert(value: T, key: (T) -> String): List<T> =
    if (any { key(it) == key(value) }) map { if (key(it) == key(value)) value else it } else this + value
