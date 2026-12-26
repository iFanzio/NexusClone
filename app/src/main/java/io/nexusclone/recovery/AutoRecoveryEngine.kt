package io.nexusclone.recovery

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import io.nexusclone.data.ActivityLogStore
import io.nexusclone.data.CloneInstance
import io.nexusclone.data.InstanceStatus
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
    private val consecutiveDrops = ConcurrentHashMap<String, Int>()
    private val alertedIssueKeys = ConcurrentHashMap<String, String>()

    fun setBatchRunning(running: Boolean) {
        batchRunning.set(running)
    }

    fun resetIssueState(instanceKey: String) {
        consecutiveDrops.remove(instanceKey)
        alertedIssueKeys.remove(instanceKey)
    }

    fun isNetworkOnline(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(true)
    }

    fun startMonitor(context: Context) {
        if (monitorJob?.isActive == true) return
        val appCtx = context.applicationContext
        monitorJob = scope.launch {
            while (isActive) {
                delay(12_000L)
                if (batchRunning.get()) continue
                val prefs = NexusPrefs(appCtx)
                val cfg = prefs.loadRecoveryConfig()
                if (!cfg.masterEnabled) continue

                val sessions = LiveDisplayManager.sessions.value.values.toList()
                if (sessions.isEmpty()) continue

                // 0. Offline wait — pause retries while internet is down
                if (cfg.networkRecoveryEnabled && !isNetworkOnline(appCtx)) {
                    sessions.forEach { s ->
                        if (s.instanceStatus != InstanceStatus.OFFLINE) {
                            LiveDisplayManager.setInstanceStatus(s.instanceKey, InstanceStatus.OFFLINE)
                        }
                    }
                    continue
                } else {
                    sessions.forEach { s ->
                        if (s.instanceStatus == InstanceStatus.OFFLINE) {
                            LiveDisplayManager.setInstanceStatus(s.instanceKey, InstanceStatus.IN_GAME)
                        }
                    }
                }

                val freeMb = CloneEngineManager.getFreeMemoryMb(appCtx)
                if (freeMb < cfg.lowMemoryPauseMb) {
                    ActivityLogStore.log(
                        LogEventType.RECOVERY,
                        "Paused auto-recovery: low free RAM (${freeMb}MB < ${cfg.lowMemoryPauseMb}MB)"
                    )
                    continue
                }

                val discordCfg = prefs.loadDiscordConfig()
                val now = System.currentTimeMillis()

                for (session in sessions) {
                    if (!isActive || batchRunning.get()) break
                    val targetCfg = cfg.targets[session.instanceKey]
                    val perCloneDisabled = targetCfg != null && !targetCfg.enabled && targetCfg.targetUrlOrPlaceId.isNotBlank()
                    if (perCloneDisabled) continue

                    val rawTarget = targetCfg?.targetUrlOrPlaceId?.ifBlank { cfg.sharedFallbackTarget }
                        ?: cfg.sharedFallbackTarget
                    if (rawTarget.isBlank()) continue

                    // Skip instances halted due to Locked / Banned / Signed Out / Update Required
                    if (session.instanceStatus in setOf(
                            InstanceStatus.LOCKED,
                            InstanceStatus.BANNED,
                            InstanceStatus.SIGNED_OUT,
                            InstanceStatus.UPDATE_REQUIRED
                        )
                    ) {
                        continue
                    }

                    // 1. Roblox Log-based state inspection (respects teleports & catches real drops fast)
                    if (cfg.robloxLogDetectionEnabled && CloneEngineManager.isRobloxPackage(session.packageName)) {
                        val logState = RobloxLogInspector.inspectCloneLog(session.packageName, session.userId)
                        if (logState != null) {
                            when (logState.status) {
                                InstanceStatus.TELEPORTING -> {
                                    LiveDisplayManager.setInstanceStatus(session.instanceKey, InstanceStatus.TELEPORTING)
                                    continue // Never false-trigger during a teleport!
                                }
                                InstanceStatus.LOCKED, InstanceStatus.BANNED, InstanceStatus.SIGNED_OUT, InstanceStatus.UPDATE_REQUIRED -> {
                                    LiveDisplayManager.setInstanceStatus(session.instanceKey, logState.status)
                                    val issueTag = "${session.instanceKey}:${logState.status.name}"
                                    if (alertedIssueKeys[session.instanceKey] != issueTag) {
                                        alertedIssueKeys[session.instanceKey] = issueTag
                                        ActivityLogStore.log(
                                            LogEventType.RECOVERY,
                                            "Halted auto-rejoin: ${logState.reason}",
                                            session.instanceKey,
                                            session.label,
                                            isError = true
                                        )
                                        if (discordCfg.enabled && discordCfg.alertOnAccountIssue) {
                                            DiscordAlertSender.sendProblemAlert(
                                                config = discordCfg,
                                                title = "Account Alert · ${logState.status.label}",
                                                accountName = session.label,
                                                detail = "${logState.reason}. Auto-rejoin paused for this instance until resolved.",
                                                isCritical = true
                                            )
                                        }
                                    }
                                    continue
                                }
                                InstanceStatus.DISCONNECTED -> {
                                    LiveDisplayManager.setInstanceStatus(session.instanceKey, InstanceStatus.DISCONNECTED)
                                    val drops = (consecutiveDrops[session.instanceKey] ?: 0) + 1
                                    consecutiveDrops[session.instanceKey] = drops
                                    ActivityLogStore.log(
                                        LogEventType.RECOVERY,
                                        "Log detected disconnect (${logState.reason}) — rejoining",
                                        session.instanceKey,
                                        session.label
                                    )
                                    if (drops >= 2 && discordCfg.enabled && discordCfg.alertOnDisconnect) {
                                        DiscordAlertSender.sendProblemAlert(
                                            config = discordCfg,
                                            title = "Repeated Disconnect ($drops×)",
                                            accountName = session.label,
                                            detail = "${logState.reason}. NexusClone is automatically rejoining.",
                                            isCritical = false
                                        )
                                    }
                                    recoverOne(appCtx, session.packageName, session.userId, session.label, rawTarget)
                                    delay(8_000L)
                                    continue
                                }
                                InstanceStatus.IN_GAME -> {
                                    if (session.instanceStatus != InstanceStatus.IN_GAME) {
                                        LiveDisplayManager.setInstanceStatus(session.instanceKey, InstanceStatus.IN_GAME)
                                    }
                                    consecutiveDrops.remove(session.instanceKey)
                                }
                                else -> Unit
                            }
                        }
                    }

                    // 2. OCR Disconnect check (secondary safety net)
                    if (cfg.ocrDisconnectEnabled && session.lastFrame != null) {
                        val ocr = DisconnectOcrDetector.scanFrame(session.lastFrame)
                        if (ocr.disconnectDetected) {
                            LiveDisplayManager.setInstanceStatus(session.instanceKey, InstanceStatus.DISCONNECTED)
                            val drops = (consecutiveDrops[session.instanceKey] ?: 0) + 1
                            consecutiveDrops[session.instanceKey] = drops
                            ActivityLogStore.log(
                                LogEventType.OCR,
                                "Disconnect detected ('${ocr.matchedKeyword}') — recovering instance",
                                session.instanceKey,
                                session.label
                            )
                            if (drops >= 2 && discordCfg.enabled && discordCfg.alertOnDisconnect) {
                                DiscordAlertSender.sendProblemAlert(
                                    config = discordCfg,
                                    title = "Disconnect Detected ($drops×)",
                                    accountName = session.label,
                                    detail = "Matched '${ocr.matchedKeyword}' on screen. Automatically rejoining.",
                                    isCritical = false
                                )
                            }
                            recoverOne(appCtx, session.packageName, session.userId, session.label, rawTarget)
                            delay(8_000L)
                            continue
                        }
                    }

                    // 3. Prolonged unchanged-screen (freeze) check
                    if (cfg.unchangedScreenEnabled) {
                        val stallLimitMs = cfg.unchangedScreenMinutes * 60_000L
                        val unchangedForMs = now - session.lastFrameChangeMs
                        if (unchangedForMs >= stallLimitMs) {
                            val alreadyRepaired = previewRepairedOnce[session.instanceKey] == true
                            if (!alreadyRepaired) {
                                previewRepairedOnce[session.instanceKey] = true
                                ActivityLogStore.log(
                                    LogEventType.RECOVERY,
                                    "Screen frozen for ${cfg.unchangedScreenMinutes}m — trying preview repair first",
                                    session.instanceKey,
                                    session.label
                                )
                                LiveDisplayManager.retryPreview(appCtx, session.instanceKey)
                            } else {
                                previewRepairedOnce[session.instanceKey] = false
                                ActivityLogStore.log(
                                    LogEventType.RECOVERY,
                                    "Still frozen after repair — restarting & rejoining",
                                    session.instanceKey,
                                    session.label
                                )
                                recoverOne(appCtx, session.packageName, session.userId, session.label, rawTarget)
                                delay(8_000L)
                            }
                            continue
                        } else {
                            previewRepairedOnce[session.instanceKey] = false
                        }
                    }

                    // 4. Timed periodic rejoin (clears RAM leak; waits if user recently touched instance)
                    if (cfg.scheduledRestartMinutes > 0) {
                        val lastTs = lastScheduledRestartMs.getOrPut(session.instanceKey) { now }
                        val userRecentlyActive = (now - session.lastUserTouchMs) < 30_000L
                        if (!userRecentlyActive && now - lastTs >= cfg.scheduledRestartMinutes * 60_000L) {
                            lastScheduledRestartMs[session.instanceKey] = now
                            ActivityLogStore.log(
                                LogEventType.RECOVERY,
                                "Timed ${cfg.scheduledRestartMinutes}m rejoin triggered (RAM refresh)",
                                session.instanceKey,
                                session.label
                            )
                            recoverOne(appCtx, session.packageName, session.userId, session.label, rawTarget)
                            delay(8_000L)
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
                val lowServerUri = RobloxServerFinder.findLowPlayerServerUri(placeId, instanceKey)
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
        val raw = target?.targetUrlOrPlaceId?.ifBlank { cfg.sharedFallbackTarget } ?: cfg.sharedFallbackTarget
        if (raw.isBlank()) return null

        if ((target?.isPrivateServer == true) || RobloxServerFinder.isPrivateServerLink(raw)) {
            return RobloxServerFinder.buildStandardJoinUri(raw)
        }

        if (cfg.preferLowPlayerPublicServers) {
            if (RobloxServerFinder.isOnCooldown(instanceKey)) {
                return null
            }
            val placeId = RobloxServerFinder.parsePlaceId(raw)
            if (placeId != null) {
                val lowServerUri = RobloxServerFinder.findLowPlayerServerUri(placeId, instanceKey)
                if (lowServerUri != null) {
                    RobloxServerFinder.markDispatched(instanceKey)
                    ActivityLogStore.log(
                        LogEventType.RECOVERY,
                        "Selected quiet public server for place $placeId",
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
        LiveDisplayManager.setInstanceStatus(key, InstanceStatus.STARTING)
        LiveDisplayManager.stopSession(context, key)
        delay(1500L)
        LiveDisplayManager.startSession(context, inst)
        delay(9_000L)
        LiveDisplayManager.setInstanceStatus(key, InstanceStatus.JOINING)
        val link = resolveRejoinLink(context, key) ?: RobloxServerFinder.buildStandardJoinUri(rawTarget)
        dispatchRejoin(context, inst, link)
    }
}
