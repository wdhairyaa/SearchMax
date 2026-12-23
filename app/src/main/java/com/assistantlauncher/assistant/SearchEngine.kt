package com.assistantlauncher.assistant

import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.provider.ContactsContract
import android.provider.Settings
import androidx.compose.runtime.Immutable
import com.assistantlauncher.MainActivity
import com.assistantlauncher.data.SearchAction
import com.assistantlauncher.data.SearchActionKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Immutable
sealed interface SearchResultItem {
    val id: String
    val score: Int

    @Immutable
    data class AppItem(
        val packageName: String,
        val label: String,
        val labelLower: String,
        val words: Array<String>,
        val initials: String,
        val pkgLower: String,
        val componentClass: String?,
        override val score: Int = 0
    ) : SearchResultItem {
        override val id: String get() = "app:$packageName"
    }

    @Immutable
    data class ShortcutItem(
        val packageName: String,
        val appLabel: String,
        val appLabelLower: String,
        val label: String,
        val labelLower: String,
        val words: Array<String>,
        val initials: String,
        val intent: Intent? = null,
        val shortcutId: String? = null,
        override val score: Int = 0
    ) : SearchResultItem {
        override val id: String get() = "sc:$packageName:${shortcutId ?: label}:${intent?.toUri(0)?.hashCode() ?: 0}"
    }

    @Immutable
    data class SettingItem(
        val title: String,
        val titleLower: String,
        val words: Array<String>,
        val initials: String,
        val subtitle: String,
        val keywords: String,
        val intentAction: String,
        val usePackageUri: Boolean = false,
        override val score: Int = 0
    ) : SearchResultItem {
        override val id: String get() = "set:$title"
    }

    @Immutable
    data class ContactItem(
        val contactId: Long,
        val lookupKey: String,
        val displayName: String,
        val nameLower: String,
        val words: Array<String>,
        val initials: String,
        val phoneNumber: String,
        val phoneDigits: String,
        override val score: Int = 0
    ) : SearchResultItem {
        override val id: String get() = "contact:$contactId"
    }
}

@Immutable
data class GroupedSearchResults(
    val appsAndShortcuts: List<SearchResultItem> = emptyList(),
    val settings: List<SearchResultItem.SettingItem> = emptyList(),
    val contacts: List<SearchResultItem.ContactItem> = emptyList()
) {
    val isEmpty: Boolean
        get() = appsAndShortcuts.isEmpty() && settings.isEmpty() && contacts.isEmpty()

    val topMatch: SearchResultItem?
        get() = appsAndShortcuts.firstOrNull() ?: settings.firstOrNull() ?: contacts.firstOrNull()
}

/**
 * Near-0ms, 100% offline in-memory search engine for SearchMax:
 * 1. Stale-while-revalidate disk snapshot (cacheDir) for instant post-reboot startup.
 * 2. Live LauncherApps.Callback (including shortcut updates) & Contacts ContentObserver.
 * 3. Pre-tokenized lowercase words/initials + first-character inverted prefix index.
 * 4. Incremental narrowing cache (typing "s" -> "sp" -> "spo" only rescans the tiny subset).
 * 5. Synchronous searchGroupedInstant() with zero coroutine hop and zero debounce.
 * 6. Pre-warmed bounded ImageBitmap IconCache so icons render immediately on Frame 1.
 */
object SearchEngine {

    private const val SNAPSHOT_FILE = "searchmax_apps_cache_v1.json"

    private val bgExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "SearchMaxIndex").apply { priority = Thread.NORM_PRIORITY - 1 }
    }
    private val observerRegistered = AtomicBoolean(false)
    private val contactsObserverRegistered = AtomicBoolean(false)

    @Volatile
    private var cachedApps: Array<SearchResultItem.AppItem> = emptyArray()

    @Volatile
    private var appsByPkg: Map<String, SearchResultItem.AppItem> = emptyMap()

    // Inverted first-character bucket for O(1) candidate lookup on 1+ char queries
    @Volatile
    private var appFirstCharIndex: Map<Char, IntArray> = emptyMap()

    @Volatile
    private var cachedShortcuts: Array<SearchResultItem.ShortcutItem> = emptyArray()

    @Volatile
    private var shortcutsByPkg: Map<String, List<SearchResultItem.ShortcutItem>> = emptyMap()

    private val _shortcutsVersion = MutableStateFlow(0)
    val shortcutsVersion: StateFlow<Int> = _shortcutsVersion.asStateFlow()

    private val _shortcutsStatus = MutableStateFlow("Checking shortcuts...")
    val shortcutsStatus: StateFlow<String> = _shortcutsStatus.asStateFlow()

    @Volatile
    private var cachedContacts: Array<SearchResultItem.ContactItem> = emptyArray()

    @Volatile
    private var isIndexReady: Boolean = false

    // Incremental narrowing cache for zero-allocation progressive typing
    private var lastQuery: String = ""
    private var lastSearchPackageNames: Boolean = false
    private var lastAppCandidates: Array<SearchResultItem.AppItem>? = null

    private fun buildSetting(
        title: String,
        subtitle: String,
        keywords: String,
        intentAction: String,
        usePackageUri: Boolean = false
    ): SearchResultItem.SettingItem {
        val lower = title.lowercase()
        val words = splitTokens(lower)
        return SearchResultItem.SettingItem(
            title = title,
            titleLower = lower,
            words = words,
            initials = computeInitials(words),
            subtitle = subtitle,
            keywords = keywords,
            intentAction = intentAction,
            usePackageUri = usePackageUri
        )
    }

    private val phoneSettings: Array<SearchResultItem.SettingItem> = arrayOf(
        buildSetting("Wi-Fi", "Internet & wireless networks", "wifi internet network wireless wlan", Settings.ACTION_WIFI_SETTINGS),
        buildSetting("Bluetooth", "Connected devices & pairing", "bluetooth bt headphones speaker pair earbuds", Settings.ACTION_BLUETOOTH_SETTINGS),
        buildSetting("Mobile network", "SIM, mobile data & roaming", "mobile data sim cellular 5g 4g lte roaming", Settings.ACTION_DATA_ROAMING_SETTINGS),
        buildSetting("Airplane mode", "Wireless toggles & flight mode", "airplane flight offline radio", Settings.ACTION_AIRPLANE_MODE_SETTINGS),
        buildSetting("NFC", "Contactless payments & tap", "nfc tap pay contactless", Settings.ACTION_NFC_SETTINGS),
        buildSetting("Display", "Brightness, timeout & screen", "display screen brightness font size dark theme", Settings.ACTION_DISPLAY_SETTINGS),
        buildSetting("Dark theme", "Display appearance & night mode", "dark mode theme night oled amoled", Settings.ACTION_DISPLAY_SETTINGS),
        buildSetting("Sound & vibration", "Volume, ringtones & haptics", "sound volume ringtone vibration audio haptics mute", Settings.ACTION_SOUND_SETTINGS),
        buildSetting("Battery", "Usage, charging & power saver", "battery charge saver power usage health", Intent.ACTION_POWER_USAGE_SUMMARY),
        buildSetting("Battery saver", "Reduce power usage", "battery saver low power eco", Settings.ACTION_BATTERY_SAVER_SETTINGS),
        buildSetting("Storage", "Space used & free storage", "storage space disk memory clean files", Settings.ACTION_INTERNAL_STORAGE_SETTINGS),
        buildSetting("Apps", "Installed apps & permissions", "apps applications manage uninstall permissions", Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS),
        buildSetting("Default apps", "Browser, assistant & phone", "default apps browser assistant launcher phone sms", Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
        buildSetting("Digital assistant", "Power button & swipe trigger", "assistant voice gemini default power button", Settings.ACTION_VOICE_INPUT_SETTINGS),
        buildSetting("Notifications", "App alerts & Do Not Disturb", "notifications alerts dnd do not disturb badges", Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS),
        buildSetting("Privacy", "Permission manager & controls", "privacy permissions mic camera tracking", Settings.ACTION_PRIVACY_SETTINGS),
        buildSetting("Security", "Screen lock, biometrics & PIN", "security lock pin fingerprint face unlock", Settings.ACTION_SECURITY_SETTINGS),
        buildSetting("Location", "GPS & location access", "location gps maps tracking", Settings.ACTION_LOCATION_SOURCE_SETTINGS),
        buildSetting("Accessibility", "Vision, audio & interaction", "accessibility talkback captions magnification", Settings.ACTION_ACCESSIBILITY_SETTINGS),
        buildSetting("Accounts", "Google & synced accounts", "accounts sync google backup email", Settings.ACTION_SYNC_SETTINGS),
        buildSetting("Date & time", "Clock, timezone & 24-hour", "date time clock timezone alarm", Settings.ACTION_DATE_SETTINGS),
        buildSetting("Languages", "System language & keyboard", "language keyboard input typing locale", Settings.ACTION_LOCALE_SETTINGS),
        buildSetting("Cast", "Screen mirroring & wireless display", "cast mirror tv chromecast screen", Settings.ACTION_CAST_SETTINGS),
        buildSetting("VPN", "Virtual private network", "vpn proxy tunnel network", Settings.ACTION_VPN_SETTINGS),
        buildSetting("Usage access", "Apps with usage stats permission", "usage stats access screen time most used", Settings.ACTION_USAGE_ACCESS_SETTINGS),
        buildSetting("Display over other apps", "Overlay permission for edge handle", "overlay draw over apps floating edge handle", Settings.ACTION_MANAGE_OVERLAY_PERMISSION, usePackageUri = true),
        buildSetting("Developer options", "USB debugging & animations", "developer usb adb debugging animations", Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS),
        buildSetting("About phone", "Device name, Android version & IMEI", "about phone version build model imei android", Settings.ACTION_DEVICE_INFO_SETTINGS),
        buildSetting("Settings", "Open Android Settings", "settings preferences system", Settings.ACTION_SETTINGS)
    )

    /**
     * Kicks off instant disk snapshot load + background live refresh + icon pre-warming.
     * Safe to call repeatedly from Application.onCreate(), services, or activities.
     */
    fun warmCacheAsync(context: Context, includeShortcuts: Boolean = true, includeContacts: Boolean = false) {
        val appCtx = context.applicationContext
        registerPackageObserver(appCtx)
        if (includeContacts) {
            registerContactsObserver(appCtx)
        }
        bgExecutor.execute {
            // 1. Stale-while-revalidate: load tiny JSON snapshot (~2 ms) if RAM is cold
            if (cachedApps.isEmpty()) {
                loadSnapshot(appCtx)
            }
            // 2. Refresh live app list from LauncherApps / PackageManager
            val apps = indexApps(appCtx)
            publishApps(apps)
            saveSnapshot(appCtx, apps)
            isIndexReady = true

            // 3. Pre-rasterize app icons in background so Frame 1 renders with zero Canvas decode
            IconCache.preloadPackages(appCtx, apps.map { it.packageName })

            // 4. Refresh ALL app shortcuts (LauncherApps when default assistant + upgraded static XML fallback)
            if (includeShortcuts) {
                publishShortcuts(indexAllShortcuts(appCtx, apps))
            }

            // 5. Load lightweight contacts index into RAM so contact search is also < 0.2 ms
            if (includeContacts && SystemStatusHelper.hasContactsPermission(appCtx)) {
                cachedContacts = indexContacts(appCtx)
            }
        }
    }

    /**
     * Re-indexes shortcuts asynchronously (e.g., right after user enables Default Assistant).
     */
    fun refreshShortcutsAsync(context: Context) {
        val appCtx = context.applicationContext
        bgExecutor.execute {
            val apps = if (cachedApps.isNotEmpty()) cachedApps else indexApps(appCtx).also { publishApps(it) }
            publishShortcuts(indexAllShortcuts(appCtx, apps))
        }
    }

    /**
     * O(1) lookup for expandable app chevron shortcuts inside the popup.
     */
    fun getShortcutsForPackage(packageName: String): List<SearchResultItem.ShortcutItem> =
        shortcutsByPkg[packageName].orEmpty()

    private fun publishShortcuts(all: Array<SearchResultItem.ShortcutItem>) {
        cachedShortcuts = all
        val grouped = HashMap<String, MutableList<SearchResultItem.ShortcutItem>>()
        for (sc in all) {
            grouped.getOrPut(sc.packageName) { ArrayList(4) }.add(sc)
        }
        shortcutsByPkg = grouped
        _shortcutsVersion.value = _shortcutsVersion.value + 1
    }

    /**
     * Ensures contacts RAM index is populated after user grants READ_CONTACTS permission.
     */
    fun refreshContactsAsync(context: Context) {
        val appCtx = context.applicationContext
        registerContactsObserver(appCtx)
        if (!SystemStatusHelper.hasContactsPermission(appCtx)) {
            cachedContacts = emptyArray()
            return
        }
        bgExecutor.execute {
            cachedContacts = indexContacts(appCtx)
        }
    }

    private fun registerPackageObserver(appCtx: Context) {
        if (!observerRegistered.compareAndSet(false, true)) return
        val launcherApps = appCtx.getSystemService(LauncherApps::class.java) ?: return
        runCatching {
            launcherApps.registerCallback(object : LauncherApps.Callback() {
                override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
                    if (packageName != null) IconCache.evict(packageName)
                    rebuildAppsAndShortcuts(appCtx)
                }

                override fun onPackageAdded(packageName: String?, user: UserHandle?) {
                    rebuildAppsAndShortcuts(appCtx)
                }

                override fun onPackageChanged(packageName: String?, user: UserHandle?) {
                    if (packageName != null) IconCache.evict(packageName)
                    rebuildAppsAndShortcuts(appCtx)
                }

                override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
                    rebuildAppsAndShortcuts(appCtx)
                }

                override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
                    rebuildAppsAndShortcuts(appCtx)
                }

                override fun onShortcutsChanged(
                    packageName: String,
                    shortcuts: MutableList<ShortcutInfo>,
                    user: UserHandle
                ) {
                    refreshShortcutsAsync(appCtx)
                }
            }, Handler(Looper.getMainLooper()))
        }
    }

    private fun registerContactsObserver(appCtx: Context) {
        if (!contactsObserverRegistered.compareAndSet(false, true)) return
        runCatching {
            appCtx.contentResolver.registerContentObserver(
                ContactsContract.Contacts.CONTENT_URI,
                true,
                object : ContentObserver(Handler(Looper.getMainLooper())) {
                    override fun onChange(selfChange: Boolean) {
                        if (SystemStatusHelper.hasContactsPermission(appCtx)) {
                            bgExecutor.execute {
                                cachedContacts = indexContacts(appCtx)
                            }
                        }
                    }
                }
            )
        }
    }

    private fun rebuildAppsAndShortcuts(appCtx: Context) {
        bgExecutor.execute {
            val apps = indexApps(appCtx)
            publishApps(apps)
            saveSnapshot(appCtx, apps)
            IconCache.preloadPackages(appCtx, apps.map { it.packageName })
            publishShortcuts(indexAllShortcuts(appCtx, apps))
        }
    }

    private fun publishApps(apps: Array<SearchResultItem.AppItem>) {
        cachedApps = apps
        appsByPkg = apps.associateBy { it.packageName }

        // Build first-character inverted index over label first char + every word first char
        val buckets = HashMap<Char, MutableList<Int>>(48)
        for (i in apps.indices) {
            val app = apps[i]
            val seen = HashSet<Char>(4)
            if (app.labelLower.isNotEmpty()) {
                val c = app.labelLower[0]
                if (seen.add(c)) buckets.getOrPut(c) { ArrayList() }.add(i)
            }
            for (w in app.words) {
                if (w.isNotEmpty() && seen.add(w[0])) {
                    buckets.getOrPut(w[0]) { ArrayList() }.add(i)
                }
            }
        }
        val finalized = HashMap<Char, IntArray>(buckets.size)
        for ((ch, list) in buckets) {
            finalized[ch] = list.toIntArray()
        }
        appFirstCharIndex = finalized
        // Reset progressive narrowing buffer
        lastQuery = ""
        lastAppCandidates = null
    }

    private fun loadSnapshot(appCtx: Context) {
        val file = File(appCtx.cacheDir, SNAPSHOT_FILE)
        if (!file.exists()) return
        runCatching {
            val arr = JSONArray(file.readText())
            val list = ArrayList<SearchResultItem.AppItem>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val pkg = obj.getString("p")
                val label = obj.getString("l")
                val cls = obj.optString("c").takeIf { it.isNotBlank() }
                val lower = label.lowercase()
                val words = splitTokens(lower)
                list.add(
                    SearchResultItem.AppItem(
                        packageName = pkg,
                        label = label,
                        labelLower = lower,
                        words = words,
                        initials = computeInitials(words),
                        pkgLower = pkg.lowercase(),
                        componentClass = cls
                    )
                )
            }
            if (list.isNotEmpty()) {
                publishApps(list.toTypedArray())
            }
        }
    }

    private fun saveSnapshot(appCtx: Context, apps: Array<SearchResultItem.AppItem>) {
        runCatching {
            val arr = JSONArray()
            for (app in apps) {
                arr.put(JSONObject().apply {
                    put("p", app.packageName)
                    put("l", app.label)
                    if (app.componentClass != null) put("c", app.componentClass)
                })
            }
            File(appCtx.cacheDir, SNAPSHOT_FILE).writeText(arr.toString())
        }
    }

    private fun indexApps(context: Context): Array<SearchResultItem.AppItem> {
        val pm = context.packageManager
        val selfPkg = context.packageName
        val map = linkedMapOf<String, SearchResultItem.AppItem>()

        val launcherApps = context.getSystemService(LauncherApps::class.java)
        runCatching {
            launcherApps?.getActivityList(null, Process.myUserHandle())?.forEach { info ->
                val pkg = info.componentName.packageName
                if (pkg == selfPkg || map.containsKey(pkg)) return@forEach
                val label = info.label?.toString()?.takeIf { it.isNotBlank() } ?: safeAppLabel(pm, pkg)
                val lower = label.lowercase()
                val words = splitTokens(lower)
                map[pkg] = SearchResultItem.AppItem(
                    packageName = pkg,
                    label = label,
                    labelLower = lower,
                    words = words,
                    initials = computeInitials(words),
                    pkgLower = pkg.lowercase(),
                    componentClass = info.componentName.className
                )
            }
        }

        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0)).forEach { info ->
            val pkg = info.activityInfo.packageName
            if (pkg == selfPkg || map.containsKey(pkg)) return@forEach
            val label = safeAppLabel(pm, pkg, info.loadLabel(pm)?.toString())
            val lower = label.lowercase()
            val words = splitTokens(lower)
            map[pkg] = SearchResultItem.AppItem(
                packageName = pkg,
                label = label,
                labelLower = lower,
                words = words,
                initials = computeInitials(words),
                pkgLower = pkg.lowercase(),
                componentClass = info.activityInfo.name
            )
        }

        return map.values.sortedBy { it.labelLower }.toTypedArray()
    }

    /**
     * Loads ALL app shortcuts (static + dynamic):
     * 1. When SearchMax is the active Default Digital Assistant (VoiceInteractionService),
     *    Android automatically grants LauncherApps.hasShortcutHostPermission() == true!
     *    That gives native access to EVERY manifest AND dynamic shortcut (including Navi,
     *    GPay, Paytm, Chrome, Gmail, WhatsApp, and non-exported targets) with zero extra
     *    permissions, and launches them directly via LauncherApps.startShortcut().
     * 2. Falls back to an upgraded static shortcuts.xml parser checking ALL launcher activities
     *    and activity-aliases, handling multiple <intent> tags (last intent wins), relative
     *    class names, targetActivity fallback, missing XML namespaces, and <extra> tags.
     */
    private fun indexAllShortcuts(
        context: Context,
        apps: Array<SearchResultItem.AppItem>
    ): Array<SearchResultItem.ShortcutItem> {
        val pm = context.packageManager
        val results = ArrayList<SearchResultItem.ShortcutItem>()
        val seenByPkgAndLabel = HashSet<String>(256)
        val appsMap = apps.associateBy { it.packageName }
        val user = Process.myUserHandle()
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        val hasHostAccess = launcherApps != null && runCatching {
            launcherApps.hasShortcutHostPermission()
        }.getOrDefault(false)
        var nativeCount = 0

        // Path A: Official Android LauncherApps API (active Default Digital Assistant / Launcher)
        if (hasHostAccess) {
            val baseFlags = LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC
            val pinnedFlags = baseFlags or LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            val collectedInfos = ArrayList<ShortcutInfo>(128)

            // Fast path: try one global IPC call first
            val globalOk = runCatching {
                val q = LauncherApps.ShortcutQuery().apply { setQueryFlags(pinnedFlags) }
                val list = launcherApps!!.getShortcuts(q, user).orEmpty()
                if (list.isNotEmpty()) {
                    collectedInfos.addAll(list)
                    true
                } else false
            }.getOrElse {
                runCatching {
                    val q = LauncherApps.ShortcutQuery().apply { setQueryFlags(baseFlags) }
                    val list = launcherApps!!.getShortcuts(q, user).orEmpty()
                    if (list.isNotEmpty()) {
                        collectedInfos.addAll(list)
                        true
                    } else false
                }.getOrDefault(false)
            }

            // Per-package fallback in case OEM ROM requires setPackage()
            if (!globalOk) {
                for (app in apps) {
                    runCatching {
                        val query = LauncherApps.ShortcutQuery().apply {
                            setPackage(app.packageName)
                            setQueryFlags(baseFlags)
                        }
                        collectedInfos.addAll(launcherApps!!.getShortcuts(query, user).orEmpty())
                    }
                }
            }

            val groupedInfos = collectedInfos
                .filter { it.isEnabled }
                .groupBy { it.`package` }

            for ((pkg, infos) in groupedInfos) {
                val app = appsMap[pkg] ?: continue
                val sorted = infos.sortedWith(
                    compareBy<ShortcutInfo>(
                        { if (it.isDeclaredInManifest) 0 else 1 },
                        { it.rank }
                    )
                )
                var addedForApp = 0
                for (info in sorted) {
                    if (addedForApp >= 12) break
                    val label = (info.shortLabel?.toString() ?: info.longLabel?.toString())
                        ?.trim().orEmpty()
                    if (label.isEmpty()) continue
                    val lower = label.lowercase()
                    val dedupKey = "$pkg|$lower"
                    if (!seenByPkgAndLabel.add(dedupKey)) continue
                    val words = splitTokens(lower)
                    results.add(
                        SearchResultItem.ShortcutItem(
                            packageName = pkg,
                            appLabel = app.label,
                            appLabelLower = app.labelLower,
                            label = label,
                            labelLower = lower,
                            words = words,
                            initials = computeInitials(words),
                            intent = info.intent,
                            shortcutId = info.id
                        )
                    )
                    addedForApp++
                    nativeCount++
                }
            }
        }

        // Pre-map ALL launcher activities and activity-aliases per package for static XML fallback
        val launcherComponentsByPkg = HashMap<String, MutableList<ComponentName>>()
        runCatching {
            val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val flags = (PackageManager.GET_META_DATA or PackageManager.MATCH_ALL).toLong()
            pm.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(flags)
            ).forEach { ri ->
                val ai = ri.activityInfo ?: return@forEach
                launcherComponentsByPkg
                    .getOrPut(ai.packageName) { ArrayList(2) }
                    .add(ComponentName(ai.packageName, ai.name))
            }
        }

        // Path B: Upgraded static shortcuts.xml parser (covers non-assistant mode or any missing apps)
        val androidNs = "http://schemas.android.com/apk/res/android"
        data class ParsedIntent(
            val action: String?,
            val targetPkg: String?,
            val targetCls: String?,
            val dataUri: String?,
            val extras: List<Pair<String, String>>
        )

        var staticCount = 0
        for (app in apps) {
            val components = launcherComponentsByPkg[app.packageName]
                ?: listOfNotNull(app.componentClass?.let { ComponentName(app.packageName, it) })
            var addedForApp = 0
            val checkedXmlIds = HashSet<Int>(2)

            for (comp in components) {
                if (addedForApp >= 12) break
                runCatching {
                    val ai = pm.getActivityInfo(
                        comp,
                        PackageManager.ComponentInfoFlags.of(PackageManager.GET_META_DATA.toLong())
                    )
                    val xmlResId = ai.metaData?.getInt("android.app.shortcuts", 0) ?: 0
                    if (xmlResId == 0 || !checkedXmlIds.add(xmlResId)) return@runCatching

                    val resources = pm.getResourcesForApplication(app.packageName)
                    val parser = resources.getXml(xmlResId)

                    var inShortcut = false
                    var shortcutEnabled = true
                    var shortLabel: String? = null
                    var longLabel: String? = null
                    var parsedIntents = mutableListOf<ParsedIntent>()
                    var curAction: String? = null
                    var curTargetPkg: String? = null
                    var curTargetCls: String? = null
                    var curDataUri: String? = null
                    var curExtras = mutableListOf<Pair<String, String>>()
                    var inIntent = false

                    fun attrStr(name: String): String? {
                        val resId = parser.getAttributeResourceValue(androidNs, name, 0)
                            .takeIf { it != 0 }
                            ?: parser.getAttributeResourceValue(null, name, 0)
                        if (resId != 0) {
                            val resolved = runCatching { resources.getString(resId) }.getOrNull()
                            if (!resolved.isNullOrBlank()) return resolved
                        }
                        return parser.getAttributeValue(androidNs, name)
                            ?: parser.getAttributeValue(null, name)
                    }

                    fun attrBool(name: String, default: Boolean): Boolean {
                        return if (parser.getAttributeValue(androidNs, name) != null) {
                            parser.getAttributeBooleanValue(androidNs, name, default)
                        } else if (parser.getAttributeValue(null, name) != null) {
                            parser.getAttributeBooleanValue(null, name, default)
                        } else default
                    }

                    var event = parser.eventType
                    while (event != XmlPullParser.END_DOCUMENT && addedForApp < 12) {
                        when (event) {
                            XmlPullParser.START_TAG -> {
                                when (parser.name) {
                                    "shortcut" -> {
                                        inShortcut = true
                                        shortcutEnabled = attrBool("enabled", true)
                                        shortLabel = resolveLabelAttr(parser, androidNs, "shortcutShortLabel", resources)
                                        longLabel = resolveLabelAttr(parser, androidNs, "shortcutLongLabel", resources)
                                        parsedIntents = mutableListOf()
                                        inIntent = false
                                    }
                                    "intent" -> if (inShortcut) {
                                        inIntent = true
                                        curAction = attrStr("action")
                                        curTargetPkg = attrStr("targetPackage")
                                        curTargetCls = attrStr("targetClass")
                                            ?: attrStr("targetActivity")?.replace('$', '_')
                                        curDataUri = attrStr("data")
                                        curExtras = mutableListOf()
                                    }
                                    "extra" -> if (inShortcut && inIntent) {
                                        val key = attrStr("name")
                                        val value = attrStr("value")
                                        if (!key.isNullOrBlank() && value != null) {
                                            curExtras.add(key to value)
                                        }
                                    }
                                }
                            }
                            XmlPullParser.END_TAG -> {
                                when (parser.name) {
                                    "intent" -> if (inShortcut && inIntent) {
                                        inIntent = false
                                        parsedIntents.add(
                                            ParsedIntent(
                                                action = curAction,
                                                targetPkg = curTargetPkg,
                                                targetCls = curTargetCls,
                                                dataUri = curDataUri,
                                                extras = curExtras
                                            )
                                        )
                                    }
                                    "shortcut" -> if (inShortcut) {
                                        inShortcut = false
                                        val bestLabel = (shortLabel ?: longLabel)?.trim().orEmpty()
                                        val lower = bestLabel.lowercase()
                                        // Android shortcut back-stack semantics: LAST <intent> is the leaf screen
                                        val leaf = parsedIntents.lastOrNull()
                                        if (shortcutEnabled && bestLabel.isNotEmpty() && leaf != null &&
                                            (!leaf.action.isNullOrBlank() || !leaf.targetCls.isNullOrBlank() || !leaf.dataUri.isNullOrBlank())
                                        ) {
                                            val pkg = leaf.targetPkg?.takeIf { it.isNotBlank() } ?: app.packageName
                                            val resolvedCls = leaf.targetCls?.let { cls ->
                                                if (cls.startsWith(".")) "$pkg$cls" else cls
                                            }
                                            val scIntent = Intent(leaf.action ?: Intent.ACTION_VIEW).apply {
                                                if (!leaf.dataUri.isNullOrBlank()) {
                                                    data = Uri.parse(leaf.dataUri)
                                                }
                                                if (!resolvedCls.isNullOrBlank()) {
                                                    component = ComponentName(pkg, resolvedCls)
                                                } else {
                                                    `package` = pkg
                                                }
                                                for ((k, v) in leaf.extras) {
                                                    putExtra(k, v)
                                                }
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            val resolved = pm.resolveActivity(scIntent, PackageManager.ResolveInfoFlags.of(0))
                                            if (resolved?.activityInfo?.exported == true &&
                                                seenByPkgAndLabel.add("${app.packageName}|$lower")
                                            ) {
                                                val words = splitTokens(lower)
                                                results.add(
                                                    SearchResultItem.ShortcutItem(
                                                        packageName = app.packageName,
                                                        appLabel = app.label,
                                                        appLabelLower = app.labelLower,
                                                        label = bestLabel,
                                                        labelLower = lower,
                                                        words = words,
                                                        initials = computeInitials(words),
                                                        intent = scIntent,
                                                        shortcutId = null
                                                    )
                                                )
                                                addedForApp++
                                                staticCount++
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        event = parser.next()
                    }
                    parser.close()
                }
            }
        }

        _shortcutsStatus.value = if (hasHostAccess) {
            "All shortcuts active (${results.size} found)"
        } else {
            "Static only ($staticCount found); set default assistant"
        }
        return results.toTypedArray()
    }

    private fun indexContacts(context: Context): Array<SearchResultItem.ContactItem> {
        val results = ArrayList<SearchResultItem.ContactItem>()
        val seenIds = HashSet<Long>()
        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val keyIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
                val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIdx)
                    if (!seenIds.add(id)) continue
                    val name = cursor.getString(nameIdx).orEmpty()
                    if (name.isBlank()) continue
                    val num = cursor.getString(numIdx).orEmpty()
                    val lower = name.lowercase()
                    val words = splitTokens(lower)
                    results.add(
                        SearchResultItem.ContactItem(
                            contactId = id,
                            lookupKey = cursor.getString(keyIdx).orEmpty(),
                            displayName = name,
                            nameLower = lower,
                            words = words,
                            initials = computeInitials(words),
                            phoneNumber = num,
                            phoneDigits = num.filter { it.isDigit() }
                        )
                    )
                }
            }
        }
        return results.toTypedArray()
    }

    /**
     * Synchronous sub-millisecond search — designed to run directly during state update
     * with ZERO coroutine hop, ZERO SQLite IPC, and ZERO debounce delay.
     */
    private class ScoredRef<T>(val item: T, val score: Int)

    /**
     * Synchronous near-0ms bundled search — zero copy() allocation on matched items so Compose
     * skips recomposing unchanged rows at 120Hz on mid-range devices.
     *
     * Priority & bundling:
     * - appsAndShortcuts: Apps strictly fill maxAppResults FIRST; Shortcuts only fill remaining slots.
     * - settings: separate middle bundle (up to 3).
     * - contacts: separate top bundle (up to maxContactResults).
     */
    fun searchGroupedInstant(
        rawQuery: String,
        includeShortcuts: Boolean,
        includeSettings: Boolean,
        includeContacts: Boolean,
        searchPackageNames: Boolean,
        recentPackages: List<String>,
        launchCounts: Map<String, Int>,
        maxAppResults: Int = 5,
        maxContactResults: Int = 2
    ): GroupedSearchResults {
        val q = rawQuery.trim().lowercase()
        if (q.isEmpty()) {
            lastQuery = ""
            lastAppCandidates = null
            return GroupedSearchResults()
        }

        val apps = cachedApps
        // Only narrow incrementally when searchPackageNames is unchanged (safe against fuzzy/typo edits)
        val canNarrow = lastQuery.isNotEmpty() &&
            lastSearchPackageNames == searchPackageNames &&
            q.startsWith(lastQuery) &&
            lastAppCandidates != null &&
            lastAppCandidates!!.isNotEmpty() &&
            q.length < 4
        val candidates: Array<SearchResultItem.AppItem> = if (canNarrow) lastAppCandidates!! else apps

        val appMatches = ArrayList<ScoredRef<SearchResultItem.AppItem>>(16)
        val matchedRawApps = ArrayList<SearchResultItem.AppItem>(16)

        if (q.length == 1) {
            val bucket = appFirstCharIndex[q[0]]
            if (bucket != null) {
                for (idx in bucket) {
                    if (idx >= apps.size) continue
                    val app = apps[idx]
                    val s = scoreFast(
                        app.labelLower,
                        app.words,
                        app.initials,
                        if (searchPackageNames) app.pkgLower else "",
                        q,
                        allowFuzzy = false
                    )
                    if (s > 0) {
                        val boost = usageBoost(app.packageName, recentPackages, launchCounts)
                        appMatches.add(ScoredRef(app, s + 24 + boost))
                        matchedRawApps.add(app)
                    }
                }
            }
        } else {
            for (app in candidates) {
                val s = scoreFast(
                    app.labelLower,
                    app.words,
                    app.initials,
                    if (searchPackageNames) app.pkgLower else "",
                    q,
                    allowFuzzy = q.length >= 4
                )
                if (s > 0) {
                    val boost = usageBoost(app.packageName, recentPackages, launchCounts)
                    appMatches.add(ScoredRef(app, s + 24 + boost))
                    matchedRawApps.add(app)
                }
            }
        }

        lastQuery = q
        lastSearchPackageNames = searchPackageNames
        lastAppCandidates = if (q.length in 2..3) matchedRawApps.toTypedArray() else null

        // Apps strictly fill maxAppResults FIRST!
        if (appMatches.size > 1) appMatches.sortByDescending { it.score }
        val appLimit = maxAppResults.coerceIn(2, 10)
        val appsAndShortcuts = ArrayList<SearchResultItem>(appLimit)
        val appsTaken = minOf(appMatches.size, appLimit)
        for (i in 0 until appsTaken) {
            appsAndShortcuts.add(appMatches[i].item)
        }

        // Shortcuts ONLY fill remaining slots inside maxAppResults (strictly lower priority than apps)
        val remainingSlots = appLimit - appsTaken
        if (includeShortcuts && remainingSlots > 0 && cachedShortcuts.isNotEmpty()) {
            val scMatches = ArrayList<ScoredRef<SearchResultItem.ShortcutItem>>(6)
            for (sc in cachedShortcuts) {
                val s = scoreFast(
                    sc.labelLower,
                    sc.words,
                    sc.initials,
                    sc.appLabelLower,
                    q,
                    allowFuzzy = q.length >= 4
                )
                if (s > 0) scMatches.add(ScoredRef(sc, s + 8))
            }
            if (scMatches.size > 1) scMatches.sortByDescending { it.score }
            val scTaken = minOf(scMatches.size, remainingSlots)
            for (i in 0 until scTaken) {
                appsAndShortcuts.add(scMatches[i].item)
            }
        }

        // Separate Phone Settings bundle (up to 3)
        val settingsList = if (includeSettings) {
            val stMatches = ArrayList<ScoredRef<SearchResultItem.SettingItem>>(4)
            for (st in phoneSettings) {
                val s = scoreFast(st.titleLower, st.words, st.initials, st.keywords, q, allowFuzzy = false)
                if (s > 0) stMatches.add(ScoredRef(st, s + 6))
            }
            if (stMatches.size > 1) stMatches.sortByDescending { it.score }
            val count = minOf(stMatches.size, 3)
            ArrayList<SearchResultItem.SettingItem>(count).apply {
                for (i in 0 until count) add(stMatches[i].item)
            }
        } else {
            emptyList()
        }

        // Separate Contacts bundle (up to maxContactResults)
        val contactsList = if (includeContacts && cachedContacts.isNotEmpty()) {
            val digitsOnly = q.all { it.isDigit() || it == '+' || it == ' ' }
            val cMatches = ArrayList<ScoredRef<SearchResultItem.ContactItem>>(6)
            for (c in cachedContacts) {
                val s = if (digitsOnly && q.length >= 2) {
                    val qDigits = q.filter { it.isDigit() }
                    if (qDigits.isNotEmpty() && c.phoneDigits.contains(qDigits)) 62 else 0
                } else {
                    scoreFast(c.nameLower, c.words, c.initials, "", q, allowFuzzy = q.length >= 4)
                }
                if (s > 0) cMatches.add(ScoredRef(c, s + 2))
            }
            if (cMatches.size > 1) cMatches.sortByDescending { it.score }
            val contactLimit = maxContactResults.coerceIn(2, 10)
            val count = minOf(cMatches.size, contactLimit)
            ArrayList<SearchResultItem.ContactItem>(count).apply {
                for (i in 0 until count) add(cMatches[i].item)
            }
        } else {
            emptyList()
        }

        return GroupedSearchResults(
            appsAndShortcuts = appsAndShortcuts,
            settings = settingsList,
            contacts = contactsList
        )
    }

    private fun usageBoost(pkg: String, recentPackages: List<String>, launchCounts: Map<String, Int>): Int {
        val recentIdx = recentPackages.indexOf(pkg)
        val recency = if (recentIdx in 0..4) (5 - recentIdx) * 2 else 0
        val freq = (launchCounts[pkg] ?: 0).coerceAtMost(10)
        return recency + freq
    }

    private fun scoreFast(
        labelLower: String,
        words: Array<String>,
        initials: String,
        extraLower: String,
        query: String,
        allowFuzzy: Boolean = false
    ): Int {
        if (labelLower == query) return 130
        if (labelLower.startsWith(query)) return 108 - (labelLower.length - query.length).coerceAtMost(20)
        for (w in words) {
            if (w.startsWith(query)) return 88
        }
        if (query.length >= 2 && initials.startsWith(query)) return 80
        if (labelLower.contains(query)) return 70
        if (allowFuzzy && query.length >= 4) {
            // Subtle 1-character typo tolerance against full label or word prefix
            if (isWithinOneEdit(labelLower, query)) return 46
            for (w in words) {
                if (w.length >= 4) {
                    if (isWithinOneEdit(w.take(query.length.coerceAtMost(w.length)), query)) return 44
                    if (w.length > query.length && isWithinOneEdit(w.take(query.length + 1), query)) return 44
                }
            }
        }
        if (query.length >= 2 && extraLower.isNotEmpty() && extraLower.contains(query)) return 36
        return 0
    }

    /**
     * Ultra-fast zero-allocation check for edit distance <= 1 (1 insert, delete, or substitution).
     */
    private fun isWithinOneEdit(a: String, b: String): Boolean {
        val lenA = a.length
        val lenB = b.length
        if (kotlin.math.abs(lenA - lenB) > 1) return false
        var i = 0
        var j = 0
        var edits = 0
        while (i < lenA && j < lenB) {
            if (a[i] == b[j]) {
                i++
                j++
            } else {
                if (++edits > 1) return false
                when {
                    lenA > lenB -> i++
                    lenB > lenA -> j++
                    else -> { i++; j++ }
                }
            }
        }
        if (i < lenA || j < lenB) edits++
        return edits <= 1
    }

    private fun splitTokens(lower: String): Array<String> =
        lower.split(' ', '-', '_', '.', '/').filter { it.isNotEmpty() }.toTypedArray()

    private fun computeInitials(words: Array<String>): String {
        if (words.isEmpty()) return ""
        val sb = StringBuilder(words.size)
        for (w in words) {
            if (w.isNotEmpty()) sb.append(w[0])
        }
        return sb.toString()
    }

    fun getEmptyStateApps(
        context: Context,
        recentPackages: List<String>,
        launchCounts: Map<String, Int>,
        mostUsed: Boolean,
        limit: Int = 4
    ): List<SearchResultItem.AppItem> {
        val byPkg = appsByPkg
        if (byPkg.isEmpty()) return emptyList()

        if (!mostUsed) {
            return recentPackages.mapNotNull { byPkg[it] }.take(limit)
        }

        if (SystemStatusHelper.hasUsageStatsPermission(context)) {
            val usm = context.getSystemService(UsageStatsManager::class.java)
            if (usm != null) {
                val now = System.currentTimeMillis()
                val weekAgo = now - 7L * 24 * 60 * 60 * 1000
                val stats = runCatching {
                    usm.queryUsageStats(UsageStatsManager.INTERVAL_WEEKLY, weekAgo, now)
                }.getOrNull().orEmpty()
                val mergedTime = HashMap<String, Long>()
                stats.forEach { st ->
                    if (byPkg.containsKey(st.packageName) && st.totalTimeInForeground > 0L) {
                        mergedTime[st.packageName] = (mergedTime[st.packageName] ?: 0L) + st.totalTimeInForeground
                    }
                }
                val top = mergedTime.entries
                    .sortedByDescending { it.value }
                    .mapNotNull { byPkg[it.key] }
                    .take(limit)
                if (top.isNotEmpty()) return top
            }
        }

        return launchCounts.entries
            .sortedByDescending { it.value }
            .mapNotNull { byPkg[it.key] }
            .take(limit)
    }

    private fun resolveLabelAttr(
        parser: android.content.res.XmlResourceParser,
        ns: String,
        attr: String,
        resources: android.content.res.Resources
    ): String? {
        val resId = parser.getAttributeResourceValue(ns, attr, 0)
            .takeIf { it != 0 }
            ?: parser.getAttributeResourceValue(null, attr, 0)
        if (resId != 0) {
            return runCatching { resources.getString(resId) }.getOrNull()
        }
        val raw = parser.getAttributeValue(ns, attr) ?: parser.getAttributeValue(null, attr)
        return raw?.takeIf { !it.startsWith("@") }
    }

    private fun safeAppLabel(pm: PackageManager, pkg: String, fallback: String? = null): String =
        runCatching {
            val info = pm.getApplicationInfo(pkg, 0)
            pm.getApplicationLabel(info).toString()
        }.getOrElse { fallback ?: pkg }

    fun launchResult(context: Context, item: SearchResultItem): Boolean = when (item) {
        is SearchResultItem.AppItem -> AppDiscovery.launchPackageNormal(context, item.packageName)
        is SearchResultItem.ShortcutItem -> {
            val startedNatively = if (!item.shortcutId.isNullOrBlank()) {
                runCatching {
                    val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return@runCatching false
                    launcherApps.startShortcut(item.packageName, item.shortcutId, null, null, Process.myUserHandle())
                    true
                }.getOrDefault(false)
            } else {
                false
            }
            if (startedNatively) {
                true
            } else {
                item.intent?.let { intent ->
                    runCatching {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                        true
                    }.getOrDefault(false)
                } ?: false
            }
        }
        is SearchResultItem.SettingItem -> runCatching {
            val intent = Intent(item.intentAction).apply {
                if (item.usePackageUri) {
                    data = Uri.parse("package:${context.packageName}")
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
        }
        is SearchResultItem.ContactItem -> runCatching {
            val uri = ContactsContract.Contacts.getLookupUri(item.contactId, item.lookupKey)
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    fun dialContact(context: Context, phoneNumber: String): Boolean = runCatching {
        context.startActivity(
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phoneNumber)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
        true
    }.getOrDefault(false)

    fun whatsappContact(context: Context, phoneNumber: String): Boolean {
        val rawDigits = phoneNumber.filter { it.isDigit() }
        // If 10 digits with no country code (common in India), try prepending 91
        val normalized = when {
            rawDigits.length == 10 -> "91$rawDigits"
            rawDigits.startsWith("0") && rawDigits.length == 11 -> "91${rawDigits.drop(1)}"
            else -> rawDigits
        }
        val waUri = Uri.parse("https://api.whatsapp.com/send?phone=$normalized")
        val candidates = listOf(
            Intent(Intent.ACTION_VIEW, waUri).apply { `package` = "com.whatsapp" },
            Intent(Intent.ACTION_VIEW, waUri).apply { `package` = "com.whatsapp.w4b" },
            Intent(Intent.ACTION_VIEW, waUri),
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phoneNumber)}"))
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val ok = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (ok) return true
        }
        return false
    }

    fun launchQuickSearch(context: Context, action: SearchAction, rawQuery: String): Boolean {
        val encoded = Uri.encode(rawQuery.trim())
        val pm = context.packageManager

        val candidates = buildList<Intent> {
            when (action.kind) {
                SearchActionKind.PLAY_STORE -> {
                    add(Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=$encoded")))
                    add(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=$encoded")))
                }
                SearchActionKind.YOUTUBE -> {
                    add(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$encoded")).apply {
                        `package` = "com.google.android.youtube"
                    })
                    add(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$encoded")))
                }
                SearchActionKind.BROWSER -> {
                    val searchUri = Uri.parse(action.urlTemplate.replace("{query}", encoded))
                    val defaultBrowserPkg = pm.resolveActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
                        PackageManager.MATCH_DEFAULT_ONLY
                    )?.activityInfo?.packageName
                    if (!defaultBrowserPkg.isNullOrBlank() && defaultBrowserPkg != "android") {
                        add(Intent(Intent.ACTION_VIEW, searchUri).apply {
                            `package` = defaultBrowserPkg
                        })
                    }
                    add(Intent(Intent.ACTION_VIEW, searchUri))
                }
                SearchActionKind.GOOGLE -> {
                    val searchUri = Uri.parse("https://www.google.com/search?q=$encoded")
                    add(Intent(Intent.ACTION_WEB_SEARCH).apply {
                        putExtra(android.app.SearchManager.QUERY, rawQuery.trim())
                        `package` = "com.google.android.googlequicksearchbox"
                    })
                    add(Intent(Intent.ACTION_VIEW, searchUri))
                }
                SearchActionKind.CUSTOM -> {
                    val url = if (action.urlTemplate.contains("{query}")) {
                        action.urlTemplate.replace("{query}", encoded)
                    } else {
                        "${action.urlTemplate}$encoded"
                    }
                    add(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            }
        }

        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val ok = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (ok) return true
        }
        return false
    }

    fun openSettingsScreen(context: Context) {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        context.startActivity(intent)
    }

    fun ready(): Boolean = isIndexReady || cachedApps.isNotEmpty()
}
