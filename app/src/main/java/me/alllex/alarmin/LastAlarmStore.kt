package me.alllex.alarmin

import android.content.Context
import androidx.core.content.edit
import java.time.Instant

private const val PREFS_NAME = "last_alarm"
private const val KEY_HOUR = "hour"
private const val KEY_MINUTE = "minute"
private const val KEY_TRIGGER_TIME = "trigger_time_millis"

/** The last alarm set with alarmin, kept across app restarts, or null if none has been set yet. */
fun loadLastAlarm(context: Context): SetAlarm? {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    if (!prefs.contains(KEY_TRIGGER_TIME)) return null
    return SetAlarm(
        hour = prefs.getInt(KEY_HOUR, 0),
        minute = prefs.getInt(KEY_MINUTE, 0),
        triggerTime = Instant.ofEpochMilli(prefs.getLong(KEY_TRIGGER_TIME, 0))
    )
}

fun saveLastAlarm(context: Context, alarm: SetAlarm) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
        putInt(KEY_HOUR, alarm.hour)
        putInt(KEY_MINUTE, alarm.minute)
        putLong(KEY_TRIGGER_TIME, alarm.triggerTime.toEpochMilli())
    }
}

/** Forgets the last alarm, e.g. once it has been turned off in the Clock app. */
fun clearLastAlarm(context: Context) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit { clear() }
}
