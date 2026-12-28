package com.assistantlauncher

import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.assistantlauncher.assistant.SearchEngine
import com.assistantlauncher.assistant.SearchResultItem
import com.assistantlauncher.data.AppPreferences
import com.assistantlauncher.data.PreferencesRepository
import com.assistantlauncher.ui.popup.SearchMaxPopupOverlay
import com.assistantlauncher.ui.theme.AssistantLauncherTheme
import com.assistantlauncher.ui.theme.RefreshRateHelper
import kotlinx.coroutines.launch

/**
 * Translucent, zero-flash floating popup sheet for SearchMax.
 * - Explicitly configures PixelFormat.TRANSLUCENT + transparent drawable + edge-to-edge
 *   so launching from the home screen widget NEVER shows an opaque white/black background.
 * - Guards window attribute updates so blurBehind isn't re-applied redundantly on mid-range GPUs.
 */
class AssistantPopupActivity : ComponentActivity() {

    private lateinit var repo: PreferencesRepository
    private var lastBlurPx = -1
    private var lastDimAmount = -1f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = PreferencesRepository(applicationContext)

        // Force true window translucency BEFORE Compose attaches (fixes white bg when launched from widget)
        window.setFormat(PixelFormat.TRANSLUCENT)
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        WindowCompat.setDecorFitsSystemWindows(window, false)
        com.assistantlauncher.ui.popup.applyLandscapeImmersive(window)
        setShowWhenLocked(true)
        RefreshRateHelper.applyHighestRefreshRate(this)

        // Frame-1 instant seed (zero disk wait!)
        val initialPrefs = PreferencesRepository.cachedSnapshot ?: AppPreferences()
        applyWindowBlurAndDim(initialPrefs.blurRadiusDp, initialPrefs.dimPercent)

        SearchEngine.warmCacheAsync(
            context = applicationContext,
            includeShortcuts = initialPrefs.searchShortcuts,
            includeContacts = initialPrefs.searchContacts
        )

        setContent {
            var livePrefs by remember { mutableStateOf(initialPrefs) }
            LaunchedEffect(Unit) {
                repo.preferencesFlow.collect { updated ->
                    livePrefs = updated
                    applyWindowBlurAndDim(updated.blurRadiusDp, updated.dimPercent)
                }
            }

            AssistantLauncherTheme(
                prefs = livePrefs,
                applySystemBars = false
            ) {
                SearchMaxPopupOverlay(
                    prefs = livePrefs,
                    onLaunchResult = { item ->
                        if (item is SearchResultItem.AppItem) {
                            com.assistantlauncher.ui.popup.recordAppLaunchInBackground(
                                this@AssistantPopupActivity,
                                item.packageName
                            )
                        }
                        val ok = SearchEngine.launchResult(this@AssistantPopupActivity, item)
                        if (!ok) {
                            Toast.makeText(
                                this@AssistantPopupActivity,
                                "Unable to open this item",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        finishAndRemoveTask()
                    },
                    onDialContact = { number ->
                        SearchEngine.dialContact(this@AssistantPopupActivity, number)
                        finishAndRemoveTask()
                    },
                    onWhatsAppContact = { number ->
                        SearchEngine.whatsappContact(this@AssistantPopupActivity, number)
                        finishAndRemoveTask()
                    },
                    onLaunchQuickSearch = { action, query ->
                        val ok = SearchEngine.launchQuickSearch(this@AssistantPopupActivity, action, query)
                        if (!ok) {
                            Toast.makeText(
                                this@AssistantPopupActivity,
                                "No app available to open ${action.label}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        finishAndRemoveTask()
                    },
                    onCopied = {
                        Toast.makeText(
                            this@AssistantPopupActivity,
                            "Result copied",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onOpenSettings = {
                        val settingsIntent = Intent(this@AssistantPopupActivity, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        }
                        startActivity(settingsIntent)
                        finishAndRemoveTask()
                    },
                    onDismiss = {
                        finishAndRemoveTask()
                    }
                )
            }
        }
    }

    private fun applyWindowBlurAndDim(blurRadiusDp: Int, dimPercent: Int) {
        val density = resources.displayMetrics.density
        val blurPx = (blurRadiusDp * density).toInt().coerceIn(0, 140)
        val dimAmount = (dimPercent / 100f).coerceIn(0f, 0.75f)
        if (blurPx == lastBlurPx && dimAmount == lastDimAmount) return
        lastBlurPx = blurPx
        lastDimAmount = dimAmount

        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        if (blurPx > 0) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        }

        val attrs = window.attributes
        attrs.dimAmount = dimAmount
        attrs.blurBehindRadius = blurPx
        window.attributes = attrs
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        finishAndRemoveTask()
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    companion object {
        const val ACTION_SHOW_POPUP = "com.assistantlauncher.action.SHOW_POPUP"
        const val EXTRA_IS_PREVIEW = "extra_is_preview"
    }
}
