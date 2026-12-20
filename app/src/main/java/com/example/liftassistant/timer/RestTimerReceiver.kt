package com.example.liftassistant.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.liftassistant.LiftAssistantApplication

/** Handles the timer's alarm and its notification buttons. */
class RestTimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val timer = (context.applicationContext as LiftAssistantApplication).container.restTimer
        when (intent.action) {
            ACTION_FINISH -> timer.onAlarm()
            ACTION_CANCEL -> timer.cancel()
            ACTION_ADD_30 -> timer.addSeconds(30)
        }
    }

    companion object {
        const val ACTION_FINISH = "com.example.liftassistant.timer.FINISH"
        const val ACTION_CANCEL = "com.example.liftassistant.timer.CANCEL"
        const val ACTION_ADD_30 = "com.example.liftassistant.timer.ADD_30"
    }
}
