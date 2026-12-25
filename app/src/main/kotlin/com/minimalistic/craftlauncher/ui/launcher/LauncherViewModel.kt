package com.minimalistic.craftlauncher.ui.launcher

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.ClockFormat
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.ThemeMode
import com.minimalistic.craftlauncher.data.repository.AppsRepository
import com.minimalistic.craftlauncher.data.repository.PreferencesRepository
import com.minimalistic.craftlauncher.util.LauncherUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LauncherViewModel(
    private val appsRepository: AppsRepository,
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    private val searchQuery = MutableStateFlow("")
    private val selectedAppForMenu = MutableStateFlow<AppInfo?>(null)
    private val isDrawerOpen = MutableStateFlow(false)
    private val isSettingsOpen = MutableStateFlow(false)
    private val isDefaultLauncher = MutableStateFlow(appsRepository.isDefaultLauncher())
    private val isLoading = MutableStateFlow(true)

    private val _events = MutableSharedFlow<LauncherEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<LauncherEvent> = _events.asSharedFlow()

    val uiState: StateFlow<LauncherUiState> = combine(
        installedApps,
        preferencesRepository.preferences,
        searchQuery,
        selectedAppForMenu,
        isDrawerOpen,
        isSettingsOpen,
        isDefaultLauncher,
        isLoading,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val apps = values[0] as List<AppInfo>
        val prefs = values[1] as LauncherPreferences
        val query = values[2] as String
        val menuApp = values[3] as AppInfo?
        val drawerOpen = values[4] as Boolean
        val settingsOpen = values[5] as Boolean
        val isDefault = values[6] as Boolean
        val loading = values[7] as Boolean

        val filtered = LauncherUtils.filterApps(apps, query)
        val pinned = LauncherUtils.resolvePinnedApps(apps, prefs.pinnedPackages)
        val sectionIndices = LauncherUtils.buildSectionIndices(filtered)

        LauncherUiState(
            installedApps = apps,
            filteredApps = filtered,
            pinnedApps = pinned,
            pinnedPackageSet = prefs.pinnedPackages.toSet(),
            sectionIndices = sectionIndices,
            searchQuery = query,
            preferences = prefs,
            selectedAppForMenu = menuApp,
            isDrawerOpen = drawerOpen,
            isSettingsOpen = settingsOpen,
            isDefaultLauncher = isDefault,
            isLoading = loading,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState(isDefaultLauncher = isDefaultLauncher.value),
    )

    init {
        refreshInstalledApps()
        viewModelScope.launch {
            appsRepository.observePackageChanges().collect {
                refreshInstalledApps()
                refreshDefaultLauncherStatus()
            }
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val apps = appsRepository.getInstalledApps()
            installedApps.value = apps
            isLoading.value = false
            val validPackages = apps.map { it.packageName }.toSet()
            if (validPackages.isNotEmpty()) {
                preferencesRepository.pruneMissingPackages(validPackages)
            }
        }
    }

    fun refreshDefaultLauncherStatus() {
        isDefaultLauncher.value = appsRepository.isDefaultLauncher()
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun clearSearch() {
        searchQuery.value = ""
    }

    fun openDrawer() {
        isDrawerOpen.value = true
    }

    fun closeDrawer() {
        isDrawerOpen.value = false
        searchQuery.value = ""
    }

    fun setDrawerOpenState(open: Boolean) {
        isDrawerOpen.value = open
        if (!open) {
            searchQuery.value = ""
        }
    }

    fun openSettings() {
        selectedAppForMenu.value = null
        isSettingsOpen.value = true
    }

    fun closeSettings() {
        isSettingsOpen.value = false
    }

    fun onHomeButtonPressed() {
        selectedAppForMenu.value = null
        isSettingsOpen.value = false
        isDrawerOpen.value = false
        searchQuery.value = ""
    }

    fun openAppOptions(app: AppInfo) {
        selectedAppForMenu.value = app
    }

    fun dismissAppOptions() {
        selectedAppForMenu.value = null
    }

    fun launchApp(app: AppInfo) {
        val launched = appsRepository.launchApp(app)
        if (launched) {
            if (isDrawerOpen.value) {
                isDrawerOpen.value = false
                searchQuery.value = ""
            }
        } else {
            _events.tryEmit(LauncherEvent.ShowMessage("Unable to open ${app.label}"))
        }
    }

    fun launchTopSearchMatch() {
        val topMatch = uiState.value.filteredApps.firstOrNull() ?: return
        launchApp(topMatch)
    }

    fun togglePinApp(app: AppInfo) {
        viewModelScope.launch {
            val wasPinned = app.packageName in uiState.value.pinnedPackageSet
            preferencesRepository.togglePinApp(app.packageName)
            selectedAppForMenu.value = null
            _events.tryEmit(
                LauncherEvent.ShowMessage(
                    if (wasPinned) {
                        "Removed ${app.label} from Home Screen"
                    } else {
                        "Pinned ${app.label} to Home Screen"
                    },
                ),
            )
        }
    }

    fun openAppInfo(app: AppInfo) {
        selectedAppForMenu.value = null
        if (!appsRepository.openAppInfo(app.packageName)) {
            _events.tryEmit(LauncherEvent.ShowMessage("App info unavailable"))
        }
    }

    fun requestUninstall(app: AppInfo) {
        selectedAppForMenu.value = null
        if (!app.canUninstall) {
            _events.tryEmit(LauncherEvent.ShowMessage("${app.label} is a pre-installed system app"))
            return
        }
        if (!appsRepository.requestUninstall(app.packageName)) {
            _events.tryEmit(LauncherEvent.ShowMessage("Unable to start uninstall"))
        }
    }

    fun setGridColumns(columns: Int) {
        viewModelScope.launch {
            preferencesRepository.setGridColumns(columns)
        }
    }

    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(themeMode)
        }
    }

    fun setClockFormat(clockFormat: ClockFormat) {
        viewModelScope.launch {
            preferencesRepository.setClockFormat(clockFormat)
        }
    }

    fun setShowDockLabels(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setShowDockLabels(show)
        }
    }

    fun setAutoFocusSearch(autoFocus: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoFocusSearch(autoFocus)
        }
    }

    fun resetPreferences() {
        viewModelScope.launch {
            preferencesRepository.resetPreferences()
            _events.tryEmit(LauncherEvent.ShowMessage("Preferences reset to defaults"))
        }
    }

    fun openHomeSettings() {
        if (!appsRepository.openHomeSettings()) {
            _events.tryEmit(LauncherEvent.ShowMessage("Open system Settings → Apps → Default apps"))
        }
    }

    fun openWallpaperPicker() {
        if (!appsRepository.openWallpaperPicker()) {
            _events.tryEmit(LauncherEvent.ShowMessage("No wallpaper picker found"))
        }
    }

    fun openClockApp() {
        appsRepository.openClockApp()
    }

    fun openCalendarApp() {
        appsRepository.openCalendarApp()
    }

    sealed interface LauncherEvent {
        data class ShowMessage(val message: String) : LauncherEvent
    }

    class Factory(
        private val appsRepository: AppsRepository,
        private val preferencesRepository: PreferencesRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LauncherViewModel(appsRepository, preferencesRepository) as T
        }
    }
}
