package com.assistantlauncher.service

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import com.assistantlauncher.AssistantPopupActivity

class LauncherVoiceInteractionSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession {
        return LauncherVoiceInteractionSession(this)
    }
}

private class LauncherVoiceInteractionSession(
    private val serviceContext: Context
) : VoiceInteractionSession(serviceContext) {

    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        val popupIntent = Intent(serviceContext, AssistantPopupActivity::class.java).apply {
            action = AssistantPopupActivity.ACTION_SHOW_POPUP
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }

        // Prefer VoiceInteractionSession.startAssistantActivity() so Android 15/16/17
        // grants assistant BAL exemption and never silently blocks the popup launch.
        val started = runCatching {
            startAssistantActivity(popupIntent)
            true
        }.getOrElse {
            runCatching {
                serviceContext.startActivity(popupIntent)
                true
            }.getOrDefault(false)
        }

        // Delay session teardown slightly so the popup activity cleanly receives focus.
        val delayMs = if (started) 350L else 0L
        mainHandler.postDelayed({ finish() }, delayMs)
    }
}
