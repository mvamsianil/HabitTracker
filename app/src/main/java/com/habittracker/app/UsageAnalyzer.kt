package com.habittracker.app

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class AppStat(val pkg: String, var ms: Long = 0, var opens: Int = 0)

data class Report(
    val totalMs: Long,
    val unlocks: Int,
    val opens: Int,
    val apps: List<AppStat>,
    val hourly: LongArray,        // 24 buckets, ms per hour of day
    val daily: LongArray,         // one bucket per day in range
    val dayLabels: List<String>,
    val lateNightMs: Long,        // 00:00–05:00
    val longestSessionMs: Long,
    val longestSessionPkg: String?,
    val trendPct: Int?,           // e.g. -18 for 18% decrease vs last week
    val historyMap: Map<String, Long>
)

class UsageAnalyzer(private val ctx: Context) {

    private val prefs = ctx.getSharedPreferences("habit_prefs", Context.MODE_PRIVATE)

    private val defaultIgnored: Set<String> by lazy {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val launchers = ctx.packageManager
            .queryIntentActivities(home, PackageManager.MATCH_DEFAULT_ONLY)
            .map { it.activityInfo.packageName }
        (launchers + ctx.packageName + "com.android.systemui").toSet()
    }

    fun getExcludedApps(): Set<String> {
        return prefs.getStringSet("excluded_apps", emptySet()) ?: emptySet()
    }

    fun setExcludedApps(apps: Set<String>) {
        prefs.edit().putStringSet("excluded_apps", apps).apply()
    }

    fun analyze(days: Int): Report {
        val now = System.currentTimeMillis()
        val startCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -(days - 1))
        }
        val start = startCal.timeInMillis

        val dayLabels = (0 until days).map {
            val c = startCal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, it)
            if (days == 1) "Today"
            else c.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, Locale.getDefault()) ?: "$it"
        }

        val usm = ctx.getSystemService(UsageStatsManager::class.java)
        val events = usm.queryEvents(start, now)
        val e = UsageEvents.Event()

        val excluded = getExcludedApps()
        val ignored = defaultIgnored

        val apps = HashMap<String, AppStat>()
        val hourly = LongArray(24)
        val daily = LongArray(days)
        var unlocks = 0
        var opens = 0
        var lateNight = 0L
        var longest = 0L
        var longestPkg: String? = null

        var curPkg: String? = null
        var curStart = 0L
        var lastPkg: String? = null
        var lastEnd = 0L

        fun addSegment(pkg: String, s0: Long, t: Long) {
            if (t <= s0 || pkg in ignored || pkg in excluded) return
            apps.getOrPut(pkg) { AppStat(pkg) }.ms += (t - s0)
            if (t - s0 > longest) { longest = t - s0; longestPkg = pkg }
            val c = Calendar.getInstance()
            var s = s0
            while (s < t) {
                c.timeInMillis = s
                val hour = c.get(Calendar.HOUR_OF_DAY)
                c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
                c.add(Calendar.HOUR_OF_DAY, 1)
                val chunkEnd = minOf(t, c.timeInMillis)
                val chunk = chunkEnd - s
                hourly[hour] += chunk
                if (hour < 5) lateNight += chunk
                val dayIdx = ((s - start) / 86_400_000L).toInt().coerceIn(0, days - 1)
                daily[dayIdx] += chunk
                s = chunkEnd
            }
        }

        fun close(t: Long) {
            val p = curPkg ?: return
            addSegment(p, curStart, t)
            lastPkg = p; lastEnd = t
            curPkg = null
        }

        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            when (e.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    if (e.packageName != curPkg) {
                        close(e.timeStamp)
                        curPkg = e.packageName
                        curStart = e.timeStamp
                        val sameAppHop = e.packageName == lastPkg && e.timeStamp - lastEnd < 3_000
                        if (!sameAppHop && e.packageName !in ignored && e.packageName !in excluded) {
                            apps.getOrPut(e.packageName) { AppStat(e.packageName) }.opens++
                            opens++
                        }
                    }
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED ->
                    if (e.packageName == curPkg) close(e.timeStamp)
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> close(e.timeStamp)
                UsageEvents.Event.KEYGUARD_HIDDEN -> unlocks++
            }
        }
        close(now)

        val totalMs = apps.values.sumOf { it.ms }

        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = dateFormat.format(Date(now))
        val history = prefs.getStringSet("habit_history_set", mutableSetOf()) ?: mutableSetOf()
        val historyMap = mutableMapOf<String, Long>()
        for (item in history) {
            val parts = item.split(":")
            if (parts.size == 2) historyMap[parts[0]] = parts[1].toLongOrNull() ?: 0L
        }
        historyMap[todayStr] = totalMs
        val newHistorySet = historyMap.entries.toList().takeLast(60).map { "${it.key}:${it.value}" }.toSet()
        prefs.edit().putStringSet("habit_history_set", newHistorySet).apply()

        var trendPct: Int? = null
        val cal = Calendar.getInstance()
        var thisWeekSum = 0L
        var thisWeekCount = 0
        var prevWeekSum = 0L
        var prevWeekCount = 0
        for (i in 0 until 14) {
            cal.timeInMillis = now
            cal.add(Calendar.DAY_OF_YEAR, -i)
            val dStr = dateFormat.format(cal.time)
            val ms = historyMap[dStr] ?: if (i == 0) totalMs else 0L
            if (i < 7) {
                if (historyMap.containsKey(dStr) || i == 0) { thisWeekSum += ms; thisWeekCount++ }
            } else {
                if (historyMap.containsKey(dStr)) { prevWeekSum += ms; prevWeekCount++ }
            }
        }
        if (thisWeekCount > 0 && prevWeekCount > 0) {
            val thisAvg = thisWeekSum / thisWeekCount
            val prevAvg = prevWeekSum / prevWeekCount
            if (prevAvg > 0) {
                trendPct = (((thisAvg - prevAvg).toDouble() / prevAvg) * 100).toInt()
            }
        }

        val list = apps.values.filter { it.ms >= 1_000 }.sortedByDescending { it.ms }
        return Report(
            totalMs = totalMs,
            unlocks = unlocks,
            opens = opens,
            apps = list,
            hourly = hourly,
            daily = daily,
            dayLabels = dayLabels,
            lateNightMs = lateNight,
            longestSessionMs = longest,
            longestSessionPkg = longestPkg,
            trendPct = trendPct,
            historyMap = historyMap
        )
    }
}
