package com.assistantlauncher.data

import org.json.JSONArray
import org.json.JSONObject

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class LandscapeSide(val label: String) {
    LEFT("Left"),
    RIGHT("Right")
}

enum class StaticPalette(val label: String, val swatchArgb: Long) {
    SKY("Pixel Sky", 0xFF4263A6),
    SAGE("Eucalyptus", 0xFF3D6B52),
    CLAY("Terracotta", 0xFFA64D32),
    IRIS("Soft Iris", 0xFF6B4EA8),
    AMBER("Amber", 0xFFA67617),
    ROSE("Soft Rose", 0xFFA63F66)
}

enum class AppFont(val label: String, val category: String) {
    GOOGLE_SANS_FLEX("Google Sans Flex", "Default · Variable"),
    ROBOTO("Roboto", "Android Sans"),
    GEIST("Geist", "Modern Tech Sans"),
    INTER("Inter", "UI Sans"),
    NUNITO("Nunito", "Rounded Sans"),
    SPACE_GROTESK("Space Grotesk", "Display Sans"),
    JETBRAINS_MONO("JetBrains Mono", "Monospace"),
    FRAUNCES("Fraunces", "Soft Variable Serif"),
    SOURCE_SERIF_4("Source Serif 4", "Text Serif"),
    CUSTOM("Custom font", "Imported TTF / OTF")
}

enum class EmptyStateMode(val label: String, val description: String) {
    BLANK("Blank", "Nothing shown until you type"),
    RECENT("Recently launched", "Last 4 apps opened from SearchMax"),
    MOST_USED("Most used", "Top 4 apps via Usage Access")
}

enum class SearchActionKind {
    GOOGLE,
    PLAY_STORE,
    YOUTUBE,
    BROWSER,
    CUSTOM
}

data class SearchAction(
    val id: String,
    val label: String,
    val urlTemplate: String,
    val enabled: Boolean = true,
    val kind: SearchActionKind = SearchActionKind.CUSTOM
) {
    val isBuiltIn: Boolean get() = kind != SearchActionKind.CUSTOM

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("label", label)
        put("url", urlTemplate)
        put("enabled", enabled)
        put("kind", kind.name)
    }

    companion object {
        val DEFAULTS: List<SearchAction> = listOf(
            SearchAction(
                id = "google",
                label = "Google",
                urlTemplate = "https://www.google.com/search?q={query}",
                enabled = true,
                kind = SearchActionKind.GOOGLE
            ),
            SearchAction(
                id = "play_store",
                label = "Play Store",
                urlTemplate = "market://search?q={query}",
                enabled = true,
                kind = SearchActionKind.PLAY_STORE
            ),
            SearchAction(
                id = "youtube",
                label = "YouTube",
                urlTemplate = "https://www.youtube.com/results?search_query={query}",
                enabled = true,
                kind = SearchActionKind.YOUTUBE
            ),
            SearchAction(
                id = "browser",
                label = "Browser",
                urlTemplate = "https://www.google.com/search?q={query}",
                enabled = true,
                kind = SearchActionKind.BROWSER
            )
        )

        fun fromJson(obj: JSONObject): SearchAction = SearchAction(
            id = obj.getString("id"),
            label = obj.getString("label"),
            urlTemplate = obj.optString("url", "https://www.google.com/search?q={query}"),
            enabled = obj.optBoolean("enabled", true),
            kind = runCatching {
                SearchActionKind.valueOf(obj.optString("kind", SearchActionKind.CUSTOM.name))
            }.getOrDefault(SearchActionKind.CUSTOM)
        )

        fun encodeList(items: List<SearchAction>): String {
            val arr = JSONArray()
            items.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun decodeList(raw: String): List<SearchAction> {
            if (raw.isBlank()) return DEFAULTS
            return runCatching {
                val arr = JSONArray(raw)
                val parsed = buildList(arr.length()) {
                    for (i in 0 until arr.length()) {
                        add(fromJson(arr.getJSONObject(i)))
                    }
                }
                if (parsed.isEmpty()) DEFAULTS else parsed
            }.getOrDefault(DEFAULTS)
        }
    }
}

/**
 * Legacy compatibility types kept only for AppIcon/Calculator tool references.
 */
enum class LaunchKind(val defaultBadge: String) {
    ASSIST("Assistant"),
    VOICE("Voice"),
    APP("App"),
    TOOL("Tool")
}

enum class BuiltInTool(
    val packageId: String,
    val displayName: String,
    val description: String,
    val badge: String
) {
    CALCULATOR(
        packageId = "tool:calculator",
        displayName = "Calculator",
        description = "Floating calculator inside the popup",
        badge = "Tool"
    ),
    CALENDAR(
        packageId = "tool:calendar",
        displayName = "Calendar",
        description = "Quick month view inside the popup",
        badge = "Tool"
    )
}

data class ToolPref(
    val tool: BuiltInTool,
    val enabled: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", tool.name)
        put("enabled", enabled)
    }

    companion object {
        val DEFAULTS: List<ToolPref> = BuiltInTool.entries.map { ToolPref(it, enabled = true) }

        fun encodeList(items: List<ToolPref>): String {
            val arr = JSONArray()
            items.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun decodeList(raw: String): List<ToolPref> {
            if (raw.isBlank()) return DEFAULTS
            return runCatching {
                val arr = JSONArray(raw)
                val seen = HashSet<BuiltInTool>()
                val out = mutableListOf<ToolPref>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val tool = runCatching { BuiltInTool.valueOf(obj.getString("id")) }.getOrNull() ?: continue
                    if (seen.add(tool)) {
                        out.add(ToolPref(tool, enabled = obj.optBoolean("enabled", true)))
                    }
                }
                // Append any newly added built-in tools automatically
                BuiltInTool.entries.forEach { tool ->
                    if (seen.add(tool)) out.add(ToolPref(tool, enabled = true))
                }
                if (out.isEmpty()) DEFAULTS else out
            }.getOrDefault(DEFAULTS)
        }
    }
}

data class PinnedEntry(
    val packageName: String,
    val componentClass: String?,
    val launchKind: LaunchKind
)

data class AppPreferences(
    val hasCompletedWelcome: Boolean = false,
    // Trigger behavior (OFF by default so first launch greets user with onboarding)
    val directToSearchIcon: Boolean = false,
    // Empty state
    val emptyStateMode: EmptyStateMode = EmptyStateMode.RECENT,
    val emptyStateRecentCount: Int = 4,
    val emptyStateMostUsedCount: Int = 4,
    val recentPackages: List<String> = emptyList(),
    val launchCounts: Map<String, Int> = emptyMap(),
    // Search scope (Apps is always enabled)
    val searchShortcuts: Boolean = true,
    val searchSettings: Boolean = true,
    val searchContacts: Boolean = false,
    val searchPackageNames: Boolean = false,
    // Result limits & Enter behavior
    val maxAppResults: Int = 5,
    val maxContactResults: Int = 2,
    val enterToOpen: Boolean = true,
    // Tools (reorderable + toggleable, shown in blank state and optionally while searching)
    val tools: List<ToolPref> = ToolPref.DEFAULTS,
    val toolsOnlyOnEmptyState: Boolean = false,
    val calendarStartOnSunday: Boolean = true,
    // Quick search actions (reorderable + toggleable + custom)
    val searchActions: List<SearchAction> = SearchAction.DEFAULTS,
    // Floating edge handle
    val edgeHandleEnabled: Boolean = false,
    val edgeSide: LandscapeSide = LandscapeSide.RIGHT,
    val edgePositionPercent: Int = 55,
    val edgeHeightDp: Int = 64,
    val edgeThicknessDp: Int = 5,
    val edgeOpacityPercent: Int = 80,
    val edgeMarginDp: Int = 0,
    val edgeAmoledProtection: Boolean = true,
    val edgeFadeMinutes: Int = 3,
    // Typography
    val appFont: AppFont = AppFont.GOOGLE_SANS_FLEX,
    val customFontName: String = "",
    // Popup layout & look
    val landscapeSide: LandscapeSide = LandscapeSide.LEFT,
    val blurRadiusDp: Int = 22,
    val dimPercent: Int = 38,
    val hapticsEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useStaticColors: Boolean = false,
    val staticPalette: StaticPalette = StaticPalette.SKY,
    val customColorHue: Float = 220f,
    val monochromaticTheme: Boolean = false,
    val amoledTheme: Boolean = false
)
