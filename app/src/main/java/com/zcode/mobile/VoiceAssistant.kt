package com.zcode.mobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionService
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService

/**
 * Minimal Android digital-assistant surface. OEMs (notably Samsung One UI) route the
 * side-key long press through the ROLE_ASSISTANT holder's VoiceInteractionService; the
 * session simply opens our screen-Q&A overlay instead of showing its own UI.
 */
class ZCodeVoiceInteractionService : VoiceInteractionService() {
    override fun onCreate() {
        super.onCreate()
        AssistantDebug.log(this, "VIS onCreate")
    }

    override fun onReady() {
        super.onReady()
        AssistantDebug.log(this, "VIS onReady")
    }
}

class ZCodeVoiceSessionService : VoiceInteractionSessionService() {
    override fun onCreate() {
        super.onCreate()
        AssistantDebug.log(this, "session service onCreate")
    }

    override fun onNewSession(args: Bundle?): VoiceInteractionSession {
        AssistantDebug.log(this, "onNewSession")
        return ZCodeVoiceSession(this)
    }
}

class ZCodeVoiceSession(context: Context) : VoiceInteractionSession(context) {
    private var launched = false

    override fun onPrepareShow(args: Bundle?, showFlags: Int) {
        super.onPrepareShow(args, showFlags)
        launched = false
        setUiEnabled(false)
        AssistantDebug.log(context, "session onPrepareShow flags=$showFlags")
    }

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        if (launched) {
            AssistantDebug.log(context, "session onShow ignored (already launched)")
            return
        }
        launched = true
        AssistantDebug.log(context, "session onShow flags=$showFlags")
        val intent = Intent(context, AssistantActivity::class.java)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS,
            )
        val started = runCatching { startAssistantActivity(intent, Bundle()) }
        AssistantDebug.log(
            context,
            if (started.isSuccess) "startAssistantActivity ok" else
                "startAssistantActivity failed: ${started.exceptionOrNull()?.javaClass?.simpleName}: ${started.exceptionOrNull()?.message}",
        )
        if (started.isFailure) {
            val direct = runCatching { context.startActivity(intent) }
            AssistantDebug.log(context, "direct start ${if (direct.isSuccess) "ok" else "failed: ${direct.exceptionOrNull()?.message}"}")
        }
        // Belt and braces: if startAssistantActivity returned without throwing
        // but the system dropped the launch, try a plain activity start while
        // the session still counts as foreground. The activity is singleTop,
        // so a successful first launch is not duplicated.
        Handler(Looper.getMainLooper()).postDelayed({
            val direct = runCatching { context.startActivity(intent) }
            AssistantDebug.log(context, "fallback direct start ${if (direct.isSuccess) "ok" else "failed: ${direct.exceptionOrNull()?.message}"}")
        }, 120)
        // Let the assistant activity get to the foreground before hiding the
        // (invisible) voice-interaction session.
        Handler(Looper.getMainLooper()).postDelayed({
            AssistantDebug.log(context, "session hide")
            runCatching { hide() }
        }, 500)
    }

    override fun onHide() {
        super.onHide()
        AssistantDebug.log(context, "session onHide")
        // VoiceInteractionSession may be reused for the next side-key press.
        launched = false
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
