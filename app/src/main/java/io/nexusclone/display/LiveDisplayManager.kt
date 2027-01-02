package io.nexusclone.display

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.graphics.Point
import android.hardware.HardwareBuffer
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.view.KeyEvent
import android.view.Surface
import io.nexusclone.controls.ControlsBridge
import io.nexusclone.data.ActivityLogStore
import io.nexusclone.data.AutoClickPoint
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.ControlsMode
import io.nexusclone.data.CpuLimitLevel
import io.nexusclone.data.DisplayPreset
import io.nexusclone.data.InstanceSettings
import io.nexusclone.data.InstanceStatus
import io.nexusclone.data.LiveSessionState
import io.nexusclone.data.LogEventType
import io.nexusclone.data.NexusPrefs
import io.nexusclone.data.RamTrimLevel
import io.nexusclone.data.ResolvedDisplaySpec
import io.nexusclone.data.SessionLightMode
import io.nexusclone.engine.AxiomPerformanceEngine
import io.nexusclone.engine.CloneEngineManager
import io.nexusclone.engine.SystemTelemetry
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
        var imageReader: ImageReader,
        val handlerThread: HandlerThread,
        val handler: Handler
    )

    private val holders = ConcurrentHashMap<String, ActiveHolder>()
    private val autoClickJobs = ConcurrentHashMap<String, Job>()
    private val autoJoinJobs = ConcurrentHashMap<String, Job>()
    private val manualRotationUntilMs = ConcurrentHashMap<String, Long>()
    private val _sessions = MutableStateFlow<Map<String, LiveSessionState>>(emptyMap())
    val sessions: StateFlow<Map<String, LiveSessionState>> = _sessions.asStateFlow()

    private val _batchStatus = MutableStateFlow<String?>(null)
    val batchStatus: StateFlow<String?> = _batchStatus.asStateFlow()

    private var batchJob: Job? = null

    suspend fun startSession(
        context: Context,
        instance: CloneInstance,
        preset: DisplayPreset = NexusPrefs(context).defaultDisplayPreset,
        deepLink: String? = null,
        landscape: Boolean = false,
        triggerAutoJoin: Boolean = true
    ): Boolean {
        val prefs = NexusPrefs(context)
        val spec = prefs.resolveDisplaySpec(preset)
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
                        isLandscape = landscape,
                        preset = preset,
                        spec = spec,
                        statusText = "Foreground"
                    )
                )
                if (triggerAutoJoin && deepLink.isNullOrBlank()) {
                    scheduleAutoJoinIfEnabled(context.applicationContext, instance, -1)
                }
            }
            return ok
        }

        // Stop any stale virtual display for this instance first
        autoJoinJobs.remove(key)?.cancel()
        releaseDisplayOnly(key)

        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        if (dm == null) {
            ActivityLogStore.log(LogEventType.SESSION, "DisplayManager unavailable", key, instance.displayLabel, isError = true)
            return false
        }

        val width = if (landscape) spec.height else spec.width
        val height = if (landscape) spec.width else spec.height
        val thread = HandlerThread("vd-$key").apply { start() }
        val handler = Handler(thread.looper)
        val reader = createFrameReader(context.applicationContext, key, width, height, spec.fps, handler)

        val baseFlags = DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC or
            DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION or
            DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY
        // On Android 12+ (API 31+), declare interactive touch + rotation flags so SurfaceFlinger
        // keeps composing Vulkan/GLES SurfaceViews (Roblox 3D) instead of stalling after splash.
        val modernFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            baseFlags or (1 shl 6) or (1 shl 7) // SUPPORTS_TOUCH | ROTATES_WITH_CONTENT
        } else {
            baseFlags
        }

        val vd = runCatching {
            dm.createVirtualDisplay("nexus_$key", width, height, spec.dpi, reader.surface, modernFlags)
        }.getOrNull() ?: runCatching {
            dm.createVirtualDisplay("nexus_$key", width, height, spec.dpi, reader.surface, baseFlags)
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
        holders[key] = ActiveHolder(vd, reader, thread, handler)

        val instSettings = prefs.loadInstanceSettings(key)
        // Apply Axiom FastFlags (`ClientAppSettings.json`) BEFORE launching Roblox
        if (instSettings.fastFlagsEnabled || instSettings.headlessEnabled) {
            AxiomPerformanceEngine.applyFastFlagsForClone(
                packageName = instance.packageName,
                userId = instance.userId,
                mode = instSettings.lightMode,
                fpsLimit = instSettings.fpsLimit,
                headlessRenderFlags = instSettings.headlessEnabled
            )
        }
        val prevRestartCount = _sessions.value[key]?.restartCount ?: 0
        val recCfg = prefs.loadRecoveryConfig()
        val initialPoints = if (recCfg.shareAutoClickPoints && recCfg.sharedAutoClickPoints.isNotEmpty()) {
            recCfg.sharedAutoClickPoints
        } else {
            listOf(AutoClickPoint(0.5f, 0.5f, "Point 1"))
        }

        updateSession(
            LiveSessionState(
                instanceKey = key,
                packageName = instance.packageName,
                userId = instance.userId,
                label = instance.displayLabel,
                displayId = displayId,
                isRunning = true,
                isLandscape = landscape,
                preset = preset,
                spec = spec,
                memoryMb = SystemTelemetry.sampleCloneRamMb(context, instance.userId),
                statusText = "Starting",
                instanceStatus = InstanceStatus.STARTING,
                autoClickPoints = initialPoints,
                autoClickX = initialPoints.first().x,
                autoClickY = initialPoints.first().y,
                autoClickIntervalMs = recCfg.sharedAutoClickIntervalMs,
                shareAutoClickAll = recCfg.shareAutoClickPoints,
                safeAutoTap = recCfg.safeAutoTapEnabled,
                cpuLimit = instSettings.cpuLimit,
                muteAudio = instSettings.muteAudio,
                lightMode = instSettings.lightMode,
                headlessEnabled = instSettings.headlessEnabled,
                isHeadlessActive = false,
                ramTrimLevel = instSettings.ramTrimLevel,
                fpsLimit = instSettings.fpsLimit,
                fastFlagsEnabled = instSettings.fastFlagsEnabled,
                restartCount = prevRestartCount,
                lastUserTouchMs = System.currentTimeMillis()
            )
        )
        if (instSettings.cpuLimit != CpuLimitLevel.OFF) {
            scope.launch {
                delay(2500L)
                applyCpuLimitShell(context.packageName, instance.userId, instSettings.cpuLimit)
            }
        }
        if (instSettings.muteAudio) {
            scope.launch {
                delay(1500L)
                applyMuteAudioShell(context.packageName, true)
            }
        }

        LiveSessionService.ensureRunning(context)

        // Let SurfaceFlinger finish registering the new VirtualDisplay before binding the activity
        delay(450L)

        // Launch via ControlsBridge (`am start --display <id>`) FIRST so Android binds the task
        // to the VirtualDisplay instead of jumping to display 0 on restart.
        val gatewayLaunched = ControlsBridge.launchGatewayOnDisplay(
            hostPackage = context.packageName,
            displayId = displayId,
            targetPkg = instance.packageName,
            userId = instance.userId,
            deepLink = deepLink
        )
        val launched = if (gatewayLaunched) {
            true
        } else {
            CloneEngineManager.launchOnDisplay(
                packageName = instance.packageName,
                userId = instance.userId,
                displayId = displayId,
                deepLinkUri = deepLink
            )
        }

        ActivityLogStore.log(
            LogEventType.SESSION,
            if (launched) "Started live session on Display #$displayId" else "Launch failed on Display #$displayId",
            key,
            instance.displayLabel,
            isError = !launched
        )

        if (launched && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            scope.launch {
                delay(1200L)
                ControlsBridge.injectKeyEvent(displayId, KeyEvent.KEYCODE_WAKEUP)
            }
        }

        if (launched && triggerAutoJoin && deepLink.isNullOrBlank()) {
            scheduleAutoJoinIfEnabled(context.applicationContext, instance, displayId)
        }

        return launched
    }

    private fun createFrameReader(
        appContext: Context,
        key: String,
        width: Int,
        height: Int,
        fps: Int,
        handler: Handler
    ): ImageReader {
        // Use 4-buffer GPU+CPU HardwareBuffer on Android 10–16 so Vulkan/GLES 3D SurfaceViews
        // never deadlock after the white splash screen; fallback cleanly on Android 8–9.
        val reader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                ImageReader.newInstance(
                    width,
                    height,
                    PixelFormat.RGBA_8888,
                    4,
                    HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or HardwareBuffer.USAGE_CPU_READ_OFTEN
                )
            }.getOrNull() ?: ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 4)
        } else {
            ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 4)
        }
        var lastCaptureMs = 0L
        var lastMemSampleMs = 0L
        var lastTrimMs = 0L
        var lastOrientCheckMs = 0L
        val minFrameIntervalMs = (1000L / fps.coerceAtLeast(1))

        reader.setOnImageAvailableListener({ r ->
            val now = System.currentTimeMillis()
            val image = runCatching { r.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
            try {
                val prevBefore = _sessions.value[key]
                // True Headless Mode: drop frames with 0% bitmap/GPU copy cost while scripts keep running!
                if (prevBefore != null && prevBefore.headlessEnabled) {
                    val idleElapsed = now - maxOf(prevBefore.lastUserTouchMs, prevBefore.startedAtMs)
                    if (!prevBefore.isHeadlessActive && prevBefore.instanceStatus == InstanceStatus.IN_GAME && idleElapsed >= 20_000L) {
                        updateSession(prevBefore.copy(isHeadlessActive = true, statusText = "Headless · ${prevBefore.memoryMb} MB"))
                    }
                    if (_sessions.value[key]?.isHeadlessActive == true) {
                        // Still sample RAM & trim memory periodically even while Headless!
                        if (now - lastMemSampleMs >= 6000L) {
                            lastMemSampleMs = now
                            val memMb = SystemTelemetry.sampleCloneRamMb(appContext, prevBefore.userId)
                            updateSession(prevBefore.copy(isHeadlessActive = true, memoryMb = memMb, statusText = "Headless · $memMb MB"))
                            if (prevBefore.ramTrimLevel != RamTrimLevel.OFF && memMb >= prevBefore.ramTrimLevel.thresholdMb && now - lastTrimMs >= 20_000L) {
                                lastTrimMs = now
                                scope.launch { AxiomPerformanceEngine.trimCloneMemory(appContext, prevBefore.userId, prevBefore.ramTrimLevel) }
                            }
                        }
                        return@setOnImageAvailableListener
                    }
                }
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
                val croppedRaw = if (bmp.width != width) {
                    Bitmap.createBitmap(bmp, 0, 0, width, height).also { bmp.recycle() }
                } else {
                    bmp
                }

                val finalBmp = cropLetterboxIfRotated(key, croppedRaw)
                val hash = computeFastHash(finalBmp)
                val prev = _sessions.value[key]
                val changedMs = if (prev != null && prev.lastFrameHash == hash) prev.lastFrameChangeMs else now
                if (prev != null) {
                    var sampledNow = false
                    val memMb = if (now - lastMemSampleMs >= 4000L) {
                        lastMemSampleMs = now
                        sampledNow = true
                        SystemTelemetry.sampleCloneRamMb(appContext, prev.userId)
                    } else {
                        prev.memoryMb
                    }
                    updateSession(
                        prev.copy(
                            lastFrame = finalBmp,
                            lastFrameHash = hash,
                            lastFrameChangeMs = changedMs,
                            memoryMb = memMb,
                            instanceStatus = if (prev.instanceStatus == InstanceStatus.STARTING || prev.instanceStatus == InstanceStatus.JOINING) {
                                InstanceStatus.IN_GAME
                            } else {
                                prev.instanceStatus
                            },
                            statusText = if (memMb > 0) "Live · $memMb MB" else "Live"
                        )
                    )

                    if (sampledNow && prev.ramTrimLevel != RamTrimLevel.OFF &&
                        memMb >= prev.ramTrimLevel.thresholdMb && now - lastTrimMs >= 20_000L
                    ) {
                        lastTrimMs = now
                        scope.launch { AxiomPerformanceEngine.trimCloneMemory(appContext, prev.userId, prev.ramTrimLevel) }
                    }

                    // Auto-landscape detection when joining a game (throttled to every 1.5s)
                    if (!prev.isLandscape && now - lastOrientCheckMs >= 1500L && now >= (manualRotationUntilMs[key] ?: 0L)) {
                        lastOrientCheckMs = now
                        val disp = holders[key]?.virtualDisplay?.display
                        var wantsLandscape = false
                        if (disp != null) {
                            val rot = runCatching { disp.rotation }.getOrDefault(Surface.ROTATION_0)
                            val pt = Point()
                            runCatching { disp.getRealSize(pt) }
                            if (rot == Surface.ROTATION_90 || rot == Surface.ROTATION_270 || pt.x > pt.y) {
                                wantsLandscape = true
                            }
                        }
                        if (!wantsLandscape && sampledNow && CloneEngineManager.isRobloxPackage(prev.packageName) &&
                            now - prev.startedAtMs >= 8000L
                        ) {
                            val logState = io.nexusclone.recovery.RobloxLogInspector
                                .inspectCloneLog(prev.packageName, prev.userId, minModifiedMs = prev.startedAtMs)
                            if (logState?.status == InstanceStatus.IN_GAME) {
                                wantsLandscape = true
                            }
                        }
                        if (wantsLandscape) {
                            scope.launch { setLandscape(appContext, key, landscape = true, manual = false) }
                        }
                    }
                }
            } catch (_: Throwable) {
            } finally {
                image.close()
            }
        }, handler)
        return reader
    }

    private fun scheduleAutoJoinIfEnabled(context: Context, instance: CloneInstance, displayId: Int) {
        val cfg = NexusPrefs(context).loadRecoveryConfig()
        if (!cfg.autoJoinOnLaunch) return
        val key = instance.instanceKey
        autoJoinJobs.remove(key)?.cancel()
        autoJoinJobs[key] = scope.launch {
            val joinUri = AutoRecoveryEngine.resolveAutoJoinLink(context, key) ?: return@launch
            val waitSec = cfg.autoJoinDelaySeconds.coerceIn(2, 30)
            ActivityLogStore.log(
                LogEventType.SESSION,
                "Auto-Join scheduled in ${waitSec}s -> $joinUri",
                key,
                instance.displayLabel
            )
            delay(waitSec * 1000L)
            if (!isActive) return@launch
            dispatchDeepLinkToSession(context, instance.packageName, instance.userId, displayId, joinUri)
        }
    }

    suspend fun joinTargetOnSession(context: Context, instanceKey: String): Boolean {
        val cur = _sessions.value[instanceKey] ?: return false
        val joinUri = AutoRecoveryEngine.resolveAutoJoinLink(context, instanceKey) ?: return false
        ActivityLogStore.log(
            LogEventType.SESSION,
            "Joining target -> $joinUri",
            instanceKey,
            cur.label
        )
        return dispatchDeepLinkToSession(context, cur.packageName, cur.userId, cur.displayId, joinUri)
    }

    fun joinAllRunningNow(context: Context) {
        val keys = _sessions.value.keys.toList()
        if (keys.isEmpty()) return
        scope.launch {
            keys.forEachIndexed { idx, key ->
                joinTargetOnSession(context.applicationContext, key)
                if (idx < keys.lastIndex) delay(2500L)
            }
        }
    }

    private suspend fun dispatchDeepLinkToSession(
        context: Context,
        packageName: String,
        userId: Int,
        displayId: Int,
        joinUri: String
    ): Boolean {
        return if (displayId > 0 && ControlsBridge.activeMode.value != ControlsMode.NONE) {
            val ok = ControlsBridge.launchGatewayOnDisplay(
                hostPackage = context.packageName,
                displayId = displayId,
                targetPkg = packageName,
                userId = userId,
                deepLink = joinUri
            )
            if (ok) true else CloneEngineManager.launchOnDisplay(packageName, userId, displayId, joinUri)
        } else {
            CloneEngineManager.launchForeground(packageName, userId, joinUri)
        }
    }

    fun stopSession(context: Context, instanceKey: String) {
        stopAutoClick(instanceKey)
        autoJoinJobs.remove(instanceKey)?.cancel()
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
        startSession(context, dummy, cur.preset, landscape = cur.isLandscape, triggerAutoJoin = false)
    }

    fun toggleControlMode(instanceKey: String) {
        val cur = _sessions.value[instanceKey] ?: return
        updateSession(cur.copy(controlModeEnabled = !cur.controlModeEnabled))
    }

    fun toggleRotation(context: Context, instanceKey: String) {
        val cur = _sessions.value[instanceKey] ?: return
        setLandscape(context, instanceKey, landscape = !cur.isLandscape, manual = true)
    }

    fun setLandscape(context: Context, instanceKey: String, landscape: Boolean, manual: Boolean = false) {
        val cur = _sessions.value[instanceKey] ?: return
        if (manual) {
            manualRotationUntilMs[instanceKey] = System.currentTimeMillis() + 20_000L
        }
        if (cur.isLandscape == landscape) return
        val holder = holders[instanceKey]
        if (holder != null) {
            val newW = if (landscape) cur.spec.height else cur.spec.width
            val newH = if (landscape) cur.spec.width else cur.spec.height
            runCatching {
                val oldReader = holder.imageReader
                val newReader = createFrameReader(context.applicationContext, instanceKey, newW, newH, cur.spec.fps, holder.handler)
                holder.virtualDisplay.resize(newW, newH, cur.spec.dpi)
                holder.virtualDisplay.surface = newReader.surface
                holder.imageReader = newReader
                oldReader.close()
            }
        }
        updateSession(cur.copy(isLandscape = landscape))
    }

    private fun getLogicalDisplaySize(instanceKey: String, cur: LiveSessionState): Pair<Float, Float> {
        val display = holders[instanceKey]?.virtualDisplay?.display
        if (display != null) {
            val pt = Point()
            runCatching { display.getRealSize(pt) }
            if (pt.x > 0 && pt.y > 0) {
                return pt.x.toFloat() to pt.y.toFloat()
            }
        }
        val w = (if (cur.isLandscape) cur.preset.height else cur.preset.width).toFloat()
        val h = (if (cur.isLandscape) cur.preset.width else cur.preset.height).toFloat()
        return w to h
    }

    private fun cropLetterboxIfRotated(instanceKey: String, bmp: Bitmap): Bitmap {
        val display = holders[instanceKey]?.virtualDisplay?.display ?: return bmp
        val pt = Point()
        runCatching { display.getRealSize(pt) }
        val logicalW = pt.x
        val logicalH = pt.y
        if (logicalW <= 0 || logicalH <= 0) return bmp

        val physLandscape = bmp.width > bmp.height
        val logicalLandscape = logicalW > logicalH
        if (physLandscape == logicalLandscape) return bmp

        // Guest rotated 90/270 deg inside the VirtualDisplay; compute the centered fitted content rect
        val scale = minOf(bmp.width.toFloat() / logicalW, bmp.height.toFloat() / logicalH)
        val drawnW = (logicalW * scale).toInt().coerceIn(1, bmp.width)
        val drawnH = (logicalH * scale).toInt().coerceIn(1, bmp.height)
        val offX = ((bmp.width - drawnW) / 2).coerceAtLeast(0)
        val offY = ((bmp.height - drawnH) / 2).coerceAtLeast(0)
        return runCatching {
            Bitmap.createBitmap(bmp, offX, offY, drawnW, drawnH).also { bmp.recycle() }
        }.getOrDefault(bmp)
    }

    fun sendTap(instanceKey: String, normX: Float, normY: Float) {
        val cur = _sessions.value[instanceKey] ?: return
        if (!cur.controlModeEnabled || cur.displayId < 0) return
        updateSession(cur.copy(lastUserTouchMs = System.currentTimeMillis()))
        val (w, h) = getLogicalDisplaySize(instanceKey, cur)
        scope.launch {
            ControlsBridge.injectTap(cur.displayId, normX.coerceIn(0f, 1f) * w, normY.coerceIn(0f, 1f) * h)
        }
    }

    fun sendSwipe(instanceKey: String, x1: Float, y1: Float, x2: Float, y2: Float) {
        val cur = _sessions.value[instanceKey] ?: return
        if (!cur.controlModeEnabled || cur.displayId < 0) return
        updateSession(cur.copy(lastUserTouchMs = System.currentTimeMillis()))
        val (w, h) = getLogicalDisplaySize(instanceKey, cur)
        scope.launch {
            ControlsBridge.injectSwipe(
                cur.displayId,
                x1.coerceIn(0f, 1f) * w,
                y1.coerceIn(0f, 1f) * h,
                x2.coerceIn(0f, 1f) * w,
                y2.coerceIn(0f, 1f) * h
            )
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

    fun setInstanceStatus(instanceKey: String, status: InstanceStatus) {
        val cur = _sessions.value[instanceKey] ?: return
        if (cur.instanceStatus != status) {
            updateSession(cur.copy(instanceStatus = status, statusText = status.label))
        }
    }

    fun updateSessionLabel(instanceKey: String, newLabel: String) {
        val cur = _sessions.value[instanceKey] ?: return
        updateSession(cur.copy(label = newLabel))
    }

    fun setCpuLimit(context: Context, instanceKey: String, level: CpuLimitLevel) {
        val prefs = NexusPrefs(context)
        val existing = prefs.loadInstanceSettings(instanceKey)
        prefs.saveInstanceSettings(instanceKey, existing.copy(cpuLimit = level))
        val cur = _sessions.value[instanceKey]
        if (cur != null) {
            updateSession(cur.copy(cpuLimit = level))
            scope.launch { applyCpuLimitShell(context.packageName, cur.userId, level) }
        }
    }

    fun setMuteAudio(context: Context, instanceKey: String, muted: Boolean) {
        val prefs = NexusPrefs(context)
        val existing = prefs.loadInstanceSettings(instanceKey)
        prefs.saveInstanceSettings(instanceKey, existing.copy(muteAudio = muted))
        val cur = _sessions.value[instanceKey]
        if (cur != null) {
            updateSession(cur.copy(muteAudio = muted))
        }
        val anyUnmuted = _sessions.value.values.any { !it.muteAudio }
        scope.launch { applyMuteAudioShell(context.packageName, muted && !anyUnmuted) }
    }

    fun setHeadlessMode(context: Context, instanceKey: String, enabled: Boolean) {
        val prefs = NexusPrefs(context)
        val existing = prefs.loadInstanceSettings(instanceKey)
        prefs.saveInstanceSettings(instanceKey, existing.copy(headlessEnabled = enabled))
        val cur = _sessions.value[instanceKey] ?: return
        AxiomPerformanceEngine.applyFastFlagsForClone(cur.packageName, cur.userId, cur.lightMode, cur.fpsLimit, enabled)
        updateSession(
            cur.copy(
                headlessEnabled = enabled,
                isHeadlessActive = enabled,
                lastUserTouchMs = if (enabled) 0L else System.currentTimeMillis(),
                statusText = if (enabled) "Headless · ${cur.memoryMb} MB" else "Live · ${cur.memoryMb} MB"
            )
        )
    }

    fun wakeFromHeadless(instanceKey: String) {
        val cur = _sessions.value[instanceKey] ?: return
        updateSession(
            cur.copy(
                isHeadlessActive = false,
                lastUserTouchMs = System.currentTimeMillis(),
                statusText = if (cur.memoryMb > 0) "Live · ${cur.memoryMb} MB" else "Live"
            )
        )
    }

    fun setLightMode(context: Context, instanceKey: String, mode: SessionLightMode) {
        val prefs = NexusPrefs(context)
        val existing = prefs.loadInstanceSettings(instanceKey)
        val updated = existing.copy(lightMode = mode, fpsLimit = mode.defaultFps, fastFlagsEnabled = mode != SessionLightMode.DEFAULT)
        prefs.saveInstanceSettings(instanceKey, updated)
        val cur = _sessions.value[instanceKey] ?: return
        AxiomPerformanceEngine.applyFastFlagsForClone(cur.packageName, cur.userId, mode, mode.defaultFps, cur.headlessEnabled)
        updateSession(cur.copy(lightMode = mode, fpsLimit = mode.defaultFps, fastFlagsEnabled = updated.fastFlagsEnabled))
    }

    fun setRamTrimLevel(context: Context, instanceKey: String, level: RamTrimLevel) {
        val prefs = NexusPrefs(context)
        val existing = prefs.loadInstanceSettings(instanceKey)
        prefs.saveInstanceSettings(instanceKey, existing.copy(ramTrimLevel = level))
        val cur = _sessions.value[instanceKey] ?: return
        updateSession(cur.copy(ramTrimLevel = level))
        if (level != RamTrimLevel.OFF) {
            scope.launch { AxiomPerformanceEngine.trimCloneMemory(context.applicationContext, cur.userId, level) }
        }
    }

    fun setSessionFpsLimit(context: Context, instanceKey: String, fps: Int) {
        val clamped = fps.coerceIn(5, 60)
        val prefs = NexusPrefs(context)
        val existing = prefs.loadInstanceSettings(instanceKey)
        prefs.saveInstanceSettings(instanceKey, existing.copy(fpsLimit = clamped))
        val cur = _sessions.value[instanceKey] ?: return
        AxiomPerformanceEngine.applyFastFlagsForClone(cur.packageName, cur.userId, cur.lightMode, clamped, cur.headlessEnabled)
        updateSession(cur.copy(fpsLimit = clamped))
    }

    /**
     * Axiom-style "Apply to all sessions": copies a session's performance settings
     * (Headless, Mode/FastFlags, RAM Trim, FPS Limit, CPU Limit, Mute) to every running session
     * and saves them as the global defaults for new clones.
     */
    fun applyPerformancePresetToAll(context: Context, sourceKey: String): Int {
        val src = _sessions.value[sourceKey] ?: return 0
        val prefs = NexusPrefs(context)
        prefs.defaultLightMode = src.lightMode
        prefs.globalHeadlessEnabled = src.headlessEnabled
        prefs.globalRamTrimLevel = src.ramTrimLevel
        var count = 0
        _sessions.value.values.forEach { s ->
            val updated = prefs.loadInstanceSettings(s.instanceKey).copy(
                cpuLimit = src.cpuLimit,
                muteAudio = src.muteAudio,
                lightMode = src.lightMode,
                headlessEnabled = src.headlessEnabled,
                ramTrimLevel = src.ramTrimLevel,
                fpsLimit = src.fpsLimit,
                fastFlagsEnabled = src.fastFlagsEnabled
            )
            prefs.saveInstanceSettings(s.instanceKey, updated)
            AxiomPerformanceEngine.applyFastFlagsForClone(s.packageName, s.userId, src.lightMode, src.fpsLimit, src.headlessEnabled)
            updateSession(
                s.copy(
                    cpuLimit = src.cpuLimit,
                    muteAudio = src.muteAudio,
                    lightMode = src.lightMode,
                    headlessEnabled = src.headlessEnabled,
                    isHeadlessActive = if (src.headlessEnabled) s.isHeadlessActive else false,
                    ramTrimLevel = src.ramTrimLevel,
                    fpsLimit = src.fpsLimit,
                    fastFlagsEnabled = src.fastFlagsEnabled
                )
            )
            scope.launch { applyCpuLimitShell(context.packageName, s.userId, src.cpuLimit) }
            count++
        }
        return count
    }

    private suspend fun applyCpuLimitShell(hostPkg: String, userId: Int, level: CpuLimitLevel) {
        if (ControlsBridge.activeMode.value == ControlsMode.NONE) return
        val procPattern = "${hostPkg}:p${userId}"
        ControlsBridge.execShell("for p in \$(pidof $procPattern 2>/dev/null); do renice -n ${level.niceValue} -p \$p 2>/dev/null; done")
    }

    private suspend fun applyMuteAudioShell(hostPkg: String, mute: Boolean) {
        if (ControlsBridge.activeMode.value == ControlsMode.NONE) return
        val mode = if (mute) "ignore" else "allow"
        ControlsBridge.execShell("cmd appops set $hostPkg PLAY_AUDIO $mode 2>/dev/null")
    }

    // --- Built-in Multi-Point, Shared & Safe Auto Clicker ---
    fun setAutoClickTarget(instanceKey: String, normX: Float, normY: Float) {
        val cur = _sessions.value[instanceKey] ?: return
        val nx = normX.coerceIn(0.02f, 0.98f)
        val ny = normY.coerceIn(0.02f, 0.98f)
        val updatedPts = listOf(AutoClickPoint(nx, ny, "Point 1"))
        updateSession(cur.copy(autoClickX = nx, autoClickY = ny, autoClickPoints = updatedPts))
    }

    fun addAutoClickPoint(context: Context, instanceKey: String, normX: Float, normY: Float) {
        val cur = _sessions.value[instanceKey] ?: return
        val nx = normX.coerceIn(0.02f, 0.98f)
        val ny = normY.coerceIn(0.02f, 0.98f)
        val newPoint = AutoClickPoint(nx, ny, "Point ${cur.autoClickPoints.size + 1}")
        val updatedPts = (cur.autoClickPoints + newPoint).takeLast(8)
        updateSession(
            cur.copy(
                autoClickX = updatedPts.first().x,
                autoClickY = updatedPts.first().y,
                autoClickPoints = updatedPts
            )
        )
        if (cur.shareAutoClickAll) {
            syncSharedAutoClickPoints(context, updatedPts, cur.autoClickIntervalMs)
        }
    }

    fun clearAutoClickPoints(context: Context, instanceKey: String) {
        val cur = _sessions.value[instanceKey] ?: return
        val reset = listOf(AutoClickPoint(0.5f, 0.5f, "Point 1"))
        updateSession(cur.copy(autoClickX = 0.5f, autoClickY = 0.5f, autoClickPoints = reset))
        if (cur.shareAutoClickAll) {
            syncSharedAutoClickPoints(context, reset, cur.autoClickIntervalMs)
        }
    }

    fun setShareAutoClickAll(context: Context, instanceKey: String, share: Boolean) {
        val cur = _sessions.value[instanceKey] ?: return
        val prefs = NexusPrefs(context)
        val cfg = prefs.loadRecoveryConfig()
        prefs.saveRecoveryConfig(
            cfg.copy(
                shareAutoClickPoints = share,
                sharedAutoClickPoints = cur.autoClickPoints,
                sharedAutoClickIntervalMs = cur.autoClickIntervalMs
            )
        )
        _sessions.value.values.forEach { s ->
            updateSession(
                if (share) {
                    s.copy(
                        shareAutoClickAll = true,
                        autoClickPoints = cur.autoClickPoints,
                        autoClickX = cur.autoClickPoints.firstOrNull()?.x ?: 0.5f,
                        autoClickY = cur.autoClickPoints.firstOrNull()?.y ?: 0.5f,
                        autoClickIntervalMs = cur.autoClickIntervalMs
                    )
                } else {
                    s.copy(shareAutoClickAll = false)
                }
            )
        }
    }

    fun setSafeAutoTap(context: Context, instanceKey: String, safe: Boolean) {
        val prefs = NexusPrefs(context)
        val cfg = prefs.loadRecoveryConfig()
        prefs.saveRecoveryConfig(cfg.copy(safeAutoTapEnabled = safe))
        _sessions.value.values.forEach { s ->
            updateSession(s.copy(safeAutoTap = safe))
        }
    }

    private fun syncSharedAutoClickPoints(context: Context, points: List<AutoClickPoint>, intervalMs: Long) {
        val prefs = NexusPrefs(context)
        val cfg = prefs.loadRecoveryConfig()
        prefs.saveRecoveryConfig(
            cfg.copy(
                shareAutoClickPoints = true,
                sharedAutoClickPoints = points,
                sharedAutoClickIntervalMs = intervalMs
            )
        )
        _sessions.value.values.forEach { s ->
            if (s.shareAutoClickAll) {
                updateSession(
                    s.copy(
                        autoClickPoints = points,
                        autoClickX = points.firstOrNull()?.x ?: 0.5f,
                        autoClickY = points.firstOrNull()?.y ?: 0.5f,
                        autoClickIntervalMs = intervalMs
                    )
                )
            }
        }
    }

    fun setAutoClickInterval(instanceKey: String, intervalMs: Long) {
        val cur = _sessions.value[instanceKey] ?: return
        val clamped = intervalMs.coerceIn(100L, 600_000L)
        updateSession(cur.copy(autoClickIntervalMs = clamped))
    }

    fun toggleAutoClick(instanceKey: String) {
        val cur = _sessions.value[instanceKey] ?: return
        if (cur.autoClickEnabled) stopAutoClick(instanceKey) else startAutoClick(instanceKey)
    }

    fun startAutoClick(instanceKey: String) {
        val cur = _sessions.value[instanceKey] ?: return
        if (cur.displayId < 0) return
        autoClickJobs.remove(instanceKey)?.cancel()
        updateSession(cur.copy(autoClickEnabled = true))
        ActivityLogStore.log(
            LogEventType.SESSION,
            "Auto Clicker started (${cur.autoClickPoints.size} pt, ${cur.autoClickIntervalMs}ms)",
            instanceKey,
            cur.label
        )
        autoClickJobs[instanceKey] = scope.launch {
            while (isActive) {
                val latest = _sessions.value[instanceKey] ?: break
                if (!latest.autoClickEnabled || latest.displayId < 0) break

                // Safe Auto-Tapping: hold while user is touching or while not safely In Game
                val userTouching = (System.currentTimeMillis() - latest.lastUserTouchMs) < 3500L
                val safeState = latest.instanceStatus == InstanceStatus.IN_GAME ||
                    latest.instanceStatus == InstanceStatus.STARTING
                val canTap = !latest.safeAutoTap || (!userTouching && safeState)

                if (canTap) {
                    val (w, h) = getLogicalDisplaySize(instanceKey, latest)
                    val pts = latest.autoClickPoints.ifEmpty { listOf(AutoClickPoint(latest.autoClickX, latest.autoClickY)) }
                    for (pt in pts) {
                        val check = _sessions.value[instanceKey] ?: break
                        if (!check.autoClickEnabled) break
                        ControlsBridge.injectTap(check.displayId, pt.x * w, pt.y * h)
                        if (pts.size > 1) delay(160L)
                    }
                }

                // Chunk long delays so toggling off or changing interval responds within <= 1s
                var remaining = latest.autoClickIntervalMs.coerceAtLeast(100L)
                while (remaining > 0L && isActive) {
                    val step = minOf(remaining, 1000L)
                    delay(step)
                    remaining -= step
                    val curCheck = _sessions.value[instanceKey]
                    if (curCheck == null || !curCheck.autoClickEnabled) break
                }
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

    /**
     * Waits until a newly started clone has genuinely finished loading into the game before
     * starting the next clone in `Start All` / `Restart All`.
     */
    private suspend fun waitUntilCloneLoadedInGame(
        appCtx: Context,
        inst: CloneInstance,
        launchStartedMs: Long,
        index: Int,
        total: Int,
        verb: String
    ) {
        val isRoblox = CloneEngineManager.isRobloxPackage(inst.packageName)
        val cfg = NexusPrefs(appCtx).loadRecoveryConfig()
        val hasJoinTarget = cfg.autoJoinOnLaunch &&
            AutoRecoveryEngine.resolveAutoJoinLink(appCtx, inst.instanceKey) != null

        // Give Roblox plenty of time to boot + auto-join + finish loading 3D assets
        val maxWaitSec = if (isRoblox) 90 else 25
        val minWaitSec = when {
            isRoblox && hasJoinTarget -> (cfg.autoJoinDelaySeconds + 8).coerceIn(12, 30)
            isRoblox -> 14
            else -> 6
        }

        var settled = false
        var elapsedSec = 0

        while (kotlinx.coroutines.currentCoroutineContext()[Job]?.isActive == true && elapsedSec < maxWaitSec) {
            delay(2000L)
            elapsedSec = ((System.currentTimeMillis() - launchStartedMs) / 1000L).toInt()
            val curSession = _sessions.value[inst.instanceKey] ?: break // Stopped by user

            // Stop waiting early if account is locked/banned/signed out/outdated
            if (curSession.instanceStatus in setOf(
                    InstanceStatus.LOCKED,
                    InstanceStatus.BANNED,
                    InstanceStatus.SIGNED_OUT,
                    InstanceStatus.UPDATE_REQUIRED
                )
            ) {
                break
            }

            _batchStatus.value = "Waiting for ${inst.displayLabel} to load in-game (${index + 1}/$total · ${elapsedSec}s)..."

            if (elapsedSec >= minWaitSec) {
                val hasLiveFrames = curSession.lastFrame != null
                if (isRoblox) {
                    // ONLY trust logs modified AFTER this launch (never stale logs from earlier runs)
                    val freshLogState = io.nexusclone.recovery.RobloxLogInspector
                        .inspectCloneLog(inst.packageName, inst.userId, minModifiedMs = launchStartedMs)
                    val logSaysInGame = freshLogState?.status == InstanceStatus.IN_GAME
                    // Fallback if a modded executor doesn't write standard Roblox logs:
                    // In-game Roblox uses ~280-700+ MB vs ~100-170 MB on splash/home
                    val heavyRamLoaded = freshLogState == null && curSession.memoryMb >= 280 && elapsedSec >= 26
                    if (hasLiveFrames && (logSaysInGame || heavyRamLoaded)) {
                        settled = true
                        break
                    }
                } else if (hasLiveFrames && elapsedSec >= 10) {
                    settled = true
                    break
                }
            }
        }

        if (settled) {
            _batchStatus.value = "${inst.displayLabel} loaded in-game! $verb next (${index + 2}/$total)..."
            delay(3500L) // Brief scene settle buffer before spawning next clone
        }
    }

    /**
     * Smart sequential Start All queue:
     * 1. Temporarily yields CPU (nice +19) on already-running clones so the booting clone loads fast.
     * 2. Waits until the current clone actually finishes loading into the game (via fresh Roblox log
     *    modified after launch, or heavy in-game RAM + live frames) before launching the next clone.
     */
    fun startAllStaggered(context: Context, instances: List<CloneInstance>) {
        cancelBatch()
        val stopped = instances.filter { !_sessions.value.containsKey(it.instanceKey) }
        if (stopped.isEmpty()) return
        val appCtx = context.applicationContext
        batchJob = scope.launch {
            AutoRecoveryEngine.setBatchRunning(true)
            try {
                stopped.forEachIndexed { idx, inst ->
                    if (!isActive) return@launch
                    val hostPkg = appCtx.packageName

                    // Yield CPU on already-running clones while this one boots
                    val existingRunning = _sessions.value.values.toList()
                    existingRunning.forEach { s ->
                        applyCpuLimitShell(hostPkg, s.userId, CpuLimitLevel.STRICT)
                    }

                    _batchStatus.value = "Starting ${inst.displayLabel} (${idx + 1}/${stopped.size})..."
                    val launchStartedMs = System.currentTimeMillis()
                    startSession(appCtx, inst, triggerAutoJoin = true)

                    if (idx < stopped.lastIndex) {
                        waitUntilCloneLoadedInGame(
                            appCtx = appCtx,
                            inst = inst,
                            launchStartedMs = launchStartedMs,
                            index = idx,
                            total = stopped.size,
                            verb = "Starting"
                        )
                    }

                    // Restore configured CPU limits on already-running clones
                    existingRunning.forEach { s ->
                        applyCpuLimitShell(hostPkg, s.userId, s.cpuLimit)
                    }
                }
            } finally {
                // Ensure all running sessions have their normal CPU limit restored
                val hostPkg = appCtx.packageName
                _sessions.value.values.forEach { s ->
                    applyCpuLimitShell(hostPkg, s.userId, s.cpuLimit)
                }
                _batchStatus.value = null
                AutoRecoveryEngine.setBatchRunning(false)
            }
        }
    }

    fun restartRunningStaggered(context: Context, instances: List<CloneInstance>) {
        val runningSnapshot = _sessions.value.toMap()
        val runningInstances = instances.filter { it.instanceKey in runningSnapshot.keys }
        if (runningInstances.isEmpty()) return
        cancelBatch()
        val appCtx = context.applicationContext
        batchJob = scope.launch {
            AutoRecoveryEngine.setBatchRunning(true)
            try {
                runningInstances.forEachIndexed { idx, inst ->
                    if (!isActive) return@launch
                    val prev = runningSnapshot[inst.instanceKey]
                    _batchStatus.value = "Restarting ${inst.displayLabel} (${idx + 1}/${runningInstances.size})..."
                    stopSession(appCtx, inst.instanceKey)
                    delay(1800L)
                    val launchStartedMs = System.currentTimeMillis()
                    startSession(
                        context = appCtx,
                        instance = inst,
                        preset = prev?.preset ?: NexusPrefs(appCtx).defaultDisplayPreset,
                        landscape = prev?.isLandscape ?: false,
                        triggerAutoJoin = true
                    )
                    if (idx < runningInstances.lastIndex) {
                        waitUntilCloneLoadedInGame(
                            appCtx = appCtx,
                            inst = inst,
                            launchStartedMs = launchStartedMs,
                            index = idx,
                            total = runningInstances.size,
                            verb = "Restarting"
                        )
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
