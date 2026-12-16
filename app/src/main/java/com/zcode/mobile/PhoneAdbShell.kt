package com.zcode.mobile

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Binder
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.IInterface
import android.os.Looper
import android.os.Parcel
import android.os.Build
import android.os.Process
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import io.github.muntashirakon.adb.AdbStream
import java.security.PrivateKey
import java.security.cert.Certificate
import rikka.shizuku.Shizuku
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

data class PhoneShellResult(
    val stdout: String,
    val stderr: String,
    val exitCode: Int?,
    val timedOut: Boolean,
    val uid: Int? = null,
)

/**
 * Raw shell access on this phone through either:
 *  - Shizuku (a UserService runs under the Shizuku binder's shell/root identity)
 *  - Direct ADB (self-pairing with Android Wireless Debugging, via Kadb)
 *
 * Only the two channels here; no connection to other devices.
 */
object PhoneAdbShell {
    private val lock = Any()
    private val commandLock = Any()

    @Volatile private var mode: String? = null
    @Volatile private var adbManager: AbsAdbConnectionManager? = null
    @Volatile private var adbKeys: AdbKeyStore? = null
    @Volatile private var activeAdbStream: AdbStream? = null
    @Volatile private var shizukuRemote: IZAgentAdbShell? = null
    @Volatile private var shizukuConnection: ServiceConnection? = null
    @Volatile private var shizukuArgs: Shizuku.UserServiceArgs? = null

    fun backendLabel(): String = when (mode) {
        "shizuku" -> "Shizuku"
        "adb" -> "直接 ADB"
        else -> ""
    }

    fun isConnected(): Boolean = when (mode) {
        "shizuku" -> runCatching { shizukuRemote?.asBinder()?.isBinderAlive == true }.getOrDefault(false)
        "adb" -> runCatching { adbManager?.isConnected == true }.getOrDefault(false)
        else -> false
    }

    fun isShizukuRunning(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun isShizukuGranted(): Boolean = runCatching {
        isShizukuRunning() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun requestShizukuPermission(requestCode: Int) {
        Handler(Looper.getMainLooper()).post {
            runCatching { Shizuku.requestPermission(requestCode) }
        }
    }

    suspend fun connectShizuku(context: Context): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
        check(isShizukuGranted()) { "Shizuku 尚未授权" }
        disconnect()

        val connection = object : ServiceConnection {
            private var binder: IBinder? = null
            val latch = CountDownLatch(1)
            var error: String? = null

            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                binder = service
                latch.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                synchronized(lock) {
                    if (shizukuConnection === this) {
                        shizukuRemote = null
                        if (mode == "shizuku") mode = null
                    }
                }
                latch.countDown()
            }

            fun awaitBinder(): IBinder? {
                if (!latch.await(15, TimeUnit.SECONDS)) error = "连接 Shizuku 服务超时"
                return binder
            }
        }

        val args = Shizuku.UserServiceArgs(ComponentName(context, ZAgentAdbShellUserService::class.java))
            .daemon(false)
            .version(BuildConfig.VERSION_CODE)
            .processNameSuffix("zagent_adb_shell")
            .tag("zagent-adb-shell")
        val boundError = CountDownLatch(1)
        var bindFailure: String? = null
        Handler(Looper.getMainLooper()).post {
            runCatching { Shizuku.bindUserService(args, connection) }
                .onFailure { bindFailure = it.message ?: "绑定失败" }
            boundError.countDown()
        }
        boundError.await(5, TimeUnit.SECONDS)
        bindFailure?.let { throw IllegalStateException(it) }
        val binder = connection.awaitBinder() ?: throw IllegalStateException(connection.error ?: "Shizuku 服务未连接")
        val remote = IZAgentAdbShell.remote(binder)
        val probe = runShellRequest(remote, "id", 5000)
        if (probe.timedOut) throw IllegalStateException("Shizuku shell 响应超时")
        if ((probe.exitCode ?: -1) != 0) {
            throw IllegalStateException(probe.stderr.ifBlank { probe.stdout }.ifBlank { "Shizuku shell 不可用" }.trim())
        }
        synchronized(lock) {
            shizukuRemote = remote
            shizukuConnection = connection
            shizukuArgs = args
            mode = "shizuku"
        }
        probe.stdout.trim().ifBlank { "uid=${probe.uid ?: "?"}" }
        }
    }

    suspend fun connectDirectAdb(context: Context, connectPort: Int): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(connectPort in 1..65535) { "连接端口无效" }
            disconnect()
            val manager = makeAdbManager(context)
            val connected = runCatching { manager.connect("127.0.0.1", connectPort) }.getOrDefault(false)
            if (!connected) {
                runCatching { manager.close() }
                throw IllegalStateException("直接 ADB 连接失败：请确认无线调试已开启并填写当前连接端口")
            }
            val probe = runAdbShell(manager, "id", 5000)
            if ((probe.exitCode ?: -1) != 0) {
                runCatching { manager.close() }
                throw IllegalStateException(probe.stdout.ifBlank { "直接 ADB shell 不可用" }.trim())
            }
            synchronized(lock) {
                adbManager = manager
                mode = "adb"
            }
            probe.stdout.trim().ifBlank { "adb shell ready" }
        }
    }

    suspend fun pairAndConnectDirectAdb(
        context: Context,
        pairingCode: String,
        pairingPort: Int,
        connectPort: Int,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(pairingCode.matches(Regex("\\d{6}"))) { "配对码需要是 6 位数字" }
            require(pairingPort in 1..65535) { "配对端口无效" }
            require(connectPort in 1..65535) { "连接端口无效" }
            disconnect()
            val manager = makeAdbManager(context)
            val paired = runCatching { manager.pair("127.0.0.1", pairingPort, pairingCode) }.getOrDefault(false)
            runCatching { manager.close() }
            if (!paired) throw IllegalStateException("ADB 配对失败：请确认配对码有效、配对弹窗仍打开，并填写正确的配对端口")
            connectDirectAdb(context, connectPort).getOrThrow()
        }
    }

    fun disconnect() {
        val oldAm: AbsAdbConnectionManager?
        val oldConnection: ServiceConnection?
        val oldArgs: Shizuku.UserServiceArgs?
        synchronized(lock) {
            oldAm = adbManager
            oldConnection = shizukuConnection
            oldArgs = shizukuArgs
            adbManager = null
            shizukuRemote = null
            shizukuConnection = null
            shizukuArgs = null
            mode = null
        }
        runCatching { oldAm?.disconnect() }
        if (oldArgs != null && oldConnection != null) {
            Handler(Looper.getMainLooper()).post {
                runCatching { Shizuku.unbindUserService(oldArgs, oldConnection, true) }
            }
        }
    }

    /** Interrupts the currently running shell command, if any. */
    fun cancelCurrentCommand() {
        if (mode == "shizuku") {
            runCatching { shizukuRemote?.cancel() }
        }
        val stream = activeAdbStream
        activeAdbStream = null
        runCatching { stream?.close() }
    }

    fun execute(command: String, timeoutMs: Int = 15_000): PhoneShellResult = synchronized(commandLock) {
        require(command.isNotBlank()) { "命令为空" }
        val timeout = timeoutMs.coerceIn(100, 30_000)
        when (mode) {
            "shizuku" -> {
                val remote = shizukuRemote ?: throw IllegalStateException("Shizuku 未连接")
                runShellRequest(remote, command, timeout)
            }
            "adb" -> {
                val manager = adbManager ?: throw IllegalStateException("直接 ADB 未连接")
                runAdbShell(manager, command, timeout)
            }
            else -> throw IllegalStateException("ADB 未连接：请先在 手机 → ADB 访问 连接 Shizuku 或直接 ADB")
        }
    }

    private fun makeAdbManager(context: Context): AbsAdbConnectionManager {
        val keys = synchronized(lock) {
            adbKeys ?: AdbKeyStore(context.applicationContext).also { adbKeys = it }
        }
        return object : AbsAdbConnectionManager() {
            init {
                setApi(Build.VERSION.SDK_INT)
                setTimeout(8, TimeUnit.SECONDS)
            }
            override fun getPrivateKey(): PrivateKey = keys.privateKey()
            override fun getCertificate(): Certificate = keys.certificate()
            override fun getDeviceName(): String = "ZAgent"
        }
    }

    private fun runAdbShell(manager: AbsAdbConnectionManager, command: String, timeoutMs: Int): PhoneShellResult {
        val seconds = max(1, (timeoutMs + 999) / 1000)
        val script = "{ timeout $seconds sh -c ${shellQuote(command)} ; } 2>&1; printf '\\n__ZAGENT_EXIT__:%s\\n' \$?"
        val stream = manager.openStream("shell:$script")
        activeAdbStream = stream
        val out = ByteArrayOutputStream()
        var timedOut = false
        val reader = Thread {
            runCatching {
                val buffer = ByteArray(4096)
                while (true) {
                    val n = stream.read(buffer, 0, buffer.size)
                    if (n < 0) break
                    if (n == 0) continue
                    synchronized(out) { out.write(buffer, 0, n) }
                }
            }
        }.apply { isDaemon = true; start() }
        reader.join(timeoutMs.toLong() + 4000)
        if (reader.isAlive) {
            timedOut = true
            runCatching { stream.close() }
            reader.join(1000)
        }
        if (activeAdbStream === stream) activeAdbStream = null
        runCatching { stream.close() }
        val raw = String(out.toByteArray(), Charsets.UTF_8)
        val marker = "__ZAGENT_EXIT__:"
        val idx = raw.lastIndexOf(marker)
        if (idx < 0) {
            return PhoneShellResult(raw, "", null, timedOut)
        }
        val output = raw.substring(0, idx).trimEnd('\n')
        val code = raw.substring(idx + marker.length).lineSequence().firstOrNull()?.trim()?.toIntOrNull()
        return PhoneShellResult(output, "", code, timedOut || code == 124)
    }

    private fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

    private fun runShellRequest(remote: IZAgentAdbShell, command: String, timeoutMs: Int): PhoneShellResult {
        val request = Bundle().apply {
            putString("command", command)
            putInt("timeoutMs", timeoutMs)
        }
        val result = remote.execute(request)
        return PhoneShellResult(
            stdout = result.getString("stdout").orEmpty(),
            stderr = result.getString("stderr").orEmpty(),
            exitCode = result.getInt("exitCode", -1).takeIf { result.containsKey("exitCode") },
            timedOut = result.getBoolean("timedOut", false),
            uid = result.getInt("uid", -1).takeIf { it >= 0 },
        )
    }
}

/** Binder protocol used by the Shizuku UserService. */
interface IZAgentAdbShell : IInterface {
    fun execute(request: Bundle): Bundle
    fun cancel()

    abstract class Stub : Binder(), IZAgentAdbShell {
        init { attachInterface(this, DESCRIPTOR) }
        override fun asBinder(): IBinder = this
        override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
            if (code == IBinder.FIRST_CALL_TRANSACTION + 1) {
                data.enforceInterface(DESCRIPTOR)
                cancel()
                reply?.writeNoException()
                return true
            }
            if (code != IBinder.FIRST_CALL_TRANSACTION) return super.onTransact(code, data, reply, flags)
            data.enforceInterface(DESCRIPTOR)
            val request = data.readBundle(javaClass.classLoader) ?: Bundle()
            val result = execute(request)
            reply?.writeNoException()
            reply?.writeBundle(result)
            return true
        }

        companion object {
            const val DESCRIPTOR = "com.zcode.mobile.IZAgentAdbShell"
        }
    }

    companion object {
        fun remote(binder: IBinder): IZAgentAdbShell = object : IZAgentAdbShell {
            override fun asBinder(): IBinder = binder
            override fun execute(request: Bundle): Bundle {
                val data = Parcel.obtain()
                val reply = Parcel.obtain()
                try {
                    data.writeInterfaceToken(Stub.DESCRIPTOR)
                    data.writeBundle(request)
                    if (!binder.transact(IBinder.FIRST_CALL_TRANSACTION, data, reply, 0)) {
                        throw java.io.IOException("ADB shell 协议失败")
                    }
                    reply.readException()
                    return reply.readBundle(javaClass.classLoader) ?: throw java.io.IOException("ADB shell 返回为空")
                } finally {
                    data.recycle()
                    reply.recycle()
                }
            }

            override fun cancel() {
                val data = Parcel.obtain()
                val reply = Parcel.obtain()
                try {
                    data.writeInterfaceToken(Stub.DESCRIPTOR)
                    if (!binder.transact(IBinder.FIRST_CALL_TRANSACTION + 1, data, reply, 0)) {
                        throw java.io.IOException("ADB shell 取消失败")
                    }
                    reply.readException()
                } finally {
                    data.recycle()
                    reply.recycle()
                }
            }
        }
    }
}

/** Shizuku instantiates this Binder in its own privileged process. */
class ZAgentAdbShellUserService(context: Context) : IZAgentAdbShell.Stub() {
    private val appUid = context.applicationInfo.uid
    @Volatile private var currentProcess: java.lang.Process? = null

    override fun cancel() {
        runCatching { currentProcess?.destroyForcibly() }
    }

    override fun execute(request: Bundle): Bundle {
        val caller = Binder.getCallingUid()
        if (caller != appUid && caller != Process.myUid()) {
            throw SecurityException("identityChanged")
        }
        val command = request.getString("command").orEmpty()
        val timeoutMs = request.getInt("timeoutMs", 15_000).coerceIn(100, 30_000)
        if (command.isBlank()) return failure("命令为空")
        val process = try {
            ProcessBuilder("sh", "-c", command).start()
        } catch (e: Exception) {
            return failure(e.message ?: "无法启动 shell")
        }
        currentProcess = process
        val out = ByteArrayOutputStream()
        val err = ByteArrayOutputStream()
        val outThread = Thread { copyLimited(process.inputStream, out, MAX_OUTPUT) }.apply { isDaemon = true }
        val errThread = Thread { copyLimited(process.errorStream, err, MAX_OUTPUT) }.apply { isDaemon = true }
        outThread.start()
        errThread.start()
        val finished = try {
            process.waitFor(timeoutMs.toLong(), TimeUnit.MILLISECONDS)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            false
        }
        val timedOut = !finished
        if (timedOut) {
            runCatching { process.destroyForcibly() }
        }
        runCatching { process.waitFor(500, TimeUnit.MILLISECONDS) }
        outThread.join(500)
        errThread.join(500)
        if (currentProcess === process) currentProcess = null
        val exit = runCatching { if (process.isAlive) null else process.exitValue() }.getOrNull()
        return Bundle().apply {
            putString("stdout", out.toString(Charsets.UTF_8.name()))
            putString("stderr", err.toString(Charsets.UTF_8.name()))
            if (exit != null) putInt("exitCode", exit) else putInt("exitCode", -1)
            putBoolean("timedOut", timedOut)
            putInt("uid", Process.myUid())
        }
    }

    private fun failure(message: String): Bundle = Bundle().apply {
        putString("stdout", "")
        putString("stderr", message)
        putInt("exitCode", -1)
        putBoolean("timedOut", false)
        putInt("uid", Process.myUid())
    }

    private fun copyLimited(input: InputStream, output: ByteArrayOutputStream, maxBytes: Int) {
        runCatching {
            input.use { stream ->
                val buffer = ByteArray(4096)
                var total = 0
                while (true) {
                    val read = stream.read(buffer)
                    if (read < 0) break
                    if (total < maxBytes) {
                        val take = min(read, maxBytes - total)
                        synchronized(output) { output.write(buffer, 0, take) }
                        total += take
                    }
                }
            }
        }
    }

    private companion object {
        const val MAX_OUTPUT = 64 * 1024
    }
}
