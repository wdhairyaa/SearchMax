package com.assistantlauncher

import android.app.Application
import com.assistantlauncher.assistant.SearchEngine
import com.assistantlauncher.assistant.SystemStatusHelper
import com.assistantlauncher.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Pre-warms SearchMax's in-memory search index, static shortcuts, contacts (if enabled),
 * bounded icon cache, and dynamic launcher shortcuts the moment the process starts.
 */
class SearchMaxApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        SystemStatusHelper.publishAppShortcuts(this)

        val repo = PreferencesRepository(this)
        appScope.launch {
            val prefs = repo.getSnapshot()
            SearchEngine.warmCacheAsync(
                context = this@SearchMaxApp,
                includeShortcuts = prefs.searchShortcuts,
                includeContacts = prefs.searchContacts
            )
        }
        // Kick off immediately even before DataStore finishes so app index is hot right away
        SearchEngine.warmCacheAsync(context = this, includeShortcuts = true, includeContacts = false)
    }
}
