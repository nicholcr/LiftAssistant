package com.example.liftassistant.timer

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.edit
import com.example.liftassistant.domain.timer.RestTimerMath
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The rest timer: [durationSeconds] is the remembered length, [endAtMillis] is set while running. */
data class RestTimerState(
    val durationSeconds: Int = RestTimerMath.DEFAULT_SECONDS,
    val endAtMillis: Long? = null
) {
    val isRunning: Boolean get() = endAtMillis != null
}

/**
 * The one rest timer for the app (§6.3). It lives outside any screen: the end time is saved and an
 * alarm is set for it, so the alert comes on time with the app in the background, the screen
 * locked, or the process gone (R-TM-2). The chosen duration is saved too (R-TM-1).
 */
class RestTimer(
    context: Context,
    private val now: () -> Long = System::currentTimeMillis
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("rest_timer", Context.MODE_PRIVATE)
    private val notifications = RestTimerNotifications(appContext)
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<RestTimerState> = _state.asStateFlow()

    private fun load(): RestTimerState {
        val duration = prefs.getInt(KEY_DURATION, RestTimerMath.DEFAULT_SECONDS)
        // Keep an end time that has passed: when the alarm starts a fresh process, onAlarm() still
        // has to alert and clear the countdown notification.
        val endAt = prefs.getLong(KEY_END_AT, 0L).takeIf { it > 0L }
        return RestTimerState(RestTimerMath.clamp(duration), endAt)
    }

    private fun save(state: RestTimerState) {
        _state.value = state
        prefs.edit {
            putInt(KEY_DURATION, state.durationSeconds)
            if (state.endAtMillis != null) putLong(KEY_END_AT, state.endAtMillis) else remove(KEY_END_AT)
        }
    }

    fun setDuration(seconds: Int) {
        save(_state.value.copy(durationSeconds = RestTimerMath.clamp(seconds)))
    }

    fun start() {
        val endAt = now() + _state.value.durationSeconds * 1000L
        save(_state.value.copy(endAtMillis = endAt))
        scheduleAlarm(endAt)
        notifications.showRunning(endAt)
    }

    fun cancel() {
        save(_state.value.copy(endAtMillis = null))
        alarmManager.cancel(finishIntent())
        notifications.cancelRunning()
    }

    fun addSeconds(seconds: Int) {
        val endAt = _state.value.endAtMillis ?: return
        val newEnd = endAt + seconds * 1000L
        save(_state.value.copy(endAtMillis = newEnd))
        scheduleAlarm(newEnd)
        notifications.showRunning(newEnd)
    }

    /** Called by the alarm. Ignores a stale alarm if the timer was changed since. */
    fun onAlarm() {
        val endAt = _state.value.endAtMillis ?: return
        if (endAt > now() + 500) {
            scheduleAlarm(endAt)
            return
        }
        save(_state.value.copy(endAtMillis = null))
        alarmManager.cancel(finishIntent())
        notifications.cancelRunning()
        notifications.alertDone()
    }

    /**
     * Called while the app is open, so the alert never waits on a late alarm broadcast. At zero it
     * finishes the timer like the alarm does; a timer that ended long ago without being handled
     * (the app was force-stopped, which removes alarms) is cleared without a stale alert.
     */
    fun checkFinished() {
        val endAt = _state.value.endAtMillis ?: return
        val overdue = now() - endAt
        when {
            overdue < 0 -> Unit
            overdue < STALE_AFTER_MILLIS -> onAlarm()
            else -> {
                save(_state.value.copy(endAtMillis = null))
                alarmManager.cancel(finishIntent())
                notifications.cancelRunning()
            }
        }
    }

    @SuppressLint("MissingPermission") // USE_EXACT_ALARM / SCHEDULE_EXACT_ALARM are declared; checked below.
    private fun scheduleAlarm(endAt: Long) {
        val intent = finishIntent()
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAt, intent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAt, intent)
        }
    }

    private fun finishIntent(): PendingIntent = PendingIntent.getBroadcast(
        appContext,
        REQUEST_FINISH,
        Intent(appContext, RestTimerReceiver::class.java).setAction(RestTimerReceiver.ACTION_FINISH),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private companion object {
        const val KEY_DURATION = "duration_seconds"
        const val KEY_END_AT = "end_at_millis"
        const val REQUEST_FINISH = 1
        const val STALE_AFTER_MILLIS = 60_000L
    }
}
