package me.alllex.alarmin

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock

/**
 * Asks the system Clock app to set an alarm at [hour]:[minute] without showing its UI.
 * Returns false when no app can handle the request.
 */
fun setAlarmInClockApp(context: Context, hour: Int, minute: Int): Boolean {
    val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
        putExtra(AlarmClock.EXTRA_HOUR, hour)
        putExtra(AlarmClock.EXTRA_MINUTES, minute)
        putExtra(AlarmClock.EXTRA_SKIP_UI, true)
    }
    return startIfResolved(context, intent)
}

/**
 * Opens the Clock app's list of alarms, where the user can check, change or delete alarms
 * (Android has no API for deleting alarms).
 * Returns false when no app can handle the request.
 */
fun showAlarmsInClockApp(context: Context): Boolean =
    startIfResolved(context, Intent(AlarmClock.ACTION_SHOW_ALARMS))

private fun startIfResolved(context: Context, intent: Intent): Boolean {
    if (intent.resolveActivity(context.packageManager) == null) return false
    context.startActivity(intent)
    return true
}
