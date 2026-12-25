package com.minimalistic.craftlauncher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.minimalistic.craftlauncher.data.repository.DataStorePreferencesRepository
import com.minimalistic.craftlauncher.data.repository.PackageManagerAppsRepository
import com.minimalistic.craftlauncher.ui.LauncherApp
import com.minimalistic.craftlauncher.ui.launcher.LauncherViewModel
import com.minimalistic.craftlauncher.util.AppIconLoader

class MainActivity : ComponentActivity() {

    private val appsRepository by lazy { PackageManagerAppsRepository(applicationContext) }
    private val preferencesRepository by lazy { DataStorePreferencesRepository(applicationContext) }
    private val iconLoader by lazy { AppIconLoader(applicationContext) }

    private val viewModel: LauncherViewModel by viewModels {
        LauncherViewModel.Factory(appsRepository, preferencesRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LauncherApp(
                viewModel = viewModel,
                iconLoader = iconLoader,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Pressing the system Home button while already in the launcher collapses Drawer/Settings back to Home
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.onHomeButtonPressed()
        }
    }
}
