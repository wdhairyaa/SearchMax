package com.assistantlauncher.service

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import com.assistantlauncher.AssistantPopupActivity
import com.assistantlauncher.data.AppPreferences
import com.assistantlauncher.data.PreferencesRepository
import com.assistantlauncher.ui.popup.OverlayLifecycleOwner
import com.assistantlauncher.ui.popup.applyOverlayWindowBlurDim
import com.assistantlauncher.ui.popup.buildSearchMaxOverlayView

/**
 * Digital Assistant session host.
 * Renders SearchMax directly inside the VoiceInteractionSession overlay window
 * with all ViewTree owners (including OnBackPressedDispatcherOwner) attached
 * to the session DecorView so Compose never crashes and the app behind NEVER pauses.
 */
class LauncherVoiceInteractionSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession {
        return LauncherVoiceInteractionSession(this)
    }
}

private class LauncherVoiceInteractionSession(
    private val serviceContext: Context
) : VoiceInteractionSession(serviceContext) {

    private var lifecycleOwner: OverlayLifecycleOwner? = null

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        tearDownLifecycle()

        val shownInOverlay = runCatching {
            val win = window?.window ?: return@runCatching false
            val owner = OverlayLifecycleOwner(onFallbackBack = {
                hide()
                finish()
            })
            lifecycleOwner = owner
            owner.prepareCreated()

            // Attach all ViewTree owners to the session DecorView BEFORE Compose attaches.
            owner.attachToViewTree(win.decorView)

            val overlayView = buildSearchMaxOverlayView(
                context = win.context,
                lifecycleOwner = owner,
                onApplyBlurDim = { blurDp, dimPct ->
                    window?.window?.let { w ->
                        applyOverlayWindowBlurDim(w, blurDp, dimPct)
                    }
                },
                onDismiss = {
                    hide()
                    finish()
                }
            )

            setContentView(overlayView)
            val prefs = PreferencesRepository.cachedSnapshot ?: AppPreferences()
            applyOverlayWindowBlurDim(win, prefs.blurRadiusDp, prefs.dimPercent)
            owner.moveToResumed()
            true
        }.getOrDefault(false)

        if (!shownInOverlay) {
            tearDownLifecycle()
            val popupIntent = Intent(serviceContext, AssistantPopupActivity::class.java).apply {
                action = AssistantPopupActivity.ACTION_SHOW_POPUP
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                )
            }
            runCatching { startAssistantActivity(popupIntent) }
                .onFailure { runCatching { serviceContext.startActivity(popupIntent) } }
            finish()
        }
    }

    override fun onHide() {
        tearDownLifecycle()
        super.onHide()
    }

    override fun onDestroy() {
        tearDownLifecycle()
        super.onDestroy()
    }

    private fun tearDownLifecycle() {
        lifecycleOwner?.destroy()
        lifecycleOwner = null
    }
}
