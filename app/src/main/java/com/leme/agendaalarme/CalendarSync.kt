package com.leme.agendaalarme

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.CalendarContract
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CalendarInfo(val id: Long, val name: String, val account: String)
data class ScheduledAlarm(
    val requestCode: Int,
    val title: String,
    val triggerAtMs: Long,
    val eventStartMs: Long,
    val calendarName: String = "",
    val mode: String = "loud"
)

object CalendarSync {
    private const val PREFS = "agenda_alarme_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_SELECTED_CALS = "selected_calendars"
    private const val KEY_LAST_CODES = "last_request_codes"
    private const val KEY_EXCLUDE_KEYWORDS = "exclude_keywords"
    private const val KEY_IGNORE_ALL_DAY = "ignore_all_day"
    private const val KEY_LEAD_MINUTES = "lead_minutes"
    private const val KEY_GRADUAL_VOLUME = "gradual_volume"
    private const val KEY_SNOOZE_MINUTES = "snooze_minutes"
    private const val KEY_CAL_MODE_PREFIX = "cal_mode_"
    private const val SYNC_REQUEST_CODE = 900001
    private val DEFAULT_EXCLUDES = setOf("Feriado", "Aniversário", "Folga", "Lembrete")

    fun getExcludeKeywords(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_EXCLUDE_KEYWORDS, DEFAULT_EXCLUDES) ?: DEFAULT_EXCLUDES

    fun setExcludeKeywords(context: Context, keywords: Set<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_EXCLUDE_KEYWORDS, keywords).apply()
    }

    fun isIgnoreAllDay(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_IGNORE_ALL_DAY, true)

    fun setIgnoreAllDay(context: Context, ignore: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_IGNORE_ALL_DAY, ignore).apply()
    }

    fun getLeadTimeMinutes(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_LEAD_MINUTES, 0) // 0 = respeitar alerta da agenda

    fun setLeadTimeMinutes(context: Context, minutes: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_LEAD_MINUTES, minutes.coerceAtLeast(0)).apply()
    }

    fun isGradualVolume(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_GRADUAL_VOLUME, true)

    fun setGradualVolume(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_GRADUAL_VOLUME, enabled).apply()
    }

    fun getSnoozeMinutes(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_SNOOZE_MINUTES, 10)

    fun setSnoozeMinutes(context: Context, minutes: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_SNOOZE_MINUTES, minutes.coerceIn(1, 60)).apply()
    }

    fun getCalendarMode(context: Context, calId: Long): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("$KEY_CAL_MODE_PREFIX$calId", "loud") ?: "loud"

    fun setCalendarMode(context: Context, calId: Long, mode: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("$KEY_CAL_MODE_PREFIX$calId", mode).apply()
    }

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (enabled) {
            syncAndSchedule(context)
        } else {
            cancelAllScheduled(context)
            cancelPeriodicSync(context)
        }
    }

    fun getSelectedCalendarIds(context: Context): Set<Long> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_SELECTED_CALS, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toLongOrNull() }.toSet()
    }

    fun setSelectedCalendarIds(context: Context, ids: Set<Long>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_SELECTED_CALS, ids.map { it.toString() }.toSet()).apply()
    }

    fun listCalendars(context: Context): List<CalendarInfo> {
        val result = mutableListOf<CalendarInfo>()
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME
        )
        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            projection,
            "${CalendarContract.Calendars.VISIBLE} = 1",
            null,
            null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val name = cursor.getString(1) ?: "Agenda"
                val account = cursor.getString(2) ?: ""
                result.add(CalendarInfo(id, name, account))
            }
        }
        return result
    }

    fun syncAndSchedule(context: Context): List<ScheduledAlarm> {
        cancelAllScheduled(context)
        if (!isEnabled(context)) return emptyList()

        val selected = getSelectedCalendarIds(context)
        val ignoreAllDay = isIgnoreAllDay(context)
        val excludes = getExcludeKeywords(context).map { it.lowercase(Locale("pt", "BR")) }.filter { it.isNotBlank() }
        val leadOverride = getLeadTimeMinutes(context)
        val calNames = listCalendars(context).associate { it.id to it.name }
        val now = System.currentTimeMillis()
        val end = now + 7L * 24 * 60 * 60 * 1000 // next 7 days

        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, now)
        ContentUris.appendId(builder, end)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.CALENDAR_ID,
            CalendarContract.Instances.ALL_DAY
        )

        val alarms = mutableListOf<ScheduledAlarm>()
        context.contentResolver.query(builder.build(), projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val eventId = cursor.getLong(0)
                val title = cursor.getString(1) ?: "Compromisso"
                val beginMs = cursor.getLong(2)
                val calId = cursor.getLong(3)
                val allDay = cursor.getInt(4) == 1

                if (selected.isNotEmpty() && calId !in selected) continue
                if (ignoreAllDay && allDay) continue
                val titleLower = title.lowercase(Locale("pt", "BR"))
                if (excludes.any { titleLower.contains(it) }) continue

                val reminders = if (leadOverride > 0) listOf(leadOverride) else getEventReminderMinutes(context, eventId)
                val mode = getCalendarMode(context, calId)
                val calName = calNames[calId] ?: "Agenda"
                for (minutes in reminders) {
                    val triggerAt = beginMs - minutes * 60_000L
                    if (triggerAt > now + 5_000L) {
                        val code = ((eventId xor triggerAt) and 0x7FFFFFFFL).toInt()
                        alarms.add(ScheduledAlarm(code, title, triggerAt, beginMs, calName, mode))
                    }
                }
            }
        }

        val sorted = alarms.distinctBy { it.requestCode }.sortedBy { it.triggerAtMs }
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val savedCodes = mutableSetOf<String>()

        for (alarm in sorted) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                break
            }
            val intent = Intent(context, AlarmReceiver::class.java).apply {
                putExtra("title", alarm.title)
                putExtra("eventStartMs", alarm.eventStartMs)
                putExtra("requestCode", alarm.requestCode)
                putExtra("calendarName", alarm.calendarName)
                putExtra("mode", alarm.mode)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                alarm.requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val showIntent = PendingIntent.getActivity(
                context,
                alarm.requestCode,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.setAlarmClock(AlarmManager.AlarmClockInfo(alarm.triggerAtMs, showIntent), pi)
            savedCodes.add(alarm.requestCode.toString())
        }

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_LAST_CODES, savedCodes).apply()

        schedulePeriodicSync(context)
        return sorted
    }

    private fun getEventReminderMinutes(context: Context, eventId: Long): List<Int> {
        val list = mutableListOf<Int>()
        context.contentResolver.query(
            CalendarContract.Reminders.CONTENT_URI,
            arrayOf(CalendarContract.Reminders.MINUTES),
            "${CalendarContract.Reminders.EVENT_ID} = ?",
            arrayOf(eventId.toString()),
            null
        )?.use { c ->
            while (c.moveToNext()) {
                val mins = c.getInt(0)
                if (mins >= 0) list.add(mins)
            }
        }
        return list
    }

    fun cancelAllScheduled(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val codes = prefs.getStringSet(KEY_LAST_CODES, emptySet()) ?: emptySet()
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (raw in codes) {
            val code = raw.toIntOrNull() ?: continue
            val pi = PendingIntent.getBroadcast(
                context,
                code,
                Intent(context, AlarmReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) am.cancel(pi)
        }
        prefs.edit().remove(KEY_LAST_CODES).apply()
    }

    fun scheduleSnooze(context: Context, title: String, eventStartMs: Long, minutes: Int = getSnoozeMinutes(context)) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        val code = (triggerAt and 0x7FFFFFFFL).toInt()
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("title", title)
            putExtra("eventStartMs", eventStartMs)
            putExtra("requestCode", code)
        }
        val pi = PendingIntent.getBroadcast(
            context, code, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val showIntent = PendingIntent.getActivity(
            context, code, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
            am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), pi)
        }
    }

    private fun schedulePeriodicSync(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, BootReceiver::class.java).apply {
            action = "com.leme.agendaalarme.ACTION_SYNC"
        }
        val pi = PendingIntent.getBroadcast(
            context, SYNC_REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val intervalMs = 60L * 60 * 1000 // every 1 hour
        am.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + intervalMs,
            intervalMs,
            pi
        )
    }

    private fun cancelPeriodicSync(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            context, SYNC_REQUEST_CODE,
            Intent(context, BootReceiver::class.java).apply {
                action = "com.leme.agendaalarme.ACTION_SYNC"
            },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) am.cancel(pi)
    }

    fun formatTime(ms: Long): String =
        SimpleDateFormat("EEE, dd/MM HH:mm", Locale("pt", "BR")).format(Date(ms))
}
