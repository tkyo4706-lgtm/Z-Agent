# Z Agent（0.9.25）

自行开发的 Android 原生应用（Kotlin + Jetpack Compose），在手机本地运行 **ZCode 引擎**（CLI 0.18.4）。界面为本项目自写，不是下载现成的手机应用。

作者：**T0Kyo_** · B站主页：<https://space.bilibili.com/1508653145>

GitHub：<https://github.com/tkyo4706-lgtm/Z-Agent>

## 界面与操作

- 黑色磨砂玻璃风格；默认深色，可切换浅色。
- **左侧抽屉就是对话列表**（DSH Go 式）：顶部显示来过天数和对话数、搜索、全部/置顶/运行中/归档筛选；长按或右侧 ⋯ 可置顶、重命名、归档、永久删除。
- 抽屉最底部“设置”进入工作台：新对话、圈选问屏幕、选择模型、模型接入、插件市场、手机操控与助手、工作区文件、终端、设置。
- 聊天页：左上对话列表菜单；标题下的模型选择做成玻璃胶囊；右上快捷面板和新对话是两个独立玻璃圆钮；输入框是悬浮玻璃，使用真实背景模糊（Haze）；输入文字和按钮浮在玻璃上层。
- 空对话只保留一句提示，不放功能卡片。
- **圈选问**：退出即关闭并重置语音会话，可再次长按唤起。
- **圈选问浮层**：常驻元素精简为输入条；只有画了线才出现撤销/清空；画完直接点发送会解释圈选内容。橙色圈线改细（2.5dp）并改为半透明，白色描边也同步减淡。退出（系统返回/侧滑/离开界面）会真正关闭圈选问并重置语音会话，下一回长按可再唤起。
- **后台保活**：内置前台保活服务，打开应用后自动运行；运行中的模型回合持有 CPU 唤醒锁；设置页提供通知权限、电池优化（不受限制）和保活开关。声明并首次请求通知权限，通知被阻止时可在“后台保活”页打开系统通知设置。
- **手机操控提示**：AI 调用手机工具时，屏幕顶部显示“Z Agent 正在操控手机”悬浮条和“停止操控”按钮；停止只停本轮手机操控，AI 仍可继续思考并用文字回复；整轮停止用输入框的红色停止键。
- **ADB 访问 / Android Shell**：支持通过 Shizuku 授权连接，或通过本机无线调试配对直接 ADB；连接后模型可使用 `phone_android_shell` 执行 Android sh 命令。
- **插话**：AI 生成中可直接发送消息；通过引擎 v4 `guide` 队列在下一步注入，不打断当前轮。
- **图片查看**：图片附件在对话里显示缩略图，点开可在应用内全屏查看并双指缩放。
- **消息操作**：Z Agent 的回复支持复制、朗读和分享；朗读使用系统 TTS，可再点一次停止。
- **分享对话**：快捷面板可把当前对话导出为 Markdown 文件并唤起系统分享。
- **文件收发**：输入框旁回形针打开“相册 / 拍照 / 文件”，每条最多 9 个附件（图片单张 20 MB、文件 200 MB、合计 400 MB），图片在输入托盘和消息里显示缩略图；AI 可用 `agent_send_file` 把工作区文件发给用户，对话里显示可打开/分享的文件卡片。
- **自写插件**：插件中心可让 AI 用 plugin-creator 写本地插件，再把工作区 plugins/ 的本地市场导入并安装。
- **引擎启动**：设置页、空对话页和输入框上方「启动引擎」按钮可手动启动已停止的引擎。
- **用户 QQ 群**：1130524682
- **开屏动画**：约 6 秒的动态开屏；无黑底 `>_` 图标连续拉开为 `>_ Z Agent`，再平滑落入主界面左上角标题位；同时后台启动本地引擎。
- **软件更新**：关于与诊断页有“检查更新”和“下载更新/安装更新”按钮；自动检测 GitHub Release，新版本发布后打开 App 或回到前台会弹出提示。

## 功能

- **多提供商模型**：DeepSeek、智谱 BigModel、Z.ai、OpenAI、Anthropic、Kimi、通义千问、本地/手机 AI（OpenAI 兼容，自动扫描 11434/1234/8080/8000/5000/11435）、自定义接口。
- **模型能力**：模型接入里可设置文本/图片/视频/PDF 输入支持、上下文大小、最大输出 token，以及 OpenAI Chat / OpenAI Responses / Anthropic Messages 协议和思考档位。
- **模型选择**：底部弹层支持按渠道和输入类型（全部/文本/图片/视频/PDF）筛选，模型卡片显示能力、上下文和最大输出；会话内切换模型保留上下文。
- **官方 ZCode 引擎**：随 App 打包 CLI 0.18.4，使用官方 app-server NDJSON 协议，本地运行。
- **圈选问屏幕**：冻结当前屏幕 → 手绘圈画 → 模型看图/读屏回答；支持继续追问；有独立启动入口、快捷设置磁贴和 `ASSIST` 数字助理服务（长按电源/侧键可唤起）。
- **历史对话**：自动保存到本机；支持搜索、置顶、重命名、归档、删除；同一运行进程内可恢复原引擎会话上下文。
- **Token 用量**：聊天页显示上下文占比与已用 tokens；每条历史显示 tokens；设置 → Token 用量页显示本机累计、输入/输出/推理、缓存和按对话统计（数据来自引擎返回的 usage）。
- **插件市场**：首次进入会刷新官方市场，支持“官方 / 社区 / 个人”筛选社区插件（含预置 Claude Code 市场）；安装/启用/禁用/更新/卸载，支持 AI 编写本地插件与导入工作区市场。
- **手机文件访问**：手机操控与助手页可开启“访问手机文件”，授予所有文件访问权限后 AI 可用 `phone_file` 读写 /sdcard（可列目录、读、写、建目录、删空项、查看信息），写入和删除前需确认；开启后引擎工作区会出现 `手机存储` 链接指向 /sdcard，Bash 也能访问。
- **手机操控限制**（对齐 DSH Go）：确认方式（每次都询问 / 本任务免确认 / 始终免确认）；应用名单（不碰 / 每一步都确认 / 照常，银行支付默认不碰、微信默认每步确认）；始终允许名单；解除限制（系统设置页、密码和验证码、Z Agent 自身），开启前有风险说明；手机操作前弹出确认卡（允许一次 / 本轮允许 / 取消，30 秒不选按取消）；Android Shell 命令逐条确认，不被始终免确认跳过。
- **手机操控**：无障碍服务 + 令牌保护的 127.0.0.1 桥 + 内置 `phone-mcp.mjs`，提供读屏、点击、滑动、输入、打开应用、截图等工具。
- **工作区与终端**：文件浏览/编辑/新建/删除；终端随包提供 bash、node、rg、git。
- **外观**：深/浅主题、五种强调色、思考过程显示、字号。

## 目录

- `app/src/main/java/com/zcode/mobile/MainActivity.kt`：Compose 主界面
- `app/src/main/java/com/zcode/mobile/AssistantOverlay.kt`：圈选问浮层与数字助理入口
- `app/src/main/java/com/zcode/mobile/MainViewModel.kt`：状态、会话历史、token 用量
- `app/src/main/java/com/zcode/mobile/ConversationStore.kt`：本机对话与 token 数据存储
- `app/src/main/java/com/zcode/mobile/ZcodeEngine.kt`：ZCode CLI 进程与 app-server 协议
- `app/src/main/java/com/zcode/mobile/PhoneBridge.kt`：无障碍手机操控
- `app/src/main/java/com/zcode/mobile/SettingsStore.kt`：多提供商与外观设置
- `app/src/main/assets/engine.zip`：官方 ZCode 引擎资源 + 本地辅助脚本（51MB）
- `app/src/main/res/drawable-nodpi/bili_avatar.png`：作者 B站头像

## 构建

环境：JDK 21、Android SDK Platform 35 + Build Tools 35.0.0、Gradle wrapper 8.9。

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-arm64
./gradlew :app:assembleDebug
```

需要先在 `local.properties` 写 `sdk.dir=/path/to/android-sdk`（该文件不纳入仓库）。输出：`app/build/outputs/apk/debug/app-debug.apk`。

> 本仓库不提交 APK；安装包在 GitHub Releases。

## 说明

- 无障碍控制需用户手动在系统设置开启；密码/支付等安全页面不可读。
- 调试包使用调试签名；APK 由本项目的 debug 构建生成。
- 官方 ZCode 引擎、Node 运行时和第三方依赖的许可信息随安装包保留。
