package me.alllex.alarmin

import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

const val MINUTE_STEP = 5

val MINUTE_CHOICES: List<Int> = (0 until 60 step MINUTE_STEP).toList()

/** The hours of one half of the day: 00–11 for AM, 12–23 for PM. */
fun hourChoices(pm: Boolean): List<Int> = if (pm) (12..23).toList() else (0..11).toList()

/** Whether [hour] (0–23) falls in the PM half of the day. */
fun isPm(hour: Int): Boolean = hour >= 12

/** The hour at the same place as [hour] within the chosen half of the day, e.g. 09 and 21. */
fun hourInHalf(hour: Int, pm: Boolean): Int = hour % 12 + if (pm) 12 else 0

/** The first [MINUTE_STEP]-minute mark strictly after [now]. */
fun nextMinuteMark(now: LocalTime): LocalTime {
    val minutesSinceMidnight = now.hour * 60 + now.minute
    val next = (minutesSinceMidnight / MINUTE_STEP + 1) * MINUTE_STEP
    return LocalTime.of(next / 60 % 24, next % 60)
}

/**
 * How long until an alarm at [hour]:[minute] goes off, counted in whole minutes.
 * A time that is not after the current minute is taken as tomorrow, as the Clock app does.
 * The result is real elapsed time, so it stays correct across daylight-saving changes in the zone of [now].
 */
fun timeUntilAlarm(now: ZonedDateTime, hour: Int, minute: Int): Duration {
    val start = now.truncatedTo(ChronoUnit.MINUTES)
    var target = start.with(LocalTime.of(hour, minute))
    if (!target.isAfter(start)) target = target.plusDays(1)
    return Duration.between(start, target)
}

/** The instant at which an alarm at [hour]:[minute], set at [now], goes off. */
fun alarmTriggerTime(now: ZonedDateTime, hour: Int, minute: Int): Instant =
    now.truncatedTo(ChronoUnit.MINUTES).plus(timeUntilAlarm(now, hour, minute)).toInstant()

/** An alarm set with alarmin: the wall-clock time handed to the Clock app and the instant it goes off. */
data class SetAlarm(val hour: Int, val minute: Int, val triggerTime: Instant)

/** Whether the alarm is still ahead of [now]. From its own minute on, it counts as passed. */
fun SetAlarm.isUpcoming(now: Instant): Boolean = now.isBefore(triggerTime)

/** Whether a remembered [SetAlarm] is still on, as far as can be told from the alarm clocks of the device. */
enum class LastAlarmStatus {
    /** The soonest enabled alarm clock goes off in the same minute, so the alarm is most likely still on. */
    Active,

    /** With an earlier alarm clock ahead of it, or right after Set alarm, its state cannot be told. */
    Unknown,

    /** No enabled alarm clock goes off in the alarm's minute, so it has been turned off or deleted. */
    Gone,
}

/**
 * How long after Set alarm a missing alarm is not yet taken as gone:
 * a new alarm is saved by the Clock app asynchronously, so for a moment it is not among the device's alarm clocks.
 */
val LAST_ALARM_SETTLE_TIME: Duration = Duration.ofSeconds(10)

/**
 * The status of [alarm], judged by [nextAlarmClock], the trigger time of the soonest enabled alarm clock
 * across all apps (`AlarmManager.getNextAlarmClock()`), or null if there is none.
 *
 * Android has no API to read the Clock app's alarms, so only the soonest one is known.
 * A soonest alarm in the same minute counts as the remembered one.
 * A later one, or none at all, means the remembered alarm cannot be on.
 * With an earlier one, its state is unknown.
 *
 * Within [LAST_ALARM_SETTLE_TIME] after [setAt], when the alarm was set, a missing alarm counts as unknown.
 */
fun lastAlarmStatus(alarm: SetAlarm, nextAlarmClock: Instant?, now: Instant, setAt: Instant? = null): LastAlarmStatus {
    val remembered = alarm.triggerTime.truncatedTo(ChronoUnit.MINUTES)
    val next = nextAlarmClock?.truncatedTo(ChronoUnit.MINUTES)
    return when {
        next == remembered -> LastAlarmStatus.Active
        next != null && next.isBefore(remembered) -> LastAlarmStatus.Unknown
        setAt != null && now.isBefore(setAt.plus(LAST_ALARM_SETTLE_TIME)) -> LastAlarmStatus.Unknown
        else -> LastAlarmStatus.Gone
    }
}

/** Formats a duration like `7h 25m`, `7h` or `25m`. */
fun formatHoursMinutes(duration: Duration): String {
    val hours = duration.toHours()
    val minutes = duration.toMinutesPart()
    return when {
        hours == 0L -> "${minutes}m"
        minutes == 0 -> "${hours}h"
        else -> "${hours}h ${minutes}m"
    }
}

fun Int.twoDigits(): String = toString().padStart(2, '0')
