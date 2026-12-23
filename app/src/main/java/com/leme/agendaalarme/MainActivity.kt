package com.leme.agendaalarme

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private val REQ_PERMISSIONS = 100
    private lateinit var calContainer: LinearLayout
    private lateinit var alarmsView: TextView
    private lateinit var toggleSwitch: Switch

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0D1B2A"))
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 48, 40, 48)
        }
        scroll.addView(root)

        val header = TextView(this).apply {
            text = "Agenda Alarme"
            textSize = 26f
            setTextColor(Color.WHITE)
        }

        val subtitle = TextView(this).apply {
            text = "Transforma eventos com notificação em despertador real."
            textSize = 14f
            setTextColor(Color.parseColor("#90A4AE"))
            setPadding(0, 8, 0, 28)
        }

        toggleSwitch = Switch(this).apply {
            text = "Ativar despertador automático"
            textSize = 18f
            setTextColor(Color.WHITE)
            isChecked = CalendarSync.isEnabled(this@MainActivity)
            setPadding(0, 12, 0, 24)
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
                refreshAlarms()
            }
        }

        val syncBtn = Button(this).apply {
            text = "Sincronizar agora"
            setTextColor(Color.parseColor("#0D1B2A"))
            setBackgroundColor(Color.parseColor("#4ECDC4"))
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

        val calTitle = TextView(this).apply {
            text = "Agendas monitoradas (nenhuma = todas)"
            textSize = 16f
            setTextColor(Color.parseColor("#4ECDC4"))
            setPadding(0, 32, 0, 8)
        }
        calContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val alarmTitle = TextView(this).apply {
            text = "Próximos alarmes (7 dias)"
            textSize = 16f
            setTextColor(Color.parseColor("#4ECDC4"))
            setPadding(0, 32, 0, 8)
        }
        alarmsView = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.WHITE)
            setLineSpacing(8f, 1f)
        }

        root.addView(header)
        root.addView(subtitle)
        root.addView(toggleSwitch)
        root.addView(syncBtn)
        root.addView(calTitle)
        root.addView(calContainer)
        root.addView(alarmTitle)
        root.addView(alarmsView)

        setContentView(scroll)

        if (!hasCalendarPermission()) {
            requestNeededPermissions()
        } else {
            loadCalendars()
            refreshAlarms()
        }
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
                setTextColor(Color.parseColor("#B0BEC5"))
            })
            return
        }
        for (cal in cals) {
            val cb = CheckBox(this).apply {
                text = "${cal.name} (${cal.account})"
                setTextColor(Color.WHITE)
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
        alarmsView.text = if (!CalendarSync.isEnabled(this)) {
            "Desativado."
        } else if (alarms.isEmpty()) {
            "Nenhum evento com notificação nos próximos 7 dias."
        } else {
            alarms.joinToString("\n") { "• ${CalendarSync.formatTime(it.triggerAtMs)} — ${it.title}" }
        }
    }
}
