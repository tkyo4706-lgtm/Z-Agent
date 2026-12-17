package com.zcode.mobile

import android.app.Application
import android.content.Context
import android.provider.OpenableColumns
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.core.content.FileProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID
import rikka.shizuku.Shizuku

private val pluginNamesZh = mapOf(
    "visualize" to "交互视图",
    "node-repl-host" to "共享 Node 运行时",
    "android-emulator" to "安卓模拟器",
    "browser-use" to "浏览器使用",
    "documents" to "文档",
    "pdf" to "PDF 工具",
    "presentations" to "演示文稿",
    "spreadsheets" to "电子表格",
    "image-search" to "图片搜索",
    "ios-simulator" to "iOS 模拟器",
    "restore-legacy-sessions" to "恢复旧版会话",
    "plugin-creator" to "插件开发",
    "skill-creator" to "技能开发",
    "zcode-guide" to "ZCode 指南",
    "design" to "设计",
    "computer-use" to "电脑操控",
    "zcode-site" to "ZCode 站点",
)

private val pluginDescriptionsZh = mapOf(
    "visualize" to "在 ZCode 对话中创建交互式讲解、图表和设计预览。",
    "node-repl-host" to "ZCode 官方能力共用的 node_repl 运行时宿主。不是面向用户的插件：不带技能，也不在市场中展示；浏览器使用和电脑操控会启用它，并贡献各自的技能、文档与运行时资源。",
    "android-emulator" to "为 ZCode 提供 Android 开发流程与模拟器自动化。",
    "browser-use" to "内置浏览器自动化运行时与使用指南，支持桌面内置浏览器和明确启用的 CLI 无头 CDP：打开、导航、检查页面、点击、输入、截图、录制工作区 WebM 视频，并验证网页和本地开发地址。",
    "documents" to "DOCX 文档制作技能和 Word 查看面板，以官方 ZCode 插件发布。",
    "pdf" to "PDF 制作技能和 PDF 查看面板，以官方 ZCode 插件发布。",
    "presentations" to "PPTX 演示文稿制作技能和 PowerPoint 查看面板，以官方 ZCode 插件发布。",
    "spreadsheets" to "XLSX 电子表格制作技能和 Excel 查看面板，以官方 ZCode 插件发布。",
    "image-search" to "官方 ZCode 图片搜索 MCP 服务，用于查找插图和参考图片。",
    "ios-simulator" to "为 ZCode 提供 iOS 开发流程与模拟器自动化。",
    "restore-legacy-sessions" to "选择旧版 ACP 时代的 ZCode 会话并恢复到新的 ZCode 任务与会话存储中。",
    "plugin-creator" to "通过本地开发市场、安装、试运行和更新来开发和验证 ZCode 插件。",
    "skill-creator" to "创建、编辑并迭代本地 ZCode 技能。",
    "zcode-guide" to "ZCode 使用与自诊断指南：教智能体和用户配置 MCP 服务、命令、技能、钩子、插件，并定位和修复各类配置问题。",
    "design" to "面向界面、网页、应用原型和 HTML 演示稿的设计工作流，产物以工作区文件交付。",
    "computer-use" to "电脑操控：通过鼠标、键盘和界面元素控制来自动化桌面应用。",
    "zcode-site" to "把新项目或临时网页项目发布到 ZCode Sites，获得快速预览或分享链接，并管理站点。",
)

private fun localizedPluginName(raw: String): String = pluginNamesZh[raw] ?: raw

private fun localizedPluginDescription(rawName: String, rawDescription: String): String =
    pluginDescriptionsZh[rawName] ?: rawDescription

private fun localizePluginText(text: String): String {
    var s = text
    s = s.replace("Missing environment variable: ", "缺少环境变量：")
    s = s.replace("Plugin not found", "插件不存在")
    s = s.replace("Plugin is not installed", "插件尚未安装")
    s = s.replace("Unknown marketplace", "未知市场")
    s = s.replace("not installed", "尚未安装")
    s = s.replace("already installed", "已经安装")
    s = s.replace("already enabled", "已经启用")
    s = s.replace("already disabled", "已经禁用")
    return s
}

enum class AppPage {
    ONBOARDING, CHAT, FILES, TERMINAL, PLUGINS, PHONE, SETTINGS,
    MODELS, PROVIDER_EDIT, CHAT_SETTINGS, APPEARANCE, BACKGROUND, PHONE_POLICY, ABOUT, HISTORY, WORKBENCH, USAGE,
}

data class UiMessage(
    val id: Long,
    val role: String,
    val text: String = "",
    val reasoning: String = "",
    val status: String? = null,
    val isError: Boolean = false,
    val files: List<ChatFile> = emptyList(),
)

data class FileItem(val name: String, val isDir: Boolean, val path: String)

data class LocalEndpoint(val baseUrl: String, val models: List<String>)

data class PluginInfo(
    val id: String,
    val name: String,
    val version: String,
    val description: String,
    val enabled: Boolean,
    val installed: Boolean,
    val marketplace: String,
    val source: String,
    val skills: Int,
    val mcp: Int,
    val publisherType: String = "",
)

private data class ProviderTestOutcome(val message: String, val models: List<String>)

private data class ReleaseInfo(
    val version: String,
    val notes: String,
    val releaseUrl: String,
    val assetUrl: String,
)

private const val SHIZUKU_SHELL_REQUEST_CODE = 9201

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SettingsStore(app)
    private val engine = ZcodeEngine(app)
    private var nextMsgId = 1L
    private var currentAssistantId: Long? = null
    private var currentAssistantEngineId: String? = null
    private var steerSplitPending = false
    private var steerBaseEngineId: String? = null

    var settings by mutableStateOf(store.load()); private set
    val messages = mutableStateListOf<UiMessage>()
    var running by mutableStateOf(false); private set
    var engineReady by mutableStateOf(false); private set
    var engineStatus by mutableStateOf("未启动"); private set
    var showSettings by mutableStateOf(false)
    var starting by mutableStateOf(false); private set

    var page by mutableStateOf(AppPage.CHAT); private set
    private val backStack = mutableStateListOf<AppPage>()
    var editingProviderId by mutableStateOf<String?>(null); private set
    var voiceRequestId by mutableStateOf(0); private set
    var assistantVoicePending by mutableStateOf(false); private set
    var modelPickerRequest by mutableStateOf(0); private set
    private var voiceHandledId = 0
    var composerDraft by mutableStateOf<String?>(null); private set
    var pendingAttachments by mutableStateOf(listOf<ChatFile>()); private set
    var attachingFiles by mutableStateOf(false); private set
    var attachmentNotice by mutableStateOf(""); private set

    private val conversationStore = ConversationStore(app)
    private val conversations = mutableListOf<Conversation>()
    var history by mutableStateOf(listOf<ConversationSummary>()); private set
    var activeConversationId by mutableStateOf<String?>(null); private set
    private var activeConversation: Conversation? = null
    private var pendingContextRestore = false

    // software update
    private val updatePrefs = app.getSharedPreferences("zcode_update", android.content.Context.MODE_PRIVATE)
    var updateChecking by mutableStateOf(false); private set
    var updateAvailable by mutableStateOf(false); private set
    var updateDownloading by mutableStateOf(false); private set
    var updateDownloaded by mutableStateOf(false); private set
    var updateProgress by mutableStateOf(0); private set
    var updateStatus by mutableStateOf(""); private set
    var updateError by mutableStateOf(""); private set
    var latestVersion by mutableStateOf(""); private set
    var latestNotes by mutableStateOf(""); private set
    var latestReleaseUrl by mutableStateOf(""); private set
    var showUpdatePrompt by mutableStateOf(false); private set
    private var updateAssetUrl = ""
    private var updateFile: File? = null

    var terminalOutput by mutableStateOf(""); private set
    var terminalRunning by mutableStateOf(false); private set

    var currentDir by mutableStateOf(""); private set
    var files by mutableStateOf(listOf<FileItem>()); private set

    // provider debugging
    var testingProvider by mutableStateOf(false); private set
    var testResult by mutableStateOf(""); private set
    var testModels by mutableStateOf(listOf<String>()); private set
    var localEndpoints by mutableStateOf(listOf<LocalEndpoint>()); private set
    var scanningLocal by mutableStateOf(false); private set

    // plugins
    var installedPlugins by mutableStateOf(listOf<PluginInfo>()); private set
    var marketplacePlugins by mutableStateOf(listOf<PluginInfo>()); private set
    var pluginsLoading by mutableStateOf(false); private set
    var pluginsLoaded by mutableStateOf(false); private set
    var pluginNotice by mutableStateOf(""); private set
    var pluginDevBusy by mutableStateOf(false); private set
    @Volatile private var officialPublisherTypes: Map<String, String> = emptyMap()
    // text-to-speech (read an assistant answer aloud)
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsUtterance: String? = null
    private var pendingSpeech: Pair<Long, String>? = null
    private val uiHandler = Handler(Looper.getMainLooper())
    var speakingMessageId by mutableStateOf<Long?>(null); private set

    // phone control
    var accessibilityEnabled by mutableStateOf(false); private set
    var phoneBridgeRunning by mutableStateOf(false); private set
    var allFilesAccess by mutableStateOf(false); private set
    var phoneBusy by mutableStateOf(false); private set
    var phoneDump by mutableStateOf(""); private set
    var phoneNotice by mutableStateOf(""); private set
    var adbShellReady by mutableStateOf(false); private set
    var adbShellBusy by mutableStateOf(false); private set
    var adbShellBackend by mutableStateOf(""); private set
    var adbShellStatus by mutableStateOf("ADB 未连接"); private set

    val workspaceDir: File get() = engine.workspaceDir

    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { code, result ->
        if (code == SHIZUKU_SHELL_REQUEST_CODE) {
            adbShellBusy = false
            if (result == PackageManager.PERMISSION_GRANTED) {
                adbShellStatus = "Shizuku 已授权，正在连接…"
                connectShizukuShell()
            } else {
                adbShellStatus = "Shizuku 授权被拒绝"
            }
        }
    }

    private val shizukuDeadListener = Shizuku.OnBinderDeadListener {
        if (adbShellBackend == "Shizuku") {
            PhoneAdbShell.disconnect()
            Handler(Looper.getMainLooper()).post {
                adbShellReady = false
                adbShellBusy = false
                adbShellBackend = ""
                adbShellStatus = "Shizuku 连接已断开"
            }
        }
    }

    private val listener = object : ZcodeEngine.Listener {
        override fun onNotification(method: String, params: JSONObject) {
            handleNotification(method, params)
        }

        override fun onEngineExit(code: Int) {
            engineReady = false
            updateRunning(false)
            starting = false
            engineStatus = "引擎已退出 ($code)"
            clearSteerState()
            updateAssistant { it.copy(status = null) }
            activeConversation?.engineSessionId = null
            if (messages.isNotEmpty()) pendingContextRestore = true
            val tail = engine.readLogTail(2000)
            if (tail.isNotBlank()) {
                messages.add(UiMessage(nextMsgId++, "system", text = "引擎退出日志：\n$tail", isError = true))
            }
        }
    }

    init {
        if (settings.keepAlive) EngineKeepAliveService.start(app)
        AgentFileDeliverySession.install { file ->
            val aid = currentAssistantId
            if (aid != null) {
                updateAssistant { m ->
                    if (m.files.any { it.path == file.path || it.name == file.name && it.size == file.size }) m
                    else m.copy(files = m.files + file)
                }
            } else {
                messages.add(UiMessage(nextMsgId++, "assistant", status = "已发送文件", files = listOf(file)))
            }
            saveActiveConversation()
        }
        runCatching { Shizuku.addRequestPermissionResultListener(shizukuPermissionListener) }
        runCatching { Shizuku.addBinderDeadListener(shizukuDeadListener) }
        conversations.addAll(conversationStore.load())
        refreshHistory()
        loadFiles("")
        val bridgeFile = PhoneBridge.ensureStarted(app)
        refreshPhoneState()
        if (bridgeFile.exists()) engineStatus = "引擎未启动"
        if (settings.apiKey.isBlank()) {
            engineStatus = "请先配置模型"
            page = AppPage.ONBOARDING
        } else {
            startEngine()
        }
    }

    private fun handleNotification(method: String, params: JSONObject) {
        val eventSession = params.optString("sessionId")
        if ((method == "session/event" || method == "state.updated" ||
                method == "v4/telemetry/event" || method == "session/lifecycle/changed") &&
            eventSession.isNotBlank() && engine.sessionId != null && eventSession != engine.sessionId
        ) return
        when (method) {
            "session/event" -> {
                val type = params.optString("type")
                val payload = params.optJSONObject("payload") ?: JSONObject()
                when (type) {
                    "model.streaming" -> {
                        val engineMessageId = payload.optString("assistantMessageId")
                        if (engineMessageId.isNotBlank()) {
                            if (steerSplitPending && engineMessageId != steerBaseEngineId &&
                                engineMessageId != currentAssistantEngineId
                            ) {
                                // The steered input started a new assistant message. Keep the
                                // previous reply above the user's interjection.
                                splitAssistantForSteer()
                            }
                            currentAssistantEngineId = engineMessageId
                        }
                        val kind = payload.optString("kind")
                        val delta = payload.optString("delta")
                        if (delta.isEmpty()) return
                        when (kind) {
                            "text_delta" -> updateAssistant { it.copy(text = it.text + delta, status = "正在回复…") }
                            "reasoning_delta" -> updateAssistant { it.copy(reasoning = it.reasoning + delta, status = "正在思考…") }
                        }
                    }
                    "turn.started" -> {
                        updateRunning(true)
                        updateAssistant { if (it.text.isEmpty() && it.reasoning.isEmpty()) it.copy(status = "正在思考…") else it }
                    }
                    "tool.updated", "tool.started", "tool.completed" -> {
                        updateAssistant { it.copy(status = "正在使用工具…") }
                    }
                    "turn.completed" -> {
                        val response = payload.optString("response")
                        updateAssistant { m ->
                            m.copy(
                                text = if (response.isNotEmpty()) response else m.text,
                                status = null,
                            )
                        }
                        recordTurnUsage(payload)
                        steerSplitPending = false
                        steerBaseEngineId = null
                        updateRunning(false)
                        saveActiveConversation()
                    }
                    "turn.failed" -> {
                        val msg = payload.optString("message").ifBlank { payload.optString("error") }
                            .ifBlank { "本轮执行失败" }
                        failTurn(msg)
                    }
                }
            }
            "state.updated" -> {
                when (params.optString("reason")) {
                    "prompt_started" -> updateRunning(true)
                    "prompt_completed" -> {
                        updateAssistant { it.copy(status = null) }
                        updateRunning(false)
                        saveActiveConversation()
                    }
                    "prompt_failed" -> {
                        val patch = params.optJSONObject("patch")
                        val msg = patch?.optString("error")?.ifBlank { null } ?: "本轮执行失败"
                        failTurn(msg)
                    }
                }
            }
            "v4/telemetry/event" -> {
                when (params.optString("kind")) {
                    "turn.started" -> updateRunning(true)
                    "turn.terminal" -> {
                        if (params.optString("status") == "failed") {
                            val msg = params.optString("errorMessage").ifBlank { params.optString("errorCode") }
                            failTurn(msg.ifBlank { "模型请求失败" })
                        } else {
                            updateAssistant { it.copy(status = null) }
                            updateRunning(false)
                            saveActiveConversation()
                        }
                    }
                }
            }
            "session/lifecycle/changed" -> {
                if (running) {
                    val err = params.optJSONObject("lastError")
                    val msg = err?.optString("message").orEmpty()
                    if (msg.isNotBlank()) failTurn(msg)
                }
            }
            "computer-use/operation-event", "startup/storageState", "process/resourceSample", "process/mcpTelemetry" -> Unit
        }
    }

    private fun updateAssistant(transform: (UiMessage) -> UiMessage) {
        val id = currentAssistantId ?: return
        val idx = messages.indexOfFirst { it.id == id }
        if (idx >= 0) messages[idx] = transform(messages[idx])
    }

    private fun failTurn(message: String) {
        clearSteerState()
        updateAssistant { m ->
            val base = if (m.text.isBlank()) message else m.text + "\n\n[失败] " + message
            m.copy(text = base, status = null, isError = true)
        }
        updateRunning(false)
        saveActiveConversation()
    }

    fun requestModelPicker() {
        modelPickerRequest++
    }

    private fun addSystem(text: String) {
        messages.add(UiMessage(nextMsgId++, "system", text = text, isError = true))
    }

    private fun titleFromMessage(text: String): String {
        val clean = text.trim().replace(Regex("\\s+"), " ")
        if (clean.isBlank()) return "新对话"
        return if (clean.length > 28) clean.take(28) + "…" else clean
    }

    private fun ensureActiveConversation(): Conversation {
        activeConversation?.let {
            if (it.engineSessionId == null) it.engineSessionId = engine.sessionId
            return it
        }
        val now = System.currentTimeMillis()
        val conv = Conversation(UUID.randomUUID().toString(), "", now, now)
        conv.engineSessionId = engine.sessionId
        conversations.add(conv)
        activeConversation = conv
        activeConversationId = conv.id
        return conv
    }

    private fun syncActiveConversation() {
        val conv = activeConversation ?: return
        conv.messages.clear()
        for (m in messages) {
            if (m.role == "assistant" && m.text.isBlank() && m.reasoning.isBlank() && m.files.isEmpty()) continue
            conv.messages.add(StoredMessage(m.role, m.text, m.reasoning, m.isError, m.files))
        }
        conv.updatedAt = System.currentTimeMillis()
        if (conv.title.isBlank()) messages.firstOrNull { it.role == "user" }?.let { conv.title = titleFromMessage(it.text) }
        if (conv.engineSessionId == null) conv.engineSessionId = engine.sessionId
    }

    private fun recordTurnUsage(payload: JSONObject) {
        val usage = payload.optJSONObject("usage") ?: return
        val conv = activeConversation ?: return
        val input = usage.optLong("inputTokens", 0L).coerceAtLeast(0L)
        val output = usage.optLong("outputTokens", 0L).coerceAtLeast(0L)
        val reasoning = usage.optLong("reasoningTokens", 0L).coerceAtLeast(0L)
        val cacheRead = usage.optLong("cacheReadTokens", 0L).coerceAtLeast(0L)
        val cacheWrite = usage.optLong("cacheWriteTokens", 0L).coerceAtLeast(0L)
        val total = usage.optLong("totalTokens", 0L).let { if (it > 0L) it else input + output + reasoning }
        if (total <= 0L && input <= 0L && output <= 0L) return
        conv.totalTokens += total
        conv.inputTokens += input
        conv.outputTokens += output
        conv.reasoningTokens += reasoning
        conv.cacheReadTokens += cacheRead
        conv.cacheWriteTokens += cacheWrite
        // Context occupancy is best represented by the last request's input size.
        if (input > 0L) conv.contextTokens = input
        conv.updatedAt = System.currentTimeMillis()
    }

    private fun refreshHistory() {
        history = conversations.sortedWith(
            compareByDescending<Conversation> { it.pinned }.thenByDescending { it.updatedAt },
        ).map { c ->
            val preview = c.messages.lastOrNull { it.role != "system" && it.text.isNotBlank() }?.text
                ?.replace(Regex("\\s+"), " ")?.take(80) ?: "还没有消息"
            ConversationSummary(
                id = c.id,
                title = c.title.ifBlank { "新对话" },
                preview = preview,
                updatedAt = c.updatedAt,
                messageCount = c.messages.size,
                isActive = c.id == activeConversationId,
                pinned = c.pinned,
                archived = c.archived,
                totalTokens = c.totalTokens,
                inputTokens = c.inputTokens,
                outputTokens = c.outputTokens,
                reasoningTokens = c.reasoningTokens,
                cacheReadTokens = c.cacheReadTokens,
                cacheWriteTokens = c.cacheWriteTokens,
                contextTokens = c.contextTokens,
            )
        }
    }

    private fun snapshotConversations(): List<Conversation> = conversations.map { c ->
        Conversation(
            c.id, c.title, c.createdAt, c.updatedAt, c.messages.map { it.copy() }.toMutableList(),
            pinned = c.pinned, archived = c.archived,
            totalTokens = c.totalTokens, inputTokens = c.inputTokens, outputTokens = c.outputTokens,
            reasoningTokens = c.reasoningTokens, cacheReadTokens = c.cacheReadTokens,
            cacheWriteTokens = c.cacheWriteTokens, contextTokens = c.contextTokens,
        )
    }

    private fun persistConversations() {
        val snapshot = snapshotConversations()
        viewModelScope.launch(Dispatchers.IO) { runCatching { conversationStore.save(snapshot) } }
    }

    private fun saveActiveConversation() {
        syncActiveConversation()
        refreshHistory()
        persistConversations()
    }

    private fun buildRestoreContent(question: String): String {
        val lines = messages.dropLast(1).filter { it.role == "user" || it.role == "assistant" }.takeLast(24).mapNotNull { m ->
            val text = m.text.trim()
            if (text.isBlank()) null else (if (m.role == "user") "用户：" else "助手：") + text.take(1200)
        }
        if (lines.isEmpty()) return question
        return "我们之前在本机有过一段对话。请把它当作上下文继续，不要复述或总结这段历史，直接回应用户最新的消息。\n\n" +
            "=== 之前的对话 ===\n" + lines.joinToString("\n") + "\n=== 之前对话结束 ===\n\n用户的新消息：\n" + question
    }

    fun setKeepAlive(enabled: Boolean) {
        if (settings.keepAlive == enabled) return
        settings = settings.copy(keepAlive = enabled)
        store.save(settings)
        if (enabled) EngineKeepAliveService.start(getApplication())
        else EngineKeepAliveService.stop(getApplication())
    }

    fun startEngine() {
        if (starting) return
        if (settings.keepAlive) EngineKeepAliveService.start(getApplication())
        val s = settings
        if (s.active.apiKey.isBlank() || s.model.isBlank() || s.baseUrl.isBlank()) {
            engineStatus = "请先配置模型与 API Key"
            if (page != AppPage.ONBOARDING && page != AppPage.PROVIDER_EDIT) page = AppPage.MODELS
            return
        }
        starting = true
        engineReady = false
        updateRunning(false)
        conversations.forEach { it.engineSessionId = null }
        engineStatus = "正在启动 ZCode 引擎…"
        viewModelScope.launch {
            try {
                val newSession = withContext(Dispatchers.IO) {
                    engine.cleanupLegacyTranslatePlugin()
                    engine.start(s, listener)
                    engine.createSession(s)
                    engine.sessionId
                }
                val conv = activeConversation
                if (conv != null) {
                    conv.engineSessionId = newSession
                    if (messages.isNotEmpty()) pendingContextRestore = true
                }
                engineStatus = "就绪 · ${s.active.name} · ${s.model}"
                engineReady = true
            } catch (e: Exception) {
                engineStatus = "启动失败：${e.message}"
                engineReady = false
                addSystem("引擎启动失败：${e.message}\n\n" + engine.readLogTail(1500))
            } finally {
                starting = false
            }
        }
    }

    private fun detachConversationForRestart() {
        saveActiveConversation()
        activeConversation?.engineSessionId = engine.sessionId
        activeConversation = null
        activeConversationId = null
        pendingContextRestore = false
        clearSteerState()
        messages.clear()
        currentAssistantId = null
        updateRunning(false)
        conversations.forEach { it.engineSessionId = null }
        refreshHistory()
    }

    fun restartEngine() {
        detachConversationForRestart()
        engineReady = false
        startEngine()
    }

    fun saveSettings(newSettings: AppSettings) {
        store.save(newSettings)
        settings = newSettings
        showSettings = false
        testResult = ""
        testModels = emptyList()
        detachConversationForRestart()
        engineReady = false
        startEngine()
    }

    fun setPhoneControl(enabled: Boolean) {
        settings = settings.copy(phoneControl = enabled)
        store.save(settings)
        phoneNotice = if (enabled) "已启用。点“新对话”或“重启引擎”后，模型会收到手机操控工具。" else "已关闭。点“新对话”或“重启引擎”后，模型不再收到手机操控工具。"
    }

    // ---------- phone files (shared storage access) ----------

    fun setPhoneFiles(enabled: Boolean) {
        settings = settings.copy(phoneFiles = enabled)
        store.save(settings)
        phoneNotice = if (enabled) "已开启手机文件访问。AI 可以在 /sdcard 下读写文件；重启引擎后生效。" else "已关闭手机文件访问。"
    }

    fun savePhonePolicy(newSettings: AppSettings) {
        settings = newSettings
        store.save(newSettings)
    }

    /** Shared-storage root as seen by the engine (Android exposes /sdcard, or the app's view). */
    fun phoneStorageRoot(): File = Environment.getExternalStorageDirectory()

    // ---------- ADB shell (Shizuku / direct ADB) ----------

    fun connectShizukuShell() {
        if (adbShellBusy) return
        if (!PhoneAdbShell.isShizukuRunning()) {
            adbShellReady = false
            adbShellBackend = ""
            adbShellStatus = "Shizuku 未运行：请先安装并启动 Shizuku"
            return
        }
        if (!PhoneAdbShell.isShizukuGranted()) {
            adbShellBusy = true
            adbShellStatus = "正在请求 Shizuku 授权…"
            PhoneAdbShell.requestShizukuPermission(SHIZUKU_SHELL_REQUEST_CODE)
            return
        }
        adbShellBusy = true
        adbShellStatus = "正在连接 Shizuku…"
        viewModelScope.launch {
            val result = PhoneAdbShell.connectShizuku(getApplication())
            adbShellBusy = false
            result.onSuccess { identity ->
                adbShellReady = true
                adbShellBackend = "Shizuku"
                adbShellStatus = "已连接 Shizuku · $identity"
            }.onFailure { error ->
                adbShellReady = false
                adbShellBackend = ""
                adbShellStatus = "连接 Shizuku 失败：${error.message ?: "未知错误"}"
            }
        }
    }

    fun pairAndConnectDirectAdb(pairingCode: String, pairingPortText: String, connectPortText: String) {
        if (adbShellBusy) return
        val code = pairingCode.trim()
        val pairingPort = pairingPortText.trim().toIntOrNull()
        val connectPort = connectPortText.trim().toIntOrNull()
        if (!code.matches(Regex("\\d{6}"))) {
            adbShellStatus = "配对码需要是 6 位数字"
            return
        }
        if (pairingPort == null || pairingPort !in 1..65535) {
            adbShellStatus = "配对端口无效"
            return
        }
        if (connectPort == null || connectPort !in 1..65535) {
            adbShellStatus = "连接端口无效"
            return
        }
        adbShellBusy = true
        adbShellStatus = "正在配对直接 ADB…"
        viewModelScope.launch {
            val result = PhoneAdbShell.pairAndConnectDirectAdb(getApplication(), code, pairingPort, connectPort)
            adbShellBusy = false
            result.onSuccess { identity ->
                adbShellReady = true
                adbShellBackend = "直接 ADB"
                adbShellStatus = "已连接直接 ADB · $identity"
            }.onFailure { error ->
                adbShellReady = false
                adbShellBackend = ""
                adbShellStatus = "直接 ADB 连接失败：${error.message ?: "未知错误"}"
            }
        }
    }

    fun connectDirectAdb(connectPortText: String) {
        if (adbShellBusy) return
        val connectPort = connectPortText.trim().toIntOrNull()
        if (connectPort == null || connectPort !in 1..65535) {
            adbShellStatus = "连接端口无效"
            return
        }
        adbShellBusy = true
        adbShellStatus = "正在连接直接 ADB…"
        viewModelScope.launch {
            val result = PhoneAdbShell.connectDirectAdb(getApplication(), connectPort)
            adbShellBusy = false
            result.onSuccess { identity ->
                adbShellReady = true
                adbShellBackend = "直接 ADB"
                adbShellStatus = "已连接直接 ADB · $identity"
            }.onFailure { error ->
                adbShellReady = false
                adbShellBackend = ""
                adbShellStatus = "直接 ADB 连接失败：${error.message ?: "未知错误"}"
            }
        }
    }

    fun disconnectAdbShell() {
        if (adbShellBusy) return
        PhoneAdbShell.disconnect()
        adbShellReady = false
        adbShellBackend = ""
        adbShellStatus = "ADB 未连接"
    }

    fun refreshAdbShellState() {
        val connected = PhoneAdbShell.isConnected()
        adbShellReady = connected
        if (connected) {
            adbShellBackend = PhoneAdbShell.backendLabel()
            if (adbShellStatus == "ADB 未连接" || adbShellStatus.startsWith("已连接")) {
                adbShellStatus = "已连接 ${adbShellBackend}"
            }
        }
    }

    fun takeComposerDraft(): String? {
        val draft = composerDraft
        composerDraft = null
        return draft
    }

    // ---------- navigation ----------

    fun go(target: AppPage) {
        if (target == page) return
        backStack.add(page)
        page = target
    }

    fun back() {
        page = if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) else AppPage.CHAT
    }

    fun resetToChat() {
        backStack.clear()
        page = AppPage.CHAT
    }

    fun onAssistantIntent(voice: Boolean) {
        backStack.clear()
        page = AppPage.CHAT
        assistantVoicePending = voice
        voiceRequestId++
    }

    fun claimVoiceLaunch(): Boolean {
        if (voiceHandledId >= voiceRequestId) return false
        voiceHandledId = voiceRequestId
        return true
    }

    fun consumeAssistantVoice(): Boolean {
        val value = assistantVoicePending
        assistantVoicePending = false
        return value
    }

    fun openProviderEdit(id: String) {
        editingProviderId = id
        clearProviderTest()
        go(AppPage.PROVIDER_EDIT)
    }

    fun addCustomProvider() {
        val id = "custom-" + System.currentTimeMillis()
        val profile = ProviderProfile(
            id = id, name = "自定义提供商", apiType = "openai-chat-completions",
            baseUrl = "", apiKey = "", model = "",
            reasoning = "disabled", reasoningOptions = listOf("disabled", "enabled"),
            models = emptyList(), mode = "yolo",
        )
        settings = settings.copy(profiles = settings.profiles + profile)
        store.save(settings)
        editingProviderId = id
        clearProviderTest()
        go(AppPage.PROVIDER_EDIT)
    }

    fun useProvider(id: String) {
        val profile = settings.profiles.firstOrNull { it.id == id } ?: return
        if (profile.apiKey.isBlank()) {
            openProviderEdit(id)
            return
        }
        settings = settings.copy(activeId = id)
        store.save(settings)
        messages.clear()
        currentAssistantId = null
        updateRunning(false)
        engineReady = false
        resetToChat()
        startEngine()
    }

    fun saveProvider(profile: ProviderProfile, activate: Boolean) {
        val updated = settings.update(profile)
        if (activate) {
            if (profile.apiKey.isBlank() || profile.baseUrl.isBlank() || profile.model.isBlank()) return
            settings = updated.copy(activeId = profile.id)
            store.save(settings)
            clearProviderTest()
            detachConversationForRestart()
            engineReady = false
            resetToChat()
            startEngine()
        } else {
            settings = updated
            store.save(settings)
        }
    }

    fun deleteProvider(id: String) {
        if (SettingsStore.defaults().any { it.id == id }) return
        val remaining = settings.profiles.filter { it.id != id }
        if (remaining.isEmpty()) return
        val wasActive = settings.activeId == id
        val active = if (wasActive) remaining.first().id else settings.activeId
        settings = settings.copy(profiles = remaining, activeId = active)
        store.save(settings)
        editingProviderId = null
        backStack.clear()
        page = AppPage.MODELS
        if (wasActive) {
            restartEngine()
        }
    }

    fun setChatPrefs(showReasoning: Boolean = settings.showReasoning, fontScale: Float = settings.fontScale) {
        settings = settings.copy(showReasoning = showReasoning, fontScale = fontScale)
        store.save(settings)
    }

    fun setAppearance(themeMode: String = settings.themeMode, accent: String = settings.accent) {
        settings = settings.copy(themeMode = themeMode, accent = accent)
        store.save(settings)
    }

    fun selectModel(providerId: String, modelId: String) {
        if (running) {
            addSystem("当前正在执行任务，请先停止再切换模型。")
            return
        }
        val profile = settings.profiles.firstOrNull { it.id == providerId } ?: return
        if (profile.apiKey.isBlank()) {
            editingProviderId = providerId
            clearProviderTest()
            go(AppPage.PROVIDER_EDIT)
            return
        }
        settings = settings.copy(activeId = providerId).update(profile.copy(model = modelId))
        store.save(settings)
        val updatedProfile = settings.profiles.first { it.id == providerId }
        engineStatus = "正在切换模型…"
        if (engineReady) {
            viewModelScope.launch {
                val res = runCatching {
                    withContext(Dispatchers.IO) {
                        engine.switchModel(updatedProfile, modelId)
                        engine.setMode(updatedProfile.mode)
                    }
                }
                if (res.isSuccess) {
                    engineStatus = "就绪 · ${updatedProfile.name} · $modelId"
                } else {
                    addSystem("切换模型失败：${res.exceptionOrNull()?.message ?: "未知错误"}，正在重启引擎。")
                    engineReady = false
                    updateRunning(false)
                    startEngine()
                }
            }
        } else if (!starting) {
            startEngine()
        }
    }

    fun selectReasoning(level: String) {
        if (running) return
        val p = settings.active
        if (level !in p.reasoningOptions) return
        settings = settings.update(p.copy(reasoning = level))
        store.save(settings)
        if (engineReady) {
            viewModelScope.launch {
                runCatching { withContext(Dispatchers.IO) { engine.setThoughtLevel(level) } }
                    .onFailure { addSystem("切换思考档位失败：${it.message}") }
            }
        }
    }

    fun setMode(mode: String) {
        val p = settings.active
        settings = settings.update(p.copy(mode = mode))
        store.save(settings)
        if (engineReady) {
            viewModelScope.launch {
                runCatching { withContext(Dispatchers.IO) { engine.setMode(mode) } }
                    .onFailure { addSystem("切换运行模式失败：${it.message}") }
            }
        }
    }

    fun cycleMode() {
        val modes = listOf("yolo", "build", "edit", "plan")
        val idx = modes.indexOf(settings.active.mode)
        setMode(modes[(idx + 1) % modes.size])
    }

    // ---------- provider testing ----------

    fun clearProviderTest() {
        testResult = ""
        testModels = emptyList()
    }

    fun testProvider(profile: ProviderProfile) {
        if (testingProvider) return
        testingProvider = true
        testResult = "正在连接 ${profile.baseUrl} …"
        testModels = emptyList()
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) { runCatching { probeProvider(profile) }.getOrElse {
                ProviderTestOutcome("测试异常：${it.message ?: it.javaClass.simpleName}", emptyList())
            } }
            testResult = outcome.message
            testModels = outcome.models
            testingProvider = false
        }
    }

    fun scanLocalAi() {
        if (scanningLocal) return
        scanningLocal = true
        localEndpoints = emptyList()
        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) {
                val ports = listOf(11434, 1234, 8080, 8000, 5000, 11435)
                ports.mapNotNull { port ->
                    val base = "http://127.0.0.1:$port/v1"
                    runCatching {
                        val conn = URL("$base/models").openConnection() as HttpURLConnection
                        conn.connectTimeout = 1200
                        conn.readTimeout = 2200
                        conn.requestMethod = "GET"
                        conn.setRequestProperty("Accept", "application/json")
                        val code = conn.responseCode
                        if (code in 200..299) {
                            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                            val models = parseModelIds(body)
                            if (models.isNotEmpty()) LocalEndpoint(base, models) else null
                        } else null
                    }.getOrNull()
                }
            }
            localEndpoints = found
            testResult = if (found.isEmpty()) "没有在常见本地端口发现 OpenAI 兼容服务（11434 / 1234 / 8080 / 8000 / 5000 / 11435）。" else "发现 ${found.size} 个本机 AI 服务，点下面的地址填入。"
            scanningLocal = false
        }
    }

    private fun probeProvider(profile: ProviderProfile): ProviderTestOutcome {
        val base = profile.baseUrl.trim().trimEnd('/')
        if (base.isEmpty()) return ProviderTestOutcome("接口地址为空", emptyList())
        val anthropic = profile.apiType == "anthropic-messages"
        val modelsUrl = if (anthropic) {
            if (base.endsWith("/v1")) "$base/models" else "$base/v1/models"
        } else "$base/models"
        var connection: HttpURLConnection? = null
        var modelsError = ""
        try {
            val conn = URL(modelsUrl).openConnection() as HttpURLConnection
            connection = conn
            conn.requestMethod = "GET"
            conn.connectTimeout = 12_000
            conn.readTimeout = 18_000
            conn.setRequestProperty("Accept", "application/json")
            if (anthropic) {
                conn.setRequestProperty("x-api-key", profile.apiKey)
                conn.setRequestProperty("anthropic-version", "2023-06-01")
            } else {
                conn.setRequestProperty("Authorization", "Bearer ${profile.apiKey}")
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code in 200..299) {
                val models = parseModelIds(body)
                val list = if (models.isEmpty()) "接口可达，但响应里没有模型列表。可以直接保存后试聊。" else
                    "可用模型（${models.size}）：" + models.take(30).joinToString("，") + if (models.size > 30) " …" else ""
                val warning = if (profile.apiType == "anthropic-messages") "\n注意：该接口使用 Anthropic Messages 协议。" else ""
                return ProviderTestOutcome("HTTP 200 · $modelsUrl\n$list$warning", models.take(80))
            }
            modelsError = "HTTP $code · $modelsUrl\n${extractErrorMessage(body).ifBlank { "没有模型列表接口" }}"
        } catch (e: Exception) {
            modelsError = "模型列表不可用：${e.message ?: e.javaClass.simpleName}"
        } finally {
            connection?.disconnect()
        }
        // Some providers (e.g. DeepSeek's Anthropic-compatible endpoint) have no /models;
        // verify with a tiny real request instead.
        val chat = probeMinimalRequest(profile, base)
        if (chat == null) return ProviderTestOutcome("连接失败：\n$modelsError", emptyList())
        return ProviderTestOutcome(chat, emptyList())
    }

    private fun extractErrorMessage(body: String): String = runCatching {
        val j = JSONObject(body)
        val e = j.optJSONObject("error")
        e?.optString("message")?.ifBlank { null } ?: j.optString("message").ifBlank { null }
    }.getOrNull() ?: body.take(300)

    private fun probeMinimalRequest(profile: ProviderProfile, base: String): String? {
        val anthropic = profile.apiType == "anthropic-messages"
        val url: String
        val body = JSONObject()
        val headers = linkedMapOf<String, String>()
        when {
            anthropic -> {
                url = if (base.endsWith("/v1")) "$base/messages" else "$base/v1/messages"
                headers["x-api-key"] = profile.apiKey
                headers["anthropic-version"] = "2023-06-01"
                body.put("model", profile.model)
                body.put("max_tokens", 1)
                body.put("messages", org.json.JSONArray().put(JSONObject().put("role", "user").put("content", "ping")))
            }
            profile.apiType == "openai-responses" -> {
                url = "$base/responses"
                headers["Authorization"] = "Bearer ${profile.apiKey}"
                body.put("model", profile.model)
                body.put("input", "ping")
                body.put("max_output_tokens", 8)
            }
            else -> {
                url = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
                headers["Authorization"] = "Bearer ${profile.apiKey}"
                body.put("model", profile.model)
                body.put("messages", org.json.JSONArray().put(JSONObject().put("role", "user").put("content", "ping")))
                body.put("max_tokens", 1)
                body.put("stream", false)
            }
        }
        var connection: HttpURLConnection? = null
        return try {
            val conn = URL(url).openConnection() as HttpURLConnection
            connection = conn
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.connectTimeout = 12_000
            conn.readTimeout = 30_000
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Accept", "application/json")
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseBody = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code in 200..299) {
                "HTTP $code · 对话接口可用（$url）\n模型列表接口不可用，已改用最小请求验证。"
            } else {
                "HTTP $code · $url\n${extractErrorMessage(responseBody).ifBlank { "请求被拒绝" }}"
            }
        } catch (e: Exception) {
            "连接失败：${e.message ?: e.javaClass.simpleName}（$url）"
        } finally {
            connection?.disconnect()
        }
    }

    private fun parseModelIds(body: String): List<String> {
        val out = LinkedHashSet<String>()
        runCatching {
            val root = JSONObject(body)
            listOf("data", "models").forEach { key ->
                val arr = root.optJSONArray(key)
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val id = arr.optJSONObject(i)?.optString("id")?.ifBlank { null }
                            ?: arr.optJSONObject(i)?.optString("name")?.ifBlank { null }
                            ?: arr.optString(i).ifBlank { null }
                        if (id != null) out.add(id)
                    }
                }
            }
        }
        return out.toList()
    }

    // ---------- chat ----------

    fun send(text: String) {
        val content = text.trim()
        val files = pendingAttachments
        if ((content.isEmpty() && files.isEmpty()) || !engineReady || running || attachingFiles) return
        PhoneControlSession.beginUserTurn()
        clearSteerState()
        val conv = ensureActiveConversation()
        val titleSource = content.ifBlank { files.firstOrNull()?.name ?: "新对话" }
        if (conv.title.isBlank()) conv.title = titleFromMessage(titleSource)
        messages.add(UiMessage(nextMsgId++, "user", text = content, files = files))
        val fallbackContent = if (content.isBlank() && files.isNotEmpty()) "请看附件。" else content
        val engineContent = if (pendingContextRestore) {
            pendingContextRestore = false
            buildRestoreContent(fallbackContent)
        } else fallbackContent
        pendingAttachments = emptyList()
        attachmentNotice = ""
        val aid = nextMsgId++
        currentAssistantId = aid
        currentAssistantEngineId = null
        messages.add(UiMessage(aid, "assistant", status = "正在思考…"))
        updateRunning(true)
        saveActiveConversation()
        viewModelScope.launch {
            try {
                val response = withContext(Dispatchers.IO) { engine.sendMessage(engineContent, files) }
                if (response.has("error")) {
                    val msg = response.optJSONObject("error")?.optString("message") ?: "引擎拒绝了请求"
                    failTurn(msg)
                } else {
                    val accepted = response.optJSONObject("result")?.optBoolean("accepted") ?: false
                    if (!accepted) failTurn("引擎未接受这条消息")
                }
            } catch (e: Exception) {
                failTurn("发送失败：${e.message}")
            }
        }
    }

    /** Copy picked documents into private chat storage and attach them to the draft message. */
    fun addChatAttachments(uris: List<android.net.Uri>) {
        if (uris.isEmpty() || running) return
        attachmentNotice = ""
        viewModelScope.launch {
            attachingFiles = true
            val added = ArrayList<ChatFile>()
            val errors = ArrayList<String>()
            val app = getApplication<Application>()
            val dir = File(app.filesDir, "chat-files").apply { mkdirs() }
            withContext(Dispatchers.IO) {
                for (uri in uris) {
                    if (pendingAttachments.size + added.size >= 9) {
                        errors.add("每条消息最多 9 个附件")
                        break
                    }
                    val heldBytes = pendingAttachments.sumOf { it.size } + added.sumOf { it.size }
                    if (heldBytes >= 400L * 1024 * 1024) {
                        errors.add("单条消息附件总大小上限 400 MB")
                        break
                    }
                    runCatching { copyAttachmentToChatFiles(app, uri, dir) }
                        .onSuccess { file -> if (file != null) added.add(file) }
                        .onFailure { e -> errors.add("${uri.lastPathSegment ?: "文件"}：${e.message ?: "读取失败"}") }
                }
            }
            if (added.isNotEmpty()) pendingAttachments = pendingAttachments + added
            attachmentNotice = errors.joinToString("；")
            attachingFiles = false
        }
    }

    fun removePendingAttachment(id: String) {
        val file = pendingAttachments.firstOrNull { it.id == id } ?: return
        pendingAttachments = pendingAttachments.filterNot { it.id == id }
        // Only delete our private copy; the original picked file is never touched.
        runCatching { File(file.path).delete() }
    }

    private fun copyAttachmentToChatFiles(context: Context, uri: android.net.Uri, dir: File): ChatFile? {
        val resolver = context.contentResolver
        var displayName = "file"
        var declaredSize = -1L
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (ni >= 0) displayName = c.getString(ni).orEmpty().ifBlank { "file" }
                    val si = c.getColumnIndex(OpenableColumns.SIZE)
                    if (si >= 0 && !c.isNull(si)) declaredSize = c.getLong(si)
                }
            }
        }
        val maxBytes = 200L * 1024 * 1024
        if (declaredSize > maxBytes) throw IOException("文件超过 200 MB")
        val safe = sanitizeFileName(displayName)
        val target = File(dir, "${UUID.randomUUID()}-$safe")
        try {
            val input = resolver.openInputStream(uri) ?: throw IOException("无法读取所选文件")
            input.use { src -> target.outputStream().use { dst -> src.copyTo(dst) } }
        } catch (e: Exception) {
            target.delete()
            throw e
        }
        if (target.length() > maxBytes) {
            target.delete()
            throw IOException("文件超过 200 MB")
        }
        val name = displayName.ifBlank { safe }
        val mime = resolver.getType(uri) ?: guessChatMime(name)
        if (mime.startsWith("image/") && target.length() > 20L * 1024 * 1024) {
            target.delete()
            throw IOException("图片超过 20 MB")
        }
        return ChatFile(
            name = name,
            path = target.absolutePath,
            mime = mime,
            size = target.length(),
        )
    }

    /**
     * Send a message while the current turn is still running. The engine
     * injects it as a guide input at the next model step without stopping the turn.
     */
    fun interject(text: String) {
        val content = text.trim()
        if (content.isEmpty() || !engineReady || !running) return
        val userMsgId = nextMsgId++
        messages.add(UiMessage(userMsgId, "user", text = content, status = "正在插话…"))
        if (!steerSplitPending) {
            steerSplitPending = true
            steerBaseEngineId = currentAssistantEngineId
        }
        saveActiveConversation()
        viewModelScope.launch {
            try {
                val response = withContext(Dispatchers.IO) { engine.sendSteer(content) }
                val result = response.optJSONObject("result")
                if (response.has("error") || result == null) {
                    val msg = response.optJSONObject("error")?.optString("message")
                        ?.ifBlank { null } ?: "引擎拒绝了插话"
                    markSteerFailed(userMsgId, msg)
                } else {
                    updateMessage(userMsgId) { it.copy(status = "已插话") }
                    saveActiveConversation()
                }
            } catch (e: Exception) {
                markSteerFailed(userMsgId, e.message ?: "插话请求失败")
            }
        }
    }

    private fun markSteerFailed(userMsgId: Long, reason: String) {
        updateMessage(userMsgId) { it.copy(status = "插话失败：$reason", isError = true) }
        // Only clear the split flag while this interjection is still the pending one.
        if (steerSplitPending) {
            steerSplitPending = false
            steerBaseEngineId = null
        }
        saveActiveConversation()
    }

    private fun clearSteerState() {
        steerSplitPending = false
        steerBaseEngineId = null
        currentAssistantEngineId = null
    }

    private fun splitAssistantForSteer() {
        val oldId = currentAssistantId
        if (oldId != null) {
            val idx = messages.indexOfFirst { it.id == oldId && it.role == "assistant" }
            if (idx >= 0) {
                val old = messages[idx]
                if (old.text.isBlank() && old.reasoning.isBlank()) {
                    messages.removeAt(idx)
                } else {
                    messages[idx] = old.copy(status = null)
                }
            }
        }
        val newId = nextMsgId++
        currentAssistantId = newId
        currentAssistantEngineId = null
        steerSplitPending = false
        steerBaseEngineId = null
        messages.add(UiMessage(newId, "assistant", status = "正在思考…"))
    }

    private fun updateMessage(id: Long, transform: (UiMessage) -> UiMessage) {
        val idx = messages.indexOfFirst { it.id == id }
        if (idx >= 0) messages[idx] = transform(messages[idx])
    }

    private fun updateRunning(value: Boolean) {
        if (running == value) return
        running = value
        EngineKeepAliveService.setTurnRunning(getApplication(), value)
        PhoneControlSession.onTurnRunningChanged(value)
    }

    fun stopTurn() {
        if (!running) return
        clearSteerState()
        updateRunning(false)
        PhoneAdbShell.cancelCurrentCommand()
        updateAssistant { it.copy(status = "已停止") }
        saveActiveConversation()
        viewModelScope.launch { withContext(Dispatchers.IO) { engine.stopTurn() } }
    }

    fun newChat() {
        saveActiveConversation()
        activeConversation?.engineSessionId = engine.sessionId
        activeConversation = null
        activeConversationId = null
        pendingContextRestore = false
        clearSteerState()
        messages.clear()
        currentAssistantId = null
        updateRunning(false)
        refreshHistory()
        engineStatus = "正在新建会话…"
        engineReady = false
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { engine.createSession(settings) }
                engineReady = true
                engineStatus = "就绪 · ${settings.active.name} · ${settings.model}"
            } catch (e: Exception) {
                addSystem("新建会话失败：${e.message}")
                startEngine()
            }
        }
    }

    fun openConversation(id: String) {
        if (running) return
        val conv = conversations.firstOrNull { it.id == id } ?: return
        if (conv.archived) {
            conv.archived = false
            refreshHistory()
            persistConversations()
        }
        if (conv.id == activeConversationId) {
            resetToChat()
            return
        }
        saveActiveConversation()
        activeConversation?.engineSessionId = engine.sessionId
        activeConversation = conv
        activeConversationId = conv.id
        pendingContextRestore = false
        messages.clear()
        conv.messages.forEach { m ->
            messages.add(UiMessage(nextMsgId++, m.role, m.text, m.reasoning, null, m.isError, m.files))
        }
        currentAssistantId = null
        updateRunning(false)
        backStack.clear()
        page = AppPage.CHAT
        refreshHistory()
        if (!engineReady) {
            if (conv.messages.isNotEmpty()) pendingContextRestore = true
            return
        }
        val oldSession = conv.engineSessionId
        engineStatus = "正在恢复会话…"
        engineReady = false
        viewModelScope.launch {
            try {
                if (oldSession != null) {
                    withContext(Dispatchers.IO) { engine.resumeSession(oldSession) }
                    pendingContextRestore = false
                } else {
                    withContext(Dispatchers.IO) { engine.createSession(settings) }
                    conv.engineSessionId = engine.sessionId
                    pendingContextRestore = true
                }
                engineReady = true
                engineStatus = "就绪 · ${settings.active.name} · ${settings.model}"
            } catch (e: Exception) {
                try {
                    withContext(Dispatchers.IO) { engine.createSession(settings) }
                    conv.engineSessionId = engine.sessionId
                    pendingContextRestore = true
                    engineReady = true
                    engineStatus = "就绪 · ${settings.active.name} · ${settings.model}"
                } catch (e2: Exception) {
                    addSystem("恢复历史会话失败：${e2.message}")
                    engineReady = false
                }
            }
        }
    }

    fun setPinned(id: String, pinned: Boolean) {
        val conv = conversations.firstOrNull { it.id == id } ?: return
        conv.pinned = pinned
        refreshHistory()
        persistConversations()
    }

    fun renameConversation(id: String, title: String) {
        val conv = conversations.firstOrNull { it.id == id } ?: return
        conv.title = title.trim().replace(Regex("\\s+"), " ").ifBlank { "新对话" }.take(60)
        refreshHistory()
        persistConversations()
    }

    fun setArchived(id: String, archived: Boolean) {
        val conv = conversations.firstOrNull { it.id == id } ?: return
        if (archived && id == activeConversationId && running) return
        conv.archived = archived
        if (archived && id == activeConversationId) {
            newChat()
        } else {
            refreshHistory()
            persistConversations()
        }
    }

    fun deleteConversation(id: String) {
        if (running) return
        val conv = conversations.firstOrNull { it.id == id } ?: return
        val wasActive = activeConversationId == id
        if (wasActive) {
            activeConversation = null
            activeConversationId = null
            pendingContextRestore = false
            messages.clear()
            currentAssistantId = null
        }
        conversations.remove(conv)
        refreshHistory()
        persistConversations()
        if (wasActive) {
            if (engineReady) {
                engineReady = false
                engineStatus = "正在新建会话…"
                viewModelScope.launch {
                    runCatching { withContext(Dispatchers.IO) { engine.createSession(settings) } }
                        .onSuccess {
                            engineReady = true
                            engineStatus = "就绪 · ${settings.active.name} · ${settings.model}"
                        }
                        .onFailure {
                            addSystem("新建会话失败：${it.message}")
                            startEngine()
                        }
                }
            } else if (!starting) {
                startEngine()
            }
        }
    }

    // ---------- terminal & files ----------

    fun runTerminal(command: String) {
        val cmd = command.trim()
        if (cmd.isEmpty() || terminalRunning) return
        terminalOutput += (if (terminalOutput.isEmpty()) "" else "\n") + "$ " + cmd + "\n"
        terminalRunning = true
        viewModelScope.launch {
            val out = withContext(Dispatchers.IO) {
                runCatching { engine.runShell(cmd) }.getOrElse { "错误：${it.message}" }
            }
            terminalOutput += out + (if (out.endsWith("\n") || out.isEmpty()) "" else "\n")
            if (terminalOutput.length > 300_000) terminalOutput = terminalOutput.takeLast(300_000)
            terminalRunning = false
        }
    }

    fun clearTerminal() { terminalOutput = "" }

    fun loadFiles(path: String = currentDir) {
        val base = workspaceDir
        val dir = File(base, path).canonicalFile
        if (!dir.path.startsWith(base.canonicalPath)) return
        currentDir = path
        files = (dir.listFiles() ?: emptyArray())
            .sortedWith(compareBy<File>({ !it.isDirectory }, { it.name.lowercase() }))
            .map { FileItem(it.name, it.isDirectory, if (path.isEmpty()) it.name else "$path/${it.name}") }
    }

    fun enterDir(name: String) {
        val path = if (currentDir.isEmpty()) name else "$currentDir/$name"
        loadFiles(path)
    }

    fun parentDir() {
        if (currentDir.isEmpty()) return
        val p = currentDir.substringBeforeLast('/', "")
        loadFiles(p)
    }

    private fun safeFile(path: String): File? {
        val f = File(workspaceDir, path).canonicalFile
        val root = workspaceDir.canonicalFile
        return if (f.path.startsWith(root.path + File.separator)) f else null
    }

    fun readWorkspaceFile(path: String): Result<String> = runCatching {
        val f = safeFile(path) ?: error("路径超出工作区")
        if (!f.isFile) error("文件不存在")
        if (f.length() > 1_000_000) error("文件超过 1MB，请用终端查看")
        f.readText(Charsets.UTF_8)
    }

    fun writeWorkspaceFile(path: String, content: String): Result<Unit> = runCatching {
        val f = safeFile(path) ?: error("路径超出工作区")
        f.parentFile?.mkdirs()
        f.writeText(content, Charsets.UTF_8)
        loadFiles(currentDir)
    }

    fun createWorkspaceFile(path: String): Result<String> = runCatching {
        val p = path.trim().trimStart('/')
        if (p.isEmpty()) error("文件名不能为空")
        val f = safeFile(if (currentDir.isEmpty()) p else "$currentDir/$p") ?: error("路径超出工作区")
        if (f.exists()) error("已存在同名文件")
        f.parentFile?.mkdirs()
        f.writeText("", Charsets.UTF_8)
        loadFiles(currentDir)
        f.relativeTo(workspaceDir).path
    }

    fun deleteWorkspaceFile(path: String): Result<Unit> = runCatching {
        val f = safeFile(path) ?: error("路径超出工作区")
        if (f.isDirectory) {
            if (f.listFiles()?.isNotEmpty() == true) error("目录非空")
            if (!f.delete()) error("删除失败")
        } else {
            if (!f.delete()) error("删除失败")
        }
        loadFiles(currentDir)
    }

    // ---------- plugins ----------

    fun loadPlugins(forceRefresh: Boolean = false) {
        if (pluginsLoading) return
        pluginsLoading = true
        viewModelScope.launch {
            val app = getApplication<Application>()
            val prefs = app.getSharedPreferences("zcode_plugin_catalog", Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val last = prefs.getLong("refreshed_at", 0L)
            val firstRun = last == 0L
            val stale = now - last > 6L * 60L * 60L * 1000L
            val fetched = withContext(Dispatchers.IO) {
                var refreshFailed = false
                if (forceRefresh || firstRun || stale) {
                    // Manual refresh refreshes every configured market (including the
                    // bundled Claude Code community source). Automatic refresh only
                    // pulls the ZCode official marketplace, which also contains the
                    // community segment.
                    val refreshAll = forceRefresh || firstRun
                    val args = if (refreshAll) listOf("plugins", "marketplace", "update")
                    else listOf("plugins", "marketplace", "update", "zcode-plugins-official")
                    val update = runCatching { engine.runCli(args, 60_000) }.getOrNull()
                    if (update?.code == 0) prefs.edit().putLong("refreshed_at", now).apply()
                    else refreshFailed = true
                }
                var types = fetchOfficialPublisherTypes()
                if (types.isEmpty()) {
                    val cached = prefs.getString("publisher_types", "").orEmpty()
                    if (cached.isNotBlank()) types = parsePublisherTypes(cached)
                }
                if (types.isNotEmpty()) {
                    officialPublisherTypes = types
                    prefs.edit().putString("publisher_types", JSONObject(types).toString()).apply()
                }
                val list = runCatching { engine.runCli(listOf("plugins", "list", "--json", "--available"), 120_000) }.getOrNull()
                Triple(list, refreshFailed, types.isNotEmpty())
            }
            val result = fetched.first
            val refreshFailed = fetched.second
            if (result == null) {
                pluginNotice = "插件目录读取失败"
            } else {
                val jsonText = extractJsonObject(result.stdout)
                if (jsonText == null) {
                    pluginNotice = ("读取插件目录失败（退出码 ${result.code}）\n" + result.text).takeLast(1500)
                } else {
                    runCatching {
                        val root = JSONObject(jsonText)
                        installedPlugins = parsePlugins(root.optJSONArray("installed"), defaultInstalled = true)
                        marketplacePlugins = parsePlugins(root.optJSONArray("available"), defaultInstalled = false)
                        pluginsLoaded = true
                        val diags = root.optJSONArray("diagnostics")
                        if (pluginNotice.isBlank() && diags != null && diags.length() > 0) {
                            val msgs = (0 until minOf(diags.length(), 3)).mapNotNull { diags.optJSONObject(it)?.optString("message")?.ifBlank { null }?.let { localizePluginText(it) } }
                            if (msgs.isNotEmpty()) pluginNotice = "插件诊断：" + msgs.joinToString("；")
                        }
                        if (pluginNotice.isBlank() && refreshFailed) {
                            pluginNotice = "社区目录刷新失败，当前显示的是缓存列表；可点右上角重新刷新。"
                        }
                    }.onFailure { pluginNotice = "解析插件目录失败：${it.message}"; }
                }
            }
            pluginsLoading = false
        }
    }

    private fun parsePublisherTypes(raw: String): Map<String, String> {
        return runCatching {
            val o = JSONObject(raw)
            val out = LinkedHashMap<String, String>()
            val keys = o.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                out[key] = o.optString(key).ifBlank { "official" }
            }
            out
        }.getOrDefault(emptyMap())
    }

    /** Fetch ZCode's publisherType map so official and community plugins can be shown separately. */
    private fun fetchOfficialPublisherTypes(): Map<String, String> {
        var conn: HttpURLConnection? = null
        return try {
            conn = URL("https://cdn-zcode.z.ai/zcode/official-plugin/marketplace.json").openConnection() as HttpURLConnection
            conn.connectTimeout = 8_000
            conn.readTimeout = 15_000
            conn.setRequestProperty("Accept", "application/json")
            if (conn.responseCode !in 200..299) return emptyMap()
            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val arr = JSONObject(text).optJSONArray("plugins") ?: return emptyMap()
            val out = LinkedHashMap<String, String>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("name")
                if (name.isNotBlank()) {
                    out[name] = o.optString("publisherType", "official").ifBlank { "official" }
                }
            }
            out
        } catch (_: Exception) {
            emptyMap()
        } finally {
            conn?.disconnect()
        }
    }

    private fun extractJsonObject(text: String): String? {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        return if (start >= 0 && end > start) text.substring(start, end + 1) else null
    }

    private fun parsePlugins(arr: org.json.JSONArray?, defaultInstalled: Boolean): List<PluginInfo> {
        if (arr == null) return emptyList()
        val out = ArrayList<PluginInfo>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").ifBlank { o.optString("name") }
            if (id.isBlank()) continue
            val mcp = o.optJSONArray("declaredMcpServerNames")?.length()
                ?: o.optJSONArray("mcpServerNames")?.length() ?: 0
            val rawName = o.optString("name").ifBlank { id.substringBefore('@') }
            out.add(PluginInfo(
                id = id,
                name = localizedPluginName(rawName),
                version = o.optString("version"),
                description = localizedPluginDescription(rawName, o.optString("description")),
                enabled = o.optBoolean("enabled", false),
                installed = o.optBoolean("installed", defaultInstalled),
                marketplace = o.optString("marketplace"),
                source = o.optString("source"),
                skills = o.optInt("skillCount", 0),
                mcp = mcp,
                publisherType = when (val market = o.optString("marketplace")) {
                    "zcode-plugins-official" -> officialPublisherTypes[rawName] ?: "official"
                    "", "local" -> "official"
                    else -> "personal"
                },
            ))
        }
        return out
    }

    fun pluginAction(action: String, plugin: PluginInfo) {
        pluginNotice = "正在执行：${actionLabel(action)} ${plugin.id} …"
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { engine.runCli(listOf("plugins", action, plugin.id), 180_000) }
                    .getOrElse { CliResult(-1, "", it.message ?: "执行失败") }
            }
            pluginNotice = if (result.code == 0) {
                "已${actionLabel(action)}：${plugin.name}。如界面没有变化，请重启引擎。"
            } else {
                ("${actionLabel(action)}失败（退出码 ${result.code}）" +
                    localizePluginText(result.text.trim()).takeIf { it.isNotBlank() }?.let { "\n$it" }.orEmpty()).takeLast(1500)
            }
            pluginsLoading = false
            loadPlugins()
        }
    }

    fun actionLabel(action: String): String = when (action) {
        "install" -> "安装"
        "uninstall" -> "卸载"
        "enable" -> "启用"
        "disable" -> "禁用"
        "update" -> "更新"
        else -> action
    }

    /** Start a new chat with a plugin-authoring prompt ready to edit. */
    fun startPluginCreatorChat() {
        if (running) {
            pluginNotice = "AI 正在回复中，先停止当前对话再开始写插件。"
            return
        }
        if (!engineReady) {
            pluginNotice = "引擎还没就绪，请稍后再试。"
            return
        }
        newChat()
        composerDraft = "我想写一个 ZCode 插件。请先问我想让这个插件做什么；然后使用 plugin-creator 技能，在我的工作区 plugins/ 下创建插件源码和 marketplace.json（真实实现并自检验证，不要只给示例）。完成后告诉我插件名称、版本和用途，并直接告诉我在 Z Agent 插件页点“导入工作区市场”再安装，不要让我找 Desktop 的添加市场入口。"
        pluginNotice = "已新建插件对话，输入框里已准备好提示词；可以按你的想法修改后发送。"
        resetToChat()
    }

    /** Add the workspace's dev plugin marketplace, or refresh it if already registered. */
    fun addWorkspacePluginMarket() {
        if (pluginDevBusy) return
        pluginDevBusy = true
        pluginNotice = "正在查找工作区插件市场…"
        viewModelScope.launch {
            try {
                val marketFile = findWorkspaceMarket()
                if (marketFile == null) {
                    pluginNotice = "没有找到工作区插件市场。先点“让 AI 写插件”，它会在工作区 plugins/ 下生成 marketplace.json。"
                    return@launch
                }
                val root = if (marketFile.parentFile?.name == ".claude-plugin") marketFile.parentFile!!.parentFile!!
                else marketFile.parentFile!!
                val rootPath = root.canonicalPath
                val existingName = withContext(Dispatchers.IO) { findRegisteredMarket(root) }
                if (existingName != null) {
                    pluginNotice = "本地市场“${existingName}”已存在，正在刷新…"
                    val result = withContext(Dispatchers.IO) {
                        runCatching { engine.runCli(listOf("plugins", "marketplace", "update", existingName), 120_000) }.getOrNull()
                    }
                    pluginNotice = if (result?.code == 0) {
                        "已刷新本地插件市场“${existingName}”。如果插件已安装，可在“已安装”里点更新。"
                    } else {
                        "刷新本地市场失败" + (result?.let { "（退出码 ${it.code}）\n${localizePluginText(it.text.trim()).takeLast(700)}" } ?: "")
                    }
                    loadPlugins()
                    return@launch
                }
                pluginNotice = "正在添加本地插件市场：$rootPath"
                val result = withContext(Dispatchers.IO) {
                    runCatching { engine.runCli(listOf("plugins", "marketplace", "add", rootPath, "--json"), 120_000) }.getOrNull()
                }
                if (result == null) {
                    pluginNotice = "导入失败：无法运行插件命令。"
                    return@launch
                }
                if (result.code == 0) {
                    val marketName = runCatching {
                        JSONObject(extractJsonObject(result.stdout) ?: "{}").optString("name")
                    }.getOrDefault("")
                    pluginNotice = "已添加本地插件市场" + (if (marketName.isNotBlank()) "“$marketName”" else "") +
                        "。现在可在“市场可安装”里安装刚写的插件。"
                    loadPlugins()
                } else {
                    pluginNotice = ("导入失败（退出码 ${result.code}）\n" + localizePluginText(result.text.trim())).takeLast(1500)
                }
            } finally {
                pluginDevBusy = false
            }
        }
    }

    private fun findWorkspaceMarket(): File? {
        val candidates = listOf(
            File(workspaceDir, "plugins/marketplace.json"),
            File(workspaceDir, "plugins/.claude-plugin/marketplace.json"),
            File(workspaceDir, "marketplace.json"),
            File(workspaceDir, ".claude-plugin/marketplace.json"),
        )
        return candidates.firstOrNull { it.isFile }
    }

    /** Return the registered market name whose source is this local directory. */
    private fun findRegisteredMarket(root: File): String? {
        val result = runCatching { engine.runCli(listOf("plugins", "marketplace", "list", "--json"), 30_000) }.getOrNull() ?: return null
        if (result.code != 0) return null
        val text = result.stdout
        val start = text.indexOf('[')
        val end = text.lastIndexOf(']')
        if (start < 0 || end <= start) return null
        return runCatching {
            val arr = JSONArray(text.substring(start, end + 1))
            val canonical = root.canonicalPath
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val path = o.optJSONObject("source")?.optString("path").orEmpty()
                if (path.isNotBlank() && File(path).canonicalPath == canonical) {
                    return@runCatching o.optString("name").ifBlank { o.optString("id") }.ifBlank { path }
                }
            }
            null
        }.getOrNull()
    }

    // ---------- phone control ----------

    fun refreshPhoneState() {
        accessibilityEnabled = ZcodeAccessibilityService.isEnabled
        phoneBridgeRunning = PhoneBridge.isRunning()
        allFilesAccess = runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)
    }

    fun launchableApps(): List<Pair<String, String>> =
        runCatching { ZcodeAccessibilityService.instance?.launchableApps() ?: emptyList() }.getOrDefault(emptyList())

    fun isAllFilesAccessGranted(): Boolean = allFilesAccess

    fun testPhoneControl() {
        if (phoneBusy) return
        phoneBusy = true
        phoneDump = ""
        refreshPhoneState()
        viewModelScope.launch {
            val out = withContext(Dispatchers.IO) {
                runCatching { PhoneTools.execute("screen", JSONObject()).optString("text") }
                    .getOrElse { "手机操控测试失败：${it.message}" }
            }
            phoneDump = out
            phoneBusy = false
            refreshPhoneState()
        }
    }

    fun refreshDiagnostics(): String = engine.readLogTail(6000)

    // ---------- software update (GitHub Releases) ----------

    private fun currentVersionName(): String = BuildConfig.VERSION_NAME

    private fun isNewerVersion(latest: String, current: String): Boolean {
        val a = latest.split('.', '-', '_').mapNotNull { it.toIntOrNull() }
        val b = current.split('.', '-', '_').mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrNull(i) ?: 0
            val y = b.getOrNull(i) ?: 0
            if (x != y) return x > y
        }
        return false
    }

    private fun fetchLatestRelease(): ReleaseInfo {
        val conn = URL("https://api.github.com/repos/tkyo4706-lgtm/Z-Agent/releases/latest")
            .openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 20_000
        conn.setRequestProperty("User-Agent", "ZAgent-Android/${currentVersionName()}")
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("GitHub 返回 HTTP $code")
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val o = JSONObject(body)
            val version = o.optString("tag_name").trim().removePrefix("v").removePrefix("V")
            if (version.isBlank()) throw IOException("发布里没有版本号")
            var asset = ""
            val assets = o.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.optJSONObject(i) ?: continue
                    if (a.optString("name").endsWith(".apk", ignoreCase = true)) {
                        asset = a.optString("browser_download_url")
                        break
                    }
                }
            }
            return ReleaseInfo(
                version = version,
                notes = o.optString("body").trim(),
                releaseUrl = o.optString("html_url"),
                assetUrl = asset,
            )
        } finally {
            conn.disconnect()
        }
    }

    /** Fallback when the unauthenticated GitHub API is rate-limited: read the public Releases Atom feed. */
    private fun fetchLatestReleaseFromFeed(): ReleaseInfo {
        val conn = URL("https://github.com/tkyo4706-lgtm/Z-Agent/releases.atom")
            .openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 20_000
        conn.setRequestProperty("User-Agent", "ZAgent-Android/${currentVersionName()}")
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("发布页返回 HTTP $code")
            val xml = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val entry = Regex("<entry>(.*?)</entry>", setOf(RegexOption.DOT_MATCHES_ALL)).find(xml)
                ?.groupValues?.get(1) ?: throw IOException("还没有发布版本")
            val href = Regex("href=\"(https://github\\.com/[^\"]+/releases/tag/[^\"]+)\"")
                .find(entry)?.groupValues?.get(1)
                ?: Regex("href=\"([^\"]+/releases/tag/[^\"]+)\"").find(entry)?.groupValues?.get(1)
                ?: throw IOException("没有找到发布标签")
            val fullHref = if (href.startsWith("http")) href else "https://github.com$href"
            val version = fullHref.substringAfter("/releases/tag/", "").substringBefore("?").removePrefix("v").removePrefix("V")
            if (version.isBlank()) throw IOException("发布里没有版本号")
            val contentRaw = Regex("<content[^>]*>(.*?)</content>", setOf(RegexOption.DOT_MATCHES_ALL))
                .find(entry)?.groupValues?.get(1).orEmpty()
            val notes = runCatching {
                android.text.Html.fromHtml(contentRaw, android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim()
            }.getOrDefault("")
            val asset = fetchReleaseAssetFromPage(fullHref)
            return ReleaseInfo(version, notes, fullHref, asset)
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchReleaseAssetFromPage(releaseUrl: String): String {
        val expanded = releaseUrl.substringBefore("?").replace("/releases/tag/", "/releases/expanded_assets/")
        val conn = URL(expanded).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 20_000
        conn.setRequestProperty("User-Agent", "ZAgent-Android/${currentVersionName()}")
        try {
            if (conn.responseCode !in 200..299) return ""
            val html = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val href = Regex("href=\"([^\"]+\\.apk[^\"]*)\"").find(html)?.groupValues?.get(1) ?: return ""
            return if (href.startsWith("http")) href else "https://github.com$href"
        } finally {
            conn.disconnect()
        }
    }

    fun autoCheckForUpdates() {
        if (updateChecking || updateDownloading) return
        val now = System.currentTimeMillis()
        val last = updatePrefs.getLong("last_check", 0L)
        if (now - last < 30 * 60 * 1000L) return
        updatePrefs.edit().putLong("last_check", now).apply()
        performUpdateCheck(auto = true)
    }

    fun checkForUpdates() {
        performUpdateCheck(auto = false)
    }

    private fun performUpdateCheck(auto: Boolean) {
        if (updateChecking || updateDownloading) return
        updateChecking = true
        updateError = ""
        updateStatus = "正在检查更新…"
        updateAvailable = false
        updateDownloaded = false
        updateProgress = 0
        updateFile = null
        latestVersion = ""
        latestNotes = ""
        latestReleaseUrl = ""
        updateAssetUrl = ""
        viewModelScope.launch {
            try {
                val info = withContext(Dispatchers.IO) {
                    runCatching { fetchLatestRelease() }.getOrElse { fetchLatestReleaseFromFeed() }
                }
                latestVersion = info.version
                latestNotes = info.notes
                latestReleaseUrl = info.releaseUrl
                updateAssetUrl = info.assetUrl
                if (isNewerVersion(info.version, currentVersionName())) {
                    updateAvailable = true
                    updateStatus = "发现新版本 ${info.version}"
                    val dismissed = updatePrefs.getString("dismissed_version", "") ?: ""
                    if (!auto || info.version != dismissed) showUpdatePrompt = true
                } else {
                    updateAvailable = false
                    updateStatus = "已是最新版本 ${currentVersionName()}"
                }
            } catch (e: Exception) {
                updateError = e.message ?: "检查更新失败"
                updateStatus = "检查更新失败"
            } finally {
                updateChecking = false
            }
        }
    }

    fun dismissUpdatePrompt() {
        showUpdatePrompt = false
        if (latestVersion.isNotBlank()) {
            updatePrefs.edit().putString("dismissed_version", latestVersion).apply()
        }
    }

    fun downloadUpdate() {
        if (updateDownloading) return
        val url = updateAssetUrl
        if (url.isBlank()) {
            updateError = "这个版本没有找到 APK 附件"
            updateStatus = "无法下载"
            return
        }
        val application = getApplication<Application>()
        val dir = application.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: application.filesDir
        if (!dir.exists()) dir.mkdirs()
        val target = File(dir, "zcode-update-${latestVersion.ifBlank { "latest" }}.apk")
        updateDownloading = true
        updateDownloaded = false
        updateProgress = 0
        updateError = ""
        updateStatus = "正在下载 ${latestVersion}…"
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    val conn = URL(url).openConnection() as HttpURLConnection
                    conn.instanceFollowRedirects = true
                    conn.connectTimeout = 20_000
                    conn.readTimeout = 60_000
                    conn.setRequestProperty("User-Agent", "ZAgent-Android/${currentVersionName()}")
                    conn.setRequestProperty("Accept", "application/octet-stream")
                    try {
                        val code = conn.responseCode
                        if (code !in 200..299) throw IOException("下载失败：HTTP $code")
                        val total = conn.contentLengthLong
                        val tmp = File(target.parentFile, target.name + ".part")
                        conn.inputStream.use { input ->
                            FileOutputStream(tmp).use { out ->
                                val buffer = ByteArray(64 * 1024)
                                var done = 0L
                                var lastPercent = -1
                                while (true) {
                                    val n = input.read(buffer)
                                    if (n < 0) break
                                    out.write(buffer, 0, n)
                                    done += n
                                    if (total > 0) {
                                        val percent = ((done * 100) / total).toInt().coerceIn(0, 100)
                                        if (percent != lastPercent) {
                                            lastPercent = percent
                                            mainHandler.post { updateProgress = percent }
                                        }
                                    }
                                }
                            }
                        }
                        if (!tmp.exists() || tmp.length() <= 0L) throw IOException("下载文件为空")
                        target.delete()
                        if (!tmp.renameTo(target)) throw IOException("保存安装包失败")
                        target
                    } finally {
                        conn.disconnect()
                    }
                }
                updateFile = file
                updateProgress = 100
                updateDownloaded = true
                updateStatus = "下载完成，可以安装"
            } catch (e: Exception) {
                updateError = e.message ?: "下载失败"
                updateStatus = "下载失败"
            } finally {
                updateDownloading = false
            }
        }
    }

    fun installDownloadedUpdate() {
        val file = updateFile
        if (file == null || !file.exists()) {
            updateDownloaded = false
            updateError = "安装包不存在，请重新下载"
            return
        }
        val context = getApplication<Application>()
        if (!context.packageManager.canRequestPackageInstalls()) {
            updateStatus = "请允许 Z Agent 安装未知应用，然后回来点安装更新"
            runCatching {
                context.startActivity(
                    Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            return
        }
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            updateError = it.message ?: "无法打开安装器"
        }
    }

    // ---------- read aloud ----------

    /** Toggle text-to-speech for one assistant message. */
    fun speakMessage(id: Long, text: String) {
        val clean = cleanForSpeech(text)
        if (clean.isBlank()) return
        if (speakingMessageId == id) {
            stopSpeaking()
            return
        }
        val engine = tts
        if (engine == null) {
            pendingSpeech = id to clean
            initTts()
            return
        }
        if (ttsReady) speakNow(engine, id, clean) else pendingSpeech = id to clean
    }

    fun stopSpeaking() {
        pendingSpeech = null
        ttsUtterance = null
        speakingMessageId = null
        runCatching { tts?.stop() }
    }

    private fun initTts() {
        if (tts != null) return
        val engine = TextToSpeech(getApplication()) { status ->
            uiHandler.post {
                ttsReady = status == TextToSpeech.SUCCESS
                if (ttsReady) {
                    val lang = runCatching { tts?.setLanguage(Locale.SIMPLIFIED_CHINESE) }.getOrNull()
                    if (lang == TextToSpeech.LANG_MISSING_DATA || lang == TextToSpeech.LANG_NOT_SUPPORTED) {
                        runCatching { tts?.setLanguage(Locale.getDefault()) }
                    }
                    runCatching { tts?.setSpeechRate(1.0f) }
                    pendingSpeech?.let { (id, text) ->
                        pendingSpeech = null
                        speakNow(tts!!, id, text)
                    }
                } else {
                    pendingSpeech = null
                    speakingMessageId = null
                }
            }
        }
        tts = engine
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) { clearForUtterance(utteranceId) }
            override fun onError(utteranceId: String?) { clearForUtterance(utteranceId) }
            override fun onStop(utteranceId: String?, interrupted: Boolean) { clearForUtterance(utteranceId) }
        })
    }

    private fun speakNow(engine: TextToSpeech, id: Long, text: String) {
        if (!ttsReady) return
        val utterance = "zagent-msg-$id-${System.nanoTime()}"
        ttsUtterance = utterance
        speakingMessageId = id
        val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utterance)
        if (result != TextToSpeech.SUCCESS) {
            ttsUtterance = null
            speakingMessageId = null
        }
    }

    private fun clearForUtterance(utteranceId: String?) {
        if (utteranceId != null && utteranceId == ttsUtterance) {
            uiHandler.post {
                if (ttsUtterance == utteranceId) {
                    ttsUtterance = null
                    speakingMessageId = null
                }
            }
        }
    }

    private fun cleanForSpeech(raw: String): String {
        return raw
            .replace(Regex("```[\\s\\S]*?```"), "代码块。")
            .replace(Regex("`([^`]*)`"), "$1")
            .replace(Regex("!\\[[^]]*]\\([^)]*\\)"), "图片")
            .replace(Regex("\\[([^]]+)]\\([^)]*\\)"), "$1")
            .replace(Regex("[#>*_~|]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    override fun onCleared() {
        runCatching { tts?.stop() }
        runCatching { tts?.shutdown() }
        tts = null
        syncActiveConversation()
        runCatching { conversationStore.save(snapshotConversations()) }
        EngineKeepAliveService.setTurnRunning(getApplication(), false)
        engine.stop()
        super.onCleared()
    }
}
