package com.example.liftassistant.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.liftassistant.LiftAssistantApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Shows the reminder if a workout is still in progress and reminders are on. */
class WorkoutReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMIND) return
        val container = (context.applicationContext as LiftAssistantApplication).container
        if (!container.settings.settings.value.remindOpenWorkout) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                container.workoutRepository.findInProgressWorkout()?.let { container.workoutReminder.show(it) }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMIND = "com.example.liftassistant.reminder.REMIND"
    }
}
