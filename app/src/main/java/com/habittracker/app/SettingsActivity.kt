package com.habittracker.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.io.FileWriter

class SettingsActivity : Activity() {

    private val d by lazy { resources.displayMetrics.density }
    private fun dp(v: Int) = (v * d).toInt()

    private val prefs by lazy { getSharedPreferences("habit_prefs", MODE_PRIVATE) }
    private var isDarkTheme = true

    private val BG get() = if (isDarkTheme) Color.parseColor("#0F1115") else Color.parseColor("#F4F6F9")
    private val CARD get() = if (isDarkTheme) Color.parseColor("#1A1D24") else Color.parseColor("#FFFFFF")
    private val FG get() = if (isDarkTheme) Color.parseColor("#F2F4F8") else Color.parseColor("#111318")
    private val MUTED get() = if (isDarkTheme) Color.parseColor("#8A93A6") else Color.parseColor("#606878")
    private val ACCENT get() = if (isDarkTheme) Color.parseColor("#4F9DFF") else Color.parseColor("#2B7FFF")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isDarkTheme = prefs.getBoolean("dark_theme", true)
        render()
    }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(20), dp(16), dp(32))
            setBackgroundColor(BG)
        }

        // Top bar with Back button and Title
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(context).apply {
                text = "← Back"
                textSize = 16f
                setTextColor(ACCENT)
                setPadding(0, 0, dp(16), 0)
                setOnClickListener { finish() }
            }, LinearLayout.LayoutParams(-2, -2))
            addView(TextView(context).apply {
                text = "Settings"
                textSize = 24f
                setTextColor(FG)
                paint.isFakeBoldText = true
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        root.addView(topBar)

        // Divider line
        root.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(12); bottomMargin = dp(16) }
            setBackgroundColor(Color.parseColor("#228A93A6"))
        })

        // App Version & Creator Info card
        val infoCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = pill(CARD, 14)
            addView(TextView(context).apply {
                text = "Habit Tracker v2.3.0\nCreator: Vamsi\nEmail: mvamsianil@gmail.com"
                textSize = 14f
                setTextColor(FG)
                setLineSpacing(0f, 1.3f)
            })
        }
        root.addView(infoCard, lp(top = 4))

        // Options
        root.addView(Button(this).apply {
            text = "New changes"
            setOnClickListener { showNewChangesDialog() }
        }, lp(top = 16))

        root.addView(Button(this).apply {
            text = "Set PIN"
            setOnClickListener { showPinSetupDialog() }
        }, lp(top = 10))

        root.addView(Button(this).apply {
            text = "Themes (${if (isDarkTheme) "Dark" else "Light"})"
            setOnClickListener {
                isDarkTheme = !isDarkTheme
                prefs.edit().putBoolean("dark_theme", isDarkTheme).apply()
                render()
            }
        }, lp(top = 10))

        root.addView(Button(this).apply {
            text = "Manage Apps"
            setOnClickListener { showExcludeAppsDialog() }
        }, lp(top = 10))

        root.addView(Button(this).apply {
            text = "Download Report (Text)"
            setOnClickListener { downloadReportText() }
        }, lp(top = 10))

        root.addView(Button(this).apply {
            text = "Exit"
            setOnClickListener { finishAffinity() }
        }, lp(top = 16))

        setContentView(ScrollView(this).apply { setBackgroundColor(BG); addView(root) })
    }

    private fun showNewChangesDialog() {
        val msg = "Habit Tracker v2.3.0 Changes:\n\n" +
                "• Added INSIGHTS and APPS tabs on main screen with INSIGHTS as default.\n" +
                "• Moved Settings to a dedicated new page with a Back button to Home.\n" +
                "• Added a clean vertical/horizontal divider line after the main header.\n" +
                "• Added Report Download (Export text report feature).\n" +
                "• Designed a gorgeous 3D-effect professional app icon.\n" +
                "• v2.2.0-2.0.0: PIN lock, app exclusions, weekly trends & notifications, dark/light themes."
        AlertDialog.Builder(this)
            .setTitle("New Changes")
            .setMessage(msg)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showPinSetupDialog() {
        val input = EditText(this).apply {
            hint = "Enter new 4-digit PIN (blank to remove)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        AlertDialog.Builder(this)
            .setTitle("Set PIN Lock")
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
            .sortedBy { try { packageManager.getApplicationLabel(packageManager.getApplicationInfo(it.packageName, 0)).toString() } catch(e: Exception) { it.packageName } }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        val checkBoxes = mutableMapOf<String, CheckBox>()
        for (app in installedApps) {
            val pkg = app.packageName
            val label = try { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() } catch(e: Exception) { pkg }
            val cb = CheckBox(this).apply {
                text = label
                isChecked = pkg in excluded
                setTextColor(FG)
            }
            checkBoxes[pkg] = cb
            container.addView(cb)
        }

        AlertDialog.Builder(this)
            .setTitle("Manage Apps (Exclusions)")
            .setView(ScrollView(this).apply { addView(container) })
            .setPositiveButton("Save") { _, _ ->
                val newExcluded = checkBoxes.filter { it.value.isChecked }.keys
                analyzer.setExcludedApps(newExcluded)
                Toast.makeText(this, "Exclusions updated", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun downloadReportText() {
        try {
            val analyzer = UsageAnalyzer(this)
            val report = analyzer.analyze(7)
            val file = File(getExternalFilesDir(null), "HabitTracker_Report.txt")
            val writer = FileWriter(file)
            writer.append("=== HABIT TRACKER WEEKLY REPORT ===\n\n")
            writer.append("Total Screen Time: ${fmt(report.totalMs)}\n")
            writer.append("Total Unlocks: ${report.unlocks}\n")
            writer.append("Total App Opens: ${report.opens}\n\n")
            writer.append("--- Top Apps ---\n")
            report.apps.take(15).forEach {
                val name = try { packageManager.getApplicationLabel(packageManager.getApplicationInfo(it.pkg, 0)).toString() } catch(e: Exception) { it.pkg }
                writer.append("$name: ${fmt(it.ms)} (${it.opens} opens)\n")
            }
            writer.flush()
            writer.close()
            Toast.makeText(this, "Report saved to: ${file.absolutePath}", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Error saving report: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun fmt(ms: Long): String {
        val m = ms / 60_000
        return when {
            m >= 60 -> "${m / 60}h ${m % 60}m"
            m >= 1 -> "${m}m"
            else -> "${ms / 1000}s"
        }
    }

    private fun pill(color: Int, radiusDp: Int = 20) = GradientDrawable().apply {
        setColor(color); cornerRadius = radiusDp * d
    }

    private fun lp(top: Int = 0) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) }
}
