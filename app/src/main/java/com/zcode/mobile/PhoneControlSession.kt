package com.zcode.mobile

/**
 * Shared state for the accessibility overlay that tells the user the AI is using the phone
 * and gives them a way to stop it. Survives across activities while the process lives.
 */
object PhoneControlSession {
    @Volatile private var phoneToolUsed = false
    @Volatile private var stopRequested = false
    @Volatile private var stopHandler: (() -> Unit)? = null

    fun installStopHandler(handler: (() -> Unit)?) {
        stopHandler = handler
    }

    /** A new user turn is allowed again after the previous stop. */
    fun beginUserTurn() {
        stopRequested = false
        phoneToolUsed = false
        ZcodeAccessibilityService.instance?.hidePhoneControlOverlay()
    }

    fun onTurnRunningChanged(running: Boolean) {
        if (!running) {
            phoneToolUsed = false
            ZcodeAccessibilityService.instance?.hidePhoneControlOverlay()
        }
    }

    /** Called for every real phone-MCP tool call (not the in-app manual test button). */
    fun onPhoneToolUsed() {
        if (stopRequested) return
        phoneToolUsed = true
        ZcodeAccessibilityService.instance?.showPhoneControlOverlay()
    }

    fun isStopRequested(): Boolean = stopRequested

    fun requestStop() {
        stopRequested = true
        phoneToolUsed = false
        PhoneAdbShell.cancelCurrentCommand()
        ZcodeAccessibilityService.instance?.hidePhoneControlOverlay()
        stopHandler?.invoke()
    }

    /** Called after the accessibility service (re)connects. */
    fun syncOverlay() {
        if (phoneToolUsed && !stopRequested) {
            ZcodeAccessibilityService.instance?.showPhoneControlOverlay()
        } else {
            ZcodeAccessibilityService.instance?.hidePhoneControlOverlay()
        }
    }
}
