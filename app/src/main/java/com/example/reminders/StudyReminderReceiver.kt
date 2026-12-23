package com.example.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class StudyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val message = intent?.getStringExtra(StudyReminderScheduler.EXTRA_MESSAGE)
            ?: "Stay focused on your Lakshya target today!"
        StudyReminderScheduler.showNotificationNow(context, message)
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            StudyReminderScheduler.rescheduleFromPrefs(context)
        }
    }
}
