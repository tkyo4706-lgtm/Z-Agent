package com.zcode.mobile

import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** A phone-control confirmation shown over the current app. */
data class PhoneConfirmRequest(
    val appLabel: String,
    val action: String,
    val reason: String,
    val allowTask: Boolean = true,
)

/**
 * Shared state for phone control: the "AI is operating the phone" bar, the stop
 * button, per-turn approvals and the DSH Go-style confirmation card.
 */
object PhoneControlSession {
    @Volatile private var phoneToolUsed = false
    @Volatile private var stopRequested = false
    @Volatile private var taskApproved = false
    @Volatile private var shellTaskApproved = false
    private val seenPackages: MutableSet<String> = Collections.synchronizedSet(HashSet())

    @Volatile private var confirmLatch: CountDownLatch? = null
    @Volatile private var confirmResult: String? = null
    @Volatile var pendingConfirm: PhoneConfirmRequest? = null
        private set

    /** A new user turn is allowed again after the previous stop. */
    fun beginUserTurn() {
        stopRequested = false
        phoneToolUsed = false
        taskApproved = false
        shellTaskApproved = false
        seenPackages.clear()
        cancelPendingConfirm()
        ZcodeAccessibilityService.instance?.hidePhoneControlOverlay()
    }

    fun onTurnRunningChanged(running: Boolean) {
        if (!running) {
            // Stopping phone control and approvals only last for the current model turn.
            stopRequested = false
            phoneToolUsed = false
            taskApproved = false
            shellTaskApproved = false
            seenPackages.clear()
            cancelPendingConfirm()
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

    fun isTaskApproved(): Boolean = taskApproved
    fun approveTask() { taskApproved = true }

    fun isShellTaskApproved(): Boolean = shellTaskApproved
    fun approveShellTask() { shellTaskApproved = true }

    fun isPackageSeen(pkg: String): Boolean = seenPackages.contains(pkg)
    fun markPackageSeen(pkg: String) { if (pkg.isNotBlank()) seenPackages.add(pkg) }

    /**
     * Show a confirmation card and block until the user chooses:
     * "once" (this action only), "task" (this turn), or "cancel".
     * No answer in 30 seconds is treated as cancel.
     */
    fun requestConfirmation(request: PhoneConfirmRequest, timeoutMs: Long = 30_000): String {
        val svc = ZcodeAccessibilityService.instance ?: return "cancel"
        val latch = CountDownLatch(1)
        confirmResult = null
        pendingConfirm = request
        confirmLatch = latch
        svc.showPhoneConfirmOverlay(request)
        val answered = runCatching { latch.await(timeoutMs, TimeUnit.MILLISECONDS) }.getOrDefault(false)
        val result = if (answered) confirmResult ?: "cancel" else "cancel"
        svc.hidePhoneConfirmOverlay()
        pendingConfirm = null
        confirmLatch = null
        return result
    }

    fun resolveConfirmation(result: String) {
        confirmResult = result
        confirmLatch?.countDown()
    }

    private fun cancelPendingConfirm() {
        if (pendingConfirm != null) resolveConfirmation("cancel")
    }

    /**
     * Stop phone tools for this turn but leave the model turn running, so the
     * AI can finish thinking and reply with text. The next user turn resets it.
     */
    fun requestStop() {
        stopRequested = true
        phoneToolUsed = false
        PhoneAdbShell.cancelCurrentCommand()
        resolveConfirmation("cancel")
        ZcodeAccessibilityService.instance?.hidePhoneControlOverlay()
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
