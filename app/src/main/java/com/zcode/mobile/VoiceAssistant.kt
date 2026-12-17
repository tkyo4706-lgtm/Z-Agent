package com.zcode.mobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionService
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService

/**
 * Minimal Android digital-assistant surface. OEMs (notably Samsung One UI) route the
 * side-key long press through the ROLE_ASSISTANT holder's VoiceInteractionService; the
 * session simply opens our screen-Q&A overlay instead of showing its own UI.
 */
class ZCodeVoiceInteractionService : VoiceInteractionService()

class ZCodeVoiceSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession = ZCodeVoiceSession(this)
}

class ZCodeVoiceSession(context: Context) : VoiceInteractionSession(context) {
    private var launched = false

    override fun onPrepareShow(args: Bundle?, showFlags: Int) {
        super.onPrepareShow(args, showFlags)
        setUiEnabled(false)
    }

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        if (launched) return
        launched = true
        val intent = Intent(context, AssistantActivity::class.java)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS,
            )
        runCatching { startAssistantActivity(intent, Bundle()) }
            .onFailure { runCatching { context.startActivity(intent) } }
        hide()
    }
}

/** Dummy recognition service required by the VoiceInteractionService manifest declaration. */
class ZCodeRecognitionService : RecognitionService() {
    override fun onStartListening(recognizerIntent: Intent, callback: Callback) {
        runCatching { callback.error(android.speech.SpeechRecognizer.ERROR_CLIENT) }
    }

    override fun onStopListening(callback: Callback) {}
    override fun onCancel(callback: Callback) {}
}
