package com.zcode.mobile

import android.os.Handler
import android.os.Looper
import android.webkit.MimeTypeMap
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** A file attached to a chat message, either sent by the user or delivered by the AI. */
data class ChatFile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val path: String,
    val mime: String = "application/octet-stream",
    val size: Long = 0L,
)

fun ChatFile.toJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("name", name)
    .put("path", path)
    .put("mime", mime)
    .put("size", size)

fun chatFileFromJson(o: JSONObject?): ChatFile? {
    if (o == null) return null
    val name = o.optString("name")
    val path = o.optString("path")
    if (name.isBlank() || path.isBlank()) return null
    return ChatFile(
        id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
        name = name,
        path = path,
        mime = o.optString("mime").ifBlank { "application/octet-stream" },
        size = o.optLong("size", 0L),
    )
}

fun chatFilesFromJson(arr: JSONArray?): List<ChatFile> {
    if (arr == null) return emptyList()
    val out = ArrayList<ChatFile>()
    for (i in 0 until arr.length()) {
        chatFileFromJson(arr.optJSONObject(i))?.let { out.add(it) }
    }
    return out
}

fun chatFilesToJson(files: List<ChatFile>): JSONArray {
    val arr = JSONArray()
    files.forEach { arr.put(it.toJson()) }
    return arr
}

fun guessChatMime(name: String, fallback: String = "application/octet-stream"): String {
    val ext = name.substringAfterLast('.', "").lowercase()
    if (ext.isBlank()) return fallback
    return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: fallback
}

/** Delivered files are emitted from the loopback bridge thread; the ViewModel listens on main. */
fun sanitizeFileName(raw: String): String {
    val name = raw.trim().replace(Regex("[\\/:*?\"<>|\u0000-\u001f]"), "_")
    return name.take(180).ifBlank { "file" }
}

object AgentFileDeliverySession {
    @Volatile private var listener: ((ChatFile) -> Unit)? = null

    fun install(handler: ((ChatFile) -> Unit)?) {
        listener = handler
    }

    fun deliver(file: ChatFile) {
        Handler(Looper.getMainLooper()).post { listener?.invoke(file) }
    }
}

/** Handle the agent_send_file bridge call: copy a workspace file into the chat file store. */
object AgentFileDelivery {
    const val TOOL = "agent_send_file"
    private const val MAX_BYTES = 200L * 1024 * 1024

    fun execute(context: android.content.Context, args: JSONObject): JSONObject {
        val raw = args.optString("path").trim()
        if (raw.isBlank()) throw PhoneToolException("bad_args", "path 不能为空")
        val workspace = File(context.filesDir, "workspace").canonicalFile
        val candidate = File(raw).let { if (it.isAbsolute) it else File(workspace, raw) }
        val canonical = runCatching { candidate.canonicalFile }.getOrElse {
            throw PhoneToolException("bad_path", "文件路径无效")
        }
        val rootPrefix = workspace.path + File.separator
        if (canonical.path != workspace.path && !canonical.path.startsWith(rootPrefix)) {
            throw PhoneToolException("bad_path", "只能发送工作区内的文件")
        }
        if (!canonical.isFile) throw PhoneToolException("file_not_found", "文件不存在：$raw")
        if (!canonical.canRead()) throw PhoneToolException("file_unreadable", "文件不可读：$raw")
        if (canonical.length() > MAX_BYTES) throw PhoneToolException("file_too_large", "文件超过 200 MB")

        val dir = File(context.filesDir, "chat-files").apply { mkdirs() }
        val safeName = sanitizeFileName(canonical.name)
        val target = File(dir, "${UUID.randomUUID()}-$safeName")
        try {
            canonical.inputStream().use { input -> target.outputStream().use { input.copyTo(it) } }
        } catch (e: Exception) {
            target.delete()
            throw PhoneToolException("copy_failed", "复制文件失败：${e.message ?: e.javaClass.simpleName}")
        }
        val file = ChatFile(
            name = canonical.name,
            path = target.absolutePath,
            mime = guessChatMime(canonical.name),
            size = target.length(),
        )
        AgentFileDeliverySession.deliver(file)
        return JSONObject().put("text", "已把文件「${file.name}」发送给用户。文件卡片已显示在对话里。")
    }
}


fun ChatFile.isImageFile(): Boolean {
    val lower = name.lowercase()
    return mime.startsWith("image/") || lower.endsWith(".png") || lower.endsWith(".jpg") ||
        lower.endsWith(".jpeg") || lower.endsWith(".webp") || lower.endsWith(".gif")
}
