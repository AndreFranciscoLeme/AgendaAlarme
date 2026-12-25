package com.leme.agendaalarme

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "Compromisso"
        val eventStartMs = intent.getLongExtra("eventStartMs", 0L)
        val calendarName = intent.getStringExtra("calendarName") ?: ""
        val mode = intent.getStringExtra("mode") ?: "loud"

        val serviceIntent = Intent(context, AlarmService::class.java).apply {
            putExtra("title", title)
            putExtra("eventStartMs", eventStartMs)
            putExtra("calendarName", calendarName)
            putExtra("mode", mode)
        }
        ContextCompat.startForegroundService(context, serviceIntent)

        // Tenta abrir AlarmActivity direto do BroadcastReceiver do alarme exato
        try {
            val alarmIntent = Intent(context, AlarmActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                putExtra("title", title)
                putExtra("eventStartMs", eventStartMs)
                putExtra("calendarName", calendarName)
                putExtra("mode", mode)
            }
            context.startActivity(alarmIntent)
        } catch (_: Exception) {
        }
    }
}
