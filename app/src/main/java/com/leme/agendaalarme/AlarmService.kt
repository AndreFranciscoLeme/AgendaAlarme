package com.leme.agendaalarme

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat

class AlarmService : Service() {
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val timeoutHandler = Handler(Looper.getMainLooper())
    private val timeoutRunnable = Runnable { stopAlarmAndSelf() }
    private val volumeHandler = Handler(Looper.getMainLooper())
    private var volumeStep = 0
    private val volumeRampRunnable = object : Runnable {
        override fun run() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                volumeStep++
                val v = (volumeStep / 15f).coerceIn(0.05f, 1.0f)
                try { ringtone?.volume = v } catch (_: Exception) {}
                if (volumeStep < 15) {
                    volumeHandler.postDelayed(this, 1000L)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }
            ACTION_SNOOZE -> {
                val title = intent.getStringExtra("title") ?: "Compromisso"
                val eventStartMs = intent.getLongExtra("eventStartMs", 0L)
                val mins = intent.getIntExtra("minutes", CalendarSync.getSnoozeMinutes(this))
                CalendarSync.scheduleSnooze(this, title, eventStartMs, mins)
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }
        }

        val title = intent?.getStringExtra("title") ?: "Compromisso"
        val eventStartMs = intent?.getLongExtra("eventStartMs", 0L) ?: 0L
        val calendarName = intent?.getStringExtra("calendarName") ?: ""
        val mode = intent?.getStringExtra("mode") ?: "loud"

        acquireWakeLock()
        ensureNotificationChannel()

        val alarmIntent = Intent(this, AlarmActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("title", title)
            putExtra("eventStartMs", eventStartMs)
            putExtra("calendarName", calendarName)
            putExtra("mode", mode)
        }

        val reqCode = (title.hashCode() and 0x7fffffff)
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            reqCode,
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopPendingIntent = PendingIntent.getService(
            this,
            reqCode + 1,
            Intent(this, AlarmService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozePendingIntent = PendingIntent.getService(
            this,
            reqCode + 2,
            Intent(this, AlarmService::class.java).apply {
                action = ACTION_SNOOZE
                putExtra("title", title)
                putExtra("eventStartMs", eventStartMs)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("⏰ $title")
            .setContentText(
                if (eventStartMs > 0L) "Evento: ${CalendarSync.formatTime(eventStartMs)}"
                else "Alarme ativo"
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Parar", stopPendingIntent)
            .addAction(android.R.drawable.ic_popup_reminder, "Soneca 5m", snoozePendingIntent)
            .build()

        startForeground(NOTIFICATION_ID, notification)
        startSoundAndVibration(mode)
        timeoutHandler.removeCallbacks(timeoutRunnable)
        timeoutHandler.postDelayed(timeoutRunnable, AUTO_TIMEOUT_MS)

        try {
            startActivity(alarmIntent)
        } catch (_: Exception) {
        }

        return START_NOT_STICKY
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        @Suppress("DEPRECATION")
        wakeLock = pm.newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                PowerManager.ACQUIRE_CAUSES_WAKEUP or
                PowerManager.ON_AFTER_RELEASE,
            "AgendaAlarme:AlarmServiceWakeLock"
        ).apply {
            acquire(5 * 60_000L)
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Alarmes da Agenda (Prioridade Máxima)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Toca som e vibração de alarme mesmo com a tela bloqueada e no Não Perturbe"
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                setBypassDnd(true)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 600, 400, 600, 400)
                setSound(alarmUri, attrs)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun startSoundAndVibration(mode: String = "loud") {
        val isSoft = mode == "soft"
        if (ringtone?.isPlaying != true) {
            val prefs = getSharedPreferences("agenda_alarme", Context.MODE_PRIVATE)
            val savedUriStr = prefs.getString("alarm_sound_uri", null)
            val uri = if (!savedUriStr.isNullOrBlank()) {
                Uri.parse(savedUriStr)
            } else {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            }
            ringtone = RingtoneManager.getRingtone(this, uri)?.apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    isLooping = !isSoft
                    if (CalendarSync.isGradualVolume(this@AlarmService) && !isSoft) {
                        volume = 0.05f
                        volumeStep = 1
                        volumeHandler.removeCallbacks(volumeRampRunnable)
                        volumeHandler.postDelayed(volumeRampRunnable, 1000L)
                    } else if (isSoft) {
                        volume = 0.45f
                    }
                }
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                play()
            }
        }

        @Suppress("DEPRECATION")
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        val pattern = longArrayOf(0, 600, 400, 600, 400)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(pattern, 0)
        }
    }

    private fun stopAlarmAndSelf() {
        timeoutHandler.removeCallbacks(timeoutRunnable)
        volumeHandler.removeCallbacks(volumeRampRunnable)
        try { ringtone?.stop() } catch (_: Exception) {}
        ringtone = null
        try { vibrator?.cancel() } catch (_: Exception) {}
        vibrator = null
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {}
        wakeLock = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        timeoutHandler.removeCallbacks(timeoutRunnable)
        try { ringtone?.stop() } catch (_: Exception) {}
        try { vibrator?.cancel() } catch (_: Exception) {}
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {}
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "agenda_alarme_v2"
        const val NOTIFICATION_ID = 1002
        const val AUTO_TIMEOUT_MS = 120_000L
        const val ACTION_STOP = "com.leme.agendaalarme.ACTION_STOP"
        const val ACTION_SNOOZE = "com.leme.agendaalarme.ACTION_SNOOZE"

        fun stop(context: Context) {
            val stopIntent = Intent(context, AlarmService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(stopIntent)
        }
    }
}
