package com.habittracker.app

import android.app.Activity
import android.app.AlertDialog
import android.app.AppOpsManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar

class MainActivity : Activity() {

    private val d by lazy { resources.displayMetrics.density }
    private fun dp(v: Int) = (v * d).toInt()

    private lateinit var root: LinearLayout
    private var rangeDays = 1
    private val prefs by lazy { getSharedPreferences("habit_prefs", MODE_PRIVATE) }

    private var isDarkTheme = true

    // Theme colors
    private val BG get() = if (isDarkTheme) Color.parseColor("#0F1115") else Color.parseColor("#F4F6F9")
    private val CARD get() = if (isDarkTheme) Color.parseColor("#1A1D24") else Color.parseColor("#FFFFFF")
    private val FG get() = if (isDarkTheme) Color.parseColor("#F2F4F8") else Color.parseColor("#111318")
    private val MUTED get() = if (isDarkTheme) Color.parseColor("#8A93A6") else Color.parseColor("#606878")
    private val ACCENT get() = if (isDarkTheme) Color.parseColor("#4F9DFF") else Color.parseColor("#2B7FFF")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isDarkTheme = prefs.getBoolean("dark_theme", true)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(20), dp(16), dp(32))
        }
        setContentView(ScrollView(this).apply { setBackgroundColor(BG); addView(root) })
    }

    override fun onResume() {
        super.onResume()
        isDarkTheme = prefs.getBoolean("dark_theme", true)
        render()
    }

    private fun hasUsageAccess(): Boolean {
        val ops = getSystemService(AppOpsManager::class.java)
        val mode = ops.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun showPermissionScreen() {
        root.setBackgroundColor(BG)
        root.addView(title("Habit Tracker"))
        root.addView(body(
            "To see how you use your phone, this app needs Usage Access.\n\n" +
            "Everything is read and shown on this phone only. Nothing is uploaded, " +
            "and the app has no internet permission.\n\n" +
            "Tap below, find \"Habit Tracker\" in the list, and turn it on."))
        root.addView(Button(this).apply {
            text = "Open Usage Access settings"
            setOnClickListener { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
        }, lp(top = 24))
    }

    private fun render() {
        root.removeAllViews()
        val scrollView = root.parent as? View
        scrollView?.setBackgroundColor(BG)
        root.setBackgroundColor(BG)

        if (!hasUsageAccess()) { showPermissionScreen(); return }

        // Top bar with title and settings icon
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(title("Your phone habits"), LinearLayout.LayoutParams(0, -2, 1f))
            addView(Button(context).apply {
                text = "⚙ Settings"
                textSize = 13f
                setOnClickListener { verifyPinAndOpenSettings() }
            }, LinearLayout.LayoutParams(-2, -2))
        }
        root.addView(topBar)

        root.addView(rangeToggle(), lp(top = 12))
        val loading = body("Crunching usage data…")
        root.addView(loading, lp(top = 16))

        val days = rangeDays
        Thread {
            val report = UsageAnalyzer(this).analyze(days)
            runOnUiThread {
                if (days != rangeDays) return@runOnUiThread
                root.removeView(loading)
                showReport(report, days)
                checkAndSendWeeklyNotification(report)
            }
        }.start()
    }

    private fun rangeToggle(): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        listOf(1 to "Today", 7 to "Last 7 days", 30 to "Last 30 days").forEach { (n, label) ->
            addView(TextView(this@MainActivity).apply {
                text = label
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(8), dp(12), dp(8))
                setTextColor(if (n == rangeDays) Color.WHITE else FG)
                background = pill(if (n == rangeDays) ACCENT else CARD)
                setOnClickListener { if (rangeDays != n) { rangeDays = n; render() } }
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
        }
    }

    private fun showReport(r: Report, days: Int) {
        val perDay = if (days > 1) " / day avg" else ""

        // Trend banner if available (Feature 9)
        r.trendPct?.let { pct ->
            val trendText = if (pct <= 0) "↓ ${-pct}% vs previous week (Great job!)" else "↑ ${pct}% vs previous week (Higher usage)"
            val trendColor = if (pct <= 0) Color.parseColor("#4CAF50") else Color.parseColor("#FF5252")
            root.addView(card(TextView(this).apply {
                text = "📊 Weekly Trend: $trendText"
                textSize = 13f
                setTextColor(trendColor)
                paint.isFakeBoldText = true
            }), lp(top = 12))
        }

        // Summary cards
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(stat("Screen time", fmt(r.totalMs / days), perDay), weight())
        row.addView(stat("Unlocks", "${r.unlocks / days}", perDay), weight())
        row.addView(stat("App opens", "${r.opens / days}", perDay), weight())
        root.addView(row, lp(top = 12))

        // Weekly Report Summary Card (Feature 10)
        if (days >= 7) {
            val topApp = r.apps.firstOrNull()?.let { label(it.pkg) } ?: "None"
            root.addView(card(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                addView(TextView(context).apply { text = "📋 Weekly Summary Report"; textSize = 14f; setTextColor(ACCENT); paint.isFakeBoldText = true })
                addView(TextView(context).apply { text = "Most used app this week: $topApp\nTotal screen time: ${fmt(r.totalMs)}\nUnlocks: ${r.unlocks}"; textSize = 13f; setTextColor(FG); paddingTop(dp(4)) })
            }), lp(top = 12))
        }

        // Chart
        root.addView(section(if (days == 1) "When you use your phone (by hour)" else "Screen time by day"))
        val chart = BarChartView(this)
        if (days == 1) {
            chart.setData(r.hourly, (0..23).map { h -> if (h == 0) "12a" else if (h < 12) "${h}a" else if (h == 12) "12p" else "${h - 12}p" }, 3)
        } else {
            chart.setData(r.daily, r.dayLabels, 1)
        }
        root.addView(card(chart))

        // Insights
        root.addView(section("Insights"))
        val insights = buildList {
            val peakHour = r.hourly.indices.maxByOrNull { r.hourly[it] }
            if (peakHour != null && r.hourly[peakHour] > 0)
                add("Busiest hour: ${hourName(peakHour)}–${hourName((peakHour + 1) % 24)}")
            if (r.opens > 0)
                add("Average session: ${fmt(r.totalMs / r.opens)}")
            if (r.unlocks > 0)
                add("You pick up your phone roughly every ${fmt(awakeMs(days) / r.unlocks)} while awake")
            if (r.lateNightMs > 5 * 60_000)
                add("Late-night use (12–5 am): ${fmt(r.lateNightMs)}")
            r.longestSessionPkg?.let { add("Longest single session: ${fmt(r.longestSessionMs)} in ${label(it)}") }
            r.apps.firstOrNull()?.let {
                if (r.totalMs > 0) add("${label(it.pkg)} takes ${(it.ms * 100 / r.totalMs)}% of your screen time")
            }
        }
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        if (insights.isEmpty()) box.addView(body("Not enough data yet. Check back later."))
        insights.forEach { box.addView(body("•  $it"), lp(top = 4)) }
        root.addView(card(box))

        // Per-app list
        root.addView(section("Apps"))
        if (r.apps.isEmpty()) root.addView(body("No app usage recorded in this period."))
        val max = r.apps.firstOrNull()?.ms ?: 1L
        r.apps.take(40).forEach { root.addView(appRow(it, max, days), lp(top = 6)) }
    }

    private fun checkAndSendWeeklyNotification(report: Report) {
        val cal = Calendar.getInstance()
        val isSunday = cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
        val lastNotifWeek = prefs.getInt("last_weekly_notif_week", -1)
        val currentWeek = cal.get(Calendar.WEEK_OF_YEAR)

        if (isSunday && lastNotifWeek != currentWeek) {
            prefs.edit().putInt("last_weekly_notif_week", currentWeek).apply()
            val nm = getSystemService(NotificationManager::class.java)
            val channelId = "weekly_report"
            val channel = NotificationChannel(channelId, "Weekly Report", NotificationManager.IMPORTANCE_DEFAULT)
            nm.createNotificationChannel(channel)
            val topApp = report.apps.firstOrNull()?.let { label(it.pkg) } ?: "None"
            val notif = Notification.Builder(this, channelId)
                .setContentTitle("Your Weekly Habit Report")
                .setContentText("Total time: ${fmt(report.totalMs)}. Most used: $topApp")
                .setSmallIcon(android.R.drawable.ic_menu_recent_history)
                .setAutoCancel(true)
                .build()
            nm.notify(1001, notif)
        }
    }

    private fun appRow(a: AppStat, maxMs: Long, days: Int): View {
        val icon = ImageView(this).apply {
            try { setImageDrawable(packageManager.getApplicationIcon(a.pkg)) }
            catch (e: PackageManager.NameNotFoundException) { setImageResource(android.R.drawable.sym_def_app_icon) }
        }
        val name = TextView(this).apply {
            text = label(a.pkg); textSize = 15f; setTextColor(FG); maxLines = 1
        }
        val meta = TextView(this).apply {
            text = "${fmt(a.ms)}  ·  ${a.opens} opens" + if (days > 1) "  ·  ${fmt(a.ms / days)}/day" else ""
            textSize = 12f; setTextColor(MUTED)
        }
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            this.max = 1000
            progress = (a.ms * 1000 / maxMs).toInt()
            progressTintList = android.content.res.ColorStateList.valueOf(ACCENT)
        }
        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(name); addView(meta); addView(bar, LinearLayout.LayoutParams(-1, dp(6)).apply { topMargin = dp(4) })
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = pill(CARD, 12)
            addView(icon, LinearLayout.LayoutParams(dp(36), dp(36)).apply { marginEnd = dp(12) })
            addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
        }
    }

    // ---------- Settings, Theme, PIN & App Exclusions ----------

    private fun verifyPinAndOpenSettings() {
        val pin = prefs.getString("settings_pin", "")
        if (!pin.isNullOrEmpty()) {
            val input = EditText(this).apply {
                hint = "Enter 4-digit PIN"
                inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            }
            AlertDialog.Builder(this)
                .setTitle("PIN Required")
                .setView(input)
                .setPositiveButton("Unlock") { _, _ ->
                    if (input.text.toString() == pin) openSettingsScreen()
                    else Toast.makeText(this, "Incorrect PIN", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Cancel", null)
                .show()
        } else {
            openSettingsScreen()
        }
    }

    private fun openSettingsScreen() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }

        // Theme Toggle (Feature 15)
        val themeBtn = Button(this).apply {
            text = if (isDarkTheme) "Switch to Light Theme" else "Switch to Dark Theme"
            setOnClickListener {
                isDarkTheme = !isDarkTheme
                prefs.edit().putBoolean("dark_theme", isDarkTheme).apply()
                text = if (isDarkTheme) "Switch to Light Theme" else "Switch to Dark Theme"
                render()
            }
        }
        layout.addView(themeBtn, lp(top = 8))

        // PIN Lock Setup (Feature 15)
        val pinBtn = Button(this).apply {
            text = if (prefs.getString("settings_pin", "").isNullOrEmpty()) "Set Settings PIN" else "Change / Remove PIN"
            setOnClickListener { showPinSetupDialog() }
        }
        layout.addView(pinBtn, lp(top = 12))

        // App Exclusion Settings (Feature 7)
        val excludeBtn = Button(this).apply {
            text = "Manage Excluded Apps (Music, Maps, etc.)"
            setOnClickListener { showExcludeAppsDialog() }
        }
        layout.addView(excludeBtn, lp(top = 12))

        AlertDialog.Builder(this)
            .setTitle("Settings")
            .setView(layout)
            .setPositiveButton("Close", null)
            .show()
    }

    private fun showPinSetupDialog() {
        val input = EditText(this).apply {
            hint = "Enter new 4-digit PIN (blank to remove)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        AlertDialog.Builder(this)
            .setTitle("Settings PIN Lock")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val p = input.text.toString()
                prefs.edit().putString("settings_pin", p).apply()
                Toast.makeText(this, if (p.isEmpty()) "PIN removed" else "PIN updated", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showExcludeAppsDialog() {
        val analyzer = UsageAnalyzer(this)
        val excluded = analyzer.getExcludedApps().toMutableSet()
        val installedApps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { packageManager.getLaunchIntentForPackage(it.packageName) != null }
            .sortedBy { label(it.packageName) }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        val checkBoxes = mutableMapOf<String, CheckBox>()
        for (app in installedApps) {
            val pkg = app.packageName
            val cb = CheckBox(this).apply {
                text = label(pkg)
                isChecked = pkg in excluded
                setTextColor(FG)
            }
            checkBoxes[pkg] = cb
            container.addView(cb)
        }

        AlertDialog.Builder(this)
            .setTitle("Exclude from Screen Time (e.g. Spotify, Maps)")
            .setView(ScrollView(this).apply { addView(container) })
            .setPositiveButton("Save") { _, _ ->
                val newExcluded = checkBoxes.filter { it.value.isChecked }.keys
                analyzer.setExcludedApps(newExcluded)
                Toast.makeText(this, "Exclusions updated", Toast.LENGTH_SHORT).show()
                render()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ---------- helpers ----------

    private val labelCache = HashMap<String, String>()
    private fun label(pkg: String): String = labelCache.getOrPut(pkg) {
        try { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() }
        catch (e: PackageManager.NameNotFoundException) { pkg }
    }

    private fun awakeMs(days: Int): Long {
        val c = Calendar.getInstance()
        val todayMs = (c.get(Calendar.HOUR_OF_DAY) * 60L + c.get(Calendar.MINUTE)) * 60_000L
        val today = minOf(todayMs, 16 * 3_600_000L).coerceAtLeast(3_600_000L)
        return today + (days - 1) * 16 * 3_600_000L
    }

    private fun hourName(h: Int) = when { h == 0 -> "12 am"; h < 12 -> "$h am"; h == 12 -> "12 pm"; else -> "${h - 12} pm" }

    private fun fmt(ms: Long): String {
        val m = ms / 60_000
        return when {
            m >= 60 -> "${m / 60}h ${m % 60}m"
            m >= 1 -> "${m}m"
            else -> "${ms / 1000}s"
        }
    }

    private fun title(t: String) = TextView(this).apply { text = t; textSize = 24f; setTextColor(FG); paint.isFakeBoldText = true }
    private fun body(t: String) = TextView(this).apply { text = t; textSize = 15f; setTextColor(FG); setLineSpacing(0f, 1.2f) }
    private fun section(t: String) = TextView(this).apply {
        text = t; textSize = 13f; setTextColor(MUTED); isAllCaps = true
        setPadding(0, dp(20), 0, dp(8))
    }

    private fun stat(label: String, value: String, sub: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(12), dp(12), dp(12), dp(12))
        background = pill(CARD, 14)
        addView(TextView(context).apply { text = label; textSize = 12f; setTextColor(MUTED) })
        addView(TextView(context).apply { text = value; textSize = 20f; setTextColor(FG); paint.isFakeBoldText = true })
        if (sub.isNotEmpty()) addView(TextView(context).apply { text = sub.trim(); textSize = 10f; setTextColor(MUTED) })
    }

    private fun card(child: View) = LinearLayout(this).apply {
        setPadding(dp(14), dp(14), dp(14), dp(14))
        background = pill(CARD, 14)
        addView(child, LinearLayout.LayoutParams(-1, -2))
    }

    private fun pill(color: Int, radiusDp: Int = 20) = GradientDrawable().apply {
        setColor(color); cornerRadius = radiusDp * d
    }

    private fun lp(top: Int = 0) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) }
    private fun weight() = LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) }

    private fun View.paddingTop(t: Int) { setPadding(paddingLeft, t, paddingRight, paddingBottom) }
}
