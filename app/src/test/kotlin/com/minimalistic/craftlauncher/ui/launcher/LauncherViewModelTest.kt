package com.minimalistic.craftlauncher.ui.launcher

import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.ClockFormat
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.ThemeMode
import com.minimalistic.craftlauncher.data.repository.AppsRepository
import com.minimalistic.craftlauncher.data.repository.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun init_loadsAppsAndPrunesMissingPinnedPackages() = runTest {
        val appsRepo = FakeAppsRepository(
            initialApps = listOf(
                app("Browser", "com.browser"),
                app("Camera", "com.camera"),
            ),
        )
        val prefsRepo = FakePreferencesRepository(
            LauncherPreferences(pinnedPackages = listOf("com.camera", "com.removed")),
        )

        val viewModel = LauncherViewModel(appsRepo, prefsRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(listOf("Browser", "Camera"), state.installedApps.map { it.label })
        assertEquals(listOf("com.camera"), state.pinnedApps.map { it.packageName })
    }

    @Test
    fun searchAndClear_filtersAppsDynamically() = runTest {
        val appsRepo = FakeAppsRepository(
            initialApps = listOf(
                app("Browser", "com.browser"),
                app("Camera", "com.camera"),
                app("Notes", "com.notes"),
            ),
        )
        val prefsRepo = FakePreferencesRepository()
        val viewModel = LauncherViewModel(appsRepo, prefsRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onSearchQueryChange("cam")
        assertEquals(listOf("Camera"), viewModel.uiState.value.filteredApps.map { it.label })

        viewModel.clearSearch()
        assertEquals(3, viewModel.uiState.value.filteredApps.size)
    }

    @Test
    fun togglePinApp_andSettingsPreferences_persistLocally() = runTest {
        val camera = app("Camera", "com.camera")
        val appsRepo = FakeAppsRepository(initialApps = listOf(camera))
        val prefsRepo = FakePreferencesRepository()
        val viewModel = LauncherViewModel(appsRepo, prefsRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.togglePinApp(camera)
        assertEquals(listOf("com.camera"), viewModel.uiState.value.pinnedApps.map { it.packageName })

        viewModel.togglePinApp(camera)
        assertTrue(viewModel.uiState.value.pinnedApps.isEmpty())

        viewModel.setGridColumns(5)
        viewModel.setThemeMode(ThemeMode.DARK)
        viewModel.setClockFormat(ClockFormat.H24)
        viewModel.setShowDockLabels(false)
        viewModel.setAutoFocusSearch(true)

        val prefs = viewModel.uiState.value.preferences
        assertEquals(5, prefs.gridColumns)
        assertEquals(ThemeMode.DARK, prefs.themeMode)
        assertEquals(ClockFormat.H24, prefs.clockFormat)
        assertFalse(prefs.showDockLabels)
        assertTrue(prefs.autoFocusSearch)

        viewModel.resetPreferences()
        assertEquals(LauncherPreferences(), viewModel.uiState.value.preferences)
    }

    @Test
    fun launchApp_andUninstall_andHomeButton_behaveCorrectly() = runTest {
        val userApp = app("Notes", "com.notes", canUninstall = true)
        val systemApp = app("Settings", "com.android.settings", isSystem = true, canUninstall = false)
        val appsRepo = FakeAppsRepository(initialApps = listOf(userApp, systemApp))
        val prefsRepo = FakePreferencesRepository()
        val viewModel = LauncherViewModel(appsRepo, prefsRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.openDrawer()
        viewModel.onSearchQueryChange("not")
        assertTrue(viewModel.uiState.value.isDrawerOpen)

        viewModel.launchApp(userApp)
        assertEquals("com.notes", appsRepo.lastLaunchedPackage)
        assertFalse(viewModel.uiState.value.isDrawerOpen)
        assertEquals("", viewModel.uiState.value.searchQuery)

        viewModel.requestUninstall(systemApp)
        assertNull(appsRepo.lastUninstalledPackage)

        viewModel.requestUninstall(userApp)
        assertEquals("com.notes", appsRepo.lastUninstalledPackage)

        viewModel.openDrawer()
        viewModel.openSettings()
        viewModel.onHomeButtonPressed()
        assertFalse(viewModel.uiState.value.isDrawerOpen)
        assertFalse(viewModel.uiState.value.isSettingsOpen)
    }

    @Test
    fun packageChangeBroadcast_refreshesAppList() = runTest {
        val appsRepo = FakeAppsRepository(initialApps = listOf(app("Browser", "com.browser")))
        val prefsRepo = FakePreferencesRepository()
        val viewModel = LauncherViewModel(appsRepo, prefsRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        assertEquals(1, viewModel.uiState.value.installedApps.size)

        appsRepo.setApps(
            listOf(
                app("Browser", "com.browser"),
                app("Music", "com.music"),
            ),
        )
        appsRepo.emitPackageChange()

        assertEquals(2, viewModel.uiState.value.installedApps.size)
    }

    private fun app(
        label: String,
        packageName: String,
        isSystem: Boolean = false,
        canUninstall: Boolean = true,
    ) = AppInfo(
        label = label,
        packageName = packageName,
        activityName = "$packageName.MainActivity",
        isSystemApp = isSystem,
        canUninstall = canUninstall,
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

private class FakeAppsRepository(
    initialApps: List<AppInfo>,
) : AppsRepository {
    private var apps = initialApps
    private val packageChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 4)

    var lastLaunchedPackage: String? = null
    var lastUninstalledPackage: String? = null

    fun setApps(updated: List<AppInfo>) {
        apps = updated
    }

    suspend fun emitPackageChange() {
        packageChanges.emit(Unit)
    }

    override suspend fun getInstalledApps(): List<AppInfo> = apps

    override fun observePackageChanges(): Flow<Unit> = packageChanges

    override fun launchApp(app: AppInfo): Boolean {
        lastLaunchedPackage = app.packageName
        return true
    }

    override fun openAppInfo(packageName: String): Boolean = true

    override fun requestUninstall(packageName: String): Boolean {
        lastUninstalledPackage = packageName
        return true
    }

    override fun isDefaultLauncher(): Boolean = false

    override fun openHomeSettings(): Boolean = true

    override fun openWallpaperPicker(): Boolean = true

    override fun openClockApp(): Boolean = true

    override fun openCalendarApp(): Boolean = true
}

private class FakePreferencesRepository(
    initial: LauncherPreferences = LauncherPreferences(),
) : PreferencesRepository {
    private val state = MutableStateFlow(initial)
    override val preferences: Flow<LauncherPreferences> = state

    override suspend fun togglePinApp(packageName: String) {
        val current = state.value.pinnedPackages.toMutableList()
        if (current.contains(packageName)) current.remove(packageName) else current.add(packageName)
        state.value = state.value.copy(pinnedPackages = current)
    }

    override suspend fun removePinnedApp(packageName: String) {
        state.value = state.value.copy(
            pinnedPackages = state.value.pinnedPackages.filterNot { it == packageName },
        )
    }

    override suspend fun pruneMissingPackages(installedPackageNames: Set<String>) {
        state.value = state.value.copy(
            pinnedPackages = state.value.pinnedPackages.filter { it in installedPackageNames },
        )
    }

    override suspend fun setGridColumns(columns: Int) {
        state.value = state.value.copy(
            gridColumns = columns.coerceIn(
                LauncherPreferences.MIN_GRID_COLUMNS,
                LauncherPreferences.MAX_GRID_COLUMNS,
            ),
        )
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        state.value = state.value.copy(themeMode = themeMode)
    }

    override suspend fun setClockFormat(clockFormat: ClockFormat) {
        state.value = state.value.copy(clockFormat = clockFormat)
    }

    override suspend fun setShowDockLabels(show: Boolean) {
        state.value = state.value.copy(showDockLabels = show)
    }

    override suspend fun setAutoFocusSearch(autoFocus: Boolean) {
        state.value = state.value.copy(autoFocusSearch = autoFocus)
    }

    override suspend fun resetPreferences() {
        state.value = LauncherPreferences()
    }
}
