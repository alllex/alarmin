package me.alllex.alarmin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmTimeTest {

    private val berlin = ZoneId.of("Europe/Berlin")

    @Test
    fun `next mark rounds up to the next five minutes`() {
        assertEquals(LocalTime.of(9, 10), nextMinuteMark(LocalTime.of(9, 8)))
    }

    @Test
    fun `next mark is strictly after an exact mark`() {
        assertEquals(LocalTime.of(9, 10), nextMinuteMark(LocalTime.of(9, 5)))
    }

    @Test
    fun `next mark wraps past midnight`() {
        assertEquals(LocalTime.of(0, 0), nextMinuteMark(LocalTime.of(23, 57)))
    }

    @Test
    fun `time until a later time today`() {
        val now = ZonedDateTime.of(2026, 12, 1, 9, 8, 30, 0, berlin)
        assertEquals(Duration.ofMinutes(2), timeUntilAlarm(now, 9, 10))
    }

    @Test
    fun `time until an earlier time is counted to tomorrow`() {
        val now = ZonedDateTime.of(2026, 12, 1, 23, 0, 0, 0, berlin)
        assertEquals(Duration.ofHours(7).plusMinutes(30), timeUntilAlarm(now, 6, 30))
    }

    @Test
    fun `time until the current minute is a full day`() {
        val now = ZonedDateTime.of(2026, 12, 1, 9, 10, 15, 0, berlin)
        assertEquals(Duration.ofHours(24), timeUntilAlarm(now, 9, 10))
    }

    @Test
    fun `time until counts real time across a daylight-saving change`() {
        // In Berlin on 2026-03-29, clocks move from 02:00 to 03:00.
        val now = ZonedDateTime.of(2026, 3, 29, 1, 30, 0, 0, berlin)
        assertEquals(Duration.ofHours(1), timeUntilAlarm(now, 3, 30))
    }

    @Test
    fun `formats hours and minutes`() {
        assertEquals("7h 25m", formatHoursMinutes(Duration.ofMinutes(7 * 60 + 25)))
        assertEquals("7h", formatHoursMinutes(Duration.ofHours(7)))
        assertEquals("25m", formatHoursMinutes(Duration.ofMinutes(25)))
    }

    @Test
    fun `hour choices cover each half of the day`() {
        assertEquals((0..11).toList(), hourChoices(pm = false))
        assertEquals((12..23).toList(), hourChoices(pm = true))
    }

    @Test
    fun `noon starts the pm half`() {
        assertFalse(isPm(0))
        assertFalse(isPm(11))
        assertTrue(isPm(12))
        assertTrue(isPm(23))
    }

    @Test
    fun `switching the half moves the hour by twelve`() {
        assertEquals(21, hourInHalf(9, pm = true))
        assertEquals(9, hourInHalf(21, pm = false))
        assertEquals(12, hourInHalf(0, pm = true))
        assertEquals(0, hourInHalf(12, pm = false))
    }

    @Test
    fun `switching to the current half keeps the hour`() {
        assertEquals(9, hourInHalf(9, pm = false))
        assertEquals(21, hourInHalf(21, pm = true))
    }

    @Test
    fun `trigger time is later today`() {
        val now = ZonedDateTime.of(2026, 12, 1, 20, 43, 30, 0, berlin)
        assertEquals(ZonedDateTime.of(2026, 12, 1, 21, 0, 0, 0, berlin).toInstant(), alarmTriggerTime(now, 21, 0))
    }

    @Test
    fun `trigger time of an earlier time is tomorrow`() {
        val now = ZonedDateTime.of(2026, 12, 1, 20, 43, 30, 0, berlin)
        assertEquals(ZonedDateTime.of(2026, 12, 2, 8, 45, 0, 0, berlin).toInstant(), alarmTriggerTime(now, 8, 45))
    }

    @Test
    fun `trigger time follows a daylight-saving change`() {
        // In Berlin on 2026-03-29, clocks move from 02:00 to 03:00.
        val now = ZonedDateTime.of(2026, 3, 29, 1, 30, 0, 0, berlin)
        assertEquals(ZonedDateTime.of(2026, 3, 29, 3, 30, 0, 0, berlin).toInstant(), alarmTriggerTime(now, 3, 30))
    }

    @Test
    fun `an alarm is upcoming until its minute starts`() {
        val alarm = SetAlarm(8, 45, Instant.parse("2026-12-02T07:45:00Z"))
        assertTrue(alarm.isUpcoming(Instant.parse("2026-12-01T19:43:00Z")))
        assertTrue(alarm.isUpcoming(Instant.parse("2026-12-02T07:44:59Z")))
        assertFalse(alarm.isUpcoming(Instant.parse("2026-12-02T07:45:00Z")))
        assertFalse(alarm.isUpcoming(Instant.parse("2026-12-02T08:02:00Z")))
    }

    private val remembered = SetAlarm(8, 45, Instant.parse("2026-12-02T07:45:00Z"))
    private val evening = Instant.parse("2026-12-01T19:43:00Z")

    private fun status(next: String?, now: Instant = evening, setAt: Instant? = null) =
        lastAlarmStatus(remembered, next?.let(Instant::parse), now, setAt)

    @Test
    fun `an alarm is gone when no alarm clock is enabled`() {
        assertEquals(LastAlarmStatus.Gone, status(null))
    }

    @Test
    fun `an alarm is active when the soonest alarm clock goes off in its minute`() {
        assertEquals(LastAlarmStatus.Active, status("2026-12-02T07:45:00Z"))
        assertEquals(LastAlarmStatus.Active, status("2026-12-02T07:45:59.999Z"))
    }

    @Test
    fun `an alarm is gone when the soonest alarm clock goes off later`() {
        assertEquals(LastAlarmStatus.Gone, status("2026-12-02T07:46:00Z"))
        assertEquals(LastAlarmStatus.Gone, status("2026-12-03T07:45:00Z"))
    }

    @Test
    fun `an alarm is unknown when the soonest alarm clock goes off earlier`() {
        assertEquals(LastAlarmStatus.Unknown, status("2026-12-02T07:44:59.999Z"))
        assertEquals(LastAlarmStatus.Unknown, status("2026-12-02T07:44:00Z"))
        assertEquals(LastAlarmStatus.Unknown, status("2026-12-01T21:00:00Z"))
    }

    @Test
    fun `a just set alarm is unknown rather than gone until the clock app has had time to save it`() {
        val setAt = Instant.parse("2026-12-01T19:43:20Z")
        assertEquals(LastAlarmStatus.Unknown, status(null, now = setAt, setAt = setAt))
        assertEquals(LastAlarmStatus.Unknown, status("2026-12-02T07:46:00Z", now = setAt.plusSeconds(9), setAt = setAt))
        assertEquals(LastAlarmStatus.Gone, status(null, now = setAt.plus(LAST_ALARM_SETTLE_TIME), setAt = setAt))
    }

    @Test
    fun `a just set alarm is active as soon as the clock app has saved it`() {
        val setAt = Instant.parse("2026-12-01T19:43:20Z")
        assertEquals(LastAlarmStatus.Active, status("2026-12-02T07:45:00Z", now = setAt, setAt = setAt))
    }
}
