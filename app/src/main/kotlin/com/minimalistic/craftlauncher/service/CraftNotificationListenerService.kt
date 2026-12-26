package com.minimalistic.craftlauncher.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.minimalistic.craftlauncher.MainActivity
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.local.NotificationDbHelper
import com.minimalistic.craftlauncher.data.model.FilteredNotificationItem
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.repository.DataStorePreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Local NotificationListenerService that captures and silences notifications from user-selected
 * distracting apps into an on-device SQLite inbox.
 */
class CraftNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var prefsRepository: DataStorePreferencesRepository
    private lateinit var dbHelper: NotificationDbHelper

    @Volatile
    private var currentPrefs: LauncherPreferences = LauncherPreferences()

    override fun onListenerConnected() {
        super.onListenerConnected()
        prefsRepository = DataStorePreferencesRepository(applicationContext)
        dbHelper = NotificationDbHelper.getInstance(applicationContext)

        serviceScope.launch {
            prefsRepository.preferences.collectLatest { prefs ->
                currentPrefs = prefs
                updateOngoingStatusNotification(prefs)
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val prefs = currentPrefs
        if (!prefs.notificationFilterEnabled) return
        if (sbn.packageName == applicationContext.packageName) return
        if (sbn.isOngoing) return
        if (sbn.packageName !in prefs.filteredNotificationPackages) return

        val extras = sbn.notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val appLabel = runCatching {
            val info = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(sbn.packageName)

        dbHelper.insert(
            FilteredNotificationItem(
                packageName = sbn.packageName,
                appLabel = appLabel,
                title = title.ifEmpty { appLabel },
                text = text,
                timestampMs = sbn.postTime,
            ),
        )

        runCatching { cancelNotification(sbn.key) }
    }

    private fun updateOngoingStatusNotification(prefs: LauncherPreferences) {
        val manager = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (!prefs.notificationFilterEnabled || !prefs.notificationOngoingSummary) {
            manager.cancel(ONGOING_NOTIFICATION_ID)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Notification Filter Status",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Shows when Minimalistic Craft Launcher notification filter is active"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)

        val openIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            Intent(applicationContext, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val appCount = prefs.filteredNotificationPackages.size
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentTitle("Notification Filter Active")
            .setContentText("Silencing $appCount selected app(s) locally")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .build()

        manager.notify(ONGOING_NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private companion object {
        const val CHANNEL_ID = "craft_notif_filter_status"
        const val ONGOING_NOTIFICATION_ID = 4001
    }
}
