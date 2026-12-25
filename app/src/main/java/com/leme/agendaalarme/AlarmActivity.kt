package com.leme.agendaalarme

import android.app.KeyguardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AlarmActivity : AppCompatActivity() {
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val bgDark = Color.parseColor("#110F0C")
        val amber = Color.parseColor("#D99B26")
        val amberSoft = Color.parseColor("#2A2112")
        val stopRed = Color.parseColor("#D94B38")

        window.statusBarColor = bgDark
        window.navigationBarColor = bgDark

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            km.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val title = intent.getStringExtra("title") ?: "Compromisso"
        val eventStartMs = intent.getLongExtra("eventStartMs", 0L)
        val calendarName = intent.getStringExtra("calendarName") ?: ""
        val defaultSnooze = CalendarSync.getSnoozeMinutes(this)
        val nowStr = SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date())

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#241C0F"), bgDark, Color.parseColor("#0B0A08"))
            )
            setPadding(dp(24), dp(40), dp(24), dp(36))
        }

        val eventHeader = TextView(this).apply {
            text = "📅 ${title.uppercase(Locale("pt", "BR"))}"
            textSize = 13f
            letterSpacing = 0.08f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(amber)
            gravity = Gravity.CENTER
        }

        val subHeader = TextView(this).apply {
            val parts = mutableListOf<String>()
            if (calendarName.isNotBlank()) parts.add("Agenda: $calendarName")
            if (eventStartMs > 0L) parts.add("Evento: ${CalendarSync.formatTime(eventStartMs)}")
            text = parts.joinToString(" • ").ifBlank { "Começa agora" }
            textSize = 14f
            setTextColor(Color.parseColor("#CBD5E1"))
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(32))
        }

        val iconView = TextView(this).apply {
            text = "⏰"
            textSize = 44f
            gravity = Gravity.CENTER
        }

        val clockView = TextView(this).apply {
            text = nowStr
            textSize = 76f
            typeface = Typeface.create("sans-serif-light", Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(28))
        }

        val silentBadge = TextView(this).apply {
            text = "🔇 Ignorando Modo Silencioso"
            textSize = 12.5f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(amber)
            background = roundRect(amberSoft, 99f, amber, 1)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(24) }
        }

        val holdHandler = android.os.Handler(android.os.Looper.getMainLooper())
        var holdDismissed = false
        val holdRunnable = Runnable {
            holdDismissed = true
            stopAlarm()
            finish()
        }

        val stopBtn = Button(this).apply {
            text = "SEGURE PARA DISPENSAR"
            isAllCaps = false
            textSize = 18f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = roundRect(stopRed, 16f)
            setOnTouchListener { v, event ->
                when (event.action) {
                    android.view.MotionEvent.ACTION_DOWN -> {
                        holdDismissed = false
                        text = "Segure para desligar…"
                        background = roundRect(Color.parseColor("#B93827"), 16f)
                        holdHandler.postDelayed(holdRunnable, 1500L)
                        true
                    }
                    android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                        if (!holdDismissed) {
                            holdHandler.removeCallbacks(holdRunnable)
                            text = "SEGURE PARA DISPENSAR"
                            background = roundRect(stopRed, 16f)
                        }
                        v.performClick()
                        true
                    }
                    else -> false
                }
            }
        }

        val snoozeBtn = Button(this).apply {
            text = "SONECA (+$defaultSnooze MIN)"
            isAllCaps = false
            textSize = 17f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(Color.parseColor("#110F0C"))
            background = roundRect(amber, 16f)
            setOnClickListener {
                stopAlarm()
                CalendarSync.scheduleSnooze(this@AlarmActivity, title, eventStartMs, defaultSnooze)
                finish()
            }
        }

        val quickRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(14) }
        }
        listOf(5, 10, 15).forEach { mins ->
            quickRow.addView(Button(this).apply {
                text = "+$mins min"
                isAllCaps = false
                textSize = 13f
                setTextColor(amber)
                background = roundRect(amberSoft, 12f, amber, 1)
                layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                    marginStart = dp(4)
                    marginEnd = dp(4)
                }
                setOnClickListener {
                    stopAlarm()
                    CalendarSync.scheduleSnooze(this@AlarmActivity, title, eventStartMs, mins)
                    finish()
                }
            })
        }

        val btnParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(62)
        ).apply { topMargin = dp(12) }

        root.addView(eventHeader)
        root.addView(subHeader)
        root.addView(iconView)
        root.addView(clockView)
        root.addView(silentBadge)
        root.addView(stopBtn, btnParams)
        root.addView(snoozeBtn, btnParams)
        root.addView(quickRow)
        setContentView(root)

        startAlarm()
    }

    private fun startAlarm() {
        // Som e vibração agora rodam direto no AlarmService (funciona mesmo se a tela não abrir)
    }

    private fun stopAlarm() {
        try { AlarmService.stop(this) } catch (_: Exception) {}
        ringtone?.stop()
        vibrator?.cancel()
    }

    override fun onDestroy() {
        stopAlarm()
        super.onDestroy()
    }

    private fun roundRect(fill: Int, radiusDp: Float, strokeColor: Int? = null, strokeDp: Int = 0) =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp.toInt()).toFloat()
            setColor(fill)
            if (strokeColor != null && strokeDp > 0) {
                setStroke(dp(strokeDp), strokeColor)
            }
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
