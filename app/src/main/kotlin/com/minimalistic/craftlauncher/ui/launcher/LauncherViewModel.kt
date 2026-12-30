package com.minimalistic.craftlauncher.ui.launcher

import android.view.KeyEvent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.minimalistic.craftlauncher.data.model.ActiveMediaSnapshot
import com.minimalistic.craftlauncher.data.model.AppFolderRecord
import com.minimalistic.craftlauncher.data.model.AppIconOverride
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.AppShortcutInfo
import com.minimalistic.craftlauncher.data.model.BlockedAppEntry
import com.minimalistic.craftlauncher.data.model.BlockingSchedule
import com.minimalistic.craftlauncher.data.model.BuiltInWidgetType
import com.minimalistic.craftlauncher.data.model.CameraRingVisibility
import com.minimalistic.craftlauncher.data.model.ChargingAnimationStyle
import com.minimalistic.craftlauncher.data.model.ClockFormat
import com.minimalistic.craftlauncher.data.model.ClockRingShape
import com.minimalistic.craftlauncher.data.model.ClockStyle
import com.minimalistic.craftlauncher.data.model.ClockWeightOption
import com.minimalistic.craftlauncher.data.model.DateFormatStyle
import com.minimalistic.craftlauncher.data.model.DeviceContactMatch
import com.minimalistic.craftlauncher.data.model.DeviceFileMatch
import com.minimalistic.craftlauncher.data.model.DrawerLayoutMode
import com.minimalistic.craftlauncher.data.model.DrawerSearchPlacement
import com.minimalistic.craftlauncher.data.model.FavoritesDisplayMode
import com.minimalistic.craftlauncher.data.model.FilteredNotificationItem
import com.minimalistic.craftlauncher.data.model.FloatingBarStyle
import com.minimalistic.craftlauncher.data.model.FolderDrawerPlacement
import com.minimalistic.craftlauncher.data.model.FolderIconStyle
import com.minimalistic.craftlauncher.data.model.FolderOpenStyle
import com.minimalistic.craftlauncher.data.model.FontFamilyOption
import com.minimalistic.craftlauncher.data.model.FontSizeScale
import com.minimalistic.craftlauncher.data.model.GestureAction
import com.minimalistic.craftlauncher.data.model.GestureActionType
import com.minimalistic.craftlauncher.data.model.HabitEntry
import com.minimalistic.craftlauncher.data.model.HomeRingMode
import com.minimalistic.craftlauncher.data.model.HomeSearchPlacement
import com.minimalistic.craftlauncher.data.model.HostedWidgetRecord
import com.minimalistic.craftlauncher.data.model.IconPackMode
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.PermissionStatus
import com.minimalistic.craftlauncher.data.model.QuickButtonAction
import com.minimalistic.craftlauncher.data.model.SearchBarMode
import com.minimalistic.craftlauncher.data.model.SearchEngine
import com.minimalistic.craftlauncher.data.model.ThemeMode
import com.minimalistic.craftlauncher.data.model.TimeOverAction
import com.minimalistic.craftlauncher.data.model.UsageAnalyticsSummary
import com.minimalistic.craftlauncher.data.model.WallpaperPreset
import com.minimalistic.craftlauncher.data.model.WidgetSize
import com.minimalistic.craftlauncher.data.repository.AppsRepository
import com.minimalistic.craftlauncher.data.repository.PreferencesRepository
import com.minimalistic.craftlauncher.data.repository.SwipeLaunchDirection
import com.minimalistic.craftlauncher.data.repository.UsageStatsRepository
import com.minimalistic.craftlauncher.service.WellbeingRuntimeState
import com.minimalistic.craftlauncher.ui.components.AppLockSecurity
import com.minimalistic.craftlauncher.util.LauncherUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class LauncherViewModel(
    private val appsRepository: AppsRepository,
    private val preferencesRepository: PreferencesRepository,
    private val usageStatsRepository: UsageStatsRepository? = null,
    private val filteredNotificationsFlow: Flow<List<FilteredNotificationItem>> = flowOf(emptyList()),
    private val onClearNotificationsCallback: () -> Unit = {},
) : ViewModel() {

    private val installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    private val searchQuery = MutableStateFlow("")
    private val contactResults = MutableStateFlow<List<DeviceContactMatch>>(emptyList())
    private val fileResults = MutableStateFlow<List<DeviceFileMatch>>(emptyList())
    private val shortcutResults = MutableStateFlow<List<AppShortcutInfo>>(emptyList())
    private val folderBrowser = MutableStateFlow<FolderBrowserState?>(null)
    private val selectedAppForMenu = MutableStateFlow<AppInfo?>(null)
    private val selectedAppShortcuts = MutableStateFlow<List<AppShortcutInfo>>(emptyList())
    private val pendingLockedApp = MutableStateFlow<AppInfo?>(null)
    private val mindfulPromptApp = MutableStateFlow<AppInfo?>(null)
    private val blockedIntercept = MutableStateFlow<LauncherUtils.ActiveBlockResult?>(null)
    private val isDrawerOpen = MutableStateFlow(false)
    private val isWidgetsDrawerOpen = MutableStateFlow(false)
    private val openDrawerWithKeyboard = MutableStateFlow(false)
    private val activeSubScreen = MutableStateFlow<LauncherSubScreen?>(null)
    private val isDefaultLauncher = MutableStateFlow(appsRepository.isDefaultLauncher())
    private val isLoading = MutableStateFlow(true)
    private val isPreferencesLoaded = MutableStateFlow(false)
    private val permissionStatus = MutableStateFlow(
        usageStatsRepository?.getPermissionStatus() ?: PermissionStatus(),
    )
    private val usageSummary = MutableStateFlow(UsageAnalyticsSummary())

    private var initialOnboardingChecked = false
    private var unifiedSearchJob: Job? = null

    private val _events = MutableSharedFlow<LauncherEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<LauncherEvent> = _events.asSharedFlow()

    private val preferencesStream = preferencesRepository.preferences.onEach { prefs ->
        isPreferencesLoaded.value = true
        if (!initialOnboardingChecked) {
            initialOnboardingChecked = true
            if (!prefs.onboardingCompleted) {
                activeSubScreen.value = LauncherSubScreen.ONBOARDING
            }
        }
    }

    private data class CoreUiTuple(
        val apps: List<AppInfo>,
        val prefs: LauncherPreferences,
        val query: String,
        val menuApp: AppInfo?,
        val menuShortcuts: List<AppShortcutInfo>,
        val lockedApp: AppInfo?,
        val mindfulApp: AppInfo?,
        val blockResult: LauncherUtils.ActiveBlockResult?,
    )

    private data class NavStatusTuple(
        val drawerOpen: Boolean,
        val widgetsDrawerOpen: Boolean,
        val drawerKeyboard: Boolean,
        val subScreen: LauncherSubScreen?,
        val isDefault: Boolean,
        val loading: Boolean,
        val prefsLoaded: Boolean,
        val perms: PermissionStatus,
    )

    private data class SearchExtrasTuple(
        val contacts: List<DeviceContactMatch>,
        val files: List<DeviceFileMatch>,
        val shortcuts: List<AppShortcutInfo>,
        val browser: FolderBrowserState?,
        val usage: UsageAnalyticsSummary,
        val notifs: List<FilteredNotificationItem>,
        val badgeCounts: Map<String, Int>,
        val media: ActiveMediaSnapshot,
    )

    private val coreFlow = combine(
        installedApps,
        preferencesStream,
        searchQuery,
        selectedAppForMenu,
        selectedAppShortcuts,
        pendingLockedApp,
        mindfulPromptApp,
        blockedIntercept,
    ) { vals ->
        @Suppress("UNCHECKED_CAST")
        CoreUiTuple(
            apps = vals[0] as List<AppInfo>,
            prefs = vals[1] as LauncherPreferences,
            query = vals[2] as String,
            menuApp = vals[3] as AppInfo?,
            menuShortcuts = vals[4] as List<AppShortcutInfo>,
            lockedApp = vals[5] as AppInfo?,
            mindfulApp = vals[6] as AppInfo?,
            blockResult = vals[7] as LauncherUtils.ActiveBlockResult?,
        )
    }

    private val navFlow = combine(
        isDrawerOpen,
        isWidgetsDrawerOpen,
        openDrawerWithKeyboard,
        activeSubScreen,
        isDefaultLauncher,
        isLoading,
        isPreferencesLoaded,
        permissionStatus,
    ) { vals ->
        NavStatusTuple(
            drawerOpen = vals[0] as Boolean,
            widgetsDrawerOpen = vals[1] as Boolean,
            drawerKeyboard = vals[2] as Boolean,
            subScreen = vals[3] as LauncherSubScreen?,
            isDefault = vals[4] as Boolean,
            loading = vals[5] as Boolean,
            prefsLoaded = vals[6] as Boolean,
            perms = vals[7] as PermissionStatus,
        )
    }

    private val extrasFlow = combine(
        contactResults,
        fileResults,
        shortcutResults,
        folderBrowser,
        usageSummary,
        filteredNotificationsFlow,
        WellbeingRuntimeState.packageNotificationCounts,
        WellbeingRuntimeState.activeMedia,
    ) { vals ->
        @Suppress("UNCHECKED_CAST")
        SearchExtrasTuple(
            contacts = vals[0] as List<DeviceContactMatch>,
            files = vals[1] as List<DeviceFileMatch>,
            shortcuts = vals[2] as List<AppShortcutInfo>,
            browser = vals[3] as FolderBrowserState?,
            usage = vals[4] as UsageAnalyticsSummary,
            notifs = vals[5] as List<FilteredNotificationItem>,
            badgeCounts = vals[6] as Map<String, Int>,
            media = vals[7] as ActiveMediaSnapshot,
        )
    }

    val uiState: StateFlow<LauncherUiState> = combine(coreFlow, navFlow, extrasFlow) { core, nav, ext ->
        val rawApps = core.apps
        val prefs = core.prefs

        // Apply custom local renames cleanly while preserving original labels for restore
        val displayApps = if (prefs.renamedApps.isEmpty()) {
            rawApps
        } else {
            rawApps.map { app ->
                val custom = prefs.renamedApps[app.packageName]
                if (custom.isNullOrBlank()) {
                    app
                } else {
                    app.copy(label = custom, originalLabel = app.originalLabel)
                }
            }.sortedWith(
                compareBy<AppInfo> { it.label.lowercase() }
                    .thenBy { it.label }
                    .thenBy { it.packageName },
            )
        }

        val visibleDrawerApps = displayApps.filter { app ->
            app.packageName !in prefs.hiddenPackages &&
                (!prefs.hideLockedAppsInDrawer || app.packageName !in prefs.lockedPackages)
        }
        val filtered = LauncherUtils.filterApps(visibleDrawerApps, core.query)
        val recent = LauncherUtils.getRecentlyInstalledApps(visibleDrawerApps)
        val pinned = LauncherUtils.resolvePinnedApps(displayApps, prefs.pinnedPackages)
        val sectionIndices = LauncherUtils.buildSectionIndices(filtered)

        LauncherUiState(
            installedApps = displayApps,
            visibleDrawerApps = visibleDrawerApps,
            filteredApps = filtered,
            recentlyInstalledApps = recent,
            pinnedApps = pinned,
            pinnedPackageSet = prefs.pinnedPackages.toSet(),
            activeFolders = prefs.appFolders,
            sectionIndices = sectionIndices,
            searchQuery = core.query,
            contactSearchResults = ext.contacts,
            fileSearchResults = ext.files,
            shortcutSearchResults = ext.shortcuts,
            folderBrowser = ext.browser,
            preferences = prefs,
            isPreferencesLoaded = nav.prefsLoaded,
            selectedAppForMenu = core.menuApp,
            selectedAppShortcuts = core.menuShortcuts,
            pendingLockedApp = core.lockedApp,
            mindfulPromptApp = core.mindfulApp,
            blockedIntercept = core.blockResult,
            isDrawerOpen = nav.drawerOpen,
            isWidgetsDrawerOpen = nav.widgetsDrawerOpen,
            openDrawerWithKeyboard = nav.drawerKeyboard,
            activeSubScreen = nav.subScreen,
            isDefaultLauncher = nav.isDefault,
            isLoading = nav.loading,
            permissionStatus = nav.perms,
            usageSummary = ext.usage,
            filteredNotifications = ext.notifs,
            packageNotificationCounts = ext.badgeCounts,
            activeMedia = ext.media,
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

    fun refreshInstalledApps(showFeedback: Boolean = false) {
        viewModelScope.launch {
            val apps = appsRepository.getInstalledApps()
            installedApps.value = apps
            isLoading.value = false
            val validPackages = apps.map { it.packageName }.toSet()
            if (validPackages.isNotEmpty()) {
                preferencesRepository.pruneMissingPackages(validPackages)
            }
            preferencesRepository.pruneExpiredBlocks(System.currentTimeMillis())
            refreshUsageAnalytics(apps)
            if (showFeedback) {
                _events.tryEmit(LauncherEvent.ShowMessage("Refreshed ${apps.size} installed apps"))
            }
        }
    }

    fun refreshPermissionsAndUsage() {
        appsRepository.invalidateFileSearchCache()
        permissionStatus.value = usageStatsRepository?.getPermissionStatus() ?: PermissionStatus()
        if (searchQuery.value.trim().length >= 2) {
            runUnifiedSearch(searchQuery.value)
        }
        viewModelScope.launch {
            preferencesRepository.pruneExpiredBlocks(System.currentTimeMillis())
            refreshUsageAnalytics(installedApps.value)
        }
    }

    private suspend fun refreshUsageAnalytics(apps: List<AppInfo>) {
        val repo = usageStatsRepository ?: return
        permissionStatus.value = repo.getPermissionStatus()
        usageSummary.value = repo.getUsageSummary(apps)
    }

    fun refreshDefaultLauncherStatus() {
        isDefaultLauncher.value = appsRepository.isDefaultLauncher()
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
        runUnifiedSearch(query)
    }

    fun clearSearch() {
        searchQuery.value = ""
        unifiedSearchJob?.cancel()
        contactResults.value = emptyList()
        fileResults.value = emptyList()
        shortcutResults.value = emptyList()
    }

    private fun runUnifiedSearch(rawQuery: String) {
        unifiedSearchJob?.cancel()
        val q = rawQuery.trim()
        val prefs = uiState.value.preferences
        if (q.length < 2 || prefs.searchBarMode != SearchBarMode.UNIFIED_SEARCH) {
            contactResults.value = emptyList()
            fileResults.value = emptyList()
            shortcutResults.value = emptyList()
            return
        }
        unifiedSearchJob = viewModelScope.launch {
            delay(60L)
            val appsSnapshot = uiState.value.installedApps
            coroutineScope {
                val contactsDeferred = async {
                    if (prefs.searchContactsEnabled) appsRepository.searchContacts(q) else emptyList()
                }
                val filesDeferred = async {
                    if (prefs.searchFilesEnabled) appsRepository.searchLocalFiles(q) else emptyList()
                }
                val shortcutsDeferred = async {
                    if (prefs.searchShortcutsEnabled) appsRepository.searchAppShortcuts(q, appsSnapshot) else emptyList()
                }
                contactResults.value = contactsDeferred.await()
                fileResults.value = filesDeferred.await()
                shortcutResults.value = shortcutsDeferred.await()
            }
        }
    }

    fun openDrawer(focusSearch: Boolean = false) {
        isWidgetsDrawerOpen.value = false
        openDrawerWithKeyboard.value = focusSearch || uiState.value.preferences.autoFocusSearch
        isDrawerOpen.value = true
    }

    fun closeDrawer() {
        isDrawerOpen.value = false
        openDrawerWithKeyboard.value = false
        folderBrowser.value = null
        clearSearch()
    }

    fun setDrawerOpenState(open: Boolean) {
        isDrawerOpen.value = open
        if (!open) {
            openDrawerWithKeyboard.value = false
            folderBrowser.value = null
            clearSearch()
        }
    }

    fun openWidgetsDrawer(focusSearch: Boolean = false) {
        isDrawerOpen.value = false
        openDrawerWithKeyboard.value = focusSearch
        isWidgetsDrawerOpen.value = true
    }

    fun closeWidgetsDrawer() {
        isWidgetsDrawerOpen.value = false
        openDrawerWithKeyboard.value = false
        folderBrowser.value = null
        clearSearch()
    }

    private val subScreenBackStack = ArrayDeque<LauncherSubScreen>()

    fun openSubScreen(screen: LauncherSubScreen) {
        selectedAppForMenu.value = null
        val current = activeSubScreen.value
        if (current != null && current != screen) {
            subScreenBackStack.addLast(current)
        }
        activeSubScreen.value = screen
        if (screen == LauncherSubScreen.ONBOARDING ||
            screen == LauncherSubScreen.SCREEN_TIME ||
            screen == LauncherSubScreen.BLOCK_NOW ||
            screen == LauncherSubScreen.MINDFUL_DELAY ||
            screen == LauncherSubScreen.SHORT_VIDEOS ||
            screen == LauncherSubScreen.NOTIFICATION_FILTER ||
            screen == LauncherSubScreen.WIDGETS_MANAGER
        ) {
            refreshPermissionsAndUsage()
        }
    }

    fun navigateBackFromSubScreen() {
        val current = activeSubScreen.value
        if (subScreenBackStack.isNotEmpty()) {
            activeSubScreen.value = subScreenBackStack.removeLast()
        } else {
            activeSubScreen.value = when (current) {
                LauncherSubScreen.SETTINGS,
                LauncherSubScreen.ONBOARDING,
                LauncherSubScreen.HABIT_TRACKER,
                LauncherSubScreen.WIDGETS_MANAGER,
                null -> null
                else -> LauncherSubScreen.SETTINGS
            }
        }
    }

    fun openSettings() = openSubScreen(LauncherSubScreen.SETTINGS)

    fun closeSettings() {
        subScreenBackStack.clear()
        activeSubScreen.value = null
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
            subScreenBackStack.clear()
            activeSubScreen.value = null
        }
    }

    fun onHomeButtonPressed() {
        selectedAppForMenu.value = null
        pendingLockedApp.value = null
        mindfulPromptApp.value = null
        blockedIntercept.value = null
        folderBrowser.value = null
        subScreenBackStack.clear()
        activeSubScreen.value = null
        isDrawerOpen.value = false
        isWidgetsDrawerOpen.value = false
        openDrawerWithKeyboard.value = false
        clearSearch()
    }

    fun openAppOptions(app: AppInfo) {
        selectedAppForMenu.value = app
        viewModelScope.launch {
            selectedAppShortcuts.value = withContext(Dispatchers.IO) {
                appsRepository.getShortcutsForPackage(app.packageName)
            }
        }
    }

    fun dismissAppOptions() {
        selectedAppForMenu.value = null
        selectedAppShortcuts.value = emptyList()
    }

    fun launchApp(
        app: AppInfo,
        slideDirection: SwipeLaunchDirection = SwipeLaunchDirection.NONE,
    ) {
        val prefs = uiState.value.preferences
        // 1. Check active Block Now & Blocking Schedules
        val activeBlock = LauncherUtils.evaluateActiveBlock(
            packageName = app.packageName,
            appLabel = app.label,
            preferences = prefs,
        )
        if (activeBlock != null) {
            blockedIntercept.value = activeBlock
            return
        }

        // 2. Check App Lock / Private Space
        if (app.packageName in prefs.lockedPackages) {
            pendingLockedApp.value = app
            return
        }

        continueAppLaunchAfterLock(app, slideDirection)
    }

    fun verifyAppLockPin(pin: String): Boolean {
        val app = pendingLockedApp.value ?: return false
        val ok = AppLockSecurity.verifyPin(pin, uiState.value.preferences.appLockPinHash)
        if (ok) {
            pendingLockedApp.value = null
            continueAppLaunchAfterLock(app)
        }
        return ok
    }

    fun onAppLockBiometricSuccess() {
        val app = pendingLockedApp.value ?: return
        pendingLockedApp.value = null
        continueAppLaunchAfterLock(app)
    }

    fun dismissAppLockPrompt() {
        pendingLockedApp.value = null
    }

    private fun continueAppLaunchAfterLock(
        app: AppInfo,
        slideDirection: SwipeLaunchDirection = SwipeLaunchDirection.NONE,
    ) {
        val prefs = uiState.value.preferences
        if (prefs.mindfulLaunchDelayEnabled &&
            app.packageName in prefs.mindfulMonitoredPackages &&
            !WellbeingRuntimeState.isTemporarilyApproved(app.packageName)
        ) {
            mindfulPromptApp.value = app
            return
        }
        launchAppDirectly(app, slideDirection)
    }

    fun proceedAfterMindfulDelay(app: AppInfo) {
        mindfulPromptApp.value = null
        val prefs = uiState.value.preferences
        WellbeingRuntimeState.approveTemporaryAccess(
            app.packageName,
            durationMs = prefs.reminderIntervalMinutes * 60_000L + 60_000L,
        )
        launchAppDirectly(app)
    }

    fun cancelMindfulDelay() {
        mindfulPromptApp.value = null
        isDrawerOpen.value = false
        clearSearch()
    }

    fun dismissBlockedIntercept() {
        blockedIntercept.value = null
    }

    private fun launchAppDirectly(
        app: AppInfo,
        slideDirection: SwipeLaunchDirection = SwipeLaunchDirection.NONE,
    ) {
        val launched = appsRepository.launchAppWithSlide(app, slideDirection)
        if (launched) {
            if (isDrawerOpen.value || isWidgetsDrawerOpen.value) {
                isDrawerOpen.value = false
                isWidgetsDrawerOpen.value = false
                openDrawerWithKeyboard.value = false
                clearSearch()
            }
        } else {
            _events.tryEmit(LauncherEvent.ShowMessage("Unable to open ${app.label}"))
        }
    }

    fun launchTopSearchMatch() {
        val topApp = uiState.value.filteredApps.firstOrNull()
        if (topApp != null) {
            launchApp(topApp)
            return
        }
        val topFile = uiState.value.fileSearchResults.firstOrNull()
        if (topFile != null) {
            openLocalFile(topFile)
            return
        }
        val topContact = uiState.value.contactSearchResults.firstOrNull()
        if (topContact != null) {
            openContact(topContact)
            return
        }
        val query = uiState.value.searchQuery.trim()
        if (query.isNotEmpty() && uiState.value.preferences.searchWebEnabled) {
            launchWebSearch(query)
        }
    }

    fun launchShortcut(shortcut: AppShortcutInfo) {
        dismissAppOptions()
        if (!appsRepository.launchAppShortcut(shortcut.packageName, shortcut.id)) {
            appsRepository.launchPackage(shortcut.packageName)
        }
    }

    fun launchWebSearch(query: String) {
        val engine = uiState.value.preferences.searchEngine
        if (!appsRepository.openWebSearch(query, engine)) {
            _events.tryEmit(LauncherEvent.ShowMessage("No browser found for ${engine.label} search"))
        }
    }

    fun openGeminiAssistant(initialPrompt: String? = null) {
        if (!appsRepository.openGeminiAssistant(initialPrompt)) {
            _events.tryEmit(LauncherEvent.ShowMessage("Gemini / Assistant app not found"))
        }
    }

    fun openContact(contact: DeviceContactMatch) {
        if (!appsRepository.openContact(contact.lookupUri)) {
            _events.tryEmit(LauncherEvent.ShowMessage("Unable to open ${contact.displayName}"))
        }
    }

    fun openLocalFile(file: DeviceFileMatch) {
        if (file.isDirectory) {
            openFolderBrowser(file)
            return
        }
        if (!appsRepository.openLocalFile(file)) {
            _events.tryEmit(LauncherEvent.ShowMessage("No app available to open ${file.displayName}"))
        }
    }

    fun openFolderBrowser(folder: DeviceFileMatch) {
        folderBrowser.value = FolderBrowserState(folder = folder, isLoading = true)
        viewModelScope.launch {
            val items = appsRepository.listLocalFolderChildren(folder)
            if (folderBrowser.value?.folder?.id == folder.id) {
                folderBrowser.value = FolderBrowserState(
                    folder = folder,
                    children = items,
                    isLoading = false,
                )
            }
        }
    }

    fun dismissFolderBrowser() {
        folderBrowser.value = null
    }

    fun openFolderInSystemFiles(folder: DeviceFileMatch) {
        if (!appsRepository.openFolderInSystemFiles(folder)) {
            _events.tryEmit(LauncherEvent.ShowMessage("Unable to open ${folder.displayName} in Files app"))
        }
    }

    fun openAllFilesAccessSettings() {
        if (!appsRepository.openAllFilesAccessSettings()) {
            _events.tryEmit(LauncherEvent.ShowMessage("Open Android Settings -> All files access"))
        }
    }

    fun requestVoiceSearch() {
        _events.tryEmit(LauncherEvent.LaunchVoiceSearch)
    }

    fun onVoiceSearchRecognized(spokenText: String) {
        val cleaned = spokenText.trim()
        if (cleaned.isEmpty()) return
        onSearchQueryChange(cleaned)
        if (!isDrawerOpen.value && !isWidgetsDrawerOpen.value &&
            uiState.value.preferences.homeSearchPlacement != HomeSearchPlacement.BELOW_CLOCK &&
            uiState.value.preferences.homeSearchPlacement != HomeSearchPlacement.BOTTOM_REPLACE_APPS
        ) {
            openDrawer(focusSearch = false)
        }
    }

    fun toggleMediaPlayPause() { appsRepository.dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }
    fun skipMediaNext() { appsRepository.dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) }
    fun skipMediaPrevious() { appsRepository.dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) }

    fun onQuickButtonClick() {
        when (uiState.value.preferences.quickButtonAction) {
            QuickButtonAction.DRAWER -> openDrawer(focusSearch = false)
            QuickButtonAction.WIDGETS_DRAWER -> openWidgetsDrawer(focusSearch = true)
            QuickButtonAction.VOICE_SEARCH -> requestVoiceSearch()
            QuickButtonAction.ASK_GEMINI -> openGeminiAssistant()
            QuickButtonAction.NOTIFICATIONS -> executeGestureAction(GestureAction.expandNotifications())
            QuickButtonAction.NONE -> Unit
        }
    }

    fun onSwipeUpGesture() = executeGestureAction(
        uiState.value.preferences.swipeUpGesture,
        SwipeLaunchDirection.BOTTOM_TO_TOP,
    )

    fun onSwipeDownGesture() = executeGestureAction(
        uiState.value.preferences.swipeDownGesture,
        SwipeLaunchDirection.TOP_TO_BOTTOM,
    )

    fun onSwipeLeftGesture() = executeGestureAction(
        uiState.value.preferences.swipeLeftGesture,
        SwipeLaunchDirection.FROM_RIGHT,
    )

    fun onSwipeRightGesture() = executeGestureAction(
        uiState.value.preferences.swipeRightGesture,
        SwipeLaunchDirection.FROM_LEFT,
    )

    private fun executeGestureAction(
        action: GestureAction,
        slideDirection: SwipeLaunchDirection = SwipeLaunchDirection.NONE,
    ) {
        when (action.type) {
            GestureActionType.OPEN_DRAWER -> openDrawer(focusSearch = false)
            GestureActionType.OPEN_WIDGETS_DRAWER -> openWidgetsDrawer(focusSearch = true)
            GestureActionType.OPEN_SEARCH -> openDrawer(focusSearch = true)
            GestureActionType.OPEN_WIDGETS -> openSubScreen(LauncherSubScreen.WIDGETS_MANAGER)
            GestureActionType.EXPAND_NOTIFICATIONS -> {
                if (!appsRepository.expandNotificationsPanel()) {
                    WellbeingRuntimeState.requestOpenNotifications()
                }
            }
            GestureActionType.COMPLETE_HABIT -> completePrimaryHabitToday()
            GestureActionType.VOICE_SEARCH -> requestVoiceSearch()
            GestureActionType.OPEN_GEMINI -> openGeminiAssistant()
            GestureActionType.LAUNCH_APP -> {
                val pkg = action.packageName.orEmpty()
                val target = uiState.value.installedApps.firstOrNull { it.packageName == pkg }
                if (target != null) {
                    launchApp(target, slideDirection)
                } else if (pkg.isNotBlank() && appsRepository.launchPackageWithSlide(pkg, slideDirection)) {
                    // Launched package outside launcher drawer with matching slide direction
                } else {
                    _events.tryEmit(LauncherEvent.ShowMessage("App unavailable for gesture shortcut"))
                }
            }
            GestureActionType.NONE -> Unit
        }
    }

    fun completePrimaryHabitToday() {
        val habits = uiState.value.preferences.habits
        val primary = habits.firstOrNull { it.isPrimary } ?: habits.firstOrNull()
        if (primary == null) {
            openSubScreen(LauncherSubScreen.HABIT_TRACKER)
            return
        }
        val todayIso = LocalDate.now().toString()
        val willBeDone = !primary.isCompletedOn(todayIso)
        viewModelScope.launch {
            preferencesRepository.toggleHabitDate(primary.id, todayIso)
            val newRemaining = if (willBeDone) {
                (primary.remainingDays() - 1).coerceAtLeast(0)
            } else {
                primary.remainingDays() + 1
            }
            val msg = if (willBeDone) {
                "${primary.title}: Today's goal marked done (${newRemaining}d left)"
            } else {
                "${primary.title}: Today unchecked (${newRemaining}d left)"
            }
            _events.tryEmit(LauncherEvent.ShowMessage(msg))
        }
    }

    fun onDoubleTapHome() {
        if (!uiState.value.preferences.doubleTapToLock) return
        if (permissionStatus.value.accessibilityPrecision) {
            WellbeingRuntimeState.requestScreenLock()
        } else {
            _events.tryEmit(
                LauncherEvent.ShowMessage("Enable Precision Mode in Settings to lock screen on double-tap"),
            )
        }
    }

    fun onDialerShortcutClick() {
        val pkg = uiState.value.preferences.phoneShortcutPackage
        if (!appsRepository.openDialerApp(pkg)) {
            _events.tryEmit(LauncherEvent.ShowMessage("No dialer app available"))
        }
    }

    fun onCameraShortcutClick() {
        val pkg = uiState.value.preferences.cameraShortcutPackage
        if (!appsRepository.openCameraApp(pkg)) {
            _events.tryEmit(LauncherEvent.ShowMessage("No camera app available"))
        }
    }

    fun onClockShortcutClick() {
        val pkg = uiState.value.preferences.alarmShortcutPackage
        appsRepository.openClockApp(pkg)
    }

    fun openCalendarApp() {
        appsRepository.openCalendarApp()
    }

    fun togglePinApp(app: AppInfo) {
        viewModelScope.launch {
            val wasPinned = app.packageName in uiState.value.pinnedPackageSet
            preferencesRepository.togglePinApp(app.packageName)
            selectedAppForMenu.value = null
            _events.tryEmit(
                LauncherEvent.ShowMessage(
                    if (wasPinned) "Removed ${app.label} from Home" else "Pinned ${app.label} to Home",
                ),
            )
        }
    }

    fun reorderPinnedPackages(orderedPackages: List<String>) = viewModelScope.launch {
        preferencesRepository.setPinnedPackagesOrder(orderedPackages)
    }

    fun toggleHiddenApp(packageName: String) {
        viewModelScope.launch {
            preferencesRepository.toggleHiddenApp(packageName)
        }
    }

    fun setAppRename(packageName: String, customName: String?) = viewModelScope.launch {
        preferencesRepository.setAppRename(packageName, customName)
        dismissAppOptions()
    }

    fun setAppIconOverride(packageName: String, override: AppIconOverride) = viewModelScope.launch {
        preferencesRepository.setAppIconOverride(packageName, override)
        dismissAppOptions()
    }

    fun addOrToggleAppInFolder(
        packageName: String,
        folderId: String?,
        newFolderName: String?,
    ) = viewModelScope.launch {
        val current = uiState.value.preferences.appFolders
        if (!newFolderName.isNullOrBlank()) {
            val id = "folder_${System.currentTimeMillis()}"
            preferencesRepository.upsertFolder(
                AppFolderRecord(id = id, name = newFolderName.trim(), packageNames = listOf(packageName)),
            )
            _events.tryEmit(LauncherEvent.ShowMessage("Added to folder \"$newFolderName\""))
        } else if (!folderId.isNullOrBlank()) {
            val target = current.firstOrNull { it.id == folderId } ?: return@launch
            val updatedPkgs = if (packageName in target.packageNames) {
                target.packageNames.filterNot { it == packageName }
            } else {
                target.packageNames + packageName
            }
            preferencesRepository.upsertFolder(target.copy(packageNames = updatedPkgs))
            _events.tryEmit(LauncherEvent.ShowMessage("Updated folder ${target.name}"))
        }
        dismissAppOptions()
    }

    fun upsertFolder(folder: AppFolderRecord) = viewModelScope.launch {
        preferencesRepository.upsertFolder(folder)
    }

    fun deleteFolder(folderId: String) = viewModelScope.launch {
        preferencesRepository.deleteFolder(folderId)
    }

    fun toggleLockedApp(packageName: String) = viewModelScope.launch {
        val wasLocked = packageName in uiState.value.preferences.lockedPackages
        preferencesRepository.toggleLockedApp(packageName)
        dismissAppOptions()
        _events.tryEmit(
            LauncherEvent.ShowMessage(
                if (wasLocked) "Removed app from Private Space Lock" else "Protected with App Lock",
            ),
        )
    }

    fun setAppLockPin(rawPin: String) = viewModelScope.launch {
        preferencesRepository.setAppLockPinHash(AppLockSecurity.hashPin(rawPin))
        _events.tryEmit(LauncherEvent.ShowMessage("App Lock PIN updated"))
    }

    fun clearAppLockPin() = viewModelScope.launch {
        preferencesRepository.setAppLockPinHash("")
        _events.tryEmit(LauncherEvent.ShowMessage("App Lock PIN cleared"))
    }

    fun setUseBiometricAppLock(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setUseBiometricAppLock(enabled)
    }

    fun setHideLockedAppsInDrawer(hide: Boolean) = viewModelScope.launch {
        preferencesRepository.setHideLockedAppsInDrawer(hide)
    }

    fun openAppInfo(app: AppInfo) {
        dismissAppOptions()
        if (!appsRepository.openAppInfo(app.packageName)) {
            _events.tryEmit(LauncherEvent.ShowMessage("App info unavailable"))
        }
    }

    fun requestUninstall(app: AppInfo) {
        dismissAppOptions()
        if (!app.canUninstall) {
            _events.tryEmit(LauncherEvent.ShowMessage("${app.label} is a pre-installed system app"))
            return
        }
        if (!appsRepository.requestUninstall(app.packageName)) {
            _events.tryEmit(LauncherEvent.ShowMessage("Unable to start uninstall"))
        }
    }

    // Appearance, Clock, Search, Folders, Alphabet Rail & Punch-Hole Setters
    fun setGridColumns(columns: Int) = viewModelScope.launch { preferencesRepository.setGridColumns(columns) }
    fun setDrawerLayoutMode(mode: DrawerLayoutMode) = viewModelScope.launch { preferencesRepository.setDrawerLayoutMode(mode) }
    fun setDrawerIconSizeDp(sizeDp: Int) = viewModelScope.launch { preferencesRepository.setDrawerIconSizeDp(sizeDp) }
    fun setShowDrawerRecentApps(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowDrawerRecentApps(show) }
    fun setShowDrawerFavoriteApps(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowDrawerFavoriteApps(show) }
    fun setThemeMode(themeMode: ThemeMode) = viewModelScope.launch { preferencesRepository.setThemeMode(themeMode) }
    fun setWallpaperPreset(preset: WallpaperPreset) = viewModelScope.launch { preferencesRepository.setWallpaperPreset(preset) }
    fun setLiveWallpaperEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setLiveWallpaperEnabled(enabled) }
    fun setGlassBlurIntensity(intensity: Float) = viewModelScope.launch { preferencesRepository.setGlassBlurIntensity(intensity) }
    fun setDimWallpaperAmount(dim: Float) = viewModelScope.launch { preferencesRepository.setDimWallpaperAmount(dim) }
    fun setHideStatusBarOnHome(hide: Boolean) = viewModelScope.launch { preferencesRepository.setHideStatusBarOnHome(hide) }
    fun setHideNavBarOnHome(hide: Boolean) = viewModelScope.launch { preferencesRepository.setHideNavBarOnHome(hide) }
    fun setCustomThemeColors(bgColorArgb: Long, accentColorArgb: Long) = viewModelScope.launch {
        preferencesRepository.setCustomThemeColors(bgColorArgb, accentColorArgb)
    }
    fun setCustomWallpaperPath(path: String?) = viewModelScope.launch {
        preferencesRepository.setCustomWallpaperPath(path)
    }
    fun setGlassEffectEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setGlassEffectEnabled(enabled)
    }
    fun setMonochromeMode(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setMonochromeMode(enabled)
        val systemApplied = appsRepository.setSystemGrayscaleIfPermitted(enabled)
        if (enabled && !systemApplied) {
            _events.tryEmit(
                LauncherEvent.ShowMessage(
                    "Launcher monochrome on. For all apps, tap Color Correction or grant WRITE_SECURE_SETTINGS via ADB.",
                ),
            )
        }
    }
    fun openColorCorrectionSettings() {
        if (!appsRepository.openColorCorrectionSettings()) {
            _events.tryEmit(LauncherEvent.ShowMessage("Open system Settings → Accessibility → Color correction"))
        }
    }
    fun hasWriteSecureSettingsPermission(): Boolean = appsRepository.hasWriteSecureSettingsPermission()
    fun setShowDrawerAppIcons(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowDrawerAppIcons(show) }
    fun setIconPackMode(mode: IconPackMode) = viewModelScope.launch { preferencesRepository.setIconPackMode(mode) }
    fun setForceOutlineIcons(force: Boolean) = viewModelScope.launch { preferencesRepository.setForceOutlineIcons(force) }
    fun setFolderPlacement(placement: FolderDrawerPlacement) = viewModelScope.launch { preferencesRepository.setFolderPlacement(placement) }
    fun setFolderIconStyle(style: FolderIconStyle) = viewModelScope.launch { preferencesRepository.setFolderIconStyle(style) }
    fun setFolderOpenStyle(style: FolderOpenStyle) = viewModelScope.launch { preferencesRepository.setFolderOpenStyle(style) }

    fun setFontSizeScale(scale: FontSizeScale) = viewModelScope.launch { preferencesRepository.setFontSizeScale(scale) }
    fun setFontFamily(fontFamily: FontFamilyOption) = viewModelScope.launch { preferencesRepository.setFontFamily(fontFamily) }
    fun setHomeFontSizeMultiplier(multiplier: Float) = viewModelScope.launch { preferencesRepository.setHomeFontSizeMultiplier(multiplier) }
    fun setDrawerFontSizeMultiplier(multiplier: Float) = viewModelScope.launch { preferencesRepository.setDrawerFontSizeMultiplier(multiplier) }
    fun setClockFormat(clockFormat: ClockFormat) = viewModelScope.launch { preferencesRepository.setClockFormat(clockFormat) }
    fun setClockStyle(clockStyle: ClockStyle) = viewModelScope.launch { preferencesRepository.setClockStyle(clockStyle) }
    fun setClockRingShape(shape: ClockRingShape) = viewModelScope.launch { preferencesRepository.setClockRingShape(shape) }
    fun setClockWeight(weight: ClockWeightOption) = viewModelScope.launch { preferencesRepository.setClockWeight(weight) }
    fun setClockFontFamily(fontFamily: FontFamilyOption?) = viewModelScope.launch { preferencesRepository.setClockFontFamily(fontFamily) }
    fun setClockHidden(hidden: Boolean) = viewModelScope.launch { preferencesRepository.setClockHidden(hidden) }
    fun setClockPosition(offsetXFraction: Float, offsetYFraction: Float) = viewModelScope.launch {
        preferencesRepository.setClockPosition(offsetXFraction, offsetYFraction)
    }

    fun setHomeRingMode(mode: HomeRingMode) = viewModelScope.launch { preferencesRepository.setHomeRingMode(mode) }
    fun setShowBatteryRing(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowBatteryRing(show) }
    fun setShowDayRemainingRing(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowDayRemainingRing(show) }
    fun setShowGoalRing(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowGoalRing(show) }
    fun setShowHomeGoalDots(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowHomeGoalDots(show) }
    fun setChargingAnimationStyle(style: ChargingAnimationStyle) = viewModelScope.launch {
        preferencesRepository.setChargingAnimationStyle(style)
    }
    fun setDateFormat(dateFormat: DateFormatStyle) = viewModelScope.launch { preferencesRepository.setDateFormat(dateFormat) }
    fun setShowDockLabels(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowDockLabels(show) }
    fun setAutoFocusSearch(autoFocus: Boolean) = viewModelScope.launch { preferencesRepository.setAutoFocusSearch(autoFocus) }
    fun setShowChargingAnimation(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowChargingAnimation(show) }
    fun setMatchingLockScreenBackground(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setMatchingLockScreenBackground(enabled)
        if (enabled) {
            val ok = withContext(Dispatchers.IO) {
                appsRepository.applyMatchingLockScreenWallpaper(uiState.value.preferences.copy(matchingLockScreenBackground = true))
            }
            if (!ok) {
                _events.tryEmit(LauncherEvent.ShowMessage("Saved preference. Some ROMs require applying via system Wallpaper picker."))
            }
        }
    }
    fun applyMatchingLockScreenWallpaperNow() = viewModelScope.launch {
        val ok = withContext(Dispatchers.IO) {
            appsRepository.applyMatchingLockScreenWallpaper(uiState.value.preferences)
        }
        _events.tryEmit(
            LauncherEvent.ShowMessage(
                if (ok) "Lock screen wallpaper synced with current theme!" else "Unable to sync directly — use system Wallpaper picker on this device.",
            ),
        )
    }

    fun setSearchBarMode(mode: SearchBarMode) = viewModelScope.launch { preferencesRepository.setSearchBarMode(mode) }
    fun setSearchEngine(engine: SearchEngine) = viewModelScope.launch { preferencesRepository.setSearchEngine(engine) }
    fun setHomeSearchPlacement(placement: HomeSearchPlacement) = viewModelScope.launch { preferencesRepository.setHomeSearchPlacement(placement) }
    fun setDrawerSearchPlacement(placement: DrawerSearchPlacement) = viewModelScope.launch { preferencesRepository.setDrawerSearchPlacement(placement) }
    fun setSearchContactsEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setSearchContactsEnabled(enabled) }
    fun setSearchFilesEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setSearchFilesEnabled(enabled) }
    fun setSearchShortcutsEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setSearchShortcutsEnabled(enabled) }
    fun setSearchWebEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setSearchWebEnabled(enabled) }

    fun setShowHomeFavorites(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowHomeFavorites(show) }
    fun setFavoritesDisplayMode(mode: FavoritesDisplayMode) = viewModelScope.launch { preferencesRepository.setFavoritesDisplayMode(mode) }
    fun setFavoritesPosition(offsetXFraction: Float, offsetYFraction: Float) = viewModelScope.launch {
        preferencesRepository.setFavoritesPosition(offsetXFraction, offsetYFraction)
    }
    fun setShowMediaWidgetOnHome(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowMediaWidgetOnHome(show) }
    fun setShowHomeNotificationBanner(show: Boolean) = viewModelScope.launch {
        preferencesRepository.setShowHomeNotificationBanner(show)
    }
    fun setShowQuickChipsOnHome(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowQuickChipsOnHome(show) }

    fun applyCleanEmptyHomePreset(emptyCanvas: Boolean) = viewModelScope.launch {
        if (emptyCanvas) {
            preferencesRepository.setSearchBarMode(SearchBarMode.OFF)
            preferencesRepository.setShowMediaWidgetOnHome(false)
            preferencesRepository.setShowHomeNotificationBanner(false)
            preferencesRepository.setShowQuickChipsOnHome(false)
            preferencesRepository.setShowCalendarStripOnHome(false)
            preferencesRepository.setShowHomeFavorites(false)
            preferencesRepository.setShowHomeWidgets(false)
            preferencesRepository.setQuickButtonAction(QuickButtonAction.NONE)
            preferencesRepository.setPhoneShortcutPackage(LauncherPreferences.SHORTCUT_DISABLED)
            preferencesRepository.setCameraShortcutPackage(LauncherPreferences.SHORTCUT_DISABLED)
            preferencesRepository.setClockHidden(true)
            preferencesRepository.setUnifyDetailsIntoPunchHoleWhenBarOff(false)
            _events.tryEmit(LauncherEvent.ShowMessage("Blank Home canvas enabled."))
        } else {
            preferencesRepository.setClockHidden(false)
            preferencesRepository.setShowHomeFavorites(true)
            preferencesRepository.setShowHomeWidgets(true)
            preferencesRepository.setQuickButtonAction(QuickButtonAction.DRAWER)
            preferencesRepository.setPhoneShortcutPackage(LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT)
            preferencesRepository.setCameraShortcutPackage(LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT)
            _events.tryEmit(LauncherEvent.ShowMessage("Minimal Home layout restored."))
        }
    }
    fun setShowWidgetCarouselOnHome(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowWidgetCarouselOnHome(show) }
    fun setShowCalendarStripOnHome(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowCalendarStripOnHome(show) }
    fun setDisplayedCalendarIds(ids: Set<String>) = viewModelScope.launch { preferencesRepository.setDisplayedCalendarIds(ids) }
    fun setWidgetsInSwipeUpDrawerOnly(only: Boolean) = viewModelScope.launch { preferencesRepository.setWidgetsInSwipeUpDrawerOnly(only) }
    fun setQuickButtonAction(action: QuickButtonAction) = viewModelScope.launch { preferencesRepository.setQuickButtonAction(action) }

    fun setAlphabetRailBothSides(bothSides: Boolean) = viewModelScope.launch { preferencesRepository.setAlphabetRailBothSides(bothSides) }
    fun setShowAlphabetBarOnHome(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowAlphabetBarOnHome(show) }
    fun setAlphabetBarPosition(position: Float) = viewModelScope.launch { preferencesRepository.setAlphabetBarPosition(position) }

    fun setPhoneShortcutPackage(pkg: String) = viewModelScope.launch { preferencesRepository.setPhoneShortcutPackage(pkg) }
    fun setCameraShortcutPackage(pkg: String) = viewModelScope.launch { preferencesRepository.setCameraShortcutPackage(pkg) }
    fun setAlarmShortcutPackage(pkg: String) = viewModelScope.launch { preferencesRepository.setAlarmShortcutPackage(pkg) }
    fun setSwipeUpActionPackage(pkg: String) = viewModelScope.launch { preferencesRepository.setSwipeUpActionPackage(pkg) }
    fun setSwipeDownNotifications(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setSwipeDownNotifications(enabled) }
    fun setSwipeUpGesture(action: GestureAction) = viewModelScope.launch { preferencesRepository.setSwipeUpGesture(action) }
    fun setSwipeDownGesture(action: GestureAction) = viewModelScope.launch { preferencesRepository.setSwipeDownGesture(action) }
    fun setSwipeLeftGesture(action: GestureAction) = viewModelScope.launch { preferencesRepository.setSwipeLeftGesture(action) }
    fun setSwipeRightGesture(action: GestureAction) = viewModelScope.launch { preferencesRepository.setSwipeRightGesture(action) }
    fun setDoubleTapToLock(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setDoubleTapToLock(enabled) }

    fun setCameraRingVisibility(visibility: CameraRingVisibility) = viewModelScope.launch {
        preferencesRepository.setCameraRingVisibility(visibility)
    }
    fun setCameraRingAlignment(offsetX: Int, offsetY: Int, scale: Float) = viewModelScope.launch {
        preferencesRepository.setCameraRingAlignment(offsetX, offsetY, scale)
    }
    fun setUnifyDetailsIntoPunchHoleWhenBarOff(unify: Boolean) = viewModelScope.launch {
        preferencesRepository.setUnifyDetailsIntoPunchHoleWhenBarOff(unify)
    }

    fun setInAppReminderActive(active: Boolean) = viewModelScope.launch { preferencesRepository.setInAppReminderActive(active) }
    fun setFloatingProgressBar(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setFloatingProgressBar(enabled) }
    fun setFloatingBarStyle(style: FloatingBarStyle) = viewModelScope.launch { preferencesRepository.setFloatingBarStyle(style) }
    fun setFloatingProgressBarAllApps(allApps: Boolean) = viewModelScope.launch { preferencesRepository.setFloatingProgressBarAllApps(allApps) }
    fun setMindfulLaunchDelayEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setMindfulLaunchDelayEnabled(enabled) }
    fun setMindfulDelaySeconds(seconds: Int) = viewModelScope.launch { preferencesRepository.setMindfulDelaySeconds(seconds) }
    fun setReminderIntervalMinutes(minutes: Int) = viewModelScope.launch { preferencesRepository.setReminderIntervalMinutes(minutes) }
    fun setDailyHeavyUseWarningMinutes(minutes: Int) = viewModelScope.launch {
        preferencesRepository.setDailyHeavyUseWarningMinutes(minutes)
    }
    fun setTimeOverAction(action: TimeOverAction) = viewModelScope.launch { preferencesRepository.setTimeOverAction(action) }
    fun setExitAndBlockMinutes(minutes: Int) = viewModelScope.launch { preferencesRepository.setExitAndBlockMinutes(minutes) }
    fun toggleMindfulMonitoredApp(packageName: String) = viewModelScope.launch {
        preferencesRepository.toggleMindfulMonitoredApp(packageName)
    }

    fun blockAppsForDuration(apps: List<AppInfo>, durationHours: Int) {
        if (apps.isEmpty()) return
        val untilMs = System.currentTimeMillis() + durationHours.toLong() * 3_600_000L
        val entries = apps.map {
            BlockedAppEntry(
                packageName = it.packageName,
                appLabel = it.label,
                blockedUntilEpochMs = untilMs,
                reason = "Block now (${LauncherUtils.formatBlockDurationLabel(durationHours)})",
            )
        }
        viewModelScope.launch {
            preferencesRepository.blockApps(entries)
            _events.tryEmit(
                LauncherEvent.ShowMessage(
                    "Blocked ${apps.size} app(s) for ${LauncherUtils.formatBlockDurationLabel(durationHours)}",
                ),
            )
        }
    }

    fun unblockApp(packageName: String) = viewModelScope.launch {
        preferencesRepository.unblockApp(packageName)
    }

    fun upsertSchedule(schedule: BlockingSchedule) = viewModelScope.launch {
        preferencesRepository.upsertSchedule(schedule)
    }

    fun toggleScheduleEnabled(scheduleId: String) = viewModelScope.launch {
        preferencesRepository.toggleScheduleEnabled(scheduleId)
    }

    fun deleteSchedule(scheduleId: String) = viewModelScope.launch {
        preferencesRepository.deleteSchedule(scheduleId)
    }

    fun setShortVideosMasterEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setShortVideosMasterEnabled(enabled) }
    fun setBlockInstagramReels(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setBlockInstagramReels(enabled) }
    fun setBlockYoutubeShorts(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setBlockYoutubeShorts(enabled) }
    fun setBlockFacebookReels(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setBlockFacebookReels(enabled) }
    fun setBlockSnapchatSpotlight(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setBlockSnapchatSpotlight(enabled) }

    fun setNotificationFilterEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setNotificationFilterEnabled(enabled) }
    fun setNotificationOngoingSummary(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setNotificationOngoingSummary(enabled) }
    fun toggleFilteredNotificationApp(packageName: String) = viewModelScope.launch {
        preferencesRepository.toggleFilteredNotificationApp(packageName)
    }
    fun setShowNotificationBadges(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowNotificationBadges(show) }
    fun setShowBadgesOnFavorites(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowBadgesOnFavorites(show) }
    fun setShowBadgesOnFolders(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowBadgesOnFolders(show) }
    fun setShowBadgesOnAppList(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowBadgesOnAppList(show) }

    fun clearFilteredNotifications() {
        onClearNotificationsCallback()
        _events.tryEmit(LauncherEvent.ShowMessage("Cleared filtered notifications"))
    }

    fun openFilteredNotificationApp(packageName: String) {
        appsRepository.launchPackage(packageName)
    }

    fun upsertHabit(habit: HabitEntry) = viewModelScope.launch { preferencesRepository.upsertHabit(habit) }
    fun toggleHabitDate(habitId: String, isoDate: String) = viewModelScope.launch { preferencesRepository.toggleHabitDate(habitId, isoDate) }
    fun setPrimaryHabit(habitId: String) = viewModelScope.launch { preferencesRepository.setPrimaryHabit(habitId) }
    fun deleteHabit(habitId: String) = viewModelScope.launch { preferencesRepository.deleteHabit(habitId) }

    fun setShowHomeWidgets(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowHomeWidgets(show) }
    fun toggleBuiltInWidget(type: BuiltInWidgetType) = viewModelScope.launch { preferencesRepository.toggleBuiltInWidget(type) }
    fun setBuiltInWidgetSize(type: BuiltInWidgetType, size: WidgetSize) = viewModelScope.launch {
        preferencesRepository.setBuiltInWidgetSize(type, size)
    }
    fun setBuiltInWidgetDimensions(type: BuiltInWidgetType, widthPercent: Float, heightDp: Int) = viewModelScope.launch {
        preferencesRepository.setBuiltInWidgetDimensions(type, widthPercent, heightDp)
    }
    fun addHostedWidget(widget: HostedWidgetRecord) = viewModelScope.launch { preferencesRepository.addHostedWidget(widget) }
    fun setHostedWidgetSize(appWidgetId: Int, size: WidgetSize) = viewModelScope.launch {
        preferencesRepository.setHostedWidgetSize(appWidgetId, size)
    }
    fun setHostedWidgetDimensions(appWidgetId: Int, widthPercent: Float, heightDp: Int) = viewModelScope.launch {
        preferencesRepository.setHostedWidgetDimensions(appWidgetId, widthPercent, heightDp)
    }
    fun removeHostedWidget(appWidgetId: Int) = viewModelScope.launch { preferencesRepository.removeHostedWidget(appWidgetId) }

    fun setAppLanguageTag(languageTag: String) = viewModelScope.launch {
        preferencesRepository.setAppLanguageTag(languageTag)
    }

    fun showMessage(message: String) {
        _events.tryEmit(LauncherEvent.ShowMessage(message))
    }

    fun openHomeSettings() {
        if (!appsRepository.openHomeSettings()) {
            _events.tryEmit(LauncherEvent.ShowMessage("Open system Settings → Apps → Default apps"))
        }
    }

    fun openDeviceSettings() { appsRepository.openDeviceSettings() }
    fun openOwnAppInfo() { appsRepository.openOwnAppInfo() }
    fun openLanguageSettings() { appsRepository.openLanguageSettings() }
    fun openWallpaperPicker() {
        if (!appsRepository.openWallpaperPicker()) {
            _events.tryEmit(LauncherEvent.ShowMessage("No wallpaper picker found"))
        }
    }
    fun openUsageAccessSettings() { appsRepository.openUsageAccessSettings() }
    fun openOverlayPermissionSettings() { appsRepository.openOverlayPermissionSettings() }
    fun openAccessibilitySettings() { appsRepository.openAccessibilitySettings() }
    fun openNotificationListenerSettings() { appsRepository.openNotificationListenerSettings() }
    fun openBatteryOptimizationSettings() { appsRepository.openBatteryOptimizationSettings() }

    fun resetPreferences() {
        viewModelScope.launch {
            preferencesRepository.resetPreferences()
            _events.tryEmit(LauncherEvent.ShowMessage("Preferences reset to defaults"))
        }
    }

    sealed interface LauncherEvent {
        data class ShowMessage(val message: String) : LauncherEvent
        data object LaunchVoiceSearch : LauncherEvent
    }

    class Factory(
        private val appsRepository: AppsRepository,
        private val preferencesRepository: PreferencesRepository,
        private val usageStatsRepository: UsageStatsRepository? = null,
        private val filteredNotificationsFlow: Flow<List<FilteredNotificationItem>> = flowOf(emptyList()),
        private val onClearNotificationsCallback: () -> Unit = {},
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LauncherViewModel(
                appsRepository = appsRepository,
                preferencesRepository = preferencesRepository,
                usageStatsRepository = usageStatsRepository,
                filteredNotificationsFlow = filteredNotificationsFlow,
                onClearNotificationsCallback = onClearNotificationsCallback,
            ) as T
        }
    }
}
