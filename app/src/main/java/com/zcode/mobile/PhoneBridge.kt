package com.zcode.mobile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.Display
import android.view.accessibility.AccessibilityNodeInfo
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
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

    fun isRunning(): Boolean = server?.isClosed == false
    fun port(): Int = server?.localPort ?: 0

    @Synchronized
    fun ensureStarted(context: Context): File {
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
            sock.soTimeout = 20_000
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
                    val result = PhoneTools.execute(tool, args)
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
    fun execute(tool: String, args: JSONObject): JSONObject {
        val svc = ZcodeAccessibilityService.instance
            ?: throw PhoneToolException("accessibility_off", "无障碍服务未开启。请在 Z Agent 手机版 → 手机 → 开启无障碍，然后重试。")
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
    }

    override fun onAccessibilityEvent(event: android.view.accessibility.AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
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
