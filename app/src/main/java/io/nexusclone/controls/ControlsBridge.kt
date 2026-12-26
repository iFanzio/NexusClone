package io.nexusclone.controls

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import io.nexusclone.data.ActivityLogStore
import io.nexusclone.data.ControlsMode
import io.nexusclone.data.LogEventType
import io.nexusclone.data.NexusPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.Socket

object ControlsBridge {
    private const val TAG = "ControlsBridge"
    private const val SHIZUKU_REQ_CODE = 4201

    private val _activeMode = MutableStateFlow(ControlsMode.NONE)
    val activeMode: StateFlow<ControlsMode> = _activeMode.asStateFlow()

    private val _statusDetail = MutableStateFlow("Not connected — tap Connect Controls")
    val statusDetail: StateFlow<String> = _statusDetail.asStateFlow()

    fun refreshStatus(context: Context) {
        // 1. Check Shizuku first
        if (isShizukuReady()) {
            _activeMode.value = ControlsMode.SHIZUKU
            _statusDetail.value = "Shizuku active (UID ${Shizuku.getUid()})"
            return
        }
        // 2. Check Root
        if (isRootAvailable()) {
            _activeMode.value = ControlsMode.ROOT
            _statusDetail.value = "Root (su) active"
            return
        }
        // 3. Check saved Wireless ADB endpoint
        val prefs = NexusPrefs(context)
        if (prefs.wirelessAdbPort > 0 && isTcpReachable(prefs.wirelessAdbHost, prefs.wirelessAdbPort)) {
            _activeMode.value = ControlsMode.WIRELESS_ADB
            _statusDetail.value = "Wireless ADB (${prefs.wirelessAdbHost}:${prefs.wirelessAdbPort})"
            return
        }
        _activeMode.value = ControlsMode.NONE
        _statusDetail.value = "Disconnected (Foreground fallback active)"
    }

    fun isShizukuInstalled(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun isShizukuReady(): Boolean {
        return runCatching {
            Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
    }

    fun requestShizukuPermission(): Boolean {
        return runCatching {
            if (!Shizuku.pingBinder()) return false
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                _activeMode.value = ControlsMode.SHIZUKU
                _statusDetail.value = "Shizuku active (UID ${Shizuku.getUid()})"
                ActivityLogStore.log(LogEventType.CONTROLS, "Connected via Shizuku")
                true
            } else {
                Shizuku.requestPermission(SHIZUKU_REQ_CODE)
                false
            }
        }.getOrDefault(false)
    }

    fun connectRoot(): Boolean {
        return if (isRootAvailable()) {
            _activeMode.value = ControlsMode.ROOT
            _statusDetail.value = "Root (su) active"
            ActivityLogStore.log(LogEventType.CONTROLS, "Connected via Root (su)")
            true
        } else {
            ActivityLogStore.log(LogEventType.CONTROLS, "Root (su) not available on this device", isError = true)
            false
        }
    }

    fun connectWirelessAdb(context: Context, host: String, port: Int): Boolean {
        val prefs = NexusPrefs(context)
        prefs.wirelessAdbHost = host
        prefs.wirelessAdbPort = port
        return if (port > 0 && isTcpReachable(host, port)) {
            _activeMode.value = ControlsMode.WIRELESS_ADB
            _statusDetail.value = "Wireless ADB ($host:$port)"
            ActivityLogStore.log(LogEventType.CONTROLS, "Connected Wireless ADB at $host:$port")
            true
        } else {
            ActivityLogStore.log(LogEventType.CONTROLS, "Wireless ADB port $host:$port unreachable", isError = true)
            false
        }
    }

    suspend fun execShell(command: String): Pair<Int, String> = withContext(Dispatchers.IO) {
        when (_activeMode.value) {
            ControlsMode.SHIZUKU -> execViaShizuku(command)
            ControlsMode.ROOT -> execViaRoot(command)
            else -> -1 to "Controls bridge not connected"
        }
    }

    suspend fun launchGatewayOnDisplay(
        hostPackage: String,
        displayId: Int,
        targetPkg: String,
        userId: Int,
        deepLink: String? = null
    ): Boolean {
        val extraUri = if (!deepLink.isNullOrBlank()) " --es deep_link '${deepLink.replace("'", "")}'" else ""
        val cmd = "am start --display $displayId -n $hostPackage/io.nexusclone.display.DisplayGatewayActivity " +
            "--es target_pkg $targetPkg --ei target_user $userId --ei display_id $displayId$extraUri"
        val (code, out) = execShell(cmd)
        if (code != 0) {
            Log.w(TAG, "launchGatewayOnDisplay failed ($code): $out")
        }
        return code == 0
    }

    suspend fun injectTap(displayId: Int, x: Float, y: Float) {
        val ix = x.toInt().coerceAtLeast(1)
        val iy = y.toInt().coerceAtLeast(1)
        // Android 10+ supports `input -d <id> tap`; some ROMs require `input touchscreen -d <id> tap`
        val (code, _) = execShell("input -d $displayId touchscreen tap $ix $iy")
        if (code != 0) {
            val (code2, _) = execShell("input -d $displayId tap $ix $iy")
            if (code2 != 0) {
                execShell("input touchscreen tap $ix $iy")
            }
        }
    }

    suspend fun injectSwipe(displayId: Int, x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Int = 220) {
        val ix1 = x1.toInt().coerceAtLeast(1)
        val iy1 = y1.toInt().coerceAtLeast(1)
        val ix2 = x2.toInt().coerceAtLeast(1)
        val iy2 = y2.toInt().coerceAtLeast(1)
        val (code, _) = execShell("input -d $displayId touchscreen swipe $ix1 $iy1 $ix2 $iy2 $durationMs")
        if (code != 0) {
            val (code2, _) = execShell("input -d $displayId swipe $ix1 $iy1 $ix2 $iy2 $durationMs")
            if (code2 != 0) {
                execShell("input touchscreen swipe $ix1 $iy1 $ix2 $iy2 $durationMs")
            }
        }
    }

    suspend fun injectKeyEvent(displayId: Int, keyCode: Int) {
        val (code, _) = execShell("input -d $displayId keyevent $keyCode")
        if (code != 0) {
            execShell("input keyevent $keyCode")
        }
    }

    suspend fun injectText(displayId: Int, text: String) {
        val escaped = text
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace(" ", "%s")
            .replace("'", "\\'")
        val (code, _) = execShell("input -d $displayId text \"$escaped\"")
        if (code != 0) {
            execShell("input text \"$escaped\"")
        }
    }

    private fun execViaShizuku(command: String): Pair<Int, String> {
        return runCatching {
            val newProcess = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            newProcess.isAccessible = true
            val process = newProcess.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
            val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val code = process.waitFor()
            code to output
        }.getOrElse { e ->
            -1 to (e.message ?: "Shizuku exec failed")
        }
    }

    private fun execViaRoot(command: String): Pair<Int, String> {
        return runCatching {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
            val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val code = process.waitFor()
            code to output
        }.getOrElse { e ->
            -1 to (e.message ?: "Root exec failed")
        }
    }

    private fun isRootAvailable(): Boolean {
        return runCatching {
            val proc = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
            proc.waitFor() == 0
        }.getOrDefault(false)
    }

    private fun isTcpReachable(host: String, port: Int): Boolean {
        return runCatching {
            Socket().use { s ->
                s.connect(InetSocketAddress(host, port), 800)
                true
            }
        }.getOrDefault(false)
    }
}
