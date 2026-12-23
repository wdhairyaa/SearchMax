package com.assistantlauncher.service

import android.service.voice.VoiceInteractionService
import com.assistantlauncher.assistant.SearchEngine
import com.assistantlauncher.data.FastPrefs

/**
 * System entry point allowing SearchMax to be chosen under
 * Settings -> Apps -> Default apps -> Digital assistant app.
 * Also pre-warms SearchMax's in-memory search index & icon cache the moment Android binds it.
 */
class LauncherVoiceInteractionService : VoiceInteractionService() {
    override fun onReady() {
        super.onReady()
        SearchEngine.warmCacheAsync(this, includeShortcuts = true, includeContacts = true)
        if (FastPrefs.isEdgeEnabled(this)) {
            runCatching { EdgeHandleService.sync(this, true) }
        }
    }
}
