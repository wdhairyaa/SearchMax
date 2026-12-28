package com.assistantlauncher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "searchmax_prefs")

object FastPrefs {
    private const val FILE = "searchmax_fast"
    private const val KEY_DIRECT_TO_SEARCH = "direct_to_search"
    private const val KEY_EDGE_ENABLED = "edge_enabled"
    private const val KEY_EDGE_SIDE = "edge_side"
    private const val KEY_EDGE_POS = "edge_pos"
    private const val KEY_EDGE_HEIGHT = "edge_height_dp"
    private const val KEY_EDGE_THICKNESS = "edge_thickness_dp"
    private const val KEY_EDGE_OPACITY = "edge_opacity_pct"
    private const val KEY_EDGE_MARGIN = "edge_margin_dp"
    private const val KEY_EDGE_AMOLED = "edge_amoled"
    private const val KEY_EDGE_FADE_MIN = "edge_fade_min"

    private fun sp(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun isDirectToSearch(context: Context): Boolean = sp(context).getBoolean(KEY_DIRECT_TO_SEARCH, false)
    fun setDirectToSearch(context: Context, value: Boolean) {
        sp(context).edit().putBoolean(KEY_DIRECT_TO_SEARCH, value).apply()
    }

    fun isEdgeEnabled(context: Context): Boolean = sp(context).getBoolean(KEY_EDGE_ENABLED, false)
    fun getEdgeSide(context: Context): LandscapeSide = runCatching {
        LandscapeSide.valueOf(sp(context).getString(KEY_EDGE_SIDE, LandscapeSide.RIGHT.name)!!)
    }.getOrDefault(LandscapeSide.RIGHT)
    fun getEdgePositionPercent(context: Context): Int = sp(context).getInt(KEY_EDGE_POS, 55).coerceIn(15, 85)
    fun getEdgeHeightDp(context: Context): Int = sp(context).getInt(KEY_EDGE_HEIGHT, 64).coerceIn(40, 120)
    fun getEdgeThicknessDp(context: Context): Int = sp(context).getInt(KEY_EDGE_THICKNESS, 5).coerceIn(2, 14)
    fun getEdgeOpacityPercent(context: Context): Int = sp(context).getInt(KEY_EDGE_OPACITY, 80).coerceIn(20, 100)
    fun getEdgeMarginDp(context: Context): Int = sp(context).getInt(KEY_EDGE_MARGIN, 0).coerceIn(0, 24)
    fun isEdgeAmoledProtection(context: Context): Boolean = sp(context).getBoolean(KEY_EDGE_AMOLED, true)
    fun getEdgeFadeMinutes(context: Context): Int = sp(context).getInt(KEY_EDGE_FADE_MIN, 3).coerceIn(2, 5)

    fun saveEdgeConfig(
        context: Context,
        enabled: Boolean,
        side: LandscapeSide,
        positionPercent: Int,
        heightDp: Int,
        thicknessDp: Int,
        opacityPercent: Int,
        marginDp: Int,
        amoledProtection: Boolean,
        fadeMinutes: Int
    ) {
        sp(context).edit()
            .putBoolean(KEY_EDGE_ENABLED, enabled)
            .putString(KEY_EDGE_SIDE, side.name)
            .putInt(KEY_EDGE_POS, positionPercent.coerceIn(15, 85))
            .putInt(KEY_EDGE_HEIGHT, heightDp.coerceIn(40, 120))
            .putInt(KEY_EDGE_THICKNESS, thicknessDp.coerceIn(2, 14))
            .putInt(KEY_EDGE_OPACITY, opacityPercent.coerceIn(20, 100))
            .putInt(KEY_EDGE_MARGIN, marginDp.coerceIn(0, 24))
            .putBoolean(KEY_EDGE_AMOLED, amoledProtection)
            .putInt(KEY_EDGE_FADE_MIN, fadeMinutes.coerceIn(2, 5))
            .apply()
    }
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val WELCOME_DONE = booleanPreferencesKey("welcome_done")
        val DIRECT_TO_SEARCH = booleanPreferencesKey("direct_to_search")
        val EMPTY_STATE_MODE = stringPreferencesKey("empty_state_mode")
        val EMPTY_STATE_RECENT_COUNT = intPreferencesKey("empty_state_recent_count")
        val EMPTY_STATE_MOST_USED_COUNT = intPreferencesKey("empty_state_most_used_count")
        val RECENT_PACKAGES = stringPreferencesKey("recent_packages")
        val LAUNCH_COUNTS = stringPreferencesKey("launch_counts")
        val SEARCH_SHORTCUTS = booleanPreferencesKey("search_shortcuts")
        val SEARCH_SETTINGS = booleanPreferencesKey("search_settings")
        val SEARCH_CONTACTS = booleanPreferencesKey("search_contacts")
        val SEARCH_PACKAGE_NAMES = booleanPreferencesKey("search_package_names")
        val MAX_APP_RESULTS = intPreferencesKey("max_app_results")
        val MAX_CONTACT_RESULTS = intPreferencesKey("max_contact_results")
        val ENTER_TO_OPEN = booleanPreferencesKey("enter_to_open")
        val TOOLS_JSON = stringPreferencesKey("tools_json")
        val TOOLS_ONLY_EMPTY = booleanPreferencesKey("tools_only_empty")
        val CALENDAR_START_SUNDAY = booleanPreferencesKey("calendar_start_sunday")
        val SEARCH_ACTIONS = stringPreferencesKey("search_actions")
        val EDGE_ENABLED = booleanPreferencesKey("edge_enabled")
        val EDGE_SIDE = stringPreferencesKey("edge_side")
        val EDGE_POS = intPreferencesKey("edge_pos")
        val EDGE_HEIGHT = intPreferencesKey("edge_height_dp")
        val EDGE_THICKNESS = intPreferencesKey("edge_thickness_dp")
        val EDGE_OPACITY = intPreferencesKey("edge_opacity_pct")
        val EDGE_MARGIN = intPreferencesKey("edge_margin_dp")
        val EDGE_AMOLED = booleanPreferencesKey("edge_amoled")
        val EDGE_FADE_MIN = intPreferencesKey("edge_fade_min")
        val APP_FONT = stringPreferencesKey("app_font")
        val CUSTOM_FONT_NAME = stringPreferencesKey("custom_font_name")
        val LANDSCAPE_SIDE = stringPreferencesKey("landscape_side")
        val BLUR_RADIUS = intPreferencesKey("blur_radius")
        val DIM_PERCENT = intPreferencesKey("dim_percent")
        val HAPTICS = booleanPreferencesKey("haptics")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_STATIC_COLORS = booleanPreferencesKey("use_static_colors")
        val STATIC_PALETTE = stringPreferencesKey("static_palette")
        val CUSTOM_COLOR_HUE = androidx.datastore.preferences.core.floatPreferencesKey("custom_color_hue")
        val MONOCHROMATIC_THEME = booleanPreferencesKey("monochromatic_theme")
        val AMOLED_THEME = booleanPreferencesKey("amoled_theme")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            hasCompletedWelcome = prefs[Keys.WELCOME_DONE] ?: false,
            directToSearchIcon = prefs[Keys.DIRECT_TO_SEARCH] ?: false,
            emptyStateMode = runCatching {
                EmptyStateMode.valueOf(prefs[Keys.EMPTY_STATE_MODE] ?: EmptyStateMode.RECENT.name)
            }.getOrDefault(EmptyStateMode.RECENT),
            emptyStateRecentCount = normalizeEmptyCount(prefs[Keys.EMPTY_STATE_RECENT_COUNT] ?: 4),
            emptyStateMostUsedCount = normalizeEmptyCount(prefs[Keys.EMPTY_STATE_MOST_USED_COUNT] ?: 4),
            recentPackages = decodeStringList(prefs[Keys.RECENT_PACKAGES].orEmpty()),
            launchCounts = decodeCountsMap(prefs[Keys.LAUNCH_COUNTS].orEmpty()),
            searchShortcuts = prefs[Keys.SEARCH_SHORTCUTS] ?: true,
            searchSettings = prefs[Keys.SEARCH_SETTINGS] ?: true,
            searchContacts = prefs[Keys.SEARCH_CONTACTS] ?: false,
            searchPackageNames = prefs[Keys.SEARCH_PACKAGE_NAMES] ?: false,
            maxAppResults = (prefs[Keys.MAX_APP_RESULTS] ?: 5).coerceIn(2, 10),
            maxContactResults = (prefs[Keys.MAX_CONTACT_RESULTS] ?: 2).coerceIn(2, 10),
            enterToOpen = prefs[Keys.ENTER_TO_OPEN] ?: true,
            tools = ToolPref.decodeList(prefs[Keys.TOOLS_JSON].orEmpty()),
            toolsOnlyOnEmptyState = prefs[Keys.TOOLS_ONLY_EMPTY] ?: false,
            calendarStartOnSunday = prefs[Keys.CALENDAR_START_SUNDAY] ?: true,
            searchActions = SearchAction.decodeList(prefs[Keys.SEARCH_ACTIONS].orEmpty()),
            edgeHandleEnabled = prefs[Keys.EDGE_ENABLED] ?: false,
            edgeSide = runCatching {
                LandscapeSide.valueOf(prefs[Keys.EDGE_SIDE] ?: LandscapeSide.RIGHT.name)
            }.getOrDefault(LandscapeSide.RIGHT),
            edgePositionPercent = (prefs[Keys.EDGE_POS] ?: 55).coerceIn(15, 85),
            edgeHeightDp = (prefs[Keys.EDGE_HEIGHT] ?: 64).coerceIn(40, 120),
            edgeThicknessDp = (prefs[Keys.EDGE_THICKNESS] ?: 5).coerceIn(2, 14),
            edgeOpacityPercent = (prefs[Keys.EDGE_OPACITY] ?: 80).coerceIn(20, 100),
            edgeMarginDp = (prefs[Keys.EDGE_MARGIN] ?: 0).coerceIn(0, 24),
            edgeAmoledProtection = prefs[Keys.EDGE_AMOLED] ?: true,
            edgeFadeMinutes = (prefs[Keys.EDGE_FADE_MIN] ?: 3).coerceIn(2, 5),
            appFont = runCatching {
                AppFont.valueOf(prefs[Keys.APP_FONT] ?: AppFont.GOOGLE_SANS_FLEX.name)
            }.getOrDefault(AppFont.GOOGLE_SANS_FLEX),
            customFontName = prefs[Keys.CUSTOM_FONT_NAME].orEmpty(),
            landscapeSide = runCatching {
                LandscapeSide.valueOf(prefs[Keys.LANDSCAPE_SIDE] ?: LandscapeSide.LEFT.name)
            }.getOrDefault(LandscapeSide.LEFT),
            blurRadiusDp = (prefs[Keys.BLUR_RADIUS] ?: 22).coerceIn(0, 48),
            dimPercent = (prefs[Keys.DIM_PERCENT] ?: 38).coerceIn(0, 75),
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            useStaticColors = prefs[Keys.USE_STATIC_COLORS] ?: false,
            staticPalette = runCatching {
                StaticPalette.valueOf(prefs[Keys.STATIC_PALETTE] ?: StaticPalette.SKY.name)
            }.getOrDefault(StaticPalette.SKY),
            customColorHue = (prefs[Keys.CUSTOM_COLOR_HUE] ?: 220f).coerceIn(0f, 360f),
            monochromaticTheme = prefs[Keys.MONOCHROMATIC_THEME] ?: false,
            amoledTheme = prefs[Keys.AMOLED_THEME] ?: false
        ).also { cachedSnapshot = it }
    }

    suspend fun getSnapshot(): AppPreferences =
        cachedSnapshot ?: preferencesFlow.first().also { cachedSnapshot = it }

    companion object {
        @Volatile
        var cachedSnapshot: AppPreferences? = null
    }

    suspend fun setWelcomeCompleted() {
        context.dataStore.edit { it[Keys.WELCOME_DONE] = true }
    }

    suspend fun setDirectToSearchIcon(enabled: Boolean) {
        FastPrefs.setDirectToSearch(context, enabled)
        context.dataStore.edit { it[Keys.DIRECT_TO_SEARCH] = enabled }
    }

    private fun normalizeEmptyCount(count: Int): Int = when {
        count >= 10 -> 12
        count >= 6 -> 8
        else -> 4
    }

    suspend fun setEmptyStateMode(mode: EmptyStateMode) {
        context.dataStore.edit { it[Keys.EMPTY_STATE_MODE] = mode.name }
    }

    suspend fun setEmptyStateRecentCount(count: Int) {
        context.dataStore.edit { it[Keys.EMPTY_STATE_RECENT_COUNT] = normalizeEmptyCount(count) }
    }

    suspend fun setEmptyStateMostUsedCount(count: Int) {
        context.dataStore.edit { it[Keys.EMPTY_STATE_MOST_USED_COUNT] = normalizeEmptyCount(count) }
    }

    suspend fun recordAppLaunch(packageName: String) {
        context.dataStore.edit { prefs ->
            val currentRecent = decodeStringList(prefs[Keys.RECENT_PACKAGES].orEmpty()).toMutableList()
            currentRecent.remove(packageName)
            currentRecent.add(0, packageName)
            prefs[Keys.RECENT_PACKAGES] = encodeStringList(currentRecent.take(12))

            val counts = decodeCountsMap(prefs[Keys.LAUNCH_COUNTS].orEmpty()).toMutableMap()
            counts[packageName] = (counts[packageName] ?: 0) + 1
            prefs[Keys.LAUNCH_COUNTS] = encodeCountsMap(counts)
        }
    }

    suspend fun setSearchShortcuts(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SEARCH_SHORTCUTS] = enabled }
    }

    suspend fun setSearchSettings(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SEARCH_SETTINGS] = enabled }
    }

    suspend fun setSearchContacts(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SEARCH_CONTACTS] = enabled }
    }

    suspend fun setSearchPackageNames(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SEARCH_PACKAGE_NAMES] = enabled }
    }

    suspend fun setMaxAppResults(count: Int) {
        context.dataStore.edit { it[Keys.MAX_APP_RESULTS] = count.coerceIn(2, 10) }
    }

    suspend fun setMaxContactResults(count: Int) {
        context.dataStore.edit { it[Keys.MAX_CONTACT_RESULTS] = count.coerceIn(2, 10) }
    }

    suspend fun setEnterToOpen(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ENTER_TO_OPEN] = enabled }
    }

    suspend fun setTools(tools: List<ToolPref>) {
        context.dataStore.edit { it[Keys.TOOLS_JSON] = ToolPref.encodeList(tools) }
    }

    suspend fun setToolsOnlyOnEmptyState(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TOOLS_ONLY_EMPTY] = enabled }
    }

    suspend fun setCalendarStartOnSunday(startOnSunday: Boolean) {
        context.dataStore.edit { it[Keys.CALENDAR_START_SUNDAY] = startOnSunday }
    }

    suspend fun setSearchActions(actions: List<SearchAction>) {
        context.dataStore.edit { it[Keys.SEARCH_ACTIONS] = SearchAction.encodeList(actions) }
    }

    suspend fun setAppFont(font: AppFont) {
        context.dataStore.edit { it[Keys.APP_FONT] = font.name }
    }

    suspend fun setCustomFont(name: String, selectNow: Boolean = true) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CUSTOM_FONT_NAME] = name
            if (selectNow) prefs[Keys.APP_FONT] = AppFont.CUSTOM.name
        }
    }

    suspend fun updateEdgeHandleConfig(
        enabled: Boolean? = null,
        side: LandscapeSide? = null,
        positionPercent: Int? = null,
        heightDp: Int? = null,
        thicknessDp: Int? = null,
        opacityPercent: Int? = null,
        marginDp: Int? = null,
        amoledProtection: Boolean? = null,
        fadeMinutes: Int? = null
    ) {
        val snap = getSnapshot()
        val nextEnabled = enabled ?: snap.edgeHandleEnabled
        val nextSide = side ?: snap.edgeSide
        val nextPos = (positionPercent ?: snap.edgePositionPercent).coerceIn(15, 85)
        val nextHeight = (heightDp ?: snap.edgeHeightDp).coerceIn(40, 120)
        val nextThickness = (thicknessDp ?: snap.edgeThicknessDp).coerceIn(2, 14)
        val nextOpacity = (opacityPercent ?: snap.edgeOpacityPercent).coerceIn(20, 100)
        val nextMargin = (marginDp ?: snap.edgeMarginDp).coerceIn(0, 24)
        val nextAmoled = amoledProtection ?: snap.edgeAmoledProtection
        val nextFade = (fadeMinutes ?: snap.edgeFadeMinutes).coerceIn(2, 5)
        FastPrefs.saveEdgeConfig(
            context, nextEnabled, nextSide, nextPos, nextHeight, nextThickness, nextOpacity, nextMargin, nextAmoled, nextFade
        )
        context.dataStore.edit { prefs ->
            prefs[Keys.EDGE_ENABLED] = nextEnabled
            prefs[Keys.EDGE_SIDE] = nextSide.name
            prefs[Keys.EDGE_POS] = nextPos
            prefs[Keys.EDGE_HEIGHT] = nextHeight
            prefs[Keys.EDGE_THICKNESS] = nextThickness
            prefs[Keys.EDGE_OPACITY] = nextOpacity
            prefs[Keys.EDGE_MARGIN] = nextMargin
            prefs[Keys.EDGE_AMOLED] = nextAmoled
            prefs[Keys.EDGE_FADE_MIN] = nextFade
        }
    }

    suspend fun setLandscapeSide(side: LandscapeSide) {
        context.dataStore.edit { it[Keys.LANDSCAPE_SIDE] = side.name }
    }

    suspend fun setBlurRadius(radiusDp: Int) {
        context.dataStore.edit { it[Keys.BLUR_RADIUS] = radiusDp.coerceIn(0, 48) }
    }

    suspend fun setDimPercent(percent: Int) {
        context.dataStore.edit { it[Keys.DIM_PERCENT] = percent.coerceIn(0, 75) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setUseStaticColors(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_STATIC_COLORS] = enabled }
    }

    suspend fun setStaticPalette(palette: StaticPalette) {
        context.dataStore.edit { it[Keys.STATIC_PALETTE] = palette.name }
    }

    suspend fun setCustomColorHue(hue: Float) {
        context.dataStore.edit { it[Keys.CUSTOM_COLOR_HUE] = hue.coerceIn(0f, 360f) }
    }

    suspend fun setMonochromaticTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MONOCHROMATIC_THEME] = enabled }
    }

    suspend fun setAmoledTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AMOLED_THEME] = enabled }
    }

    private fun encodeStringList(items: List<String>): String = JSONArray(items).toString()

    private fun decodeStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeCountsMap(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeCountsMap(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, obj.optInt(key, 0))
                }
            }
        }.getOrDefault(emptyMap())
    }
}
