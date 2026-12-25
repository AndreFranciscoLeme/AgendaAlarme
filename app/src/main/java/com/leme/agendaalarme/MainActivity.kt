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
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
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
    private val REQ_RINGTONE = 200
    private lateinit var batteryStatusBadge: TextView
    private lateinit var exactAlarmStatusBadge: TextView
    private lateinit var healthBanner: TextView
    private lateinit var setupBody: LinearLayout
    private var checklistExpandedManual = false
    private lateinit var scroll: ScrollView
    private lateinit var statusCard: LinearLayout
    private lateinit var calCard: LinearLayout
    private lateinit var alarmCard: LinearLayout
    private lateinit var calContainer: LinearLayout
    private lateinit var alarmsContainer: LinearLayout
    private lateinit var statusIcon: TextView
    private lateinit var statusText: TextView
    private lateinit var toggleSwitch: SwitchCompat
    private lateinit var countBadge: TextView

    private val navItems = mutableListOf<Pair<TextView, TextView>>()

    private var isLightMode = false
    private var bgDark = Color.parseColor("#0B1114")
    private var navBg = Color.parseColor("#0B1114")
    private var cardBg = Color.parseColor("#151E22")
    private var cardStroke = Color.parseColor("#243238")
    private var rowBg = Color.parseColor("#111A1E")
    private var rowStroke = Color.parseColor("#243238")
    private var dividerColor = Color.parseColor("#202D33")
    private var accentTeal = Color.parseColor("#17D3B5")
    private var accentTealSoft = Color.parseColor("#2DD4BF")
    private var accentTealDark = Color.parseColor("#0F2A2A")
    private var textPrimary = Color.parseColor("#F1F5F9")
    private var textSecondary = Color.parseColor("#8FA3B0")
    private var statusOff = Color.parseColor("#64748B")

    private fun applyThemePalette() {
        isLightMode = getSharedPreferences("agenda_alarme", Context.MODE_PRIVATE)
            .getBoolean("light_mode", true)
        if (isLightMode) {
            bgDark = Color.parseColor("#F3F4F7")
            navBg = Color.parseColor("#F3F4F7")
            cardBg = Color.parseColor("#FFFFFF")
            cardStroke = Color.parseColor("#E6E8EE")
            rowBg = Color.parseColor("#F7F8FA")
            rowStroke = Color.parseColor("#E6E8EE")
            dividerColor = Color.parseColor("#ECEDF2")
            accentTeal = Color.parseColor("#D4A037")
            accentTealSoft = Color.parseColor("#B8860B")
            accentTealDark = Color.parseColor("#FEF3C7")
            textPrimary = Color.parseColor("#0F172A")
            textSecondary = Color.parseColor("#64748B")
            statusOff = Color.parseColor("#94A3B8")
        } else {
            bgDark = Color.parseColor("#0B1114")
            navBg = Color.parseColor("#0B1114")
            cardBg = Color.parseColor("#151E22")
            cardStroke = Color.parseColor("#243238")
            rowBg = Color.parseColor("#111A1E")
            rowStroke = Color.parseColor("#243238")
            dividerColor = Color.parseColor("#202D33")
            accentTeal = Color.parseColor("#17D3B5")
            accentTealSoft = Color.parseColor("#2DD4BF")
            accentTealDark = Color.parseColor("#0F2A2A")
            textPrimary = Color.parseColor("#F1F5F9")
            textSecondary = Color.parseColor("#8FA3B0")
            statusOff = Color.parseColor("#64748B")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyThemePalette()

        window.statusBarColor = bgDark
        window.navigationBarColor = navBg
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = if (isLightMode) {
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            } else {
                0
            }
        }

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgDark)
        }

        scroll = ScrollView(this).apply {
            setBackgroundColor(bgDark)
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(24), dp(18), dp(24))
        }
        scroll.addView(root)

        // Header
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val iconFrame = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                if (isLightMode) {
                    intArrayOf(Color.parseColor("#E5B84B"), Color.parseColor("#C79324"))
                } else {
                    intArrayOf(Color.parseColor("#1C5B5A"), Color.parseColor("#0D2426"))
                }
            ).apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(14).toFloat()
            }
            if (isLightMode) elevation = dp(3).toFloat()
            setPadding(dp(11), dp(11), dp(11), dp(11))
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)).apply {
                marginEnd = dp(12)
            }
        }
        val iconImg = ImageView(this).apply {
            setImageResource(R.drawable.ic_alarm)
            setColorFilter(Color.WHITE)
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        iconFrame.addView(iconImg)

        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleCol.addView(TextView(this).apply {
            text = "Agenda Alarme"
            textSize = 22f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(textPrimary)
        })
        titleCol.addView(TextView(this).apply {
            text = "Despertador inteligente"
            textSize = 13f
            setTextColor(textSecondary)
        })
        val themeBtn = ImageView(this).apply {
            setImageResource(if (isLightMode) R.drawable.ic_moon else R.drawable.ic_sun)
            setColorFilter(if (isLightMode) Color.parseColor("#334155") else Color.parseColor("#E2E8F0"))
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = roundRect(cardBg, 12f, cardStroke, 1)
            if (isLightMode) elevation = dp(2).toFloat()
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
            setOnClickListener {
                getSharedPreferences("agenda_alarme", Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean("light_mode", !isLightMode)
                    .apply()
                recreate()
            }
        }
        val updateBtn = ImageView(this).apply {
            setImageResource(R.drawable.ic_refresh)
            setColorFilter(if (isLightMode) Color.parseColor("#334155") else Color.parseColor("#E2E8F0"))
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = roundRect(cardBg, 12f, cardStroke, 1)
            if (isLightMode) elevation = dp(2).toFloat()
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(40)).apply {
                marginEnd = dp(8)
            }
            setOnClickListener { checkForUpdates() }
        }
        titleRow.addView(iconFrame)
        titleRow.addView(titleCol)
        titleRow.addView(updateBtn)
        titleRow.addView(themeBtn)
        root.addView(titleRow)

        // Banner "Saúde do Alarme" + container expansível logo abaixo dele
        healthBanner = TextView(this).apply {
            textSize = 12f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(14) }
            setOnClickListener {
                checklistExpandedManual = !checklistExpandedManual
                updateChecklistBadges()
            }
        }
        root.addView(healthBanner)
        setupBody = card()
        root.addView(setupBody, cardParams(top = 8))

        // Status / Toggle Card
        statusCard = card()
        val toggleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val statusInfo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val statusLine = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        statusIcon = TextView(this).apply {
            text = "⏰"
            textSize = 15f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(8) }
        }
        statusText = TextView(this).apply {
            textSize = 17f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(textPrimary)
        }
        statusLine.addView(statusIcon)
        statusLine.addView(statusText)
        statusInfo.addView(statusLine)
        statusInfo.addView(TextView(this).apply {
            text = "Monitora os próximos 7 dias"
            textSize = 12.5f
            setTextColor(textSecondary)
            setPadding(0, dp(3), 0, 0)
        })

        toggleSwitch = SwitchCompat(this).apply {
            isChecked = CalendarSync.isEnabled(this@MainActivity)
            thumbTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(Color.WHITE, Color.WHITE)
            )
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(accentTeal, Color.parseColor("#334855"))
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

        val syncBtn = TextView(this).apply {
            text = "↻  Sincronizar agora"
            textSize = 15.5f
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(if (isLightMode) Color.parseColor("#1E1A12") else Color.parseColor("#042523"))
            background = if (isLightMode) {
                GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(Color.parseColor("#E5B84B"), Color.parseColor("#C79324"))
                ).apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(12).toFloat()
                }
            } else {
                roundRect(accentTeal, 12f)
            }
            if (isLightMode) elevation = dp(3).toFloat()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48)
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
        calCard = card()
        calCard.addView(TextView(this).apply {
            text = "Agendas Monitoradas"
            textSize = 17f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(textPrimary)
            setPadding(0, 0, 0, dp(4))
        })
        calCard.addView(TextView(this).apply {
            text = "Se nenhuma estiver ativa, todas são monitoradas."
            textSize = 12f
            setTextColor(textSecondary)
            setPadding(0, 0, 0, dp(8))
        })
        calContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        calCard.addView(calContainer)
        root.addView(calCard, cardParams(top = 16))

        // Alarms Section Card
        alarmCard = card()
        val alarmHeaderRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(12))
        }
        alarmHeaderRow.addView(TextView(this).apply {
            text = "PRÓXIMOS ALARMES"
            textSize = 11.5f
            letterSpacing = 0.08f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(accentTealSoft)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        countBadge = TextView(this).apply {
            text = "0"
            textSize = 12f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(accentTealSoft)
            background = roundRect(accentTealDark, 99f, Color.parseColor("#185050"), 1)
            setPadding(dp(12), dp(3), dp(12), dp(3))
        }
        alarmHeaderRow.addView(countBadge)
        alarmCard.addView(alarmHeaderRow)

        alarmsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        alarmCard.addView(alarmsContainer)
        root.addView(alarmCard, cardParams(top = 16))

        // Regras e Filtros (v2.0)
        root.addView(buildRulesCard(), cardParams(top = 16))

        // Checklist de configuração com 1 toque (qualquer Android / Xiaomi) — fica dentro do banner no topo
        val setupCard = setupBody
        setupCard.addView(TextView(this).apply {
            text = "LIBERAR PARA TOCAR BLOQUEADO"
            textSize = 11.5f
            letterSpacing = 0.08f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(accentTealSoft)
        })
        setupCard.addView(TextView(this).apply {
            text = "Toque em cada item para garantir que o alarme desperte mesmo com a tela apagada."
            textSize = 12f
            setTextColor(textSecondary)
            setPadding(0, dp(4), 0, dp(10))
        })
        val batteryRow = setupRow("🔋", "Bateria sem restrições") {
            try {
                startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:$packageName")
                })
            } catch (_: Exception) {
                openAppSettings()
            }
        }
        batteryStatusBadge = batteryRow.getChildAt(2) as TextView
        setupCard.addView(batteryRow)
        val exactRow = setupRow("⏰", "Alarmes e lembretes exatos") {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                try {
                    startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:$packageName")
                    })
                } catch (_: Exception) {
                    openAppSettings()
                }
            } else {
                Toast.makeText(this, "Já liberado nesta versão do Android.", Toast.LENGTH_SHORT).show()
            }
        }
        exactAlarmStatusBadge = exactRow.getChildAt(2) as TextView
        setupCard.addView(exactRow)
        setupCard.addView(setupRow("🚀", "Início automático (segundo plano)") {
            openXiaomiAutoStart()
        })
        setupCard.addView(setupRow("🔒", "Tela de bloqueio + Pop-up (Outras permissões)") {
            openXiaomiOtherPermissions()
        })
        setupCard.addView(setupRow("🎵", "Som do alarme") {
            pickAlarmSound()
        })
        setupCard.addView(setupRow("🔔", "Testar alarme em 60 segundos") {
            scheduleQuickTestAlarm()
        })
        updateChecklistBadges()

        val appVersion = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.13"
        } catch (_: Exception) {
            "1.13"
        }
        root.addView(TextView(this).apply {
            text = "Agenda Alarme • v$appVersion"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(textSecondary)
            setPadding(0, dp(20), 0, dp(8))
        })

        outer.addView(scroll)

        setContentView(outer)
        updateStatusVisual(CalendarSync.isEnabled(this))

        if (!hasCalendarPermission()) {
            requestNeededPermissions()
        } else {
            loadCalendars()
            refreshAlarms()
        }
    }

    private fun navItem(icon: String, label: String, index: Int, onClick: () -> Unit): LinearLayout {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { onClick() }
        }
        val ico = TextView(this).apply {
            text = icon
            textSize = 19f
            gravity = Gravity.CENTER
        }
        val txt = TextView(this).apply {
            text = label
            textSize = 11f
            gravity = Gravity.CENTER
            setPadding(0, dp(2), 0, 0)
        }
        item.addView(ico)
        item.addView(txt)
        navItems.add(ico to txt)
        return item
    }

    private fun selectNav(activeIndex: Int) {
        navItems.forEachIndexed { idx, (ico, txt) ->
            val color = if (idx == activeIndex) Color.WHITE else statusOff
            ico.setTextColor(color)
            txt.setTextColor(color)
        }
    }

    override fun onResume() {
        super.onResume()
        if (::batteryStatusBadge.isInitialized) {
            updateChecklistBadges()
        }
    }

    private fun updateChecklistBadges() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryOk = pm.isIgnoringBatteryOptimizations(packageName)
        batteryStatusBadge.text = if (batteryOk) "✅ OK" else "⚠️ Abrir"
        batteryStatusBadge.setTextColor(
            if (batteryOk) accentTeal else Color.parseColor("#FBBF24")
        )

        val exactOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } else {
            true
        }
        exactAlarmStatusBadge.text = if (exactOk) "✅ OK" else "⚠️ Abrir"
        exactAlarmStatusBadge.setTextColor(
            if (exactOk) accentTeal else Color.parseColor("#FBBF24")
        )

        val allProtected = batteryOk && exactOk
        val showBody = !allProtected || checklistExpandedManual
        if (::setupBody.isInitialized) {
            setupBody.visibility = if (showBody) View.VISIBLE else View.GONE
        }
        if (::healthBanner.isInitialized) {
            val actionText = if (showBody) "Ocultar ▴" else "Ver requisitos ▾"
            healthBanner.text = if (allProtected) {
                "🛡️  Saúde do Alarme: 100% Protegido  •  $actionText"
            } else {
                "⚠️  Saúde do Alarme: Pendência detectada  •  $actionText"
            }
            healthBanner.setTextColor(if (allProtected) Color.parseColor("#166534") else Color.parseColor("#92400E"))
            healthBanner.background = roundRect(
                if (allProtected) Color.parseColor("#DCFCE7") else Color.parseColor("#FEF3C7"),
                12f,
                if (allProtected) Color.parseColor("#BBF7D0") else Color.parseColor("#FDE68A"),
                1
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun pickAlarmSound() {
        val prefs = getSharedPreferences("agenda_alarme", Context.MODE_PRIVATE)
        val saved = prefs.getString("alarm_sound_uri", null)
        val currentUri = if (!saved.isNullOrBlank()) Uri.parse(saved)
        else RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Escolher som do alarme")
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, currentUri)
        }
        startActivityForResult(intent, REQ_RINGTONE)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_RINGTONE && resultCode == RESULT_OK) {
            @Suppress("DEPRECATION")
            val uri: Uri? = data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            getSharedPreferences("agenda_alarme", Context.MODE_PRIVATE)
                .edit()
                .putString("alarm_sound_uri", uri?.toString())
                .apply()
            Toast.makeText(this, "Som do alarme atualizado!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun checkForUpdates() {
        val currentVersion = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.10"
        } catch (_: Exception) {
            "1.10"
        }
        Toast.makeText(this, "Verificando atualização (atual: v$currentVersion)...", Toast.LENGTH_SHORT).show()
        Thread {
            try {
                val url = java.net.URL("https://api.github.com/repos/AndreFranciscoLeme/AgendaAlarme/releases/latest")
                val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("User-Agent", "AgendaAlarmeApp")
                    setRequestProperty("Accept", "application/vnd.github+json")
                }
                val code = conn.responseCode
                if (code == 404) {
                    runOnUiThread {
                        Toast.makeText(
                            this,
                            "Nenhuma atualização publicada ainda (atual: v$currentVersion).",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    return@Thread
                }
                val body = conn.inputStream.bufferedReader().readText()
                val json = org.json.JSONObject(body)
                val tag = json.optString("tag_name", "").removePrefix("v").trim()
                val pageUrl = json.optString("html_url", "https://github.com/AndreFranciscoLeme/AgendaAlarme/releases")
                var apkUrl = pageUrl
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.getJSONObject(i)
                        val name = a.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = a.optString("browser_download_url", pageUrl)
                            break
                        }
                    }
                }
                runOnUiThread {
                    if (tag.isNotBlank() && tag != currentVersion) {
                        androidx.appcompat.app.AlertDialog.Builder(this)
                            .setTitle("Nova versão disponível: v$tag")
                            .setMessage("Você está usando a v$currentVersion. Deseja baixar e instalar a v$tag por cima?")
                            .setPositiveButton("Baixar e instalar") { _, _ ->
                                downloadAndInstallApk(apkUrl)
                            }
                            .setNegativeButton("Agora não", null)
                            .show()
                    } else {
                        Toast.makeText(
                            this,
                            "Você já está na versão mais recente (v$currentVersion)!",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } catch (_: Exception) {
                runOnUiThread {
                    Toast.makeText(
                        this,
                        "Não foi possível verificar agora. Confira a internet.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }.start()
    }

    private fun downloadAndInstallApk(apkUrl: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !packageManager.canRequestPackageInstalls()) {
            Toast.makeText(
                this,
                "Permita instalar apps desta fonte e toque em Atualizar de novo.",
                Toast.LENGTH_LONG
            ).show()
            startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:$packageName")
            })
            return
        }
        Toast.makeText(this, "Baixando atualização...", Toast.LENGTH_LONG).show()
        Thread {
            try {
                val apkFile = java.io.File(cacheDir, "update.apk")
                val conn = (java.net.URL(apkUrl).openConnection() as java.net.HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15000
                    readTimeout = 30000
                }
                conn.inputStream.use { input ->
                    apkFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    this,
                    "$packageName.fileprovider",
                    apkFile
                )
                runOnUiThread {
                    val installIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(installIntent)
                }
            } catch (_: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "Erro ao baixar atualização.", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun scheduleQuickTestAlarm() {
        val triggerAt = System.currentTimeMillis() + 60_000L
        val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, AlarmReceiver::class.java).apply {
            putExtra("title", "Teste de Alarme")
            putExtra("eventStartMs", triggerAt)
        }
        val pi = android.app.PendingIntent.getBroadcast(
            this,
            99999,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        val showIntent = android.app.PendingIntent.getActivity(
            this,
            99998,
            Intent(this, AlarmActivity::class.java),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), pi)
        Toast.makeText(
            this,
            "Alarme de teste em 60s! Bloqueie a tela agora.",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun buildRulesCard(): LinearLayout {
        val rulesCard = card()
        rulesCard.addView(TextView(this).apply {
            text = "Regras & Filtros"
            textSize = 17f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(textPrimary)
            setPadding(0, 0, 0, dp(8))
        })

        // Antecedência
        val leadNow = CalendarSync.getLeadTimeMinutes(this)
        val leadLabel = if (leadNow <= 0) "Seguir notificação da agenda" else "$leadNow min antes do evento"
        rulesCard.addView(proRuleRow(R.drawable.ic_clock, "Antecedência", leadLabel) {
            val options = arrayOf("Respeitar agenda", "5 minutos", "10 minutos", "15 minutos", "30 minutos")
            val values = intArrayOf(0, 5, 10, 15, 30)
            android.app.AlertDialog.Builder(this)
                .setTitle("Antecedência do alarme")
                .setItems(options) { _, which ->
                    CalendarSync.setLeadTimeMinutes(this, values[which])
                    if (CalendarSync.isEnabled(this)) {
                        renderAlarms(CalendarSync.syncAndSchedule(this))
                    }
                    recreate()
                }
                .show()
        })

        // Palavras ignoradas
        val excludes = CalendarSync.getExcludeKeywords(this).sorted()
        val kwText = if (excludes.isEmpty()) "Nenhuma" else excludes.joinToString(", ")
        rulesCard.addView(proRuleRow(R.drawable.ic_filter, "Palavras ignoradas", kwText) {
            val input = android.widget.EditText(this).apply {
                hint = "Ex.: Feriado, Aniversário, Folga"
                setText(excludes.joinToString(", "))
            }
            android.app.AlertDialog.Builder(this)
                .setTitle("Ignorar eventos com estas palavras")
                .setMessage("Separe por vírgula.")
                .setView(input)
                .setPositiveButton("Salvar") { _, _ ->
                    val parsed = input.text.toString()
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .toSet()
                    CalendarSync.setExcludeKeywords(this, parsed)
                    if (CalendarSync.isEnabled(this)) {
                        renderAlarms(CalendarSync.syncAndSchedule(this))
                    }
                    recreate()
                }
                .setNegativeButton("Cancelar", null)
                .show()
        })

        // Volume gradual (switch)
        val gradualOn = CalendarSync.isGradualVolume(this)
        rulesCard.addView(proRuleSwitchRow(R.drawable.ic_volume, "Volume gradual", "0–100% em 15s", gradualOn) { checked ->
            CalendarSync.setGradualVolume(this, checked)
        })

        // Toque do alarme
        rulesCard.addView(proRuleRow(R.drawable.ic_music, "Toque do alarme", "MP3 personalizado ou padrão") {
            pickAlarmSound()
        })

        // Ignorar dia inteiro
        val allDayOn = CalendarSync.isIgnoreAllDay(this)
        rulesCard.addView(proRuleSwitchRow(R.drawable.ic_calendar, "Ignorar dia inteiro", "Pular eventos sem hora", allDayOn) { checked ->
            CalendarSync.setIgnoreAllDay(this, checked)
            if (CalendarSync.isEnabled(this)) {
                renderAlarms(CalendarSync.syncAndSchedule(this))
            }
        })

        // Soneca padrão
        val snoozeNow = CalendarSync.getSnoozeMinutes(this)
        rulesCard.addView(proRuleRow(R.drawable.ic_alarm, "Soneca padrão", "+$snoozeNow min") {
            val options = arrayOf("5 minutos", "10 minutos", "15 minutos")
            val values = intArrayOf(5, 10, 15)
            android.app.AlertDialog.Builder(this)
                .setTitle("Tempo padrão da soneca")
                .setItems(options) { _, which ->
                    CalendarSync.setSnoozeMinutes(this, values[which])
                    recreate()
                }
                .show()
        })

        return rulesCard
    }

    private fun proRuleRow(iconRes: Int, title: String, subtitle: String, onClick: () -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(12), dp(2), dp(12))
            val iconBox = FrameLayout(this@MainActivity).apply {
                background = roundRect(
                    if (isLightMode) Color.parseColor("#F1F5F9") else Color.parseColor("#1E293B"),
                    10f
                )
                setPadding(dp(9), dp(9), dp(9), dp(9))
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(40)).apply {
                    marginEnd = dp(12)
                }
            }
            iconBox.addView(ImageView(this@MainActivity).apply {
                setImageResource(iconRes)
                setColorFilter(if (isLightMode) Color.parseColor("#334155") else Color.parseColor("#CBD5E1"))
                scaleType = ImageView.ScaleType.FIT_CENTER
            })
            val textCol = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            textCol.addView(TextView(this@MainActivity).apply {
                text = title
                textSize = 14.5f
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                setTextColor(textPrimary)
            })
            textCol.addView(TextView(this@MainActivity).apply {
                text = subtitle
                textSize = 12f
                setTextColor(textSecondary)
            })
            addView(iconBox)
            addView(textCol)
            addView(TextView(this@MainActivity).apply {
                text = "›"
                textSize = 22f
                setTextColor(Color.parseColor("#94A3B8"))
            })
            setOnClickListener { onClick() }
        }

    private fun proRuleSwitchRow(iconRes: Int, title: String, subtitle: String, checked: Boolean, onToggle: (Boolean) -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(12), dp(2), dp(12))
            val iconBox = FrameLayout(this@MainActivity).apply {
                background = roundRect(
                    if (isLightMode) Color.parseColor("#F1F5F9") else Color.parseColor("#1E293B"),
                    10f
                )
                setPadding(dp(9), dp(9), dp(9), dp(9))
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(40)).apply {
                    marginEnd = dp(12)
                }
            }
            iconBox.addView(ImageView(this@MainActivity).apply {
                setImageResource(iconRes)
                setColorFilter(if (isLightMode) Color.parseColor("#334155") else Color.parseColor("#CBD5E1"))
                scaleType = ImageView.ScaleType.FIT_CENTER
            })
            val textCol = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            textCol.addView(TextView(this@MainActivity).apply {
                text = title
                textSize = 14.5f
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                setTextColor(textPrimary)
            })
            textCol.addView(TextView(this@MainActivity).apply {
                text = subtitle
                textSize = 12f
                setTextColor(textSecondary)
            })
            val sw = SwitchCompat(this@MainActivity).apply {
                isChecked = checked
                thumbTintList = ColorStateList(
                    arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(Color.WHITE, Color.WHITE)
                )
                trackTintList = ColorStateList(
                    arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(accentTeal, Color.parseColor("#CBD5E1"))
                )
                setOnCheckedChangeListener { _, c -> onToggle(c) }
            }
            addView(iconBox)
            addView(textCol)
            addView(sw)
            setOnClickListener { sw.isChecked = !sw.isChecked }
        }

    private fun openXiaomiAutoStart() {
        try {
            startActivity(Intent().apply {
                component = android.content.ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            })
        } catch (_: Exception) {
            openAppSettings()
        }
    }

    private fun openXiaomiOtherPermissions() {
        try {
            startActivity(Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                setClassName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.permissions.PermissionsEditorActivity"
                )
                putExtra("extra_pkgname", packageName)
            })
        } catch (_: Exception) {
            openAppSettings()
        }
    }

    private fun openAppSettings() {
        try {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            })
        } catch (_: Exception) {
            Toast.makeText(this, "Abra as configurações do app no celular.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupRow(emoji: String, label: String, onClick: () -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundRect(rowBg, 12f, rowStroke, 1)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
            addView(TextView(this@MainActivity).apply {
                text = emoji
                textSize = 16f
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(10) }
            })
            addView(TextView(this@MainActivity).apply {
                text = label
                textSize = 14f
                setTextColor(textPrimary)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(TextView(this@MainActivity).apply {
                text = "Abrir ›"
                textSize = 12.5f
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                setTextColor(accentTealSoft)
            })
            setOnClickListener { onClick() }
        }

    private fun updateStatusVisual(enabled: Boolean) {
        statusText.text = if (enabled) "Despertador ativo" else "Despertador pausado"
        statusIcon.alpha = if (enabled) 1f else 0.6f
    }

    private fun friendlyCalendarName(raw: String): String = when {
        raw.equals("calendar_displayname_local", ignoreCase = true) -> "Calendário Local"
        raw.equals("calendar_displayname_birthday", ignoreCase = true) -> "Aniversários"
        else -> raw
    }

    private fun calendarEmoji(friendlyName: String): String = when {
        friendlyName.contains("Local", ignoreCase = true) -> "📅"
        friendlyName.contains("Anivers", ignoreCase = true) -> "🎂"
        friendlyName.contains("Família", ignoreCase = true) ||
            friendlyName.contains("Familia", ignoreCase = true) -> "👥"
        friendlyName.contains("Medic", ignoreCase = true) -> "💊"
        else -> "📆"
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
        val existingIds = cals.map { it.id }.toSet()
        selected.retainAll(existingIds)
        CalendarSync.setSelectedCalendarIds(this, selected)
        if (cals.isEmpty()) {
            calContainer.addView(TextView(this).apply {
                text = "Nenhuma agenda encontrada no aparelho."
                textSize = 13f
                setTextColor(textSecondary)
            })
            return
        }
        cals.forEachIndexed { idx, cal ->
            val friendly = friendlyCalendarName(cal.name)
            val iconRes = when {
                friendly.contains("Medic", ignoreCase = true) -> R.drawable.ic_pill
                friendly.contains("Família", ignoreCase = true) ||
                    friendly.contains("Familia", ignoreCase = true) -> R.drawable.ic_briefcase
                else -> R.drawable.ic_calendar
            }
            var isChecked = cal.id in selected

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(2), dp(12), dp(2), dp(12))
            }

            val iconBox = FrameLayout(this).apply {
                background = roundRect(
                    if (isLightMode) Color.parseColor("#F1F5F9") else Color.parseColor("#1E293B"),
                    10f
                )
                setPadding(dp(9), dp(9), dp(9), dp(9))
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(40)).apply {
                    marginEnd = dp(12)
                }
            }
            iconBox.addView(ImageView(this).apply {
                setImageResource(iconRes)
                setColorFilter(if (isLightMode) Color.parseColor("#334155") else Color.parseColor("#CBD5E1"))
                scaleType = ImageView.ScaleType.FIT_CENTER
            })

            val textCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val label = TextView(this).apply {
                text = friendly
                textSize = 15f
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                setTextColor(textPrimary)
            }
            val sub = TextView(this).apply {
                text = if (isChecked) "Monitorada" else "Ignorada"
                textSize = 12f
                setTextColor(textSecondary)
            }
            textCol.addView(label)
            textCol.addView(sub)

            val sw = SwitchCompat(this).apply {
                this.isChecked = isChecked
                thumbTintList = ColorStateList(
                    arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(Color.WHITE, Color.WHITE)
                )
                trackTintList = ColorStateList(
                    arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(accentTeal, Color.parseColor("#CBD5E1"))
                )
                setOnCheckedChangeListener { _, checked ->
                    isChecked = checked
                    if (checked) selected.add(cal.id) else selected.remove(cal.id)
                    sub.text = if (checked) "Monitorada" else "Ignorada"
                    CalendarSync.setSelectedCalendarIds(this@MainActivity, selected)
                    refreshAlarms()
                }
            }

            row.addView(iconBox)
            row.addView(textCol)
            row.addView(sw)

            row.setOnClickListener {
                sw.isChecked = !sw.isChecked
            }

            calContainer.addView(row)
            if (idx < cals.lastIndex) {
                calContainer.addView(View(this).apply {
                    setBackgroundColor(dividerColor)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(1)
                    ).apply { marginStart = dp(52) }
                })
            }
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
        if (alarms.isEmpty()) {
            countBadge.text = "0"
            alarmsContainer.addView(emptyMessage("Nenhum evento com notificação nos próximos 7 dias."))
            return
        }

        val nowCal = java.util.Calendar.getInstance()
        val todayYear = nowCal.get(java.util.Calendar.YEAR)
        val todayDay = nowCal.get(java.util.Calendar.DAY_OF_YEAR)
        val todayAlarms = mutableListOf<ScheduledAlarm>()
        val otherAlarms = mutableListOf<ScheduledAlarm>()
        val tmpCal = java.util.Calendar.getInstance()
        for (alarm in alarms) {
            tmpCal.timeInMillis = alarm.triggerAtMs
            if (tmpCal.get(java.util.Calendar.YEAR) == todayYear &&
                tmpCal.get(java.util.Calendar.DAY_OF_YEAR) == todayDay
            ) {
                todayAlarms.add(alarm)
            } else {
                otherAlarms.add(alarm)
            }
        }

        countBadge.text = "${todayAlarms.size} hoje"
        if (todayAlarms.isEmpty()) {
            alarmsContainer.addView(emptyMessage("Nenhum alarme para hoje."))
        } else {
            for (alarm in todayAlarms) {
                alarmsContainer.addView(alarmItemRow(alarm))
            }
        }

        if (otherAlarms.isNotEmpty()) {
            val otherContainer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                visibility = View.GONE
            }
            for (alarm in otherAlarms) {
                otherContainer.addView(alarmItemRow(alarm))
            }

            var expanded = false
            val toggleOther = TextView(this).apply {
                text = "▸ Ver próximos dias (${otherAlarms.size})"
                textSize = 12.5f
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                setTextColor(accentTealSoft)
                setPadding(dp(4), dp(8), dp(4), dp(8))
                setOnClickListener {
                    expanded = !expanded
                    otherContainer.visibility = if (expanded) View.VISIBLE else View.GONE
                    text = if (expanded) {
                        "▾ Ocultar próximos dias (${otherAlarms.size})"
                    } else {
                        "▸ Ver próximos dias (${otherAlarms.size})"
                    }
                }
            }
            alarmsContainer.addView(toggleOther)
            alarmsContainer.addView(otherContainer)
        }
    }

    private fun alarmItemRow(alarm: ScheduledAlarm): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundRect(rowBg, 12f, rowStroke, 1)
            setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        }
        val badge = TextView(this).apply {
            text = CalendarSync.formatTime(alarm.triggerAtMs)
            textSize = 11.5f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(accentTealSoft)
            background = roundRect(accentTealDark, 8f)
            setPadding(dp(9), dp(4), dp(9), dp(4))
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
        return row
    }

    private fun emptyMessage(msg: String) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(4), 0, dp(4))
        addView(TextView(this@MainActivity).apply {
            text = "⏰"
            textSize = 15f
            alpha = 0.6f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(8) }
        })
        addView(TextView(this@MainActivity).apply {
            text = msg
            textSize = 13f
            setTextColor(textSecondary)
        })
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = roundRect(cardBg, 18f, cardStroke, 1)
        if (isLightMode) elevation = dp(3).toFloat()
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
