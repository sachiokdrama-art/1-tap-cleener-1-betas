package com.phone1tapclean

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.StatFs
import android.os.Environment

data class AppUsage(val pkg: String, val label: String, val foregroundMin: Long)

object SystemInfo {
    fun userApps(ctx: Context): List<ApplicationInfo> =
        ctx.packageManager.getInstalledApplications(0)
            .filter { it.flags and ApplicationInfo.FLAG_SYSTEM == 0 && it.packageName != ctx.packageName }

    /** Aplikasi paling sering aktif 24 jam terakhir = kandidat penyebab berat & boros baterai. */
    fun heavyApps(ctx: Context, top: Int = 10): List<AppUsage> {
        val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val pm = ctx.packageManager
        return usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 86_400_000, now)
            .filter { it.totalTimeInForeground > 0 && it.packageName != ctx.packageName }
            .sortedByDescending { it.totalTimeInForeground }
            .take(top)
            .map {
                val label = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(it.packageName, 0)).toString() }
                    .getOrDefault(it.packageName)
                AppUsage(it.packageName, label, it.totalTimeInForeground / 60_000)
            }
    }

    fun freeStorageMb(): Long {
        val s = StatFs(Environment.getDataDirectory().path)
        return s.availableBytes / 1_048_576
    }
}
