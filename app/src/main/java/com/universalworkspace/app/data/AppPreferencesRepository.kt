package com.universalworkspace.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.prismDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "prism_workspace_prefs"
)

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val defaultLayout: WorkspaceLayoutMode = WorkspaceLayoutMode.SINGLE,
    val currentLayout: WorkspaceLayoutMode = WorkspaceLayoutMode.SINGLE,
    val gestureMode: GestureMode = GestureMode.STRIP_AND_EDGE,
    val restoreWindowsOnLaunch: Boolean = true,
    val restoreNavigationState: Boolean = true,
    val memoryBudgetMode: MemoryBudgetMode = MemoryBudgetMode.AUTO,
    val safeBrowsingEnabled: Boolean = true,
    val thirdPartyCookiesPerProfile: Boolean = true,
    val showWindowIndicatorStrip: Boolean = true,
    val compactPaneHeaders: Boolean = true,
    val hardwareAcceleration: Boolean = true,
    val autoSleepOnLowMemory: Boolean = true,
    val activeWindowId: String? = null,
    val splitWindowIds: List<String> = emptyList(),
    val primaryRatio: Float = 0.5f,
    val secondaryRatio: Float = 0.5f,
    val tertiaryRatio: Float = 0.5f,
    val freeformBoundsRaw: String = "",
    val privacyNoticeAccepted: Boolean = false,
    val openHomeOnLaunch: Boolean = true
)

class AppPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_LAYOUT = stringPreferencesKey("default_layout")
        val CURRENT_LAYOUT = stringPreferencesKey("current_layout")
        val GESTURE_MODE = stringPreferencesKey("gesture_mode")
        val RESTORE_WINDOWS = booleanPreferencesKey("restore_windows")
        val RESTORE_NAV_STATE = booleanPreferencesKey("restore_nav_state")
        val MEMORY_BUDGET = stringPreferencesKey("memory_budget")
        val SAFE_BROWSING = booleanPreferencesKey("safe_browsing")
        val THIRD_PARTY_COOKIES = booleanPreferencesKey("third_party_cookies_per_profile")
        val SHOW_STRIP = booleanPreferencesKey("show_window_strip")
        val COMPACT_HEADERS = booleanPreferencesKey("compact_pane_headers")
        val HW_ACCEL = booleanPreferencesKey("hardware_acceleration")
        val AUTO_SLEEP = booleanPreferencesKey("auto_sleep_low_memory")
        val ACTIVE_WINDOW_ID = stringPreferencesKey("active_window_id")
        val SPLIT_WINDOW_IDS = stringPreferencesKey("split_window_ids")
        val PRIMARY_RATIO = floatPreferencesKey("primary_ratio")
        val SECONDARY_RATIO = floatPreferencesKey("secondary_ratio")
        val TERTIARY_RATIO = floatPreferencesKey("tertiary_ratio")
        val FREEFORM_BOUNDS = stringPreferencesKey("freeform_bounds_v1")
        val PRIVACY_ACCEPTED = booleanPreferencesKey("privacy_notice_accepted")
        val OPEN_HOME_ON_LAUNCH = booleanPreferencesKey("open_home_on_launch")
    }

    val preferences: Flow<AppPreferences> = context.prismDataStore.data.map { prefs ->
        AppPreferences(
            themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.DARK),
            defaultLayout = enumOrDefault(prefs[Keys.DEFAULT_LAYOUT], WorkspaceLayoutMode.SINGLE),
            currentLayout = enumOrDefault(prefs[Keys.CURRENT_LAYOUT], WorkspaceLayoutMode.SINGLE),
            gestureMode = enumOrDefault(prefs[Keys.GESTURE_MODE], GestureMode.STRIP_AND_EDGE),
            restoreWindowsOnLaunch = prefs[Keys.RESTORE_WINDOWS] ?: true,
            restoreNavigationState = prefs[Keys.RESTORE_NAV_STATE] ?: true,
            memoryBudgetMode = enumOrDefault(prefs[Keys.MEMORY_BUDGET], MemoryBudgetMode.AUTO),
            safeBrowsingEnabled = prefs[Keys.SAFE_BROWSING] ?: true,
            thirdPartyCookiesPerProfile = prefs[Keys.THIRD_PARTY_COOKIES] ?: true,
            showWindowIndicatorStrip = prefs[Keys.SHOW_STRIP] ?: true,
            compactPaneHeaders = prefs[Keys.COMPACT_HEADERS] ?: true,
            hardwareAcceleration = prefs[Keys.HW_ACCEL] ?: true,
            autoSleepOnLowMemory = prefs[Keys.AUTO_SLEEP] ?: true,
            activeWindowId = prefs[Keys.ACTIVE_WINDOW_ID]?.takeIf { it.isNotBlank() },
            splitWindowIds = prefs[Keys.SPLIT_WINDOW_IDS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?: emptyList(),
            primaryRatio = LayoutMath.clampRatio(prefs[Keys.PRIMARY_RATIO] ?: 0.5f),
            secondaryRatio = LayoutMath.clampRatio(prefs[Keys.SECONDARY_RATIO] ?: 0.5f),
            tertiaryRatio = LayoutMath.clampRatio(prefs[Keys.TERTIARY_RATIO] ?: 0.5f),
            freeformBoundsRaw = prefs[Keys.FREEFORM_BOUNDS].orEmpty(),
            privacyNoticeAccepted = prefs[Keys.PRIVACY_ACCEPTED] ?: false,
            openHomeOnLaunch = prefs[Keys.OPEN_HOME_ON_LAUNCH] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.prismDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultLayout(mode: WorkspaceLayoutMode) {
        context.prismDataStore.edit { it[Keys.DEFAULT_LAYOUT] = mode.name }
    }

    suspend fun setCurrentLayout(mode: WorkspaceLayoutMode) {
        context.prismDataStore.edit { it[Keys.CURRENT_LAYOUT] = mode.name }
    }

    suspend fun setGestureMode(mode: GestureMode) {
        context.prismDataStore.edit { it[Keys.GESTURE_MODE] = mode.name }
    }

    suspend fun setRestoreWindows(enabled: Boolean) {
        context.prismDataStore.edit { it[Keys.RESTORE_WINDOWS] = enabled }
    }

    suspend fun setRestoreNavigationState(enabled: Boolean) {
        context.prismDataStore.edit { it[Keys.RESTORE_NAV_STATE] = enabled }
    }

    suspend fun setMemoryBudgetMode(mode: MemoryBudgetMode) {
        context.prismDataStore.edit { it[Keys.MEMORY_BUDGET] = mode.name }
    }

    suspend fun setSafeBrowsing(enabled: Boolean) {
        context.prismDataStore.edit { it[Keys.SAFE_BROWSING] = enabled }
    }

    suspend fun setThirdPartyCookiesPerProfile(enabled: Boolean) {
        context.prismDataStore.edit { it[Keys.THIRD_PARTY_COOKIES] = enabled }
    }

    suspend fun setShowWindowIndicatorStrip(enabled: Boolean) {
        context.prismDataStore.edit { it[Keys.SHOW_STRIP] = enabled }
    }

    suspend fun setCompactPaneHeaders(enabled: Boolean) {
        context.prismDataStore.edit { it[Keys.COMPACT_HEADERS] = enabled }
    }

    suspend fun setHardwareAcceleration(enabled: Boolean) {
        context.prismDataStore.edit { it[Keys.HW_ACCEL] = enabled }
    }

    suspend fun setAutoSleepOnLowMemory(enabled: Boolean) {
        context.prismDataStore.edit { it[Keys.AUTO_SLEEP] = enabled }
    }

    suspend fun setActiveWindowId(windowId: String?) {
        context.prismDataStore.edit { it[Keys.ACTIVE_WINDOW_ID] = windowId.orEmpty() }
    }

    suspend fun setSplitWindowIds(ids: List<String>) {
        context.prismDataStore.edit { it[Keys.SPLIT_WINDOW_IDS] = ids.joinToString(",") }
    }

    suspend fun setSplitRatios(ratios: SplitLayoutRatios) {
        val clamped = ratios.clamped()
        context.prismDataStore.edit {
            it[Keys.PRIMARY_RATIO] = clamped.primarySplit
            it[Keys.SECONDARY_RATIO] = clamped.secondarySplit
            it[Keys.TERTIARY_RATIO] = clamped.tertiarySplit
        }
    }

    suspend fun setFreeformBoundsRaw(raw: String) {
        context.prismDataStore.edit { it[Keys.FREEFORM_BOUNDS] = raw }
    }

    suspend fun acceptPrivacyNotice() {
        context.prismDataStore.edit { it[Keys.PRIVACY_ACCEPTED] = true }
    }

    suspend fun setOpenHomeOnLaunch(enabled: Boolean) {
        context.prismDataStore.edit { it[Keys.OPEN_HOME_ON_LAUNCH] = enabled }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
