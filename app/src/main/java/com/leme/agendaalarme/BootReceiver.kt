package com.leme.agendaalarme

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (CalendarSync.isEnabled(context)) {
            CalendarSync.syncAndSchedule(context)
        }
    }
}
