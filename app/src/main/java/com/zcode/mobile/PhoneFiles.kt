package com.zcode.mobile

import android.content.Context
import android.os.Build
import android.os.Environment
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.charset.Charset
import java.nio.file.Files
import java.nio.file.attribute.BasicFileAttributes

/**
 * Shared-storage access for the AI (DSH Go's "访问手机文件" equivalent).
 * Only /sdcard is reachable; all paths are canonicalised and confined there.
 * Writes and deletes require the same user confirmation as phone actions.
 */
object PhoneFiles {
    const val TOOL = "phone_file"
    private const val MAX_READ_BYTES = 2 * 1024 * 1024
    private const val MAX_WRITE_BYTES = 8 * 1024 * 1024
    private const val MAX_LIST_ENTRIES = 200

    fun isGranted(context: Context): Boolean {
        val byManager = runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)
        if (byManager) return true
        // Legacy apps may still hold the old write permission path; this also
        // covers some vendor builds that report isExternalStorageManager false.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return false
        return context.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    fun root(): File = Environment.getExternalStorageDirectory()

    private fun normalizePath(context: Context, raw: String): File {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) throw PhoneToolException("bad_args", "path 不能为空")
        val root = root()
        val candidate = when {
            trimmed == "/sdcard" || trimmed == "/sdcard/" -> root
            trimmed.startsWith("/sdcard/") -> File(root, trimmed.removePrefix("/sdcard/"))
            trimmed == "/storage/emulated/0" || trimmed == "/storage/emulated/0/" -> root
            trimmed.startsWith("/storage/emulated/0/") -> File(root, trimmed.removePrefix("/storage/emulated/0/"))
            trimmed.startsWith("/") -> throw PhoneToolException(
                "outside_shared", "只能访问手机共享存储（/sdcard）；$trimmed 不在允许范围内。",
            )
            else -> File(root, trimmed)
        }
        val canonicalRoot = runCatching { root.canonicalFile }.getOrElse { root }
        val canonical = runCatching { candidate.canonicalFile }.getOrElse { candidate }
        val prefix = canonicalRoot.path + File.separator
        if (canonical.path != canonicalRoot.path && !canonical.path.startsWith(prefix)) {
            throw PhoneToolException("outside_shared", "路径越出共享存储：$trimmed")
        }
        return canonical
    }

    private fun confirmWrite(context: Context, action: String, detail: String) {
        if (PhoneControlSession.isStopRequested()) {
            throw PhoneToolException("stopped", "用户已停止本轮的手机操控。")
        }
        val settings = SettingsStore(context).load()
        val need = when (settings.confirmMode) {
            "always" -> false
            else -> !PhoneControlSession.isTaskApproved()
        }
        if (!need) return
        val decision = PhoneControlSession.requestConfirmation(
            PhoneConfirmRequest(
                appLabel = "手机文件",
                action = "$action：$detail",
                reason = "写入或删除手机共享存储前需要确认",
                allowTask = true,
            )
        )
        if (decision == "cancel") {
            throw PhoneToolException("user_cancelled", "用户取消了这次手机文件操作。不要改写或换通道绕过。")
        }
        if (decision == "task") PhoneControlSession.approveTask()
    }

    fun execute(context: Context, args: JSONObject): JSONObject {
        if (!SettingsStore(context).load().phoneFiles) {
            throw PhoneToolException(
                "phone_files_off",
                "手机文件访问未开启。请到 Z Agent → 手机操控与助手 → 访问手机文件 开启并授予“所有文件访问权限”。",
            )
        }
        if (!isGranted(context)) {
            throw PhoneToolException(
                "phone_files_denied",
                "手机文件访问还没有系统授权。请到 Z Agent → 手机操控与助手 → 访问手机文件 点“授予所有文件访问权限”。",
            )
        }
        if (PhoneControlSession.isStopRequested()) {
            throw PhoneToolException("stopped", "用户已停止本轮的手机操控。")
        }
        val op = args.optString("op").trim().lowercase()
        val file = normalizePath(context, args.optString("path"))
        when (op) {
            "list" -> return list(file)
            "read" -> return read(file)
            "write" -> {
                val content = args.optString("content")
                if (content.toByteArray(Charsets.UTF_8).size > MAX_WRITE_BYTES) {
                    throw PhoneToolException("too_large", "写入内容超过 ${MAX_WRITE_BYTES / 1024 / 1024} MB")
                }
                PhoneControlSession.onPhoneToolUsed()
                confirmWrite(context, "写入文件", displayPath(file))
                if (file.isDirectory) throw PhoneToolException("bad_path", "目标是目录：${displayPath(file)}")
                file.parentFile?.mkdirs()
                file.writeText(content, Charsets.UTF_8)
                return JSONObject().put("ok", true).put("path", displayPath(file))
                    .put("bytes", content.toByteArray(Charsets.UTF_8).size)
                    .put("text", "已写入 ${displayPath(file)}")
            }
            "delete" -> {
                PhoneControlSession.onPhoneToolUsed()
                confirmWrite(context, "删除", displayPath(file))
                if (!file.exists()) throw PhoneToolException("not_found", "不存在：${displayPath(file)}")
                if (file.isDirectory) {
                    val children = file.listFiles()
                    if (children != null && children.isNotEmpty()) {
                        throw PhoneToolException("not_empty", "目录非空，拒绝删除：${displayPath(file)}")
                    }
                }
                if (!file.delete()) throw PhoneToolException("delete_failed", "删除失败：${displayPath(file)}")
                return JSONObject().put("ok", true).put("text", "已删除 ${displayPath(file)}")
            }
            "mkdir" -> {
                PhoneControlSession.onPhoneToolUsed()
                confirmWrite(context, "创建目录", displayPath(file))
                if (!file.isDirectory && !file.mkdirs()) {
                    throw PhoneToolException("mkdir_failed", "创建目录失败：${displayPath(file)}")
                }
                return JSONObject().put("ok", true).put("text", "已创建目录 ${displayPath(file)}")
            }
            "stat" -> {
                if (!file.exists()) throw PhoneToolException("not_found", "不存在：${displayPath(file)}")
                val out = JSONObject().put("path", displayPath(file)).put("isDir", file.isDirectory)
                    .put("size", if (file.isDirectory) 0L else file.length())
                return out.put("text", "路径 ${displayPath(file)}，${if (file.isDirectory) "目录" else file.length().toString() + " 字节"}")
            }
            else -> throw PhoneToolException("bad_op", "op 只能是 list/read/write/delete/mkdir/stat")
        }
    }

    private fun list(dir: File): JSONObject {
        if (!dir.exists()) throw PhoneToolException("not_found", "不存在：${displayPath(dir)}")
        if (!dir.isDirectory) throw PhoneToolException("not_dir", "不是目录：${displayPath(dir)}")
        val children = dir.listFiles()?.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
            ?: emptyList()
        val arr = JSONArray()
        val sb = StringBuilder()
        sb.append("目录：").append(displayPath(dir)).append("\n")
        for ((index, child) in children.withIndex()) {
            if (index >= MAX_LIST_ENTRIES) { sb.append("...(共 ${children.size} 项，已截断)\n"); break }
            val isDir = child.isDirectory
            val size = if (isDir) 0L else child.length()
            arr.put(JSONObject().put("name", child.name).put("isDir", isDir).put("size", size))
            sb.append(if (isDir) "[目录] " else "[文件] ").append(child.name)
            if (!isDir) sb.append("  ").append(size).append(" 字节")
            sb.append("\n")
        }
        if (children.isEmpty()) sb.append("（空目录）\n")
        return JSONObject().put("entries", arr).put("text", sb.toString())
    }

    private fun read(file: File): JSONObject {
        if (!file.exists()) throw PhoneToolException("not_found", "不存在：${displayPath(file)}")
        if (file.isDirectory) throw PhoneToolException("is_dir", "目标是目录：${displayPath(file)}")
        val size = file.length()
        val input = file.inputStream()
        val limited = input.use { raw ->
            val buf = ByteArray(minOf(size, MAX_READ_BYTES.toLong()).toInt())
            var off = 0
            while (off < buf.size) {
                val n = raw.read(buf, off, buf.size - off)
                if (n < 0) break
                off += n
            }
            buf.copyOf(off)
        }
        val truncated = size > MAX_READ_BYTES
        val isUtf8 = runCatching {
            val decoder = Charsets.UTF_8.newDecoder()
            decoder.decode(java.nio.ByteBuffer.wrap(limited)).toString()
        }.getOrNull()
        val text = isUtf8 ?: java.util.Base64.getEncoder().encodeToString(limited).also {
            return JSONObject().put("path", displayPath(file)).put("size", size).put("truncated", truncated)
                .put("base64", it)
                .put("text", "文件是二进制或非 UTF-8 文本（共 $size 字节，已返回 base64${if (truncated) "，前 ${MAX_READ_BYTES} 字节" else ""}）")
        }
        return JSONObject().put("path", displayPath(file)).put("size", size).put("truncated", truncated)
            .put("text", if (truncated) "$text\n...(内容已截断，共 $size 字节)" else text)
    }

    private fun displayPath(file: File): String {
        val root = runCatching { root().canonicalFile }.getOrElse { root() }
        val p = file.path
        return if (p == root.path) "/sdcard" else "/sdcard" + p.removePrefix(root.path)
    }
}
