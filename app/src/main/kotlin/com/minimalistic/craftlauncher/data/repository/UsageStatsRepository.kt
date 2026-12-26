package com.minimalistic.craftlauncher.data.repository

import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.PermissionStatus
import com.minimalistic.craftlauncher.data.model.UsageAnalyticsSummary

interface UsageStatsRepository {
    fun getPermissionStatus(): PermissionStatus

    suspend fun getUsageSummary(installedApps: List<AppInfo>): UsageAnalyticsSummary
}
