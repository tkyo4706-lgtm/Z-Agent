package com.zcode.mobile

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class StoredMessage(
    val role: String,
    val text: String,
    val reasoning: String = "",
    val isError: Boolean = false,
    val files: List<ChatFile> = emptyList(),
)

class Conversation(
    val id: String,
    var title: String,
    val createdAt: Long,
    var updatedAt: Long,
    val messages: MutableList<StoredMessage> = mutableListOf(),
    /** Memory-only link to a ZCode app-server session; invalid after the engine restarts. */
    var engineSessionId: String? = null,
    var pinned: Boolean = false,
    var archived: Boolean = false,
    var totalTokens: Long = 0L,
    var inputTokens: Long = 0L,
    var outputTokens: Long = 0L,
    var reasoningTokens: Long = 0L,
    var cacheReadTokens: Long = 0L,
    var cacheWriteTokens: Long = 0L,
    var contextTokens: Long = 0L,
)

data class ConversationSummary(
    val id: String,
    val title: String,
    val preview: String,
    val updatedAt: Long,
    val messageCount: Int,
    val isActive: Boolean,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val totalTokens: Long = 0L,
    val inputTokens: Long = 0L,
    val outputTokens: Long = 0L,
    val reasoningTokens: Long = 0L,
    val cacheReadTokens: Long = 0L,
    val cacheWriteTokens: Long = 0L,
    val contextTokens: Long = 0L,
)

class ConversationStore(context: Context) {
    private val file = File(context.filesDir, "conversations.json")

    fun load(): List<Conversation> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            val out = ArrayList<Conversation>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id")
                if (id.isBlank()) continue
                val msgs = ArrayList<StoredMessage>()
                val ma = o.optJSONArray("messages")
                if (ma != null) {
                    for (j in 0 until ma.length()) {
                        val m = ma.optJSONObject(j) ?: continue
                        val role = m.optString("role")
                        if (role != "user" && role != "assistant" && role != "system") continue
                        msgs.add(StoredMessage(
                            role = role,
                            text = m.optString("text"),
                            reasoning = m.optString("reasoning"),
                            isError = m.optBoolean("isError", false),
                            files = chatFilesFromJson(m.optJSONArray("files")),
                        ))
                    }
                }
                out.add(Conversation(
                    id = id,
                    title = o.optString("title").ifBlank { "历史对话" },
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                    messages = msgs,
                    pinned = o.optBoolean("pinned", false),
                    archived = o.optBoolean("archived", false),
                    totalTokens = o.optLong("totalTokens", 0L),
                    inputTokens = o.optLong("inputTokens", 0L),
                    outputTokens = o.optLong("outputTokens", 0L),
                    reasoningTokens = o.optLong("reasoningTokens", 0L),
                    cacheReadTokens = o.optLong("cacheReadTokens", 0L),
                    cacheWriteTokens = o.optLong("cacheWriteTokens", 0L),
                    contextTokens = o.optLong("contextTokens", 0L),
                ))
            }
            out.sortedByDescending { it.updatedAt }.take(100)
        }.getOrDefault(emptyList())
    }

    fun save(conversations: List<Conversation>) {
        runCatching {
            val arr = JSONArray()
            for (c in conversations) {
                val o = JSONObject()
                    .put("id", c.id)
                    .put("title", c.title)
                    .put("createdAt", c.createdAt)
                    .put("updatedAt", c.updatedAt)
                    .put("pinned", c.pinned)
                    .put("archived", c.archived)
                    .put("totalTokens", c.totalTokens)
                    .put("inputTokens", c.inputTokens)
                    .put("outputTokens", c.outputTokens)
                    .put("reasoningTokens", c.reasoningTokens)
                    .put("cacheReadTokens", c.cacheReadTokens)
                    .put("cacheWriteTokens", c.cacheWriteTokens)
                    .put("contextTokens", c.contextTokens)
                val msgs = JSONArray()
                for (m in c.messages) {
                    msgs.put(JSONObject()
                        .put("role", m.role)
                        .put("text", m.text)
                        .put("reasoning", m.reasoning)
                        .put("isError", m.isError)
                        .put("files", chatFilesToJson(m.files)))
                }
                o.put("messages", msgs)
                arr.put(o)
            }
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(arr.toString(), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(arr.toString(), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }
}
