package com.leme.agendaalarme

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private val REQ_PERMISSIONS = 100
    private lateinit var calContainer: LinearLayout
    private lateinit var alarmsContainer: LinearLayout
    private lateinit var statusDot: View
    private lateinit var statusText: TextView
    private lateinit var toggleSwitch: SwitchCompat
    private lateinit var countBadge: TextView

    private val bgDark = Color.parseColor("#0B1620")
    private val cardBg = Color.parseColor("#132333")
    private val cardStroke = Color.parseColor("#1F3A4D")
    private val accentTeal = Color.parseColor("#2DD4BF")
    private val accentTealDark = Color.parseColor("#0F2928")
    private val textPrimary = Color.parseColor("#F1F5F9")
    private val textSecondary = Color.parseColor("#94A3B8")
    private val statusOff = Color.parseColor("#64748B")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = bgDark
        window.navigationBarColor = bgDark

        val scroll = ScrollView(this).apply {
            setBackgroundColor(bgDark)
            isVerticalScrollBarEnabled = false
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(36))
        }
        scroll.addView(root)

        // Header
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val iconCircle = TextView(this).apply {
            text = "⏰"
            textSize = 22f
            gravity = Gravity.CENTER
            background = roundRect(accentTealDark, 14f, accentTeal, 1)
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)).apply {
                marginEnd = dp(14)
            }
        }
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        titleCol.addView(TextView(this).apply {
            text = "Agenda Alarme"
            textSize = 24f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(textPrimary)
        })
        titleCol.addView(TextView(this).apply {
            text = "Eventos com aviso viram despertador"
            textSize = 13f
            setTextColor(textSecondary)
        })
        titleRow.addView(iconCircle)
        titleRow.addView(titleCol)
        root.addView(titleRow)

        // Status / Toggle Card
        val statusCard = card()
        val toggleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val statusInfo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val dotRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        statusDot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(10), dp(10)).apply {
                marginEnd = dp(8)
            }
        }
        statusText = TextView(this).apply {
            textSize = 16f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(textPrimary)
        }
        dotRow.addView(statusDot)
        dotRow.addView(statusText)
        statusInfo.addView(dotRow)
        statusInfo.addView(TextView(this).apply {
            text = "Monitora os próximos 7 dias"
            textSize = 12f
            setTextColor(textSecondary)
            setPadding(0, dp(4), 0, 0)
        })

        toggleSwitch = SwitchCompat(this).apply {
            isChecked = CalendarSync.isEnabled(this@MainActivity)
            thumbTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(accentTeal, Color.parseColor("#CBD5E1"))
            )
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(Color.parseColor("#115E59"), Color.parseColor("#334155"))
            )
            setOnCheckedChangeListener { _, checked ->
                if (checked && !hasCalendarPermission()) {
                    isChecked = false
                    requestNeededPermissions()
                    return@setOnCheckedChangeListener
                }
                if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
                    if (!am.canScheduleExactAlarms()) {
                        startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                            data = Uri.parse("package:$packageName")
                        })
                    }
                }
                CalendarSync.setEnabled(this@MainActivity, checked)
                updateStatusVisual(checked)
                refreshAlarms()
            }
        }
        toggleRow.addView(statusInfo)
        toggleRow.addView(toggleSwitch)
        statusCard.addView(toggleRow)

        val syncBtn = Button(this).apply {
            text = "Sincronizar agora"
            isAllCaps = false
            textSize = 15f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(Color.parseColor("#042F2E"))
            background = roundRect(accentTeal, 12f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46)
            ).apply { topMargin = dp(16) }
            setOnClickListener {
                if (!hasCalendarPermission()) {
                    requestNeededPermissions()
                    return@setOnClickListener
                }
                loadCalendars()
                val alarms = CalendarSync.syncAndSchedule(this@MainActivity)
                Toast.makeText(
                    this@MainActivity,
                    "${alarms.size} alarme(s) agendado(s)",
                    Toast.LENGTH_SHORT
                ).show()
                renderAlarms(alarms)
            }
        }
        statusCard.addView(syncBtn)
        root.addView(statusCard, cardParams(top = 20))

        // Calendars Section Card
        val calCard = card()
        calCard.addView(TextView(this).apply {
            text = "AGENDAS MONITORADAS"
            textSize = 11f
            letterSpacing = 0.08f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(accentTeal)
        })
        calCard.addView(TextView(this).apply {
            text = "Se nenhuma estiver marcada, todas são monitoradas."
            textSize = 12f
            setTextColor(textSecondary)
            setPadding(0, dp(4), 0, dp(10))
        })
        calContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        calCard.addView(calContainer)
        root.addView(calCard, cardParams(top = 16))

        // Alarms Section Card
        val alarmCard = card()
        val alarmHeaderRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(10))
        }
        alarmHeaderRow.addView(TextView(this).apply {
            text = "PRÓXIMOS ALARMES"
            textSize = 11f
            letterSpacing = 0.08f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(accentTeal)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        countBadge = TextView(this).apply {
            text = "0"
            textSize = 12f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(accentTeal)
            background = roundRect(accentTealDark, 10f, Color.parseColor("#115E59"), 1)
            setPadding(dp(10), dp(2), dp(10), dp(2))
        }
        alarmHeaderRow.addView(countBadge)
        alarmCard.addView(alarmHeaderRow)

        alarmsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        alarmCard.addView(alarmsContainer)
        root.addView(alarmCard, cardParams(top = 16))

        setContentView(scroll)
        updateStatusVisual(CalendarSync.isEnabled(this))

        if (!hasCalendarPermission()) {
            requestNeededPermissions()
        } else {
            loadCalendars()
            refreshAlarms()
        }
    }

    private fun updateStatusVisual(enabled: Boolean) {
        statusDot.background = roundRect(if (enabled) accentTeal else statusOff, 99f)
        statusText.text = if (enabled) "Despertador ativo" else "Despertador pausado"
    }

    private fun hasCalendarPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    private fun requestNeededPermissions() {
        val perms = mutableListOf(Manifest.permission.READ_CALENDAR)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        ActivityCompat.requestPermissions(this, perms.toTypedArray(), REQ_PERMISSIONS)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_PERMISSIONS && hasCalendarPermission()) {
            loadCalendars()
            refreshAlarms()
        }
    }

    private fun loadCalendars() {
        calContainer.removeAllViews()
        val selected = CalendarSync.getSelectedCalendarIds(this).toMutableSet()
        val cals = CalendarSync.listCalendars(this)
        if (cals.isEmpty()) {
            calContainer.addView(TextView(this).apply {
                text = "Nenhuma agenda encontrada no aparelho."
                textSize = 13f
                setTextColor(textSecondary)
            })
            return
        }
        for (cal in cals) {
            val cb = CheckBox(this).apply {
                text = cal.name
                textSize = 14f
                setTextColor(textPrimary)
                buttonTintList = ColorStateList(
                    arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(accentTeal, textSecondary)
                )
                setPadding(dp(6), dp(6), dp(6), dp(6))
                isChecked = cal.id in selected
                setOnCheckedChangeListener { _, checked ->
                    if (checked) selected.add(cal.id) else selected.remove(cal.id)
                    CalendarSync.setSelectedCalendarIds(this@MainActivity, selected)
                    refreshAlarms()
                }
            }
            calContainer.addView(cb)
        }
    }

    private fun refreshAlarms() {
        if (!hasCalendarPermission()) return
        val alarms = CalendarSync.syncAndSchedule(this)
        renderAlarms(alarms)
    }

    private fun renderAlarms(alarms: List<ScheduledAlarm>) {
        alarmsContainer.removeAllViews()
        if (!CalendarSync.isEnabled(this)) {
            countBadge.text = "0"
            alarmsContainer.addView(emptyMessage("Ative o despertador acima para monitorar sua agenda."))
            return
        }
        countBadge.text = alarms.size.toString()
        if (alarms.isEmpty()) {
            alarmsContainer.addView(emptyMessage("Nenhum evento com notificação nos próximos 7 dias."))
            return
        }
        for (alarm in alarms) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = roundRect(Color.parseColor("#0F1D2B"), 12f, Color.parseColor("#1E3345"), 1)
                setPadding(dp(12), dp(12), dp(12), dp(12))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
            }
            val badge = TextView(this).apply {
                text = CalendarSync.formatTime(alarm.triggerAtMs)
                textSize = 11f
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                setTextColor(accentTeal)
                background = roundRect(accentTealDark, 8f)
                setPadding(dp(8), dp(4), dp(8), dp(4))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(10) }
            }
            val title = TextView(this).apply {
                text = alarm.title
                textSize = 14f
                setTextColor(textPrimary)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            row.addView(badge)
            row.addView(title)
            alarmsContainer.addView(row)
        }
    }

    private fun emptyMessage(msg: String) = TextView(this).apply {
        text = msg
        textSize = 13f
        setTextColor(textSecondary)
        setPadding(0, dp(4), 0, dp(4))
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = roundRect(cardBg, 18f, cardStroke, 1)
        setPadding(dp(18), dp(18), dp(18), dp(18))
    }

    private fun cardParams(top: Int) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(top) }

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
