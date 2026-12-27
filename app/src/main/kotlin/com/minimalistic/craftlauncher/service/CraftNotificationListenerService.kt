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
import com.minimalistic.craftlauncher.data.model.ActiveMediaSnapshot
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
 * Local NotificationListenerService that:
 * - Captures and silences notifications from user-selected distracting apps into an on-device SQLite inbox
 * - Publishes active notification badge counts per package locally
 * - Tracks current & recently paused/dismissed media notification metadata for the unified Punch-Hole Hub & Media Widget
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
        refreshBadgeCounts()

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
        refreshBadgeCounts()

        val extras = sbn.notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val isMediaNotif = sbn.notification.category == Notification.CATEGORY_TRANSPORT ||
            extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true
        if (isMediaNotif && (title.isNotBlank() || text.isNotBlank())) {
            val appLabel = resolveLabel(sbn.packageName)
            WellbeingRuntimeState.updateActiveMedia(
                ActiveMediaSnapshot(
                    packageName = sbn.packageName,
                    appLabel = appLabel,
                    title = title,
                    artist = text,
                    isPlaying = sbn.isOngoing,
                    timestampMs = sbn.postTime,
                ),
            )
        }

        if (!prefs.notificationFilterEnabled) return
        if (sbn.packageName == applicationContext.packageName) return
        if (sbn.isOngoing) return
        if (sbn.packageName !in prefs.filteredNotificationPackages) return

        val appLabel = resolveLabel(sbn.packageName)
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

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        refreshBadgeCounts()
        if (sbn != null) {
            val extras = sbn.notification.extras
            val isMediaNotif = sbn.notification.category == Notification.CATEGORY_TRANSPORT ||
                extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true
            if (isMediaNotif) {
                WellbeingRuntimeState.markMediaPausedIfSame(sbn.packageName)
            }
        }
    }

    private fun refreshBadgeCounts() {
        runCatching {
            val counts = HashMap<String, Int>()
            activeNotifications?.forEach { notif ->
                if (notif.packageName != applicationContext.packageName && !notif.isOngoing) {
                    counts[notif.packageName] = (counts[notif.packageName] ?: 0) + 1
                }
            }
            WellbeingRuntimeState.updatePackageNotificationCounts(counts)
        }
    }

    private fun resolveLabel(pkg: String): String =
        runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(pkg)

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
