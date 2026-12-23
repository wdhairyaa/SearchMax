package com.assistantlauncher.assistant

import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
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
        val intent: Intent,
        override val score: Int = 0
    ) : SearchResultItem {
        override val id: String get() = "sc:$packageName:$label:${intent.toUri(0).hashCode()}"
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
 * 2. Live LauncherApps.Callback & Contacts ContentObserver (zero polling on popup open).
 * 3. Pre-tokenized lowercase words/initials + first-character inverted prefix index.
 * 4. Incremental narrowing cache (typing "s" -> "sp" -> "spo" only rescans the tiny subset).
 * 5. Synchronous searchInstant() — zero coroutine hop, zero debounce, same-frame UI updates.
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
    private var cachedContacts: Array<SearchResultItem.ContactItem> = emptyArray()

    @Volatile
    private var isIndexReady: Boolean = false

    // Incremental narrowing cache for zero-allocation progressive typing
    private var lastQuery: String = ""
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

            // 4. Refresh static shortcuts XML metadata (best-effort)
            if (includeShortcuts) {
                cachedShortcuts = indexStaticShortcuts(appCtx, apps)
            }

            // 5. Load lightweight contacts index into RAM so contact search is also < 0.2 ms
            if (includeContacts && SystemStatusHelper.hasContactsPermission(appCtx)) {
                cachedContacts = indexContacts(appCtx)
            }
        }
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
            cachedShortcuts = indexStaticShortcuts(appCtx, apps)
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
     * Best-effort parser for static shortcuts in apps' android.app.shortcuts XML metadata.
     * Keeps only shortcuts targeting exported activities so tapping never crashes.
     */
    private fun indexStaticShortcuts(
        context: Context,
        apps: Array<SearchResultItem.AppItem>
    ): Array<SearchResultItem.ShortcutItem> {
        val pm = context.packageManager
        val results = ArrayList<SearchResultItem.ShortcutItem>()
        val androidNs = "http://schemas.android.com/apk/res/android"

        for (app in apps) {
            val compClass = app.componentClass ?: continue
            runCatching {
                val ai = pm.getActivityInfo(
                    ComponentName(app.packageName, compClass),
                    PackageManager.ComponentInfoFlags.of(PackageManager.GET_META_DATA.toLong())
                )
                val xmlResId = ai.metaData?.getInt("android.app.shortcuts", 0) ?: 0
                if (xmlResId == 0) return@runCatching

                val resources = pm.getResourcesForApplication(app.packageName)
                val parser = resources.getXml(xmlResId)

                var inShortcut = false
                var shortcutEnabled = true
                var shortLabel: String? = null
                var longLabel: String? = null
                var intentAction: String? = null
                var targetPkg: String? = null
                var targetCls: String? = null
                var dataUri: String? = null
                var addedForApp = 0

                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT && addedForApp < 4) {
                    when (event) {
                        XmlPullParser.START_TAG -> {
                            when (parser.name) {
                                "shortcut" -> {
                                    inShortcut = true
                                    shortcutEnabled = parser.getAttributeBooleanValue(androidNs, "enabled", true)
                                    shortLabel = resolveLabelAttr(parser, androidNs, "shortcutShortLabel", resources)
                                    longLabel = resolveLabelAttr(parser, androidNs, "shortcutLongLabel", resources)
                                    intentAction = null
                                    targetPkg = null
                                    targetCls = null
                                    dataUri = null
                                }
                                "intent" -> if (inShortcut) {
                                    intentAction = parser.getAttributeValue(androidNs, "action") ?: intentAction
                                    targetPkg = parser.getAttributeValue(androidNs, "targetPackage") ?: targetPkg
                                    targetCls = parser.getAttributeValue(androidNs, "targetClass") ?: targetCls
                                    dataUri = parser.getAttributeValue(androidNs, "data") ?: dataUri
                                }
                            }
                        }
                        XmlPullParser.END_TAG -> {
                            if (parser.name == "shortcut" && inShortcut) {
                                inShortcut = false
                                val bestLabel = (shortLabel ?: longLabel)?.trim().orEmpty()
                                if (shortcutEnabled && bestLabel.isNotEmpty() && (!intentAction.isNullOrBlank() || !targetCls.isNullOrBlank())) {
                                    val scIntent = Intent(intentAction ?: Intent.ACTION_VIEW).apply {
                                        if (!dataUri.isNullOrBlank()) {
                                            data = Uri.parse(dataUri)
                                        }
                                        val pkg = targetPkg ?: app.packageName
                                        if (!targetCls.isNullOrBlank()) {
                                            component = ComponentName(pkg, targetCls!!)
                                        } else {
                                            `package` = pkg
                                        }
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    val resolved = pm.resolveActivity(scIntent, PackageManager.ResolveInfoFlags.of(0))
                                    if (resolved?.activityInfo?.exported == true) {
                                        val lower = bestLabel.lowercase()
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
                                                intent = scIntent
                                            )
                                        )
                                        addedForApp++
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
        val candidates: Array<SearchResultItem.AppItem> = when {
            lastQuery.isNotEmpty() && q.startsWith(lastQuery) && lastAppCandidates != null && lastAppCandidates!!.isNotEmpty() ->
                lastAppCandidates!!
            else -> apps
        }

        val appMatches = ArrayList<ScoredRef<SearchResultItem.AppItem>>(16)
        val matchedRawApps = ArrayList<SearchResultItem.AppItem>(16)

        if (q.length == 1) {
            val bucket = appFirstCharIndex[q[0]]
            if (bucket != null) {
                for (idx in bucket) {
                    if (idx >= apps.size) continue
                    val app = apps[idx]
                    val s = scoreFast(app.labelLower, app.words, app.initials, app.pkgLower, q)
                    if (s > 0) {
                        val boost = usageBoost(app.packageName, recentPackages, launchCounts)
                        appMatches.add(ScoredRef(app, s + 24 + boost))
                        matchedRawApps.add(app)
                    }
                }
            }
        } else {
            for (app in candidates) {
                val s = scoreFast(app.labelLower, app.words, app.initials, app.pkgLower, q)
                if (s > 0) {
                    val boost = usageBoost(app.packageName, recentPackages, launchCounts)
                    appMatches.add(ScoredRef(app, s + 24 + boost))
                    matchedRawApps.add(app)
                }
            }
        }

        lastQuery = q
        lastAppCandidates = if (q.length >= 2) matchedRawApps.toTypedArray() else null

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
                val s = scoreFast(sc.labelLower, sc.words, sc.initials, sc.appLabelLower, q)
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
                val s = scoreFast(st.titleLower, st.words, st.initials, st.keywords, q)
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
                    scoreFast(c.nameLower, c.words, c.initials, c.phoneDigits, q)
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
        query: String
    ): Int {
        if (labelLower == query) return 130
        if (labelLower.startsWith(query)) return 108 - (labelLower.length - query.length).coerceAtMost(20)
        for (w in words) {
            if (w.startsWith(query)) return 88
        }
        if (query.length >= 2 && initials.startsWith(query)) return 80
        if (labelLower.contains(query)) return 70
        if (query.length >= 2 && extraLower.contains(query)) return 38
        return 0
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
        if (resId != 0) {
            return runCatching { resources.getString(resId) }.getOrNull()
        }
        return parser.getAttributeValue(ns, attr)?.takeIf { !it.startsWith("@") }
    }

    private fun safeAppLabel(pm: PackageManager, pkg: String, fallback: String? = null): String =
        runCatching {
            val info = pm.getApplicationInfo(pkg, 0)
            pm.getApplicationLabel(info).toString()
        }.getOrElse { fallback ?: pkg }

    fun launchResult(context: Context, item: SearchResultItem): Boolean = when (item) {
        is SearchResultItem.AppItem -> AppDiscovery.launchPackageNormal(context, item.packageName)
        is SearchResultItem.ShortcutItem -> runCatching {
            item.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(item.intent)
            true
        }.getOrDefault(false)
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
