package me.alllex.alarmin

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import kotlinx.coroutines.delay
import me.alllex.alarmin.ui.theme.AlarminTheme
import java.time.Duration
import java.time.Instant

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var lastAlarm by remember { mutableStateOf(loadLastAlarm(this)) }
            var lastAlarmJustSet by rememberSaveable { mutableStateOf(false) }
            // When Set alarm was last pressed, in epoch milliseconds, so a not-yet-saved alarm is not taken as gone.
            var lastAlarmSetAtMillis by rememberSaveable { mutableStateOf<Long?>(null) }

            // The last alarm is forgotten once it is clear from the device's alarm clocks that it has been turned off.
            fun checkLastAlarm() {
                val alarm = lastAlarm ?: return
                val next = getSystemService(AlarmManager::class.java).nextAlarmClock
                val status = lastAlarmStatus(
                    alarm = alarm,
                    nextAlarmClock = next?.let { Instant.ofEpochMilli(it.triggerTime) },
                    now = Instant.now(),
                    setAt = lastAlarmSetAtMillis?.let(Instant::ofEpochMilli)
                )
                if (status == LastAlarmStatus.Gone) {
                    clearLastAlarm(this)
                    lastAlarm = null
                }
            }

            // While the app is visible, a change of the soonest alarm clock, e.g. an alarm turned off
            // in the Clock app shown side by side, is picked up right away.
            LifecycleStartEffect(Unit) {
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context, intent: Intent) = checkLastAlarm()
                }
                // The broadcast is a protected system broadcast, which cannot be sent from other apps.
                // Per the Android 14+ guidance, a receiver of system broadcasts is registered as exported.
                registerReceiver(
                    receiver,
                    IntentFilter(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED),
                    RECEIVER_EXPORTED
                )
                checkLastAlarm()
                onStopOrDispose { unregisterReceiver(receiver) }
            }
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { checkLastAlarm() }
            // Once the settle time after Set alarm is over, the alarm is checked again, in case no broadcast arrives.
            LaunchedEffect(lastAlarmSetAtMillis) {
                val setAt = lastAlarmSetAtMillis ?: return@LaunchedEffect
                val settledAt = Instant.ofEpochMilli(setAt).plus(LAST_ALARM_SETTLE_TIME)
                delay(Duration.between(Instant.now(), settledAt).toMillis().coerceAtLeast(0))
                checkLastAlarm()
            }

            // Once the user leaves the app, the ink tint is dropped, so a reopened app shows a muted last-alarm line.
            LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
                if (!isChangingConfigurations) lastAlarmJustSet = false
            }
            AlarminTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AlarmPickerScreen(
                        lastAlarm = lastAlarm,
                        lastAlarmJustSet = lastAlarmJustSet,
                        onAlarmSet = { alarm ->
                            saveLastAlarm(this, alarm)
                            lastAlarm = alarm
                            lastAlarmJustSet = true
                            lastAlarmSetAtMillis = System.currentTimeMillis()
                        },
                        onLastAlarmOpened = { lastAlarmJustSet = false },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
