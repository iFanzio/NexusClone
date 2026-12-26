package io.nexusclone.display

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import io.nexusclone.recovery.AutoRecoveryEngine
import io.nexusclone.recovery.DiscordAlertSender
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class LiveSessionService : Service() {
    companion object {
        const val CHANNEL_ID = "nexus_live_sessions"
        const val NOTIF_ID = 7101
        const val ACTION_STOP_ALL = "io.nexusclone.ACTION_STOP_ALL_SESSIONS"

        fun ensureRunning(context: Context) {
            val intent = Intent(context, LiveSessionService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LiveSessionService::class.java))
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIF_ID, buildNotification(LiveDisplayManager.sessions.value.size))
        AutoRecoveryEngine.startMonitor(applicationContext)
        DiscordAlertSender.startReportScheduler(applicationContext)
        scope.launch {
            LiveDisplayManager.sessions.collectLatest { map ->
                getSystemService(NotificationManager::class.java)
                    ?.notify(NOTIF_ID, buildNotification(map.size))
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_ALL) {
            LiveDisplayManager.stopAllSessions(this)
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        AutoRecoveryEngine.stopMonitor()
        DiscordAlertSender.stopReportScheduler()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Live Virtual Sessions",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(ch)
        }
    }

    private fun buildNotification(count: Int): Notification {
        val stopAll = PendingIntent.getService(
            this,
            10,
            Intent(this, LiveSessionService::class.java).apply { action = ACTION_STOP_ALL },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("NexusClone Live Sessions")
            .setContentText("$count active virtual display session(s)")
            .setOngoing(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop All", stopAll)
            .build()
    }
}
