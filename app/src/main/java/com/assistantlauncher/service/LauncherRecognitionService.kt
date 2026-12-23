package com.assistantlauncher.service

import android.content.Intent
import android.speech.RecognitionService
import android.speech.SpeechRecognizer

/**
 * Minimal stub RecognitionService required by Android so VoiceInteractionService
 * stays registered and accepted as the system Default Digital Assistant.
 * Marked selectableAsDefault="false" so it never overrides system speech-to-text.
 */
class LauncherRecognitionService : RecognitionService() {
    override fun onStartListening(recognizerIntent: Intent?, listener: Callback?) {
        listener?.error(SpeechRecognizer.ERROR_CLIENT)
    }

    override fun onCancel(listener: Callback?) {
        // No-op stub
    }

    override fun onStopListening(listener: Callback?) {
        // No-op stub
    }
}
