package com.assistantlauncher

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.assistantlauncher.data.FastPrefs

/**
 * Translucent 0ms launcher entry point.
 * When "Direct-to-search app icon" is enabled (default), tapping SearchMax or assigning it
 * to Quick Tap / side-button double-press opens the floating search popup immediately with zero flash.
 */
class SearchEntryActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val openPopup = FastPrefs.isDirectToSearch(this)
        val target = if (openPopup) {
            Intent(this, AssistantPopupActivity::class.java).apply {
                action = AssistantPopupActivity.ACTION_SHOW_POPUP
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            }
        } else {
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        }
        startActivity(target)
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}
