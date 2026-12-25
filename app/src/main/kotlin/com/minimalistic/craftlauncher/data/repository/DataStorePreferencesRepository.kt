package com.minimalistic.craftlauncher.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.minimalistic.craftlauncher.data.model.ClockFormat
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "minimalistic_craft_launcher_prefs",
)

class DataStorePreferencesRepository(
    private val context: Context,
) : PreferencesRepository {

    private object Keys {
        val PINNED_PACKAGES = stringPreferencesKey("pinned_packages_order")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CLOCK_FORMAT = stringPreferencesKey("clock_format")
        val SHOW_DOCK_LABELS = booleanPreferencesKey("show_dock_labels")
        val AUTO_FOCUS_SEARCH = booleanPreferencesKey("auto_focus_search")
    }

    override val preferences: Flow<LauncherPreferences> = context.launcherDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val pinned = decodePinnedPackages(prefs[Keys.PINNED_PACKAGES])
            val gridColumns = (prefs[Keys.GRID_COLUMNS] ?: LauncherPreferences.DEFAULT_GRID_COLUMNS)
                .coerceIn(LauncherPreferences.MIN_GRID_COLUMNS, LauncherPreferences.MAX_GRID_COLUMNS)
            val themeMode = prefs[Keys.THEME_MODE]
                ?.let { raw -> runCatching { ThemeMode.valueOf(raw) }.getOrNull() }
                ?: ThemeMode.SYSTEM
            val clockFormat = prefs[Keys.CLOCK_FORMAT]
                ?.let { raw -> runCatching { ClockFormat.valueOf(raw) }.getOrNull() }
                ?: ClockFormat.SYSTEM
            val showDockLabels = prefs[Keys.SHOW_DOCK_LABELS] ?: true
            val autoFocusSearch = prefs[Keys.AUTO_FOCUS_SEARCH] ?: false

            LauncherPreferences(
                pinnedPackages = pinned,
                gridColumns = gridColumns,
                themeMode = themeMode,
                clockFormat = clockFormat,
                showDockLabels = showDockLabels,
                autoFocusSearch = autoFocusSearch,
            )
        }

    override suspend fun togglePinApp(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = decodePinnedPackages(prefs[Keys.PINNED_PACKAGES]).toMutableList()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                current.add(packageName)
            }
            prefs[Keys.PINNED_PACKAGES] = encodePinnedPackages(current)
        }
    }

    override suspend fun removePinnedApp(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = decodePinnedPackages(prefs[Keys.PINNED_PACKAGES])
            if (current.contains(packageName)) {
                prefs[Keys.PINNED_PACKAGES] = encodePinnedPackages(current.filterNot { it == packageName })
            }
        }
    }

    override suspend fun pruneMissingPackages(installedPackageNames: Set<String>) {
        if (installedPackageNames.isEmpty()) return
        context.launcherDataStore.edit { prefs ->
            val current = decodePinnedPackages(prefs[Keys.PINNED_PACKAGES])
            val pruned = current.filter { it in installedPackageNames }
            if (pruned.size != current.size) {
                prefs[Keys.PINNED_PACKAGES] = encodePinnedPackages(pruned)
            }
        }
    }

    override suspend fun setGridColumns(columns: Int) {
        val clamped = columns.coerceIn(
            LauncherPreferences.MIN_GRID_COLUMNS,
            LauncherPreferences.MAX_GRID_COLUMNS,
        )
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.GRID_COLUMNS] = clamped
        }
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }

    override suspend fun setClockFormat(clockFormat: ClockFormat) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.CLOCK_FORMAT] = clockFormat.name
        }
    }

    override suspend fun setShowDockLabels(show: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SHOW_DOCK_LABELS] = show
        }
    }

    override suspend fun setAutoFocusSearch(autoFocus: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.AUTO_FOCUS_SEARCH] = autoFocus
        }
    }

    override suspend fun resetPreferences() {
        context.launcherDataStore.edit { prefs ->
            prefs.clear()
        }
    }

    internal companion object {
        private const val DELIMITER = ","

        fun decodePinnedPackages(raw: String?): List<String> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(DELIMITER)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
        }

        fun encodePinnedPackages(packages: List<String>): String {
            return packages.distinct().joinToString(DELIMITER)
        }
    }
}
