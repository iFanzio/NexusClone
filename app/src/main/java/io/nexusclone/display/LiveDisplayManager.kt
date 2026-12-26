package io.nexusclone.display

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.view.KeyEvent
import io.nexusclone.controls.ControlsBridge
import io.nexusclone.data.ActivityLogStore
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.ControlsMode
import io.nexusclone.data.DisplayPreset
import io.nexusclone.data.LiveSessionState
import io.nexusclone.data.LogEventType
import io.nexusclone.data.NexusPrefs
import io.nexusclone.engine.CloneEngineManager
import io.nexusclone.recovery.AutoRecoveryEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

object LiveDisplayManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private data class ActiveHolder(
        val virtualDisplay: VirtualDisplay,
        val imageReader: ImageReader,
        val handlerThread: HandlerThread
    )

    private val holders = ConcurrentHashMap<String, ActiveHolder>()
    private val autoClickJobs = ConcurrentHashMap<String, Job>()
    private val _sessions = MutableStateFlow<Map<String, LiveSessionState>>(emptyMap())
    val sessions: StateFlow<Map<String, LiveSessionState>> = _sessions.asStateFlow()

    private val _batchStatus = MutableStateFlow<String?>(null)
    val batchStatus: StateFlow<String?> = _batchStatus.asStateFlow()

    private var batchJob: Job? = null

    suspend fun startSession(
        context: Context,
        instance: CloneInstance,
        preset: DisplayPreset = NexusPrefs(context).defaultDisplayPreset,
        deepLink: String? = null
    ): Boolean {
        val prefs = NexusPrefs(context)
        val key = instance.instanceKey

        // Optional foreground fallback if user enabled it or controls bridge is disconnected
        if (prefs.preferForegroundFallback || ControlsBridge.activeMode.value == ControlsMode.NONE) {
            val ok = CloneEngineManager.launchForeground(instance.packageName, instance.userId, deepLink)
            if (ok) {
                updateSession(
                    LiveSessionState(
                        instanceKey = key,
                        packageName = instance.packageName,
                        userId = instance.userId,
                        label = instance.displayLabel,
                        displayId = -1,
                        isRunning = true,
                        preset = preset,
                        statusText = "FOREGROUND"
                    )
                )
            }
            return ok
        }

        // Stop any stale virtual display for this instance first
        releaseDisplayOnly(key)

        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        if (dm == null) {
            ActivityLogStore.log(LogEventType.SESSION, "DisplayManager unavailable", key, instance.displayLabel, isError = true)
            return false
        }

        val width = preset.width
        val height = preset.height
        val thread = HandlerThread("vd-$key").apply { start() }
        val handler = Handler(thread.looper)
        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)

        val flags = DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC or
            DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION or
            DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY

        val vd = runCatching {
            dm.createVirtualDisplay("nexus_$key", width, height, preset.dpi, reader.surface, flags)
        }.getOrNull()

        if (vd == null) {
            reader.close()
            thread.quitSafely()
            ActivityLogStore.log(
                LogEventType.SESSION,
                "VirtualDisplay rejected by Android — falling back to foreground",
                key,
                instance.displayLabel,
                isError = true
            )
            return CloneEngineManager.launchForeground(instance.packageName, instance.userId, deepLink)
        }

        val displayId = vd.display?.displayId ?: -1
        holders[key] = ActiveHolder(vd, reader, thread)

        var lastCaptureMs = 0L
        val minFrameIntervalMs = (1000L / preset.fps.coerceAtLeast(1))

        reader.setOnImageAvailableListener({ r ->
            val now = System.currentTimeMillis()
            val image = runCatching { r.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
            try {
                if (now - lastCaptureMs < minFrameIntervalMs) return@setOnImageAvailableListener
                lastCaptureMs = now
                val plane = image.planes.firstOrNull() ?: return@setOnImageAvailableListener
                val buffer = plane.buffer
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * width
                val bmp = Bitmap.createBitmap(
                    width + rowPadding / pixelStride,
                    height,
                    Bitmap.Config.ARGB_8888
                )
                bmp.copyPixelsFromBuffer(buffer)
                val cropped = if (bmp.width != width) {
                    Bitmap.createBitmap(bmp, 0, 0, width, height).also { bmp.recycle() }
                } else {
                    bmp
                }
                val hash = computeFastHash(cropped)
                val prev = _sessions.value[key]
                val changedMs = if (prev != null && prev.lastFrameHash == hash) prev.lastFrameChangeMs else now
                if (prev != null) {
                    updateSession(
                        prev.copy(
                            lastFrame = cropped,
                            lastFrameHash = hash,
                            lastFrameChangeMs = changedMs,
                            statusText = "LIVE · D$displayId"
                        )
                    )
                }
            } catch (_: Throwable) {
            } finally {
                image.close()
            }
        }, handler)

        updateSession(
            LiveSessionState(
                instanceKey = key,
                packageName = instance.packageName,
                userId = instance.userId,
                label = instance.displayLabel,
                displayId = displayId,
                isRunning = true,
                preset = preset,
                statusText = "STARTING · D$displayId"
            )
        )

        LiveSessionService.ensureRunning(context)
        // Launch directly onto the VirtualDisplay via BActivityManager (with setLaunchDisplayId)
        // and also trigger the ControlsBridge gateway so Android marks the VirtualDisplay active.
        val directLaunched = CloneEngineManager.launchOnDisplay(
            packageName = instance.packageName,
            userId = instance.userId,
            displayId = displayId,
            deepLinkUri = deepLink
        )
        val gatewayLaunched = if (!directLaunched) {
            ControlsBridge.launchGatewayOnDisplay(
                hostPackage = context.packageName,
                displayId = displayId,
                targetPkg = instance.packageName,
                userId = instance.userId,
                deepLink = deepLink
            )
        } else {
            true
        }
        val launched = directLaunched || gatewayLaunched
        ActivityLogStore.log(
            LogEventType.SESSION,
            if (launched) "Started live session on Display #$displayId" else "Launch failed on Display #$displayId",
            key,
            instance.displayLabel,
            isError = !launched
        )
        return launched
    }

    fun stopSession(context: Context, instanceKey: String) {
        stopAutoClick(instanceKey)
        val state = _sessions.value[instanceKey]
        releaseDisplayOnly(instanceKey)
        if (state != null) {
            CloneEngineManager.stopInstance(state.packageName, state.userId)
        }
        val next = _sessions.value.toMutableMap()
        next.remove(instanceKey)
        _sessions.value = next
        if (next.isEmpty()) {
            LiveSessionService.stop(context)
        }
    }

    fun stopAllSessions(context: Context) {
        cancelBatch()
        _sessions.value.keys.toList().forEach { key ->
            stopSession(context, key)
        }
    }

    suspend fun retryPreview(context: Context, instanceKey: String) {
        val cur = _sessions.value[instanceKey] ?: return
        ActivityLogStore.log(LogEventType.SESSION, "Retrying live preview surface", instanceKey, cur.label)
        val dummy = CloneInstance(
            packageName = cur.packageName,
            userId = cur.userId,
            appName = cur.label,
            versionName = "",
            isRunning = true,
            isRobloxVariant = CloneEngineManager.isRobloxPackage(cur.packageName)
        )
        startSession(context, dummy, cur.preset)
    }

    fun toggleControlMode(instanceKey: String) {
        val cur = _sessions.value[instanceKey] ?: return
        updateSession(cur.copy(controlModeEnabled = !cur.controlModeEnabled))
    }

    fun toggleRotation(instanceKey: String) {
        val cur = _sessions.value[instanceKey] ?: return
        val rotated = !cur.isLandscape
        val holder = holders[instanceKey]
        if (holder != null) {
            val w = if (rotated) cur.preset.height else cur.preset.width
            val h = if (rotated) cur.preset.width else cur.preset.height
            runCatching { holder.virtualDisplay.resize(w, h, cur.preset.dpi) }
        }
        updateSession(cur.copy(isLandscape = rotated))
    }

    fun sendTap(instanceKey: String, normX: Float, normY: Float) {
        val cur = _sessions.value[instanceKey] ?: return
        if (!cur.controlModeEnabled || cur.displayId < 0) return
        val w = if (cur.isLandscape) cur.preset.height else cur.preset.width
        val h = if (cur.isLandscape) cur.preset.width else cur.preset.height
        scope.launch {
            ControlsBridge.injectTap(cur.displayId, normX * w, normY * h)
        }
    }

    fun sendSwipe(instanceKey: String, x1: Float, y1: Float, x2: Float, y2: Float) {
        val cur = _sessions.value[instanceKey] ?: return
        if (!cur.controlModeEnabled || cur.displayId < 0) return
        val w = if (cur.isLandscape) cur.preset.height else cur.preset.width
        val h = if (cur.isLandscape) cur.preset.width else cur.preset.height
        scope.launch {
            ControlsBridge.injectSwipe(cur.displayId, x1 * w, y1 * h, x2 * w, y2 * h)
        }
    }

    fun sendBack(instanceKey: String) {
        val cur = _sessions.value[instanceKey] ?: return
        if (cur.displayId < 0) return
        scope.launch { ControlsBridge.injectKeyEvent(cur.displayId, KeyEvent.KEYCODE_BACK) }
    }

    fun sendText(instanceKey: String, text: String) {
        val cur = _sessions.value[instanceKey] ?: return
        if (cur.displayId < 0 || text.isEmpty()) return
        scope.launch { ControlsBridge.injectText(cur.displayId, text) }
    }

    fun sendEnter(instanceKey: String) {
        val cur = _sessions.value[instanceKey] ?: return
        if (cur.displayId < 0) return
        scope.launch { ControlsBridge.injectKeyEvent(cur.displayId, KeyEvent.KEYCODE_ENTER) }
    }

    fun sendBackspace(instanceKey: String) {
        val cur = _sessions.value[instanceKey] ?: return
        if (cur.displayId < 0) return
        scope.launch { ControlsBridge.injectKeyEvent(cur.displayId, KeyEvent.KEYCODE_DEL) }
    }

    // --- Built-in Per-Session Auto Clicker ---
    fun setAutoClickTarget(instanceKey: String, normX: Float, normY: Float) {
        val cur = _sessions.value[instanceKey] ?: return
        updateSession(
            cur.copy(
                autoClickX = normX.coerceIn(0.02f, 0.98f),
                autoClickY = normY.coerceIn(0.02f, 0.98f)
            )
        )
    }

    fun setAutoClickInterval(instanceKey: String, intervalMs: Long) {
        val cur = _sessions.value[instanceKey] ?: return
        updateSession(cur.copy(autoClickIntervalMs = intervalMs.coerceIn(100L, 600_000L)))
    }

    fun toggleAutoClick(instanceKey: String) {
        val cur = _sessions.value[instanceKey] ?: return
        if (cur.autoClickEnabled) {
            stopAutoClick(instanceKey)
        } else {
            startAutoClick(instanceKey)
        }
    }

    fun startAutoClick(instanceKey: String) {
        val cur = _sessions.value[instanceKey] ?: return
        if (cur.displayId < 0) return
        autoClickJobs.remove(instanceKey)?.cancel()
        updateSession(cur.copy(autoClickEnabled = true))
        ActivityLogStore.log(
            LogEventType.SESSION,
            "Auto Clicker started (${cur.autoClickIntervalMs}ms interval)",
            instanceKey,
            cur.label
        )
        autoClickJobs[instanceKey] = scope.launch {
            while (isActive) {
                val latest = _sessions.value[instanceKey] ?: break
                if (!latest.autoClickEnabled || latest.displayId < 0) break
                val w = if (latest.isLandscape) latest.preset.height else latest.preset.width
                val h = if (latest.isLandscape) latest.preset.width else latest.preset.height
                ControlsBridge.injectTap(latest.displayId, latest.autoClickX * w, latest.autoClickY * h)
                delay(latest.autoClickIntervalMs.coerceAtLeast(100L))
            }
        }
    }

    fun stopAutoClick(instanceKey: String) {
        autoClickJobs.remove(instanceKey)?.cancel()
        val cur = _sessions.value[instanceKey] ?: return
        if (cur.autoClickEnabled) {
            updateSession(cur.copy(autoClickEnabled = false))
            ActivityLogStore.log(LogEventType.SESSION, "Auto Clicker stopped", instanceKey, cur.label)
        }
    }

    fun startAllStaggered(context: Context, instances: List<CloneInstance>) {
        cancelBatch()
        val stopped = instances.filter { !_sessions.value.containsKey(it.instanceKey) }
        if (stopped.isEmpty()) return
        batchJob = scope.launch {
            AutoRecoveryEngine.setBatchRunning(true)
            try {
                stopped.forEachIndexed { idx, inst ->
                    if (!isActive) return@launch
                    _batchStatus.value = "Starting ${inst.displayLabel} (${idx + 1}/${stopped.size})..."
                    startSession(context, inst)
                    if (inst.isRobloxVariant) {
                        val target = AutoRecoveryEngine.resolveRejoinLink(context, inst.instanceKey)
                        if (!target.isNullOrBlank()) {
                            delay(10_000L)
                            if (!isActive) return@launch
                            _batchStatus.value = "Rejoining target for ${inst.displayLabel}..."
                            AutoRecoveryEngine.dispatchRejoin(context, inst, target)
                        }
                    }
                    if (idx < stopped.lastIndex) {
                        delay(10_000L)
                    }
                }
            } finally {
                _batchStatus.value = null
                AutoRecoveryEngine.setBatchRunning(false)
            }
        }
    }

    fun restartRunningStaggered(context: Context, instances: List<CloneInstance>) {
        val runningKeys = _sessions.value.keys.toSet()
        val runningInstances = instances.filter { it.instanceKey in runningKeys }
        if (runningInstances.isEmpty()) return
        cancelBatch()
        batchJob = scope.launch {
            AutoRecoveryEngine.setBatchRunning(true)
            try {
                runningInstances.forEachIndexed { idx, inst ->
                    if (!isActive) return@launch
                    _batchStatus.value = "Restarting ${inst.displayLabel} (${idx + 1}/${runningInstances.size})..."
                    stopSession(context, inst.instanceKey)
                    delay(1500L)
                    startSession(context, inst)
                    if (inst.isRobloxVariant) {
                        val target = AutoRecoveryEngine.resolveRejoinLink(context, inst.instanceKey)
                        if (!target.isNullOrBlank()) {
                            delay(10_000L)
                            if (!isActive) return@launch
                            AutoRecoveryEngine.dispatchRejoin(context, inst, target)
                        }
                    }
                    if (idx < runningInstances.lastIndex) {
                        delay(10_000L)
                    }
                }
            } finally {
                _batchStatus.value = null
                AutoRecoveryEngine.setBatchRunning(false)
            }
        }
    }

    fun cancelBatch() {
        batchJob?.cancel()
        batchJob = null
        _batchStatus.value = null
        AutoRecoveryEngine.setBatchRunning(false)
    }

    internal fun updateSession(state: LiveSessionState) {
        val next = _sessions.value.toMutableMap()
        next[state.instanceKey] = state
        _sessions.value = next
    }

    private fun releaseDisplayOnly(key: String) {
        holders.remove(key)?.let { h ->
            runCatching { h.virtualDisplay.release() }
            runCatching { h.imageReader.close() }
            runCatching { h.handlerThread.quitSafely() }
        }
    }

    private fun computeFastHash(bmp: Bitmap): Long {
        var hash = 1125899906842597L
        val stepX = (bmp.width / 16).coerceAtLeast(1)
        val stepY = (bmp.height / 16).coerceAtLeast(1)
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                hash = 31L * hash + (bmp.getPixel(x, y) and 0xF0F0F0)
                x += stepX
            }
            y += stepY
        }
        return hash
    }
}
