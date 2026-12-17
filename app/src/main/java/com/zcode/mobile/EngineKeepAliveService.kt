package com.zcode.mobile

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat

/**
 * Built-in foreground keep-alive, modelled on DSH Go's runtime service.
 *
 * The service owns the ongoing notification and, while a turn is running, a
 * partial wake lock.  It deliberately does not own the engine process: the
 * engine stays in the Activity's ViewModel, but keeping the app process warm
 * also keeps the assistant/side-key entry fast and available.
 */
class EngineKeepAliveService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true
        ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                ensureChannel(this)
                startForegroundCompat(buildNotification(this))
                running = true
                updateWakeLock(applicationContext)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        releaseWakeLock()
        super.onDestroy()
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val ACTION_START = "com.zcode.mobile.action.KEEP_ALIVE_START"
        private const val ACTION_STOP = "com.zcode.mobile.action.KEEP_ALIVE_STOP"
        private const val CHANNEL_ID = "zagent_keepalive"
        private const val NOTIFICATION_ID = 3008

        @Volatile var running: Boolean = false
            private set

        @Volatile private var turnRunning = false
        private val lock = Any()
        private var wakeLock: PowerManager.WakeLock? = null

        fun start(context: Context) {
            val app = context.applicationContext
            runCatching {
                val intent = Intent(app, EngineKeepAliveService::class.java).setAction(ACTION_START)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    app.startForegroundService(intent)
                } else {
                    app.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            val app = context.applicationContext
            running = false
            releaseWakeLock()
            runCatching { app.stopService(Intent(app, EngineKeepAliveService::class.java)) }
        }

        /** Keep the CPU awake only while a model turn is actually running. */
        fun setTurnRunning(context: Context, active: Boolean) {
            turnRunning = active
            if (active) updateWakeLock(context.applicationContext) else releaseWakeLock()
        }

        fun ensureChannel(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID, "Z Agent 后台保活", NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "保持 Z Agent 和圈选问随时可用"
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }

        private fun buildNotification(context: Context): Notification {
            val open = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            return NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_zagent)
                .setContentTitle("Z Agent 后台保活中")
                .setContentText("圈选问随时可用 · 点按打开")
                .setContentIntent(open)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
        }

        private fun updateWakeLock(context: Context) {
            synchronized(lock) {
                if (turnRunning && running) {
                    if (wakeLock?.isHeld != true) {
                        val pm = context.getSystemService(PowerManager::class.java)
                        wakeLock = pm.newWakeLock(
                            PowerManager.PARTIAL_WAKE_LOCK, "zagent:active-turn",
                        ).apply {
                            setReferenceCounted(false)
                            acquire()
                        }
                    }
                } else {
                    releaseWakeLockLocked()
                }
            }
        }

        private fun releaseWakeLockLocked() {
            wakeLock?.let { if (it.isHeld) it.release() }
            wakeLock = null
        }

        private fun releaseWakeLock() {
            synchronized(lock) { releaseWakeLockLocked() }
        }
    }
}

/** Restart the built-in keep-alive after a device reboot, if the user left it on. */
class KeepAliveBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        if (SettingsStore(context).load().keepAlive) {
            EngineKeepAliveService.start(context)
        }
    }
}
