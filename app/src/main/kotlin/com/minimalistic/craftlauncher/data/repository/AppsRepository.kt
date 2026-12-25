package com.minimalistic.craftlauncher.data.repository

import com.minimalistic.craftlauncher.data.model.AppInfo
import kotlinx.coroutines.flow.Flow

/**
 * Offline source of truth for launchable apps installed on the device.
 */
interface AppsRepository {
    suspend fun getInstalledApps(): List<AppInfo>

    fun observePackageChanges(): Flow<Unit>

    fun launchApp(app: AppInfo): Boolean

    fun openAppInfo(packageName: String): Boolean

    fun requestUninstall(packageName: String): Boolean

    fun isDefaultLauncher(): Boolean

    fun openHomeSettings(): Boolean

    fun openWallpaperPicker(): Boolean

    fun openClockApp(): Boolean

    fun openCalendarApp(): Boolean
}
