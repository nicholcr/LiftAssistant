package com.example.liftassistant.timer

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.liftassistant.MainActivity
import com.example.liftassistant.R

/**
 * The timer's notifications (R-TM-2): a silent ongoing one with a live countdown and Cancel /
 * +30 s buttons, and an alerting one at zero. Without notification permission the alert falls back
 * to vibrating and playing the sound directly.
 */
class RestTimerNotifications(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val system = context.getSystemService(NotificationManager::class.java)
        system.createNotificationChannel(
            // Default importance without sound, so the countdown sits with other notifications
            // (not collapsed under "Silent") and its buttons show.
            NotificationChannel(CHANNEL_RUNNING, context.getString(R.string.timer_channel_running), NotificationManager.IMPORTANCE_DEFAULT).apply {
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
        )
        system.createNotificationChannel(
            NotificationChannel(CHANNEL_DONE, context.getString(R.string.timer_channel_done), NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
                vibrationPattern = DONE_PATTERN
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
        )
    }

    private fun canNotify(): Boolean =
        manager.areNotificationsEnabled() && (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            )

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun action(action: String, requestCode: Int): PendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        Intent(context, RestTimerReceiver::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun showRunning(endAtMillis: Long) {
        manager.cancel(ID_DONE)
        if (!canNotify()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_RUNNING)
            .setSmallIcon(R.drawable.ic_timer)
            .setContentTitle(context.getString(R.string.timer_running_title))
            .setWhen(endAtMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setContentIntent(openApp())
            .addAction(0, context.getString(R.string.cancel), action(RestTimerReceiver.ACTION_CANCEL, 2))
            .addAction(0, context.getString(R.string.timer_add_30), action(RestTimerReceiver.ACTION_ADD_30, 3))
            .build()
        @Suppress("MissingPermission") // checked by canNotify()
        manager.notify(ID_RUNNING, notification)
    }

    fun cancelRunning() = manager.cancel(ID_RUNNING)

    fun alertDone() {
        if (canNotify()) {
            val notification = NotificationCompat.Builder(context, CHANNEL_DONE)
                .setSmallIcon(R.drawable.ic_timer)
                .setContentTitle(context.getString(R.string.timer_done_title))
                .setContentText(context.getString(R.string.timer_done_text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVibrate(DONE_PATTERN)
                .setDefaults(NotificationCompat.DEFAULT_SOUND)
                .setAutoCancel(true)
                .setTimeoutAfter(DONE_TIMEOUT_MILLIS)
                .setContentIntent(openApp())
                .build()
            @Suppress("MissingPermission") // checked by canNotify()
            manager.notify(ID_DONE, notification)
        } else {
            vibrate()
            playSound()
        }
    }

    private fun vibrate() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(DONE_PATTERN, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(DONE_PATTERN, -1)
        }
    }

    private fun playSound() {
        runCatching {
            RingtoneManager.getRingtone(context, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))?.play()
        }
    }

    private companion object {
        const val CHANNEL_RUNNING = "rest_timer_countdown"
        const val CHANNEL_DONE = "rest_timer_done"
        const val ID_RUNNING = 1001
        const val ID_DONE = 1002
        const val DONE_TIMEOUT_MILLIS = 60_000L
        val DONE_PATTERN = longArrayOf(0, 300, 100, 300, 100, 300)
    }
}
