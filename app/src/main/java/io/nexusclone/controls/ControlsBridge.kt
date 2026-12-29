package io.nexusclone.controls

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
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
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket

object ControlsBridge {
    private const val TAG = "ControlsBridge"
    private const val SHIZUKU_REQ_CODE = 4201

    @Volatile private var appApkPath: String = ""
    @Volatile private var injectorProcess: Process? = null
    @Volatile private var injectorWriter: BufferedWriter? = null
    private val injectorLock = Any()

    private val _activeMode = MutableStateFlow(ControlsMode.NONE)
    val activeMode: StateFlow<ControlsMode> = _activeMode.asStateFlow()

    private val _statusDetail = MutableStateFlow("Not connected — tap Connect Controls")
    val statusDetail: StateFlow<String> = _statusDetail.asStateFlow()

    fun refreshStatus(context: Context) {
        appApkPath = context.applicationInfo.sourceDir ?: appApkPath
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
        val windowingArg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) " --windowingMode 1" else ""
        // 0x18000000 = FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_MULTIPLE_TASK so Android never merges into Display 0
        val cmd = "am start --display $displayId$windowingArg -f 0x18000000 " +
            "-n $hostPackage/io.nexusclone.display.DisplayGatewayActivity " +
            "--es target_pkg $targetPkg --ei target_user $userId --ei display_id $displayId$extraUri"
        val (code, out) = execShell(cmd)
        if (code != 0) {
            // Fallback without --windowingMode on OEMs that restrict that flag
            val fallbackCmd = "am start --display $displayId -f 0x18000000 -n $hostPackage/io.nexusclone.display.DisplayGatewayActivity " +
                "--es target_pkg $targetPkg --ei target_user $userId --ei display_id $displayId$extraUri"
            val (fbCode, fbOut) = execShell(fallbackCmd)
            if (fbCode != 0) {
                Log.w(TAG, "launchGatewayOnDisplay failed ($code/$fbCode): $out / $fbOut")
            }
            return fbCode == 0
        }
        return true
    }

    private fun sendToTouchDaemon(line: String): Boolean {
        if (appApkPath.isBlank()) return false
        synchronized(injectorLock) {
            try {
                val existingProc = injectorProcess
                var writer = injectorWriter
                val alive = existingProc != null && runCatching { existingProc.exitValue(); false }.getOrDefault(true)
                if (!alive || writer == null) {
                    runCatching { existingProc?.destroy() }
                    val cmd = "CLASSPATH=$appApkPath app_process /system/bin io.nexusclone.controls.TouchInjectorMain"
                    val startedProc = when (_activeMode.value) {
                        ControlsMode.ROOT -> Runtime.getRuntime().exec(arrayOf("su", "-c", cmd))
                        ControlsMode.SHIZUKU -> startShizukuProcess(cmd)
                        else -> null
                    }
                    if (startedProc == null) return false

                    // Verify daemon actually initialized (prints "READY") before trusting it;
                    // if app_process fails on a ROM, return false so we fall back to `input -d`.
                    var ready = false
                    val readerThread = Thread {
                        runCatching {
                            val br = BufferedReader(InputStreamReader(startedProc.inputStream))
                            val first = br.readLine()
                            if (first != null && first.contains("READY")) {
                                ready = true
                            }
                        }
                    }
                    readerThread.start()
                    readerThread.join(1800L)
                    if (!ready) {
                        Log.w(TAG, "TouchDaemon did not report READY — falling back to shell input")
                        runCatching { startedProc.destroy() }
                        injectorProcess = null
                        injectorWriter = null
                        return false
                    }

                    injectorProcess = startedProc
                    writer = BufferedWriter(OutputStreamWriter(startedProc.outputStream))
                    injectorWriter = writer
                }
                writer.write(line)
                writer.newLine()
                writer.flush()
                return true
            } catch (e: Exception) {
                Log.w(TAG, "TouchDaemon error: ${e.message}")
                runCatching { injectorProcess?.destroy() }
                injectorProcess = null
                injectorWriter = null
                return false
            }
        }
    }

    private fun startShizukuProcess(command: String): Process? {
        return runCatching {
            val newProcess = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            newProcess.isAccessible = true
            newProcess.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
        }.getOrNull()
    }

    suspend fun injectTap(displayId: Int, x: Float, y: Float) = withContext(Dispatchers.IO) {
        val ix = x.toInt().coerceAtLeast(1)
        val iy = y.toInt().coerceAtLeast(1)
        if (sendToTouchDaemon("tap $displayId $ix $iy")) return@withContext
        val (code, _) = execShell("input -d $displayId tap $ix $iy")
        if (code != 0) {
            execShell("input touchscreen tap $ix $iy")
        }
    }

    suspend fun injectSwipe(displayId: Int, x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Int = 220) = withContext(Dispatchers.IO) {
        val ix1 = x1.toInt().coerceAtLeast(1)
        val iy1 = y1.toInt().coerceAtLeast(1)
        val ix2 = x2.toInt().coerceAtLeast(1)
        val iy2 = y2.toInt().coerceAtLeast(1)
        if (sendToTouchDaemon("swipe $displayId $ix1 $iy1 $ix2 $iy2 $durationMs")) return@withContext
        val (code, _) = execShell("input -d $displayId swipe $ix1 $iy1 $ix2 $iy2 $durationMs")
        if (code != 0) {
            execShell("input touchscreen swipe $ix1 $iy1 $ix2 $iy2 $durationMs")
        }
    }

    suspend fun injectKeyEvent(displayId: Int, keyCode: Int) = withContext(Dispatchers.IO) {
        if (sendToTouchDaemon("key $displayId $keyCode")) return@withContext
        val (code, _) = execShell("input -d $displayId keyevent $keyCode")
        if (code != 0) {
            execShell("input keyevent $keyCode")
        }
    }

    suspend fun injectText(displayId: Int, text: String) {
        if (text.isEmpty()) return
        // Single-quote safely for sh while converting spaces to %s for Android's `input text`
        val safeArg = text
            .replace("\r", "")
            .replace("\n", "")
            .replace(" ", "%s")
            .replace("'", "'\\''")
        val (code, _) = execShell("input -d $displayId text '$safeArg'")
        if (code != 0) {
            execShell("input text '$safeArg'")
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
