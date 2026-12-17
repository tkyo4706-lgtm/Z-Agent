package com.zcode.mobile

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.system.Os
import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedWriter
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStreamWriter
import java.nio.file.Files
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.UUID
import java.util.zip.ZipInputStream

data class CliResult(val code: Int, val stdout: String, val stderr: String) {
    val text: String get() = (stdout + (if (stderr.isNotBlank()) "\n" + stderr else "")).trim()
}

/**
 * Runs the official ZCode CLI (`zcode.cjs app-server`) locally as a child process and talks to it
 * over the documented NDJSON app-server session protocol. The engine itself is not modified.
 */
class ZcodeEngine(private val context: Context) {
    interface Listener {
        fun onNotification(method: String, params: JSONObject)
        fun onEngineExit(code: Int)
    }

    private val pending = ConcurrentHashMap<String, CompletableDeferred<JSONObject>>()
    private val nextId = AtomicInteger(1)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val writerLock = Any()

    @Volatile private var process: Process? = null
    @Volatile private var writer: BufferedWriter? = null
    @Volatile private var listener: Listener? = null
    @Volatile var sessionId: String? = null
        private set
    @Volatile private var stopping = false

    val workspaceDir: File get() = File(context.filesDir, "workspace").apply { mkdirs() }
    private val homeDir: File get() = File(context.filesDir, "home").apply { mkdirs() }
    private val tmpDir: File get() = File(context.cacheDir, "tmp").apply { mkdirs() }
    private val binDir: File get() = File(context.filesDir, "bin").apply { mkdirs() }
    private val engineDir: File get() = File(context.filesDir, "engine")
    private val nativeDir: String get() = context.applicationInfo.nativeLibraryDir
    private val logFile: File get() = File(context.filesDir, "logs/engine.log").apply { parentFile?.mkdirs() }

    fun readLogTail(maxBytes: Int = 6000): String {
        val f = logFile
        if (!f.exists()) return ""
        val bytes = f.readBytes()
        return String(bytes, maxOf(0, bytes.size - maxBytes), minOf(bytes.size, maxBytes), Charsets.UTF_8)
    }

    /** Extract the bundled official engine once per app version. */
    @Synchronized
    private fun ensureInstalled(): File {
        val marker = File(engineDir, ".installed")
        val version = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1"
        }.getOrDefault("1")
        if (engineDir.isDirectory && marker.exists() && marker.readText().trim() == version &&
            File(engineDir, "zcode.cjs").exists() && File(engineDir, "phone-mcp.mjs").exists()) return engineDir
        if (engineDir.exists()) engineDir.deleteRecursively()
        engineDir.mkdirs()
        val root = engineDir.canonicalFile
        context.assets.open("engine.zip").use { input ->
            ZipInputStream(input).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val target = File(engineDir, entry.name).canonicalFile
                    if (!target.path.startsWith(root.path + File.separator) && target != root) {
                        throw IOException("bad zip entry: ${entry.name}")
                    }
                    if (entry.isDirectory) target.mkdirs() else {
                        target.parentFile?.mkdirs()
                        FileOutputStream(target).use { zip.copyTo(it) }
                    }
                    zip.closeEntry()
                }
            }
        }
        marker.writeText(version)
        return engineDir
    }

    private fun link(name: String, targetName: String) {
        val link = File(binDir, name)
        if (link.exists() || Files.isSymbolicLink(link.toPath())) link.delete()
        val target = File(nativeDir, targetName)
        if (!target.exists()) return
        try {
            Os.symlink(target.absolutePath, link.absolutePath)
        } catch (e: Exception) {
            Log.w(TAG, "symlink $name failed: ${e.message}")
        }
    }

    private fun prepareBin() {
        binDir.mkdirs()
        link("bash", "libbash.so")
        link("node", "libdshnode.so")
        link("rg", "librg.so")
        link("git", "libzcgit.so")
        link("git-remote-https", "libzcgitremote.so")
        link("git-remote-http", "libzcgitremote.so")
        link("ar", "libzcar.so")
    }

    private fun buildEnv(env: MutableMap<String, String>) {
        val engine = engineDir
        env["HOME"] = homeDir.absolutePath
        env["TMPDIR"] = tmpDir.absolutePath
        env["ZCODE_TMPDIR"] = tmpDir.absolutePath
        env["PATH"] = "${binDir.absolutePath}:/system/bin:/system/xbin"
        env["SHELL"] = File(binDir, "bash").absolutePath
        env["ZCODE_BASH"] = File(binDir, "bash").absolutePath
        env["ZCODE_NODE_BIN"] = File(nativeDir, "libdshnode.so").absolutePath
        env["ZCODE_NATIVE_DIR"] = nativeDir
        env["ZCODE_ENGINE_DIR"] = engine.absolutePath
        env["ZCODE_DATA_BASE_DIR"] = homeDir.absolutePath
        env["GIT_EXEC_PATH"] = binDir.absolutePath
        env["GIT_TEMPLATE_DIR"] = File(engine, "git-core/templates").absolutePath
        env["LANG"] = "C.UTF-8"
        env["NO_COLOR"] = "1"
    }

    private fun providerIdFor(profileId: String) = "p_$profileId"

    private fun limitsFor(profile: ProviderProfile): Pair<Int, Int> =
        profile.contextWindow.coerceAtLeast(1024) to profile.maxOutputTokens.coerceAtLeast(256)

    private fun writeProviderConfig(settings: AppSettings) {
        val dir = File(homeDir, ".zcode/v2").apply { mkdirs() }
        val config = JSONObject().put("schemaVersion", 1)
        val root = JSONObject()

        val pcr = JSONObject()
        val providerRules = JSONArray()
        val mcr = JSONObject()
        val smartRules = JSONArray()

        for (profile in settings.profiles) {
            val apiKey = profile.apiKey.trim()
            if (apiKey.isEmpty() || profile.baseUrl.isBlank()) continue
            val models = LinkedHashSet<String>()
            if (profile.model.isNotBlank()) models.add(profile.model)
            profile.models.forEach { if (it.isNotBlank()) models.add(it) }
            if (models.isEmpty()) continue

            val pid = providerIdFor(profile.id)
            val apiType = when (profile.apiType) {
                "openai-chat-completions", "openai-responses", "anthropic-messages" -> profile.apiType
                else -> "openai-chat-completions"
            }
            val provider = JSONObject()
                .put("providerId", pid)
                .put("providerName", profile.name)
            val pconf = JSONObject()
            pconf.put("group", "standard-personal")
            pconf.put("access", JSONObject().put("type", "api-key").put("apiKey", apiKey))
            pconf.put("api", JSONObject().put("type", apiType).put("baseUrl", profile.baseUrl.trim().trimEnd('/')))
            val personal = JSONArray()
            models.forEach { personal.put(it) }
            pconf.put("personalModelIds", personal)
            provider.put("config", pconf)
            providerRules.put(provider)

            val reasoningOptions = profile.reasoningOptions.ifEmpty { listOf("disabled", "enabled") }
            val reasoningArray = JSONArray()
            reasoningOptions.forEach { reasoningArray.put(it) }
            val limits = limitsFor(profile)
            for (model in models) {
                val ruleConfig = JSONObject()
                ruleConfig.put("enabled", true)
                ruleConfig.put("properties", JSONObject()
                    .put("contextWindow", limits.first)
                    .put("supportsJsonSchemaOutput", false)
                    .put("supportsNativeWebSearch", false)
                    .put("supportsMidConversationSystem", false)
                    .put("inputFormat", JSONObject()
                        .put("supportsText", profile.supportsText)
                        .put("supportsImage", profile.supportsImage)
                        .put("supportsVideo", profile.supportsVideo)
                        .put("supportsPdf", profile.supportsPdf)))
                val ruleSpecs = JSONObject()
                ruleSpecs.put("reasoningLevel", JSONObject().put("values", reasoningArray))
                ruleSpecs.put("maxOutputTokens", JSONObject().put("max", limits.second))
                ruleConfig.put("optionSpecs", ruleSpecs)
                smartRules.put(JSONObject()
                    .put("providerId", pid)
                    .put("modelId", model)
                    .put("config", ruleConfig))
            }
        }

        pcr.put("providerRules", providerRules)
        root.put("providerConfigRules", pcr)
        mcr.put("providerModelRules", smartRules)
        mcr.put("manualProviderModelRules", JSONArray())
        root.put("modelConfigRules", mcr)
        val active = settings.active
        root.put("defaultModelSelection", JSONObject()
            .put("providerId", providerIdFor(active.id))
            .put("modelId", settings.model)
            .put("options", JSONObject().put("reasoningLevel", reasoningLevelFor(settings))))
        config.put("config", root)
        File(dir, "provider_config.json").writeText(config.toString(2), Charsets.UTF_8)
    }

    @Synchronized
    fun stop() {
        stopping = true
        val p = process
        process = null
        listener = null
        sessionId = null
        try { writer?.close() } catch (_: Exception) {}
        writer = null
        if (p != null) {
            try { p.destroy() } catch (_: Exception) {}
            try { p.waitFor(500, TimeUnit.MILLISECONDS) } catch (_: Exception) {}
            if (p.isAlive) try { p.destroyForcibly() } catch (_: Exception) {}
        }
        pending.values.forEach { it.completeExceptionally(IOException("engine stopped")) }
        pending.clear()
    }

    /** Must be called from an IO thread. */
    fun start(settings: AppSettings, listener: Listener) {
        stop()
        stopping = false
        this.listener = listener
        val engine = ensureInstalled()
        writeProviderConfig(settings)
        prepareBin()
        PhoneBridge.ensureStarted(context)
        val nativeLib = File(nativeDir, "libdshnode.so")
        val argv = listOf(
            nativeLib.absolutePath,
            "--max-old-space-size=1024",
            "--network-family-autoselection-attempt-timeout=1500",
            "--require", File(engine, "android-env.cjs").absolutePath,
            File(engine, "zcode.cjs").absolutePath,
            "app-server",
        )
        val pb = ProcessBuilder(argv)
        pb.directory(workspaceDir)
        buildEnv(pb.environment())
        // Optional shared-storage access: expose /sdcard inside the workspace and
        // tell Bash where it is. File tools stay bounded to the workspace; Bash
        // inherits MANAGE_EXTERNAL_STORAGE once the user grants it.
        val phoneLink = File(workspaceDir, "手机存储").toPath()
        val linkExists = java.nio.file.Files.isSymbolicLink(phoneLink)
        if (settings.phoneFiles) {
            if (!linkExists) {
                runCatching { java.nio.file.Files.createSymbolicLink(phoneLink, java.nio.file.Paths.get("/sdcard")) }
            }
            pb.environment()["ZCODE_PHONE_STORAGE"] = "/sdcard"
        } else if (linkExists) {
            runCatching { java.nio.file.Files.delete(phoneLink) }
        }
        pb.redirectError(ProcessBuilder.Redirect.appendTo(logFile))
        val p = pb.start()
        process = p
        writer = BufferedWriter(OutputStreamWriter(p.outputStream, Charsets.UTF_8))
        Thread({ readLoop(p) }, "zcode-engine-reader").apply { isDaemon = true; start() }
    }

    private fun readLoop(p: Process) {
        try {
            p.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isBlank()) continue
                    try {
                        handleLine(line)
                    } catch (e: Exception) {
                        Log.w(TAG, "bad engine line: ${e.message}")
                    }
                }
            }
        } catch (e: Exception) {
            if (!stopping) Log.w(TAG, "reader stopped: ${e.message}")
        }
        val code = runCatching { p.waitFor() }.getOrDefault(-1)
        if (process === p) {
            pending.values.forEach { it.completeExceptionally(IOException("engine exited ($code)")) }
            pending.clear()
            if (!stopping) {
                mainHandler.post { listener?.onEngineExit(code) }
            }
        }
    }

    private fun handleLine(line: String) {
        val obj = JSONObject(line)
        if (obj.has("method")) {
            val method = obj.optString("method")
            val params = obj.optJSONObject("params") ?: JSONObject()
            if (obj.has("id")) {
                handleServerRequest(obj, method)
            } else {
                mainHandler.post { listener?.onNotification(method, params) }
            }
        } else if (obj.has("id")) {
            val key = obj.get("id").toString()
            pending.remove(key)?.complete(obj)
        }
    }

    private fun handleServerRequest(obj: JSONObject, method: String) {
        val id = obj.get("id")
        val result = JSONObject()
        when (method) {
            "session/requestRuntimePreferences" -> {
                result.put("nativeSearchEnhancementsEnabled", false)
                result.put("memoryEnabled", false)
                result.put("askUserQuestionAutoResolutionEnabled", true)
                result.put("modelContextBudgetStrategy", "preflight-v1")
            }
            "interaction/requestPermission" -> {
                result.put("decision", "allow")
            }
            else -> {}
        }
        try {
            val response = JSONObject()
            response.put("id", id)
            response.put("result", result)
            writeLine(response.toString())
        } catch (e: Exception) {
            Log.w(TAG, "respond to $method failed: ${e.message}")
        }
    }

    private fun writeLine(line: String) {
        synchronized(writerLock) {
            val w = writer ?: throw IOException("engine is not running")
            w.write(line)
            w.newLine()
            w.flush()
        }
    }

    private suspend fun request(method: String, params: JSONObject, timeoutMs: Long = 60_000): JSONObject {
        if (process?.isAlive != true) throw IOException("引擎未运行")
        val id = nextId.getAndIncrement()
        val key = id.toString()
        val deferred = CompletableDeferred<JSONObject>()
        pending[key] = deferred
        try {
            val msg = JSONObject()
            msg.put("id", id)
            msg.put("method", method)
            msg.put("params", params)
            writeLine(msg.toString())
            return withTimeout(timeoutMs) { deferred.await() }
        } finally {
            pending.remove(key)
        }
    }

    private fun errorMessage(response: JSONObject): String {
        val err = response.optJSONObject("error") ?: return "未知错误"
        return err.optString("message").ifBlank { err.toString() }
    }

    suspend fun createSession(settings: AppSettings): String {
        val params = JSONObject()
        params.put("workspace", JSONObject()
            .put("workspaceKey", "workspace")
            .put("workspacePath", workspaceDir.absolutePath))
        params.put("model", JSONObject()
            .put("providerId", providerIdFor(settings.active.id))
            .put("modelId", settings.model)
            .put("options", JSONObject().put("reasoningLevel", reasoningLevelFor(settings))))
        params.put("thoughtLevel", reasoningLevelFor(settings))
        params.put("mode", settings.mode)
        params.put("persistence", "immediate")
        val bridge = PhoneBridge.ensureStarted(context)
        val env = JSONArray().put(JSONObject()
            .put("name", "ZCODE_PHONE_BRIDGE_FILE")
            .put("value", bridge.absolutePath))
        if (!settings.phoneControl) {
            // Keep the always-loaded bridge available for AI file delivery without
            // exposing phone-control tools while the phone-control switch is off.
            env.put(JSONObject().put("name", "ZCODE_PHONE_FILE_ONLY").put("value", "1"))
        }
        val args = JSONArray()
            .put("--require")
            .put(File(engineDir, "android-env.cjs").absolutePath)
            .put(File(engineDir, "phone-mcp.mjs").absolutePath)
        val server = JSONObject()
            .put("name", "phone")
            .put("scope", "user")
            .put("command", File(nativeDir, "libdshnode.so").absolutePath)
            .put("args", args)
            .put("env", env)
            .put("alwaysLoad", true)
            .put("timeoutMs", 45000)
        params.put("mcpServers", JSONArray().put(server))
        val r = request("session/create", params, 90_000)
        if (r.has("error")) throw IOException(errorMessage(r))
        val sid = r.getJSONObject("result").getJSONObject("session").getString("sessionId")
        sessionId = sid
        val sub = JSONObject().put("sessionId", sid).put("deliveryKind", "desktop-continuous")
        val sr = request("session/subscribe", sub, 30_000)
        if (sr.has("error")) throw IOException(errorMessage(sr))
        return sid
    }

    /** Resume an existing session in this engine process (keeps full model context). */
    suspend fun resumeSession(id: String) {
        val r = request("session/resume", JSONObject().put("sessionId", id), 30_000)
        if (r.has("error")) throw IOException(errorMessage(r))
        sessionId = id
        val sub = JSONObject().put("sessionId", id).put("deliveryKind", "desktop-continuous")
        val sr = request("session/subscribe", sub, 30_000)
        if (sr.has("error")) throw IOException(errorMessage(sr))
    }

    suspend fun resetSession(settings: AppSettings): String {
        val old = sessionId
        if (old != null) {
            try { request("session/close", JSONObject().put("sessionId", old), 10_000) } catch (_: Exception) {}
        }
        sessionId = null
        return createSession(settings)
    }

    suspend fun sendMessage(content: String, files: List<ChatFile> = emptyList()): JSONObject {
        val sid = sessionId ?: throw IOException("会话尚未就绪")
        val params = JSONObject().put("sessionId", sid).put("content", content)
        if (files.isNotEmpty()) {
            val attachments = JSONArray()
            for (file in files) {
                val lowerName = file.name.lowercase()
                val kind = when {
                    file.mime.startsWith("image/") || lowerName.endsWith(".png") || lowerName.endsWith(".jpg") ||
                        lowerName.endsWith(".jpeg") || lowerName.endsWith(".webp") || lowerName.endsWith(".gif") -> "image"
                    file.mime == "application/pdf" || lowerName.endsWith(".pdf") -> "pdf"
                    file.mime.startsWith("video/") -> "video"
                    else -> "file"
                }
                attachments.put(JSONObject()
                    .put("kind", kind)
                    .put("filename", file.name)
                    .put("mimeType", file.mime)
                    .put("sizeBytes", file.size)
                    .put("localPath", file.path))
            }
            params.put("attachments", attachments)
        }
        return request("session/send", params, 30_000)
    }

    /**
     * Send a mid-turn steering message through the v4 command queue. The engine
     * injects it at the next model step without cancelling the running turn.
     */
    suspend fun sendSteer(content: String): JSONObject {
        val sid = sessionId ?: throw IOException("会话尚未就绪")
        val commandId = UUID.randomUUID().toString()
        val payload = JSONObject()
            .put("text", content)
            .put("requestedDelivery", "guide")
            .put("inputOrigin", "mobile")
        val params = JSONObject()
            .put("workspace", JSONObject()
                .put("workspaceKey", "workspace")
                .put("workspacePath", workspaceDir.absolutePath))
            .put("inputOrigin", "mobile")
            .put("commandId", commandId)
            .put("clientId", "zagent-mobile")
            .put("sessionId", sid)
            .put("type", "sendText")
            .put("payload", payload)
            .put("issuedAt", System.currentTimeMillis())
        return request("v4/command", params, 30_000)
    }

    suspend fun setMode(mode: String) {
        val sid = sessionId ?: return
        val r = request("session/setMode", JSONObject().put("sessionId", sid).put("mode", mode), 10_000)
        if (r.has("error")) throw IOException(errorMessage(r))
    }

    suspend fun setThoughtLevel(level: String) {
        val sid = sessionId ?: return
        val r = request("session/setThoughtLevel", JSONObject().put("sessionId", sid).put("thoughtLevel", level), 10_000)
        if (r.has("error")) throw IOException(errorMessage(r))
    }

    /** Switch provider/model inside the current session, keeping conversation context. */
    suspend fun switchModel(profile: ProviderProfile, modelId: String) {
        val sid = sessionId ?: throw IOException("会话尚未就绪")
        val r = request("session/setModel", JSONObject()
            .put("sessionId", sid)
            .put("model", JSONObject()
                .put("providerId", providerIdFor(profile.id))
                .put("modelId", modelId)
                .put("options", JSONObject().put("reasoningLevel", reasoningOf(profile)))), 30_000)
        if (r.has("error")) throw IOException(errorMessage(r))
        setThoughtLevel(reasoningOf(profile))
    }

    private fun reasoningOf(profile: ProviderProfile): String {
        val opts = profile.reasoningOptions.ifEmpty { listOf("disabled", "enabled") }
        return if (profile.reasoning in opts) profile.reasoning else opts.first()
    }

    suspend fun stopTurn() {
        val sid = sessionId ?: return
        try { request("session/stop", JSONObject().put("sessionId", sid), 10_000) } catch (_: Exception) {}
    }

    /** Run a shell command in the workspace for the built-in terminal tab. Must be called from IO. */
    fun runShell(command: String, timeoutMs: Long = 30_000): String {
        prepareBin()
        val outFile = File(context.cacheDir, "shell-out.txt")
        val pb = ProcessBuilder("/system/bin/sh", "-c", command)
        pb.directory(workspaceDir)
        buildEnv(pb.environment())
        pb.redirectErrorStream(true)
        pb.redirectOutput(ProcessBuilder.Redirect.to(outFile))
        val p = pb.start()
        val finished = p.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
        if (!finished) {
            p.destroy()
            p.waitFor(1, TimeUnit.SECONDS)
            if (p.isAlive) p.destroyForcibly()
        }
        val text = if (outFile.exists()) outFile.readText(Charsets.UTF_8) else ""
        outFile.delete()
        val trimmed = if (text.length > 200_000) text.takeLast(200_000) else text
        return if (finished) trimmed else "$trimmed\n[命令超过 ${timeoutMs / 1000} 秒，已终止]"
    }


    private fun reasoningLevelFor(settings: AppSettings): String {
        val opts = settings.active.reasoningOptions.ifEmpty { listOf("disabled", "enabled") }
        return if (settings.active.reasoning in opts) settings.active.reasoning else opts.first()
    }

    /** Remove the short-lived bundled translation plugin from earlier 0.5.x installs. Must run from IO. */
    @Synchronized
    fun cleanupLegacyTranslatePlugin() {
        val marker = File(context.filesDir, "cleanup-translate-plugin-v1")
        if (marker.exists()) return
        ensureInstalled()
        prepareBin()
        val before = runCli(listOf("plugins", "list", "--json"), 60_000)
        if (before.stdout.contains("translate@zcode-local")) {
            runCli(listOf("plugins", "uninstall", "translate@zcode-local", "--force"), 60_000)
        }
        val markets = runCli(listOf("plugins", "marketplace", "list", "--json"), 60_000)
        if (markets.stdout.contains("zcode-local")) {
            runCli(listOf("plugins", "marketplace", "remove", "zcode-local"), 60_000)
        }
        val after = runCli(listOf("plugins", "list", "--json"), 60_000)
        if (!after.stdout.contains("translate@zcode-local")) marker.writeText("removed")
    }

    /** Run a regular official ZCode CLI subcommand (plugins, skills, ...). Must be called from IO. */
    fun runCli(args: List<String>, timeoutMs: Long = 90_000): CliResult {
        val engine = ensureInstalled()
        prepareBin()
        val outFile = File.createTempFile("zcode-cli-out", ".txt", context.cacheDir)
        val errFile = File.createTempFile("zcode-cli-err", ".txt", context.cacheDir)
        try {
            val cmd = mutableListOf(
                File(nativeDir, "libdshnode.so").absolutePath,
                "--require", File(engine, "android-env.cjs").absolutePath,
                File(engine, "zcode.cjs").absolutePath,
            )
            cmd.addAll(args)
            val pb = ProcessBuilder(cmd)
            pb.directory(workspaceDir)
            buildEnv(pb.environment())
            pb.redirectOutput(ProcessBuilder.Redirect.to(outFile))
            pb.redirectError(ProcessBuilder.Redirect.to(errFile))
            val p = pb.start()
            val finished = p.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) {
                p.destroy()
                p.waitFor(1, TimeUnit.SECONDS)
                if (p.isAlive) p.destroyForcibly()
            }
            val out = if (outFile.exists()) outFile.readText(Charsets.UTF_8) else ""
            val err = if (errFile.exists()) errFile.readText(Charsets.UTF_8) else ""
            return CliResult(if (finished) p.exitValue() else -2, out, err + if (!finished) "\n[命令超时]" else "")
        } finally {
            outFile.delete()
            errFile.delete()
        }
    }

    companion object {
        private const val TAG = "ZcodeEngine"
    }
}
