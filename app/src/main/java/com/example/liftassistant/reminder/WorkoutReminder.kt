package com.example.liftassistant.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.liftassistant.MainActivity
import com.example.liftassistant.R
import com.example.liftassistant.data.Workout
import com.example.liftassistant.ui.formatDuration

/**
 * Reminds the user of a workout still in progress once the app has been in the background for
 * [DELAY_MILLIS] (R-WO-15). The app schedules it when it goes to the background with a workout
 * open and cancels it when it comes back. The alarm is inexact, so it needs no special permission.
 */
class WorkoutReminder(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val notifications = NotificationManagerCompat.from(context)

    private fun alarmIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_REMIND,
        Intent(context, WorkoutReminderReceiver::class.java).setAction(WorkoutReminderReceiver.ACTION_REMIND),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun schedule(delayMillis: Long = DELAY_MILLIS) {
        val triggerAt = SystemClock.elapsedRealtime() + delayMillis
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, alarmIntent())
        } else {
            alarmManager.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, alarmIntent())
        }
    }

    /** Cancels a pending reminder and takes down one already shown. */
    fun cancel() {
        alarmManager.cancel(alarmIntent())
        notifications.cancel(NOTIFICATION_ID)
    }

    private fun canNotify(): Boolean =
        notifications.areNotificationsEnabled() && (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            )

    /** "Workout still in progress / Upper A started 2h 5m ago. Tap to finish it." */
    fun show(workout: Workout, now: Long = System.currentTimeMillis()) {
        if (!canNotify()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    CHANNEL,
                    context.getString(R.string.reminder_channel),
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
        val openApp = PendingIntent.getActivity(
            context,
            REQUEST_OPEN,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = context.getString(
            R.string.reminder_text,
            workout.name,
            formatDuration(now - workout.date.time)
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_timer)
            .setContentTitle(context.getString(R.string.reminder_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()
        @Suppress("MissingPermission") // checked by canNotify()
        notifications.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        /** How long the app stays in the background with a workout open before the reminder. */
        const val DELAY_MILLIS = 60 * 60_000L
        private const val CHANNEL = "workout_reminder"
        private const val NOTIFICATION_ID = 1003
        private const val REQUEST_REMIND = 10
        private const val REQUEST_OPEN = 11
    }
}
