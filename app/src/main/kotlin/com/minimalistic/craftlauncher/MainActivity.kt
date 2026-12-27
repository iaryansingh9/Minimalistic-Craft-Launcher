package com.minimalistic.craftlauncher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.minimalistic.craftlauncher.data.local.NotificationDbHelper
import com.minimalistic.craftlauncher.data.repository.AndroidUsageStatsRepository
import com.minimalistic.craftlauncher.data.repository.DataStorePreferencesRepository
import com.minimalistic.craftlauncher.data.repository.PackageManagerAppsRepository
import com.minimalistic.craftlauncher.ui.LauncherApp
import com.minimalistic.craftlauncher.ui.launcher.LauncherViewModel
import com.minimalistic.craftlauncher.util.AppWidgetHostManager

class MainActivity : ComponentActivity() {

    private val appsRepository by lazy { PackageManagerAppsRepository(applicationContext) }
    private val preferencesRepository by lazy { DataStorePreferencesRepository(applicationContext) }
    private val usageStatsRepository by lazy { AndroidUsageStatsRepository(applicationContext) }
    private val notificationDb by lazy { NotificationDbHelper.getInstance(applicationContext) }
    private val widgetHostManager by lazy { AppWidgetHostManager(applicationContext) }

    private val viewModel: LauncherViewModel by viewModels {
        LauncherViewModel.Factory(
            appsRepository = appsRepository,
            preferencesRepository = preferencesRepository,
            usageStatsRepository = usageStatsRepository,
            filteredNotificationsFlow = notificationDb.notifications,
            onClearNotificationsCallback = { notificationDb.clearAll() },
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LauncherApp(
                viewModel = viewModel,
                widgetHostManager = widgetHostManager,
            )
        }
    }

    override fun onStart() {
        super.onStart()
        widgetHostManager.startListening()
    }

    override fun onStop() {
        super.onStop()
        widgetHostManager.stopListening()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.onHomeButtonPressed()
        }
    }
}
