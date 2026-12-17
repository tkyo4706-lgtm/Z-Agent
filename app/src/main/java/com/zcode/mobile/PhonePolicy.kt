package com.zcode.mobile

import android.content.Context
import android.content.pm.PackageManager
import org.json.JSONObject

data class PolicyEval(
    val targetPackage: String,
    val requireConfirm: Boolean,
    val reason: String,
    val allowTask: Boolean,
)

/**
 * DSH Go-style safety rules for AI phone control:
 *  - per-app rules (不碰 / 每一步都确认 / 照常)
 *  - confirm modes (每次都询问 / 本任务免确认 / 始终免确认)
 *  - hard rules for system pages, password fields and Z Agent's own UI
 *  - always-allow list (ordinary confirmations only)
 */
object PhonePolicy {
    val DEFAULT_DENY: List<String> = listOf(
        "com.eg.android.AlipayGphone",
        "com.unionpay",
        "com.icbc",
        "com.chinamworld.main",
        "com.android.bankabc",
        "com.chinamworld.bocmbci",
        "cmb.pb",
        "com.bankcomm.Bankcomm",
        "com.yitong.mbank.psbc",
        "com.jd.jrapp",
        "com.samsung.android.spay",
        "com.samsung.android.samsungpay",
    )
    // WeChat asks at every step by default (per DSH Go).
    val DEFAULT_CONFIRM: List<String> = listOf("com.tencent.mm")

    val WRITE_TOOLS = setOf("tap", "swipe", "input_text", "tap_text", "press_key", "open_app")
    val METADATA_TOOLS = setOf("list_apps", "current_app")

    val SYSTEM_PACKAGES = setOf(
        "com.android.settings",
        "com.samsung.android.settings",
        "com.android.systemui",
        "com.google.android.permissioncontroller",
        "com.android.permissioncontroller",
        "com.samsung.android.permissioncontroller",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.samsung.android.packageinstaller",
        "com.sec.android.app.samsungapps.una",
    )

    val KNOWN_LABELS: Map<String, String> = mapOf(
        "com.eg.android.AlipayGphone" to "支付宝",
        "com.unionpay" to "云闪付",
        "com.tencent.mm" to "微信",
        "com.tencent.mobileqq" to "QQ",
        "com.icbc" to "中国工商银行",
        "com.chinamworld.main" to "中国建设银行",
        "com.android.bankabc" to "中国农业银行",
        "com.chinamworld.bocmbci" to "中国银行",
        "cmb.pb" to "招商银行",
        "com.bankcomm.Bankcomm" to "交通银行",
        "com.yitong.mbank.psbc" to "中国邮政储蓄银行",
        "com.jd.jrapp" to "京东金融",
        "com.samsung.android.spay" to "Samsung Pay",
        "com.samsung.android.samsungpay" to "三星支付",
        "com.android.settings" to "系统设置",
        "com.samsung.android.settings" to "系统设置（三星）",
        "com.android.systemui" to "系统界面",
        "com.google.android.permissioncontroller" to "权限控制器",
        "com.android.permissioncontroller" to "权限控制器",
        "com.samsung.android.permissioncontroller" to "权限控制器",
        "com.android.packageinstaller" to "安装器",
        "com.google.android.packageinstaller" to "安装器",
        "com.samsung.android.packageinstaller" to "安装器",
        "com.taobao.taobao" to "淘宝",
        "com.jingdong.app.mall" to "京东",
        "com.xunmeng.pinduoduo" to "拼多多",
        "com.sankuai.meituan" to "美团",
        "com.autonavi.minimap" to "高德地图",
        "com.ss.android.ugc.aweme" to "抖音",
        "com.xingin.xhs" to "小红书",
        "com.MobileTicket" to "铁路12306",
        "com.zcode.mobile" to "Z Agent",
    )

    private val SENSITIVE_WORDS = listOf(
        "发送", "发送消息", "删除", "支付", "付款", "确认支付", "转账", "购买",
        "提交订单", "立即支付", "收款", "提现", "解绑", "注销", "修改密码", "退出登录",
        "确认付款", "完成支付", "免密支付", "红包", "转账给",
    )

    fun labelFor(context: Context?, pkg: String): String {
        if (pkg == "com.zcode.mobile") return "Z Agent"
        if (pkg == "com.android.settings") return "系统设置"
        KNOWN_LABELS[pkg]?.let { return it }
        if (context != null && pkg.isNotBlank()) {
            runCatching {
                val pm = context.packageManager
                return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
            }
        }
        return pkg.ifBlank { "当前应用" }
    }

    fun ruleFor(settings: AppSettings, pkg: String): String {
        if (pkg.isBlank()) return "normal"
        if (settings.denyPackages.contains(pkg)) return "deny"
        if (settings.confirmPackages.contains(pkg)) return "confirm"
        return "normal"
    }

    fun isSystemPackage(pkg: String): Boolean = pkg.isNotBlank() && SYSTEM_PACKAGES.contains(pkg)

    fun containsSensitive(text: String): Boolean =
        text.isNotBlank() && SENSITIVE_WORDS.any { text.contains(it, ignoreCase = true) }

    fun modeLabel(mode: String): String = when (mode) {
        "always" -> "始终免确认"
        "task" -> "本任务免确认"
        else -> "每次都询问"
    }

    fun ruleLabel(rule: String): String = when (rule) {
        "deny" -> "不碰"
        "confirm" -> "每一步都确认"
        else -> "照常"
    }

    fun describeAction(tool: String, args: JSONObject): String = when (tool) {
        "tap" -> "点击屏幕 (${args.optDouble("x", 0.0).toInt()}, ${args.optDouble("y", 0.0).toInt()})"
        "swipe" -> "滑动屏幕"
        "input_text" -> "输入文字：${args.optString("text").take(60)}"
        "tap_text" -> "点击文字：${args.optString("text").take(60)}"
        "press_key" -> "按系统键：${args.optString("key")}"
        "open_app" -> "打开应用：${args.optString("package").ifBlank { args.optString("name") }}"
        "screenshot" -> "截取屏幕"
        "screen" -> "读取屏幕"
        else -> tool
    }

    /**
     * Evaluate hard rules and decide whether a confirmation card is needed.
     * Throws PhoneToolException when the operation is blocked.
     */
    fun evaluate(
        context: Context,
        svc: ZcodeAccessibilityService,
        settings: AppSettings,
        tool: String,
        args: JSONObject,
    ): PolicyEval {
        val targetPackage = when (tool) {
            "open_app" -> svc.resolveTargetPackage(args.optString("package"), args.optString("name"))
            else -> svc.currentPackage().let { if (it == "未知") "" else it }
        }
        val label = labelFor(context, targetPackage)
        val rule = ruleFor(settings, targetPackage)
        val isWrite = tool in WRITE_TOOLS
        val isMetadata = tool in METADATA_TOOLS

        if (rule == "deny") {
            throw PhoneToolException("app_denied", "应用“$label”被设为“不碰”，已拒绝这次手机操控。")
        }
        if (isSystemPackage(targetPackage) && !isMetadata && !settings.unlockSystemPages) {
            throw PhoneToolException("system_page", "“$label”属于系统设置/权限/安装器/系统界面，需要你自己操作。要交给 AI 操作，请先到“手机操控限制 → 解除限制”里开启“系统设置”。")
        }
        if (targetPackage == context.packageName && isWrite && !settings.unlockOwnApp) {
            throw PhoneToolException("own_app", "Z Agent 自己的界面需要你自己点按和输入。要交给 AI 操作，请先到“解除限制”里开启“Z Agent 自身”。")
        }
        if (tool == "input_text" && svc.isFocusedPasswordField() && !settings.unlockSecretFields) {
            throw PhoneToolException("secret_field", "密码和验证码需要你自己输入。要交给 AI 填写，请先到“解除限制”里开启“密码和验证码”。")
        }
        if (tool == "press_key" && args.optString("key").lowercase() == "notifications" && !settings.unlockSystemPages) {
            throw PhoneToolException("system_page", "通知栏属于系统界面，需要你自己操作。请先到“解除限制”里开启“系统设置”。")
        }

        // Text-based sensitive actions (send / delete / pay).
        val actionText = when (tool) {
            "tap_text", "input_text" -> args.optString("text")
            "open_app" -> args.optString("name")
            "tap" -> svc.textAtPoint(args.optDouble("x", -1.0).toFloat(), args.optDouble("y", -1.0).toFloat())
            else -> ""
        }
        val sensitive = containsSensitive(actionText)
        val newApp = isWrite && targetPackage.isNotBlank() && !PhoneControlSession.isPackageSeen(targetPackage)

        if (!isWrite) {
            return PolicyEval(targetPackage, false, "", false)
        }
        // Per-app "每一步都确认" asks for every write, regardless of modes/lists.
        if (rule == "confirm") {
            return PolicyEval(targetPackage, true, "应用“$label”被设为“每一步都确认”", true)
        }
        // "始终允许" only waives ordinary confirmations; hard rules above still applied.
        if (settings.alwaysAllowEnabled && settings.alwaysAllowPackages.contains(targetPackage) && !sensitive) {
            return PolicyEval(targetPackage, false, "", false)
        }
        when (settings.confirmMode) {
            "always" -> return PolicyEval(targetPackage, false, "", false)
            "task" -> {
                if (PhoneControlSession.isTaskApproved()) {
                    return PolicyEval(targetPackage, false, "", false)
                }
                return PolicyEval(targetPackage, true, "本任务免确认：本轮第一次手机操作需要确认", true)
            }
            else -> { // "ask"
                if (PhoneControlSession.isTaskApproved()) {
                    return PolicyEval(targetPackage, false, "", false)
                }
                val reason = when {
                    sensitive -> "这一步可能发送消息、删除内容或涉及付款"
                    tool == "open_app" || newApp -> "进入应用“$label”前需要确认"
                    else -> "手机操作前需要确认"
                }
                val need = sensitive || tool == "open_app" || newApp
                return PolicyEval(targetPackage, need, reason, true)
            }
        }
    }
}
