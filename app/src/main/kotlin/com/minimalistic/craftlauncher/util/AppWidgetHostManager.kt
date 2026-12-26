package com.minimalistic.craftlauncher.util

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * Local wrapper around Android's AppWidgetHost & AppWidgetManager so users can embed native
 * Android app widgets completely offline on the Minimalistic Craft Launcher Home Screen.
 */
class AppWidgetHostManager(context: Context) {

    private val appContext = context.applicationContext
    private val host = AppWidgetHost(appContext, HOST_ID)
    private val manager: AppWidgetManager? = runCatching { AppWidgetManager.getInstance(appContext) }.getOrNull()

    fun startListening() {
        runCatching { host.startListening() }
    }

    fun stopListening() {
        runCatching { host.stopListening() }
    }

    fun getInstalledProviders(): List<AppWidgetProviderInfo> {
        return runCatching {
            manager?.installedProviders.orEmpty()
                .sortedBy { it.loadLabel(appContext.packageManager).lowercase() }
        }.getOrDefault(emptyList())
    }

    fun loadProviderLabel(info: AppWidgetProviderInfo): String {
        return runCatching { info.loadLabel(appContext.packageManager) }.getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: info.provider.packageName
    }

    fun findProvider(packageName: String, className: String): AppWidgetProviderInfo? {
        val target = ComponentName(packageName, className)
        return getInstalledProviders().firstOrNull { it.provider == target }
    }

    fun allocateAppWidgetId(): Int = host.allocateAppWidgetId()

    fun bindAppWidgetIfAllowed(appWidgetId: Int, provider: ComponentName): Boolean {
        return runCatching {
            manager?.bindAppWidgetIdIfAllowed(appWidgetId, provider) ?: false
        }.getOrDefault(false)
    }

    fun createBindIntent(appWidgetId: Int, provider: ComponentName): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
        }
    }

    fun createConfigureIntent(provider: AppWidgetProviderInfo, appWidgetId: Int): Intent? {
        val configureComponent = provider.configure ?: return null
        return Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            component = configureComponent
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
    }

    fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        return runCatching { manager?.getAppWidgetInfo(appWidgetId) }.getOrNull()
    }

    fun createHostView(appWidgetId: Int, info: AppWidgetProviderInfo): AppWidgetHostView? {
        return runCatching {
            host.createView(appContext, appWidgetId, info).apply {
                setAppWidget(appWidgetId, info)
            }
        }.getOrNull()
    }

    fun deleteAppWidgetId(appWidgetId: Int) {
        runCatching { host.deleteAppWidgetId(appWidgetId) }
    }

    private companion object {
        const val HOST_ID = 0x43524146 // "CRAF"
    }
}
