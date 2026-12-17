package com.zcode.mobile

import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.util.TypedValue
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityNodeInfo
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class PhoneToolException(val code: String, override val message: String) : Exception(message)

/**
 * Local loopback bridge used by the bundled phone MCP server (phone-mcp.mjs).
 * Only listens on 127.0.0.1 and requires a per-launch token.
 */
object PhoneBridge {
    private const val BRIDGE_FILE = "phone-bridge.json"
    @Volatile private var server: ServerSocket? = null
    @Volatile private var token: String = ""
    @Volatile private var appContext: Context? = null

    fun isRunning(): Boolean = server?.isClosed == false
    fun port(): Int = server?.localPort ?: 0
    fun contextOrNull(): Context? = appContext

    @Synchronized
    fun ensureStarted(context: Context): File {
        appContext = context.applicationContext
        val file = File(context.filesDir, BRIDGE_FILE)
        val current = server
        if (current != null && !current.isClosed && file.exists()) return file
        val ss = ServerSocket(0, 32, InetAddress.getByName("127.0.0.1"))
        server = ss
        token = UUID.randomUUID().toString().replace("-", "")
        file.writeText(JSONObject().put("port", ss.localPort).put("token", token).toString(), Charsets.UTF_8)
        Thread({ acceptLoop(ss) }, "zcode-phone-bridge").apply { isDaemon = true; start() }
        return file
    }

    private fun acceptLoop(ss: ServerSocket) {
        while (!ss.isClosed) {
            val sock = try { ss.accept() } catch (_: Exception) { break }
            Thread({ handle(sock) }, "zcode-phone-bridge-conn").apply { isDaemon = true; start() }
        }
    }

    private fun handle(sock: Socket) {
        try {
            sock.soTimeout = 45_000
            val reader = sock.getInputStream().bufferedReader(Charsets.UTF_8)
            val writer = sock.getOutputStream().bufferedWriter(Charsets.UTF_8)
            val line = reader.readLine()
            val response = JSONObject()
            if (line == null) {
                sock.close(); return
            }
            try {
                val request = JSONObject(line)
                if (request.optString("token") != token) {
                    response.put("ok", false)
                    response.put("error", JSONObject().put("code", "unauthorized").put("message", "手机桥接令牌不匹配"))
                } else {
                    val tool = request.optString("tool")
                    val args = request.optJSONObject("args") ?: JSONObject()
                    val result = if (tool == AgentFileDelivery.TOOL) {
                        // File delivery is not phone control: no accessibility or phone-overlay gate.
                        val ctx = appContext ?: throw PhoneToolException("bridge_unavailable", "文件桥接尚未就绪")
                        AgentFileDelivery.execute(ctx, args)
                    } else if (tool == PhoneFiles.TOOL) {
                        val ctx = appContext ?: throw PhoneToolException("bridge_unavailable", "手机文件桥接尚未就绪")
                        // Reading /sdcard is not screen control; the phone-file switch and
                        // shared-storage grant are checked inside PhoneFiles itself.
                        PhoneFiles.execute(ctx, args)
                    } else {
                        PhoneTools.execute(tool, args, fromBridge = true)
                    }
                    response.put("ok", true)
                    response.put("result", result)
                }
            } catch (e: PhoneToolException) {
                response.put("ok", false)
                response.put("error", JSONObject().put("code", e.code).put("message", e.message))
            } catch (e: Exception) {
                response.put("ok", false)
                response.put("error", JSONObject().put("code", "bridge_error").put("message", e.message ?: "手机操控失败"))
            }
            writer.write(response.toString())
            writer.newLine()
            writer.flush()
            sock.close()
        } catch (_: Exception) {
            try { sock.close() } catch (_: Exception) {}
        }
    }
}

object PhoneTools {
    private fun canonicalTool(raw: String): String {
        val t = raw.trim()
        return when (t) {
            "phone_screen", "screen" -> "screen"
            "phone_tap", "tap" -> "tap"
            "phone_swipe", "swipe" -> "swipe"
            "phone_input_text", "input_text" -> "input_text"
            "phone_tap_text", "tap_text" -> "tap_text"
            "phone_press_key", "press_key" -> "press_key"
            "phone_open_app", "open_app" -> "open_app"
            "phone_list_apps", "list_apps" -> "list_apps"
            "phone_current_app", "current_app" -> "current_app"
            "phone_screenshot", "screenshot" -> "screenshot"
            "phone_android_shell", "android_shell" -> "phone_android_shell"
            else -> t
        }
    }

    fun execute(rawTool: String, args: JSONObject, fromBridge: Boolean = false): JSONObject {
        val tool = canonicalTool(rawTool)
        if (fromBridge) {
            if (PhoneControlSession.isStopRequested()) {
                throw PhoneToolException("stopped", "用户已停止本轮的手机操控。请继续思考和用文字回复，但不要再调用手机工具。")
            }
            PhoneControlSession.onPhoneToolUsed()
        }
        if (tool == "phone_android_shell") {
            val svcShell = ZcodeAccessibilityService.instance
            if (fromBridge && svcShell == null) {
                throw PhoneToolException(
                    "accessibility_off",
                    "使用 Android Shell 需要开启无障碍服务，以显示“正在操控手机”提示和停止按钮。"
                )
            }
            val command = args.optString("command")
            if (command.isBlank()) throw PhoneToolException("bad_args", "command 不能为空")
            if (fromBridge) {
                if (!PhoneControlSession.isShellTaskApproved()) {
                    val decision = PhoneControlSession.requestConfirmation(
                        PhoneConfirmRequest(
                            appLabel = "Android Shell",
                            action = "执行命令：${command.take(180)}",
                            reason = "Android Shell 每次执行前都要确认完整命令；允许本轮后本轮剩下的命令不再询问",
                            allowTask = true,
                        )
                    )
                    if (decision == "cancel") {
                        throw PhoneToolException("user_cancelled", "用户取消了这次 Android Shell 命令。不要改写或换通道绕过。")
                    }
                    if (decision == "task") PhoneControlSession.approveShellTask()
                }
            }
            val timeoutMs = args.optInt("timeoutMs", 15_000)
            val result = runCatching { PhoneAdbShell.execute(command, timeoutMs) }
                .getOrElse { throw PhoneToolException("adb_shell_failed", it.message ?: "ADB Shell 执行失败") }
            val text = buildString {
                append("exitCode=").append(result.exitCode ?: -1)
                if (result.timedOut) append(" timedOut=true")
                result.uid?.let { append(" uid=").append(it) }
                appendLine()
                if (result.stdout.isNotEmpty()) append("stdout:\n").append(result.stdout)
                if (result.stderr.isNotEmpty()) {
                    if (isNotEmpty() && !endsWith("\n")) appendLine()
                    append("stderr:\n").append(result.stderr)
                }
            }.take(70_000)
            return JSONObject().put("text", text)
        }
        val svc = ZcodeAccessibilityService.instance
            ?: throw PhoneToolException("accessibility_off", "无障碍服务未开启。请在 Z Agent 手机版 → 手机 → 开启无障碍，然后重试。")
        if (fromBridge) {
            val ctx = PhoneBridge.contextOrNull()
            if (ctx != null) {
                val settings = SettingsStore(ctx).load()
                val eval = PhonePolicy.evaluate(ctx, svc, settings, tool, args)
                if (eval.requireConfirm) {
                    val decision = PhoneControlSession.requestConfirmation(
                        PhoneConfirmRequest(
                            appLabel = PhonePolicy.labelFor(ctx, eval.targetPackage),
                            action = PhonePolicy.describeAction(tool, args),
                            reason = eval.reason,
                            allowTask = eval.allowTask,
                        )
                    )
                    if (decision == "cancel") {
                        throw PhoneToolException("user_cancelled", "用户取消了这次手机操作。不要改写或换通道绕过。")
                    }
                    if (decision == "task") PhoneControlSession.approveTask()
                }
                if (eval.targetPackage.isNotBlank() && tool in PhonePolicy.WRITE_TOOLS) {
                    PhoneControlSession.markPackageSeen(eval.targetPackage)
                }
            }
        }
        fun num(key: String): Float {
            if (!args.has(key)) throw PhoneToolException("bad_args", "缺少参数 $key")
            return args.getDouble(key).toFloat()
        }
        return when (tool) {
            "screen" -> JSONObject().put("text", svc.dumpScreen())
            "tap" -> {
                val ok = svc.tap(num("x"), num("y"))
                if (!ok) throw PhoneToolException("gesture_failed", "点击手势发送失败")
                JSONObject().put("ok", true)
            }
            "swipe" -> {
                val ok = svc.swipe(num("x1"), num("y1"), num("x2"), num("y2"), args.optInt("durationMs", 300))
                if (!ok) throw PhoneToolException("gesture_failed", "滑动操作发送失败")
                JSONObject().put("ok", true)
            }
            "input_text" -> {
                val text = args.optString("text")
                if (text.isEmpty()) throw PhoneToolException("bad_args", "text 不能为空")
                if (!svc.inputText(text)) throw PhoneToolException("no_input", "没有找到可输入的输入框，请先点击输入框")
                JSONObject().put("ok", true)
            }
            "tap_text" -> {
                val text = args.optString("text")
                if (text.isEmpty()) throw PhoneToolException("bad_args", "text 不能为空")
                if (!svc.tapText(text)) throw PhoneToolException("not_found", "界面上没有找到文字：$text")
                JSONObject().put("ok", true)
            }
            "press_key" -> {
                val key = args.optString("key").lowercase()
                if (!svc.pressKey(key)) throw PhoneToolException("unsupported_key", "不支持的按键：$key（可用 back/home/recents/notifications）")
                JSONObject().put("ok", true)
            }
            "open_app" -> {
                val pkg = args.optString("package")
                val name = args.optString("name")
                if (pkg.isBlank() && name.isBlank()) throw PhoneToolException("bad_args", "需要 package 或 name")
                JSONObject().put("opened", svc.openApp(pkg, name))
            }
            "list_apps" -> {
                val arr = JSONArray()
                svc.launchableApps().forEach { (pkg, label) -> arr.put(JSONObject().put("package", pkg).put("name", label)) }
                JSONObject().put("apps", arr)
            }
            "current_app" -> JSONObject().put("package", svc.currentPackage())
            "screenshot" -> {
                val image = svc.screenshotBase64()
                    ?: throw PhoneToolException("screenshot_failed", "截图失败（需要 Android 11 及以上并授予无障碍权限）")
                JSONObject().put("image", image).put("mime", "image/jpeg")
            }
            else -> throw PhoneToolException("unknown_tool", "未知的手机工具：$tool")
        }
    }
}

class ZcodeAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        PhoneControlSession.syncOverlay()
    }

    override fun onAccessibilityEvent(event: android.view.accessibility.AccessibilityEvent?) {}
    override fun onInterrupt() {
        hidePhoneControlOverlay()
    }
    override fun onDestroy() {
        hidePhoneControlOverlayOnMain()
        overlayHandler.removeCallbacksAndMessages(null)
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        hidePhoneControlOverlayOnMain()
        overlayHandler.removeCallbacksAndMessages(null)
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    private val overlayHandler = Handler(Looper.getMainLooper())
    private var phoneControlOverlay: View? = null
    private var phoneConfirmOverlay: View? = null
    private var phoneControlWindowManager: WindowManager? = null

    private fun windowManagerForOverlay(): WindowManager {
        return phoneControlWindowManager ?: (getSystemService(WINDOW_SERVICE) as WindowManager).also {
            phoneControlWindowManager = it
        }
    }

    fun showPhoneControlOverlay() {
        overlayHandler.post { showPhoneControlOverlayOnMain() }
    }

    fun hidePhoneControlOverlay() {
        overlayHandler.post { hidePhoneControlOverlayOnMain() }
    }

    private fun showPhoneControlOverlayOnMain() {
        if (phoneControlOverlay != null) return
        val wm = windowManagerForOverlay()
        val density = resources.displayMetrics.density
        fun pd(v: Int): Int = (v * density + 0.5f).toInt()
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(pd(14), pd(8), pd(8), pd(8))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = pd(26).toFloat()
                setColor(AndroidColor.parseColor("#E6191B22"))
                setStroke(pd(1), AndroidColor.parseColor("#66FFFFFF"))
            }
            elevation = pd(8).toFloat()
        }
        val dot = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(AndroidColor.parseColor("#2F7BFF"))
            }
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        bar.addView(dot, LinearLayout.LayoutParams(pd(8), pd(8)).apply { marginEnd = pd(8) })
        val label = TextView(this).apply {
            text = "Z Agent 正在操控手机"
            setTextColor(AndroidColor.parseColor("#F5F7FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
        }
        bar.addView(label, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ))
        val stop = TextView(this).apply {
            text = "停止操控"
            setTextColor(AndroidColor.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(pd(14), pd(6), pd(14), pd(6))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = pd(18).toFloat()
                setColor(AndroidColor.parseColor("#FF453A"))
            }
            setOnClickListener { PhoneControlSession.requestStop() }
        }
        bar.addView(stop, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { marginStart = pd(10) })

        val statusBarHeight = resources.getIdentifier("status_bar_height", "dimen", "android")
            .let { id -> if (id > 0) resources.getDimensionPixelSize(id) else pd(24) }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = statusBarHeight + pd(10)
        }
        runCatching { wm.addView(bar, params) }.onSuccess {
            phoneControlOverlay = bar
        }
    }

    // ---------- confirmation card (DSH Go-style) ----------

    fun showPhoneConfirmOverlay(request: PhoneConfirmRequest) {
        overlayHandler.post { showPhoneConfirmOverlayOnMain(request) }
    }

    fun hidePhoneConfirmOverlay() {
        overlayHandler.post { hidePhoneConfirmOverlayOnMain() }
    }

    private fun showPhoneConfirmOverlayOnMain(request: PhoneConfirmRequest) {
        hidePhoneConfirmOverlayOnMain()
        val wm = windowManagerForOverlay()
        val density = resources.displayMetrics.density
        fun pd(v: Int): Int = (v * density + 0.5f).toInt()
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pd(18), pd(16), pd(18), pd(14))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = pd(24).toFloat()
                setColor(AndroidColor.parseColor("#F21A1C24"))
                setStroke(pd(1), AndroidColor.parseColor("#66FFFFFF"))
            }
            elevation = pd(12).toFloat()
        }
        val title = TextView(this).apply {
            text = "需要你确认 · ${request.appLabel}"
            setTextColor(AndroidColor.parseColor("#FFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
        }
        card.addView(title)
        val action = TextView(this).apply {
            text = request.action
            setTextColor(AndroidColor.parseColor("#F5F7FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            maxLines = 3
            setPadding(0, pd(8), 0, pd(2))
        }
        card.addView(action)
        val reason = TextView(this).apply {
            text = request.reason
            setTextColor(AndroidColor.parseColor("#B9C0D0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            maxLines = 2
            setPadding(0, 0, 0, pd(12))
        }
        card.addView(reason)
        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }
        fun button(label: String, color: Int, result: String) = TextView(this).apply {
            text = label
            setTextColor(AndroidColor.parseColor("#FFFFFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(pd(14), pd(8), pd(14), pd(8))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = pd(18).toFloat()
                setColor(color)
            }
            setOnClickListener {
                PhoneControlSession.resolveConfirmation(result)
                hidePhoneConfirmOverlayOnMain()
            }
        }
        buttons.addView(button("取消", AndroidColor.parseColor("#4A4F5C"), "cancel"), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = pd(8) })
        if (request.allowTask) {
            buttons.addView(button("本轮允许", AndroidColor.parseColor("#2F7BFF"), "task"), LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = pd(8) })
        }
        buttons.addView(button("允许一次", AndroidColor.parseColor("#1E8E5A"), "once"), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        card.addView(buttons)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = pd(140)
            horizontalMargin = 0.06f
        }
        runCatching { wm.addView(card, params) }.onSuccess {
            phoneConfirmOverlay = card
        }
    }

    private fun hidePhoneConfirmOverlayOnMain() {
        val view = phoneConfirmOverlay ?: return
        phoneConfirmOverlay = null
        runCatching { windowManagerForOverlay().removeView(view) }
    }

    /** Resolve package for an open_app call (package or fuzzy name). */
    fun resolveTargetPackage(pkg: String, name: String): String {
        if (pkg.isNotBlank()) {
            return runCatching { packageManager.getApplicationInfo(pkg, 0) }.let { if (it.isSuccess) pkg else "" }
        }
        if (name.isBlank()) return ""
        val match = launchableApps().firstOrNull { it.second.equals(name, ignoreCase = true) }
            ?: launchableApps().firstOrNull { it.second.contains(name, ignoreCase = true) }
        return match?.first ?: ""
    }

    /** True when the focused editable field hints at a password / verification code. */
    fun isFocusedPasswordField(): Boolean = onMain {
        val root = rootInActiveWindow ?: return@onMain false
        val nodes = mutableListOf<AccessibilityNodeInfo>()
        collect(root, nodes)
        val target = nodes.firstOrNull { it.isEditable && it.isFocused } ?: return@onMain false
        val hints = StringBuilder()
        hints.append(target.text?.toString().orEmpty()).append(' ')
        hints.append(target.contentDescription?.toString().orEmpty()).append(' ')
        hints.append(target.hintText?.toString().orEmpty())
        val isPassword = target.isPassword
        if (isPassword) return@onMain true
        val s = hints.toString().lowercase()
        s.contains("密码") || s.contains("password") || s.contains("验证码") || s.contains("verification code") ||
            s.contains("支付密码") || s.contains("pin")
    }

    /** Text of the most specific visible node at a screen point. */
    fun textAtPoint(x: Float, y: Float): String = onMain {
        if (x < 0f || y < 0f) return@onMain ""
        val root = rootInActiveWindow ?: return@onMain ""
        val nodes = mutableListOf<AccessibilityNodeInfo>()
        collect(root, nodes)
        var best: AccessibilityNodeInfo? = null
        var bestArea = Long.MAX_VALUE
        for (n in nodes) {
            val r = Rect()
            n.getBoundsInScreen(r)
            if (!r.contains(x.toInt(), y.toInt())) continue
            val text = n.text?.toString().orEmpty() + " " + n.contentDescription?.toString().orEmpty()
            if (text.isBlank()) continue
            val area = r.width().toLong() * r.height().toLong()
            if (area in 1 until bestArea) { best = n; bestArea = area }
        }
        best?.let { (it.text?.toString().orEmpty() + " " + it.contentDescription?.toString().orEmpty()).trim() }
            ?: ""
    }

    private fun hidePhoneControlOverlayOnMain() {
        val view = phoneControlOverlay ?: return
        phoneControlOverlay = null
        runCatching { windowManagerForOverlay().removeView(view) }
    }

    private fun <T> onMain(block: () -> T): T {
        if (Looper.myLooper() == Looper.getMainLooper()) return block()
        val latch = CountDownLatch(1)
        var value: Any? = null
        var error: Throwable? = null
        Handler(Looper.getMainLooper()).post {
            try { value = block() } catch (t: Throwable) { error = t } finally { latch.countDown() }
        }
        if (!latch.await(10, TimeUnit.SECONDS)) throw IllegalStateException("等待界面线程超时")
        error?.let { throw it }
        @Suppress("UNCHECKED_CAST")
        return value as T
    }

    private fun collect(node: AccessibilityNodeInfo?, out: MutableList<AccessibilityNodeInfo>, max: Int = 600) {
        if (node == null || out.size >= max) return
        out.add(node)
        for (i in 0 until node.childCount) {
            if (out.size >= max) return
            collect(node.getChild(i), out, max)
        }
    }

    fun dumpScreen(): String = onMain {
        val root = rootInActiveWindow ?: return@onMain "当前没有可读取的窗口（无障碍服务可能需要重新开启）"
        val sb = StringBuilder()
        val pkg = root.packageName?.toString().orEmpty()
        sb.append("当前应用: ").append(pkg).append("\n")
        val nodes = mutableListOf<AccessibilityNodeInfo>()
        collect(root, nodes)
        var count = 0
        for (node in nodes) {
            val text = node.text?.toString()?.trim().orEmpty()
            val desc = node.contentDescription?.toString()?.trim().orEmpty()
            if (text.isEmpty() && desc.isEmpty() && !node.isClickable && !node.isEditable && !node.isScrollable) continue
            val rect = Rect()
            node.getBoundsInScreen(rect)
            sb.append("#").append(count).append(" ")
            if (text.isNotEmpty()) sb.append("text=\"").append(text.take(240)).append("\" ")
            if (desc.isNotEmpty()) sb.append("desc=\"").append(desc.take(160)).append("\" ")
            sb.append("class=").append(node.className?.toString()?.substringAfterLast('.') ?: "View")
            if (node.isClickable) sb.append(" clickable")
            if (node.isEditable) sb.append(" editable")
            if (node.isFocused) sb.append(" focused")
            if (node.isScrollable) sb.append(" scrollable")
            sb.append(" bounds=").append(rect.left).append(',').append(rect.top).append(',')
                .append(rect.right).append(',').append(rect.bottom).append("\n")
            count++
            if (sb.length > 18000) { sb.append("...(内容已截断)\n"); break }
        }
        if (count == 0) sb.append("(没有读到可操作的界面节点)")
        sb.toString()
    }

    /** Snapshot visible text of the windows behind our overlay (for the screen-Q&A assistant). */
    fun underlyingScreenText(excludePackage: String): String = onMain {
        val roots = mutableListOf<AccessibilityNodeInfo>()
        val active = rootInActiveWindow
        if (active != null && active.packageName?.toString() != excludePackage) roots.add(active)
        runCatching { windows }.getOrNull()?.forEach { w ->
            val r = runCatching { w.root }.getOrNull()
            if (r != null && r.packageName?.toString() != excludePackage) roots.add(r)
        }
        if (roots.isEmpty()) return@onMain ""
        val seenPackages = HashSet<String>()
        val sb = StringBuilder()
        for (root in roots) {
            val pkg = root.packageName?.toString().orEmpty()
            if (pkg == excludePackage) continue
            if (!seenPackages.add(pkg + "@" + root.windowId)) continue
            val nodes = mutableListOf<AccessibilityNodeInfo>()
            collect(root, nodes)
            val localSeen = HashSet<String>()
            var count = 0
            for (node in nodes) {
                val text = node.text?.toString()?.trim().orEmpty()
                val desc = node.contentDescription?.toString()?.trim().orEmpty()
                if (text.isEmpty() && desc.isEmpty()) continue
                val key = text + "\u0000" + desc
                if (!localSeen.add(key)) continue
                val rect = Rect()
                node.getBoundsInScreen(rect)
                sb.append("app=").append(pkg).append(" ")
                if (text.isNotEmpty()) sb.append("text=\"").append(text.take(280)).append("\" ")
                if (desc.isNotEmpty()) sb.append("desc=\"").append(desc.take(160)).append("\" ")
                sb.append("bounds=").append(rect.left).append(',').append(rect.top).append(',')
                    .append(rect.right).append(',').append(rect.bottom).append("\n")
                count++
                if (count >= 90 || sb.length > 9000) break
            }
            if (sb.length > 10000) break
        }
        sb.toString().take(12000)
    }

    private fun dispatchTapRaw(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y); lineTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 60)).build()
        return dispatchGesture(gesture, null, null)
    }

    fun tap(x: Float, y: Float): Boolean = onMain { dispatchTapRaw(x, y) }

    fun swipe(x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Int): Boolean = onMain {
        val path = Path().apply { moveTo(x1, y1); lineTo(x2, y2) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, durationMs.coerceIn(80, 3000).toLong())).build()
        dispatchGesture(gesture, null, null)
    }

    fun tapText(text: String): Boolean = onMain {
        val root = rootInActiveWindow ?: return@onMain false
        val nodes = mutableListOf<AccessibilityNodeInfo>()
        collect(root, nodes)
        fun label(n: AccessibilityNodeInfo) = (n.text?.toString().orEmpty() + " " + n.contentDescription?.toString().orEmpty()).trim()
        val candidates = nodes.filter { label(it).equals(text, ignoreCase = true) }.ifEmpty {
            nodes.filter { label(it).contains(text, ignoreCase = true) }
        }
        for (node in candidates) {
            var cur: AccessibilityNodeInfo? = node
            while (cur != null) {
                if (cur.isClickable && cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return@onMain true
                cur = cur.parent
            }
            val rect = Rect()
            node.getBoundsInScreen(rect)
            if (rect.width() > 0 && rect.height() > 0 && dispatchTapRaw(rect.centerX().toFloat(), rect.centerY().toFloat())) return@onMain true
        }
        false
    }

    fun inputText(text: String): Boolean = onMain {
        val root = rootInActiveWindow ?: return@onMain false
        val nodes = mutableListOf<AccessibilityNodeInfo>()
        collect(root, nodes)
        val target = nodes.firstOrNull { it.isEditable && it.isFocused }
            ?: nodes.firstOrNull { it.isEditable }
            ?: return@onMain false
        if (!target.isFocused) target.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    fun pressKey(key: String): Boolean = onMain {
        val action = when (key) {
            "back" -> GLOBAL_ACTION_BACK
            "home" -> GLOBAL_ACTION_HOME
            "recents", "recent" -> GLOBAL_ACTION_RECENTS
            "notifications", "notification" -> GLOBAL_ACTION_NOTIFICATIONS
            else -> return@onMain false
        }
        performGlobalAction(action)
    }

    fun launchableApps(): List<Pair<String, String>> = onMain {
        val intent = android.content.Intent(android.content.Intent.ACTION_MAIN)
            .addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        packageManager.queryIntentActivities(intent, 0)
            .mapNotNull { ri ->
                val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                val label = runCatching { ri.loadLabel(packageManager).toString() }.getOrDefault(pkg)
                pkg to label
            }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
    }

    fun openApp(pkg: String, name: String): String = onMain {
        val apps = launchableApps()
        val target = when {
            pkg.isNotBlank() -> apps.firstOrNull { it.first == pkg }?.let { it.first to it.second }
                ?: (pkg to pkg)
            else -> apps.firstOrNull { it.second.equals(name, ignoreCase = true) }
                ?: apps.firstOrNull { it.second.contains(name, ignoreCase = true) }
        } ?: throw PhoneToolException("app_not_found", "没有找到应用：$name")
        val intent = packageManager.getLaunchIntentForPackage(target.first)
            ?: throw PhoneToolException("app_not_found", "应用没有可启动的界面：${target.first}")
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        "${target.second} (${target.first})"
    }

    fun currentPackage(): String = onMain {
        rootInActiveWindow?.packageName?.toString() ?: "未知"
    }

    fun screenshotBase64(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val latch = CountDownLatch(1)
        var out: String? = null
        Handler(Looper.getMainLooper()).post {
            takeScreenshot(Display.DEFAULT_DISPLAY, mainExecutor, object : TakeScreenshotCallback {
                override fun onSuccess(screenshot: ScreenshotResult) {
                    try {
                        val hb = screenshot.hardwareBuffer
                        val bmp = Bitmap.wrapHardwareBuffer(hb, screenshot.colorSpace)?.copy(Bitmap.Config.ARGB_8888, false)
                        hb.close()
                        if (bmp != null) {
                            val bytes = ByteArrayOutputStream()
                            bmp.compress(Bitmap.CompressFormat.JPEG, 72, bytes)
                            out = Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP)
                            bmp.recycle()
                        }
                    } catch (_: Exception) {
                    } finally {
                        latch.countDown()
                    }
                }
                override fun onFailure(errorCode: Int) { latch.countDown() }
            })
        }
        if (!latch.await(6, TimeUnit.SECONDS)) return null
        return out
    }

    companion object {
        @Volatile var instance: ZcodeAccessibilityService? = null
            private set
        val isEnabled: Boolean get() = instance != null
    }
}
