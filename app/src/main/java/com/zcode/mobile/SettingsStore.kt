package com.zcode.mobile

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ProviderProfile(
    val id: String,
    val name: String,
    val apiType: String,
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    val reasoning: String,
    val reasoningOptions: List<String>,
    val models: List<String>,
    val mode: String,
    val supportsText: Boolean = true,
    val supportsImage: Boolean = false,
    val supportsVideo: Boolean = false,
    val supportsPdf: Boolean = false,
    val contextWindow: Int = 200000,
    val maxOutputTokens: Int = 128000,
)

data class AppSettings(
    val activeId: String,
    val profiles: List<ProviderProfile>,
    val phoneControl: Boolean = true,
    val showReasoning: Boolean = true,
    val fontScale: Float = 1f,
    val themeMode: String = "dark",
    val accent: String = "blue",
    val uiVersion: Int = 3,
    val keepAlive: Boolean = true,
    val phoneFiles: Boolean = false,
    val confirmMode: String = "ask",
    val denyPackages: List<String> = PhonePolicy.DEFAULT_DENY,
    val confirmPackages: List<String> = PhonePolicy.DEFAULT_CONFIRM,
    val alwaysAllowEnabled: Boolean = false,
    val alwaysAllowPackages: List<String> = emptyList(),
    val unlockSystemPages: Boolean = false,
    val unlockSecretFields: Boolean = false,
    val unlockOwnApp: Boolean = false,
) {
    val active: ProviderProfile
        get() = profiles.firstOrNull { it.id == activeId } ?: profiles.first()
    val apiType: String get() = active.apiType
    val baseUrl: String get() = active.baseUrl
    val apiKey: String get() = active.apiKey
    val model: String get() = active.model
    val reasoning: String get() = active.reasoning
    val mode: String get() = active.mode

    fun update(profile: ProviderProfile): AppSettings =
        copy(profiles = profiles.map { if (it.id == profile.id) profile else it })
}

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("zcode_mobile_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val raw = prefs.getString("settings_v2", null)
        if (!raw.isNullOrBlank()) {
            runCatching {
                val obj = JSONObject(raw)
                val version = obj.optInt("uiVersion", 1)
                var parsed = parse(obj)
                if (version < 2) {
                    parsed = parsed.copy(themeMode = "light", accent = "blue", uiVersion = 2)
                }
                if (version < 3) {
                    // Liquid-glass release defaults to the dark theme once; the switch remains available.
                    parsed = parsed.copy(themeMode = "dark", uiVersion = 3)
                    save(parsed)
                }
                return parsed
            }
        }
        val base = defaults()
        val oldKey = prefs.getString("apiKey", "") ?: ""
        val oldBase = prefs.getString("baseUrl", "") ?: ""
        val oldModel = prefs.getString("model", "") ?: ""
        val oldReasoning = prefs.getString("reasoning", "enabled") ?: "enabled"
        val oldMode = prefs.getString("mode", "yolo") ?: "yolo"
        if (oldKey.isNotBlank() || oldBase.isNotBlank()) {
            val targetId = when {
                oldBase.contains("deepseek", true) -> "deepseek"
                oldBase.contains("bigmodel", true) -> "zhipu"
                oldBase.contains("z.ai", true) -> "zai"
                oldBase.contains("openai.com", true) -> "openai"
                oldBase.contains("anthropic.com", true) -> "anthropic"
                else -> "custom"
            }
            val profiles = base.map { p ->
                if (p.id == targetId) p.copy(
                    baseUrl = oldBase.ifBlank { p.baseUrl },
                    apiKey = oldKey,
                    model = oldModel.ifBlank { p.model },
                    reasoning = oldReasoning,
                    mode = oldMode,
                ) else p
            }
            val settings = AppSettings(activeId = targetId, profiles = profiles, phoneControl = true)
            save(settings)
            return settings
        }
        return AppSettings(activeId = "deepseek", profiles = base, phoneControl = true)
    }

    fun save(settings: AppSettings) {
        prefs.edit().putString("settings_v2", serialize(settings).toString()).apply()
    }

    private fun serialize(s: AppSettings): JSONObject {
        val o = JSONObject()
        o.put("activeId", s.activeId)
        o.put("phoneControl", s.phoneControl)
        o.put("showReasoning", s.showReasoning)
        o.put("fontScale", s.fontScale.toDouble())
        o.put("themeMode", s.themeMode)
        o.put("accent", s.accent)
        o.put("uiVersion", s.uiVersion)
        o.put("keepAlive", s.keepAlive)
        o.put("phoneFiles", s.phoneFiles)
        o.put("confirmMode", s.confirmMode)
        o.put("denyPackages", JSONArray(s.denyPackages))
        o.put("confirmPackages", JSONArray(s.confirmPackages))
        o.put("alwaysAllowEnabled", s.alwaysAllowEnabled)
        o.put("alwaysAllowPackages", JSONArray(s.alwaysAllowPackages))
        o.put("unlockSystemPages", s.unlockSystemPages)
        o.put("unlockSecretFields", s.unlockSecretFields)
        o.put("unlockOwnApp", s.unlockOwnApp)
        val arr = JSONArray()
        s.profiles.forEach { p ->
            arr.put(JSONObject()
                .put("id", p.id).put("name", p.name).put("apiType", p.apiType)
                .put("baseUrl", p.baseUrl).put("apiKey", p.apiKey).put("model", p.model)
                .put("reasoning", p.reasoning).put("mode", p.mode)
                .put("reasoningOptions", JSONArray(p.reasoningOptions))
                .put("models", JSONArray(p.models))
                .put("supportsText", p.supportsText)
                .put("supportsImage", p.supportsImage)
                .put("supportsVideo", p.supportsVideo)
                .put("supportsPdf", p.supportsPdf)
                .put("contextWindow", p.contextWindow)
                .put("maxOutputTokens", p.maxOutputTokens))
        }
        o.put("profiles", arr)
        return o
    }

    private fun parse(o: JSONObject): AppSettings {
        val defaults = defaults()
        val arr = o.optJSONArray("profiles") ?: JSONArray()
        val profiles = (0 until arr.length()).mapNotNull { i ->
            val p = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = p.optString("id")
            if (id.isBlank()) return@mapNotNull null
            val d = defaults.firstOrNull { it.id == id }
            val ro = p.optJSONArray("reasoningOptions")?.let { a -> (0 until a.length()).map { a.optString(it) } }
                ?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() } ?: d?.reasoningOptions ?: listOf("disabled", "enabled")
            val models = p.optJSONArray("models")?.let { a -> (0 until a.length()).map { a.optString(it) } }
                ?.filter { it.isNotBlank() } ?: d?.models ?: emptyList()
            ProviderProfile(
                id = id,
                name = p.optString("name").ifBlank { d?.name ?: id },
                apiType = p.optString("apiType").ifBlank { d?.apiType ?: "openai-chat-completions" },
                baseUrl = p.optString("baseUrl").ifBlank { d?.baseUrl ?: "" },
                apiKey = p.optString("apiKey"),
                model = p.optString("model").ifBlank { d?.model ?: "" },
                reasoning = p.optString("reasoning").let { if (it in ro) it else (d?.reasoning?.takeIf { r -> r in ro } ?: ro.first()) },
                reasoningOptions = ro,
                models = models,
                mode = p.optString("mode").ifBlank { "yolo" },
                supportsText = p.optBoolean("supportsText", d?.supportsText ?: true),
                supportsImage = p.optBoolean("supportsImage", d?.supportsImage ?: false),
                supportsVideo = p.optBoolean("supportsVideo", d?.supportsVideo ?: false),
                supportsPdf = p.optBoolean("supportsPdf", d?.supportsPdf ?: false),
                contextWindow = p.optInt("contextWindow", d?.contextWindow ?: 200000).coerceAtLeast(1024),
                maxOutputTokens = p.optInt("maxOutputTokens", d?.maxOutputTokens ?: 128000).coerceAtLeast(256),
            )
        }
        val merged = defaults.map { d -> profiles.firstOrNull { it.id == d.id } ?: d } +
            profiles.filter { p -> defaults.none { it.id == p.id } }
        val activeId = o.optString("activeId").takeIf { id -> merged.any { it.id == id } } ?: "deepseek"
        return AppSettings(
            activeId = activeId,
            profiles = merged,
            phoneControl = o.optBoolean("phoneControl", true),
            showReasoning = o.optBoolean("showReasoning", true),
            fontScale = o.optDouble("fontScale", 1.0).toFloat().coerceIn(0.85f, 1.35f),
            themeMode = o.optString("themeMode", "dark").let { if (it == "light") "light" else "dark" },
            accent = o.optString("accent", "blue"),
            uiVersion = o.optInt("uiVersion", 2),
            keepAlive = o.optBoolean("keepAlive", true),
            phoneFiles = o.optBoolean("phoneFiles", false),
            confirmMode = o.optString("confirmMode", "ask").let { if (it in setOf("ask", "task", "always")) it else "ask" },
            denyPackages = stringList(o.optJSONArray("denyPackages"), PhonePolicy.DEFAULT_DENY),
            confirmPackages = stringList(o.optJSONArray("confirmPackages"), PhonePolicy.DEFAULT_CONFIRM),
            alwaysAllowEnabled = o.optBoolean("alwaysAllowEnabled", false),
            alwaysAllowPackages = stringList(o.optJSONArray("alwaysAllowPackages"), emptyList()),
            unlockSystemPages = o.optBoolean("unlockSystemPages", false),
            unlockSecretFields = o.optBoolean("unlockSecretFields", false),
            unlockOwnApp = o.optBoolean("unlockOwnApp", false),
        )
    }

    private fun stringList(arr: JSONArray?, fallback: List<String>): List<String> {
        if (arr == null) return fallback
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val v = arr.optString(i).trim()
            if (v.isNotEmpty()) out.add(v)
        }
        return out
    }

    companion object {
        private fun profile(
            id: String, name: String, apiType: String, baseUrl: String, model: String,
            reasoningOptions: List<String>, reasoning: String, models: List<String>,
            supportsImage: Boolean = false, supportsVideo: Boolean = false, supportsPdf: Boolean = false,
            contextWindow: Int = 200000, maxOutputTokens: Int = 128000,
        ) = ProviderProfile(
            id, name, apiType, baseUrl, "", model, reasoning, reasoningOptions, models, "yolo",
            supportsText = true, supportsImage = supportsImage, supportsVideo = supportsVideo, supportsPdf = supportsPdf,
            contextWindow = contextWindow, maxOutputTokens = maxOutputTokens,
        )

        fun defaults(): List<ProviderProfile> = listOf(
            profile("deepseek", "DeepSeek", "anthropic-messages", "https://api.deepseek.com/anthropic",
                "deepseek-v4-pro", listOf("disabled", "low", "high", "max"), "high",
                listOf("deepseek-v4-pro", "deepseek-flash"),
                contextWindow = 200000, maxOutputTokens = 384000),
            profile("zhipu", "智谱 BigModel", "openai-chat-completions", "https://open.bigmodel.cn/api/paas/v4",
                "GLM-5.4", listOf("disabled", "enabled"), "enabled",
                listOf("GLM-5.4", "GLM-5.3", "GLM-5.3-Flash", "GLM-5V-Turbo", "GLM-5.1"),
                supportsImage = true),
            profile("zai", "Z.ai", "openai-chat-completions", "https://api.z.ai/api/paas/v4",
                "GLM-5.4", listOf("disabled", "enabled"), "enabled",
                listOf("GLM-5.4", "GLM-5.3", "GLM-5.3-Flash", "GLM-5V-Turbo"),
                supportsImage = true),
            profile("openai", "OpenAI", "openai-responses", "https://api.openai.com/v1",
                "gpt-5.4", listOf("low", "medium", "high", "xhigh"), "medium",
                listOf("gpt-5.4", "gpt-5.4-pro", "gpt-5.4-mini", "gpt-5.4-nano", "gpt-5.3-codex"),
                supportsImage = true, supportsPdf = true),
            profile("anthropic", "Anthropic", "anthropic-messages", "https://api.anthropic.com/v1",
                "claude-sonnet-5", listOf("low", "medium", "high", "xhigh", "max"), "high",
                listOf("claude-sonnet-5", "claude-opus-5", "claude-haiku-5", "claude-haiku-4-5-20251001"),
                supportsImage = true, supportsPdf = true, contextWindow = 200000, maxOutputTokens = 64000),
            profile("moonshot", "Kimi（月之暗面）", "anthropic-messages", "https://api.moonshot.cn/anthropic",
                "kimi-k2.7-code", listOf("disabled", "enabled"), "enabled",
                listOf("kimi-k2.7-code", "kimi-k2.6", "kimi-k3"),
                supportsImage = true, supportsVideo = true),
            profile("qwen", "通义千问", "openai-chat-completions", "https://dashscope.aliyuncs.com/compatible-mode/v1",
                "qwen3.8-max", listOf("disabled", "enabled"), "enabled",
                listOf("qwen3.8-max", "qwen3.8-flash", "qwen3.7-plus", "qwen3.7-flash"),
                supportsImage = true, supportsVideo = true),
            profile("local", "本地 / 手机 AI", "openai-chat-completions", "http://127.0.0.1:11434/v1",
                "qwen2.5-coder:7b", listOf("disabled", "enabled"), "disabled",
                listOf("qwen2.5-coder:7b", "llama3.2", "deepseek-r1:7b"),
                contextWindow = 32768, maxOutputTokens = 8192),
            profile("custom", "自定义接口", "openai-chat-completions", "",
                "", listOf("disabled", "enabled"), "disabled", emptyList()),
        )
    }
}
