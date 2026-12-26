package io.nexusclone.controls

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import androidx.core.app.RemoteInput
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import io.nexusclone.data.ActivityLogStore
import io.nexusclone.data.LogEventType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Android 11+ Wireless Debugging mDNS discovery & 6-digit pairing notification service.
 */
class WirelessAdbPairingService : Service() {
    companion object {
        const val CHANNEL_ID = "nexus_adb_pairing"
        const val NOTIF_ID = 7102
        const val ACTION_SUBMIT_CODE = "io.nexusclone.ACTION_SUBMIT_PAIRING_CODE"
        const val ACTION_STOP = "io.nexusclone.ACTION_STOP_PAIRING"
        const val KEY_PAIRING_CODE = "pairing_code"

        private val _discoveredPairingPort = MutableStateFlow<Int?>(null)
        val discoveredPairingPort: StateFlow<Int?> = _discoveredPairingPort.asStateFlow()

        private val _discoveredConnectPort = MutableStateFlow<Int?>(null)
        val discoveredConnectPort: StateFlow<Int?> = _discoveredConnectPort.asStateFlow()

        private val _isSearching = MutableStateFlow(false)
        val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, WirelessAdbPairingService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, WirelessAdbPairingService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private var nsdManager: NsdManager? = null
    private var pairingListener: NsdManager.DiscoveryListener? = null
    private var connectListener: NsdManager.DiscoveryListener? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        nsdManager = getSystemService(Context.NSD_SERVICE) as? NsdManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopDiscovery()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SUBMIT_CODE -> {
                val results = RemoteInput.getResultsFromIntent(intent)
                val code = results?.getCharSequence(KEY_PAIRING_CODE)?.toString()?.trim().orEmpty()
                val port = _discoveredPairingPort.value
                ActivityLogStore.log(
                    LogEventType.CONTROLS,
                    if (port != null && code.length == 6) {
                        "Received 6-digit pairing code for port $port — connect via Shizuku or Wireless ADB"
                    } else {
                        "Pairing code received ($code); open Wireless debugging to confirm port"
                    }
                )
                val connectPort = _discoveredConnectPort.value
                if (connectPort != null) {
                    ControlsBridge.connectWirelessAdb(this, "127.0.0.1", connectPort)
                }
                updateNotification("Pairing code submitted${port?.let { " (port $it)" } ?: ""}")
                return START_STICKY
            }
        }

        startForeground(NOTIF_ID, buildNotification("Searching for Wireless Debugging service..."))
        startDiscovery()
        return START_STICKY
    }

    override fun onDestroy() {
        stopDiscovery()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startDiscovery() {
        val nsd = nsdManager ?: return
        _isSearching.value = true
        pairingListener = makeListener("_adb-tls-pairing._tcp.") { port ->
            _discoveredPairingPort.value = port
            ActivityLogStore.log(LogEventType.CONTROLS, "Discovered Wireless Debugging pairing port: $port")
            updateNotification("Pairing port $port found — tap Enter pairing code")
        }
        connectListener = makeListener("_adb-tls-connect._tcp.") { port ->
            _discoveredConnectPort.value = port
            ActivityLogStore.log(LogEventType.CONTROLS, "Discovered Wireless Debugging connect port: $port")
            ControlsBridge.connectWirelessAdb(this, "127.0.0.1", port)
        }
        runCatching { nsd.discoverServices("_adb-tls-pairing._tcp.", NsdManager.PROTOCOL_DNS_SD, pairingListener) }
        runCatching { nsd.discoverServices("_adb-tls-connect._tcp.", NsdManager.PROTOCOL_DNS_SD, connectListener) }
    }

    private fun stopDiscovery() {
        _isSearching.value = false
        pairingListener?.let { runCatching { nsdManager?.stopServiceDiscovery(it) } }
        connectListener?.let { runCatching { nsdManager?.stopServiceDiscovery(it) } }
        pairingListener = null
        connectListener = null
    }

    private fun makeListener(type: String, onPort: (Int) -> Unit): NsdManager.DiscoveryListener {
        return object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {}
            override fun onServiceFound(service: NsdServiceInfo) {
                nsdManager?.resolveService(service, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                    override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                        if (serviceInfo.port > 0) onPort(serviceInfo.port)
                    }
                })
            }
            override fun onServiceLost(service: NsdServiceInfo) {}
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Wireless Debugging Pairing",
                NotificationManager.IMPORTANCE_HIGH
            )
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun updateNotification(text: String) {
        getSystemService(NotificationManager::class.java)?.notify(NOTIF_ID, buildNotification(text))
    }

    private fun buildNotification(content: String): Notification {
        val remoteInput = RemoteInput.Builder(KEY_PAIRING_CODE)
            .setLabel("6-digit pairing code")
            .build()

        val replyIntent = Intent(this, WirelessAdbPairingService::class.java).apply {
            action = ACTION_SUBMIT_CODE
        }
        val replyPending = PendingIntent.getService(
            this,
            1,
            replyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )

        val replyAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_send,
            "Enter pairing code",
            replyPending
        ).addRemoteInput(remoteInput).build()

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, WirelessAdbPairingService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle("NexusClone Controls Pairing")
            .setContentText(content)
            .setOngoing(true)
            .addAction(replyAction)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopIntent)
            .build()
    }
}
