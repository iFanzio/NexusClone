package io.nexusclone.recovery

import android.content.Context
import io.nexusclone.data.ActivityLogStore
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.LogEventType
import io.nexusclone.data.NexusPrefs
import io.nexusclone.display.LiveDisplayManager
import io.nexusclone.engine.CloneEngineManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

object AutoRecoveryEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val batchRunning = AtomicBoolean(false)
    private var monitorJob: Job? = null

    private val lastScheduledRestartMs = ConcurrentHashMap<String, Long>()
    private val previewRepairedOnce = ConcurrentHashMap<String, Boolean>()

    fun setBatchRunning(running: Boolean) {
        batchRunning.set(running)
    }

    fun startMonitor(context: Context) {
        if (monitorJob?.isActive == true) return
        val appCtx = context.applicationContext
        monitorJob = scope.launch {
            while (isActive) {
                delay(15_000L)
                if (batchRunning.get()) continue
                val prefs = NexusPrefs(appCtx)
                val cfg = prefs.loadRecoveryConfig()
                if (!cfg.masterEnabled) continue

                val freeMb = CloneEngineManager.getFreeMemoryMb(appCtx)
                if (freeMb < cfg.lowMemoryPauseMb) {
                    ActivityLogStore.log(
                        LogEventType.RECOVERY,
                        "Paused auto-recovery: low free RAM (${freeMb}MB < ${cfg.lowMemoryPauseMb}MB)"
                    )
                    continue
                }

                val sessions = LiveDisplayManager.sessions.value.values.toList()
                val now = System.currentTimeMillis()

                for (session in sessions) {
                    if (!isActive || batchRunning.get()) break
                    val targetCfg = cfg.targets[session.instanceKey]
                    if (targetCfg == null || !targetCfg.enabled) continue

                    val rawTarget = targetCfg.targetUrlOrPlaceId.ifBlank { cfg.sharedFallbackTarget }
                    if (rawTarget.isBlank()) continue

                    // 1. OCR Disconnect check
                    if (cfg.ocrDisconnectEnabled && session.lastFrame != null) {
                        val ocr = DisconnectOcrDetector.scanFrame(session.lastFrame)
                        if (ocr.disconnectDetected) {
                            ActivityLogStore.log(
                                LogEventType.OCR,
                                "Disconnect detected ('${ocr.matchedKeyword}') — recovering instance",
                                session.instanceKey,
                                session.label
                            )
                            recoverOne(appCtx, session.packageName, session.userId, session.label, rawTarget)
                            delay(10_000L)
                            continue
                        }
                    }

                    // 2. Prolonged unchanged-screen (freeze) check
                    if (cfg.unchangedScreenEnabled) {
                        val stallLimitMs = cfg.unchangedScreenMinutes * 60_000L
                        val unchangedForMs = now - session.lastFrameChangeMs
                        if (unchangedForMs >= stallLimitMs) {
                            val alreadyRepaired = previewRepairedOnce[session.instanceKey] == true
                            if (!alreadyRepaired) {
                                previewRepairedOnce[session.instanceKey] = true
                                ActivityLogStore.log(
                                    LogEventType.RECOVERY,
                                    "Screen unchanged for ${cfg.unchangedScreenMinutes}m — trying preview repair first",
                                    session.instanceKey,
                                    session.label
                                )
                                LiveDisplayManager.retryPreview(appCtx, session.instanceKey)
                            } else {
                                previewRepairedOnce[session.instanceKey] = false
                                ActivityLogStore.log(
                                    LogEventType.RECOVERY,
                                    "Still stalled after preview repair — restarting & rejoining",
                                    session.instanceKey,
                                    session.label
                                )
                                recoverOne(appCtx, session.packageName, session.userId, session.label, rawTarget)
                                delay(10_000L)
                            }
                            continue
                        } else {
                            previewRepairedOnce[session.instanceKey] = false
                        }
                    }

                    // 3. Scheduled periodic restart
                    if (cfg.scheduledRestartMinutes > 0) {
                        val lastTs = lastScheduledRestartMs.getOrPut(session.instanceKey) { now }
                        if (now - lastTs >= cfg.scheduledRestartMinutes * 60_000L) {
                            lastScheduledRestartMs[session.instanceKey] = now
                            ActivityLogStore.log(
                                LogEventType.RECOVERY,
                                "Scheduled ${cfg.scheduledRestartMinutes}m restart triggered",
                                session.instanceKey,
                                session.label
                            )
                            recoverOne(appCtx, session.packageName, session.userId, session.label, rawTarget)
                            delay(10_000L)
                        }
                    }
                }
            }
        }
    }

    fun stopMonitor() {
        monitorJob?.cancel()
        monitorJob = null
    }

    /**
     * Resolves the Auto-Join target for a clone (works on initial launch even if Disconnect Auto Recovery is off).
     * Prefers the instance's own target, falling back to the shared Auto-Join target.
     */
    suspend fun resolveAutoJoinLink(context: Context, instanceKey: String): String? {
        val cfg = NexusPrefs(context).loadRecoveryConfig()
        val target = cfg.targets[instanceKey]
        val raw = target?.targetUrlOrPlaceId?.ifBlank { cfg.sharedFallbackTarget } ?: cfg.sharedFallbackTarget
        if (raw.isBlank()) return null

        if ((target?.isPrivateServer == true) || RobloxServerFinder.isPrivateServerLink(raw)) {
            return RobloxServerFinder.buildStandardJoinUri(raw)
        }

        if (cfg.preferLowPlayerPublicServers) {
            val placeId = RobloxServerFinder.parsePlaceId(raw)
            if (placeId != null && !RobloxServerFinder.isOnCooldown(instanceKey)) {
                val lowServerUri = RobloxServerFinder.findLowPlayerServerUri(placeId)
                if (lowServerUri != null) {
                    RobloxServerFinder.markDispatched(instanceKey)
                    return lowServerUri
                }
            }
        }
        return RobloxServerFinder.buildStandardJoinUri(raw)
    }

    suspend fun resolveRejoinLink(context: Context, instanceKey: String): String? {
        val cfg = NexusPrefs(context).loadRecoveryConfig()
        val target = cfg.targets[instanceKey]
        if (target == null || !target.enabled) return null
        val raw = target.targetUrlOrPlaceId.ifBlank { cfg.sharedFallbackTarget }
        if (raw.isBlank()) return null

        // Private server links always keep their exact invite
        if (target.isPrivateServer || RobloxServerFinder.isPrivateServerLink(raw)) {
            return RobloxServerFinder.buildStandardJoinUri(raw)
        }

        // Low-player public server preference
        if (cfg.preferLowPlayerPublicServers) {
            if (RobloxServerFinder.isOnCooldown(instanceKey)) {
                ActivityLogStore.log(
                    LogEventType.RECOVERY,
                    "Low-player rejoin skipped (45s cooldown active)",
                    instanceKey,
                    instanceKey
                )
                return null
            }
            val placeId = RobloxServerFinder.parsePlaceId(raw)
            if (placeId != null) {
                val lowServerUri = RobloxServerFinder.findLowPlayerServerUri(placeId)
                if (lowServerUri != null) {
                    RobloxServerFinder.markDispatched(instanceKey)
                    ActivityLogStore.log(
                        LogEventType.RECOVERY,
                        "Selected low-player (0-1) public server for place $placeId",
                        instanceKey,
                        instanceKey
                    )
                    return lowServerUri
                }
            }
        }

        RobloxServerFinder.markDispatched(instanceKey)
        return RobloxServerFinder.buildStandardJoinUri(raw)
    }

    suspend fun dispatchRejoin(context: Context, instance: CloneInstance, joinUri: String) {
        LiveDisplayManager.startSession(context, instance, deepLink = joinUri)
    }

    private suspend fun recoverOne(
        context: Context,
        packageName: String,
        userId: Int,
        label: String,
        rawTarget: String
    ) {
        val key = "$packageName#$userId"
        val inst = CloneInstance(
            packageName = packageName,
            userId = userId,
            appName = label,
            versionName = "",
            isRobloxVariant = CloneEngineManager.isRobloxPackage(packageName)
        )
        LiveDisplayManager.stopSession(context, key)
        delay(1500L)
        LiveDisplayManager.startSession(context, inst)
        delay(10_000L)
        val link = resolveRejoinLink(context, key) ?: RobloxServerFinder.buildStandardJoinUri(rawTarget)
        dispatchRejoin(context, inst, link)
    }
}
