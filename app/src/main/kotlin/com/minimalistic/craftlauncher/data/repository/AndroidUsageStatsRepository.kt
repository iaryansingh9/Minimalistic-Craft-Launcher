package com.minimalistic.craftlauncher.data.repository

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.minimalistic.craftlauncher.data.model.AppCategory
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.AppUsageStat
import com.minimalistic.craftlauncher.data.model.DailyUsagePoint
import com.minimalistic.craftlauncher.data.model.PermissionStatus
import com.minimalistic.craftlauncher.data.model.UsageAnalyticsSummary
import com.minimalistic.craftlauncher.service.WellbeingRuntimeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

class AndroidUsageStatsRepository(
    private val context: Context,
) : UsageStatsRepository {

    override fun getPermissionStatus(): PermissionStatus {
        return PermissionStatus(
            usageAccess = hasUsageStatsPermission(),
            overlayPermission = Settings.canDrawOverlays(context),
            accessibilityPrecision = isAccessibilityServiceEnabled(),
            notificationListener = isNotificationListenerEnabled(),
            batteryOptimizationIgnored = isBatteryOptimizationIgnored(),
            contactsAccess = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS,
            ) == PackageManager.PERMISSION_GRANTED,
            filesAccess = hasAllFilesAccessPermission() || hasMediaOrStoragePermission(),
            allFilesAccess = hasAllFilesAccessPermission(),
            microphoneAccess = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED,
        )
    }

    private fun hasAllFilesAccessPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            android.os.Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun hasMediaOrStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val visualSelected = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
                ) == PackageManager.PERMISSION_GRANTED
            visualSelected ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        if (WellbeingRuntimeState.isAccessibilityRunning.value) return true
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        return enabledServices.contains(context.packageName)
    }

    private fun isNotificationListenerEnabled(): Boolean {
        return NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
    }

    private fun isBatteryOptimizationIgnored(): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    override suspend fun getUsageSummary(installedApps: List<AppInfo>): UsageAnalyticsSummary =
        withContext(Dispatchers.IO) {
            val hasPerm = hasUsageStatsPermission()
            if (!hasPerm) {
                return@withContext UsageAnalyticsSummary(hasPermission = false)
            }

            val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return@withContext UsageAnalyticsSummary(hasPermission = false)

            val appByPackage = installedApps.associateBy { it.packageName }
            val zone = ZoneId.systemDefault()
            val nowMs = System.currentTimeMillis()
            val todayStartMs = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
            val sevenDaysStartMs = LocalDate.now(zone).minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()
            val thirtyDaysStartMs = LocalDate.now(zone).minusDays(29).atStartOfDay(zone).toInstant().toEpochMilli()
            val prev24hStartMs = (nowMs - 48L * 60L * 60L * 1000L)
            val past24hStartMs = (nowMs - 24L * 60L * 60L * 1000L)

            val todayStats = aggregateWindow(usageStatsManager, todayStartMs, nowMs, appByPackage)
            val sevenDayStats = aggregateWindow(usageStatsManager, sevenDaysStartMs, nowMs, appByPackage)
            val thirtyDayStats = aggregateWindow(usageStatsManager, thirtyDaysStartMs, nowMs, appByPackage)

            val past24Total = aggregateWindow(usageStatsManager, past24hStartMs, nowMs, appByPackage)
                .sumOf { it.totalTimeMs }
            val prev24Total = aggregateWindow(usageStatsManager, prev24hStartMs, past24hStartMs, appByPackage)
                .sumOf { it.totalTimeMs }

            val changePct = if (prev24Total > 0L) {
                (((past24Total - prev24Total).toDouble() / prev24Total.toDouble()) * 100.0).toInt()
                    .coerceIn(-99, 999)
            } else {
                0
            }

            val dailyPoints = (6 downTo 0).map { offset ->
                val day = LocalDate.now(zone).minusDays(offset.toLong())
                val start = day.atStartOfDay(zone).toInstant().toEpochMilli()
                val end = if (offset == 0) {
                    nowMs
                } else {
                    day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                }
                val dayApps = aggregateWindow(usageStatsManager, start, end, appByPackage)
                val prodMs = dayApps.filter { it.category == AppCategory.PRODUCTIVITY }.sumOf { it.totalTimeMs }
                val otherMs = dayApps.filter { it.category == AppCategory.OTHER }.sumOf { it.totalTimeMs }
                DailyUsagePoint(
                    dayLabel = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                    totalMs = prodMs + otherMs,
                    productivityMs = prodMs,
                    otherMs = otherMs,
                )
            }

            val sevenProd = sevenDayStats.filter { it.category == AppCategory.PRODUCTIVITY }.sumOf { it.totalTimeMs }
            val sevenTotal = sevenDayStats.sumOf { it.totalTimeMs }
            val ratio = if (sevenTotal > 0L) (sevenProd.toFloat() / sevenTotal.toFloat()).coerceIn(0f, 1f) else 0f

            UsageAnalyticsSummary(
                dailyPoints = dailyPoints,
                changePercentVsPast24h = changePct,
                todayApps = todayStats,
                sevenDayApps = sevenDayStats,
                thirtyDayApps = thirtyDayStats,
                productivityRatio = ratio,
                hasPermission = true,
            )
        }

    private fun aggregateWindow(
        manager: UsageStatsManager,
        startMs: Long,
        endMs: Long,
        appByPackage: Map<String, AppInfo>,
    ): List<AppUsageStat> {
        val rawMap = runCatching {
            manager.queryAndAggregateUsageStats(startMs, endMs)
        }.getOrNull() ?: return emptyList()

        return rawMap.values
            .asSequence()
            .filter { it.packageName != context.packageName && it.totalTimeInForeground >= 60_000L }
            .mapNotNull { stat ->
                val info = appByPackage[stat.packageName] ?: return@mapNotNull null
                AppUsageStat(
                    packageName = stat.packageName,
                    label = info.label,
                    totalTimeMs = stat.totalTimeInForeground,
                    category = info.category,
                )
            }
            .sortedByDescending { it.totalTimeMs }
            .toList()
    }
}
