package io.nexusclone.engine

import android.content.Context
import io.nexusclone.controls.ControlsBridge
import io.nexusclone.data.ActivityLogStore
import io.nexusclone.data.ControlsMode
import io.nexusclone.data.LogEventType
import io.nexusclone.data.RamTrimLevel
import io.nexusclone.data.SessionLightMode
import io.nexusclone.vault.CloneFileManager
import org.json.JSONObject
import java.io.File

/**
 * Axiom-grade performance optimizer for Roblox clones:
 * 1. FastFlags (`ClientAppSettings.json`) for Default / Light / Ultralight modes + FPS cap.
 * 2. True Headless Mode (suspends preview surface capture + applies ultra-light rendering flags).
 * 3. Active RAM Trimming (`am send-trim-memory`) via Root / Shizuku when clones exceed target MB.
 */
object AxiomPerformanceEngine {

    /**
     * Writes Roblox ClientAppSettings.json FastFlags into the clone's internal & external
     * ClientSettings directories so Roblox itself renders dramatically lighter on boot.
     */
    fun applyFastFlagsForClone(
        packageName: String,
        userId: Int,
        mode: SessionLightMode,
        fpsLimit: Int,
        headlessRenderFlags: Boolean
    ): Boolean {
        if (!CloneEngineManager.isRobloxPackage(packageName)) return false
        return runCatching {
            val internal = CloneFileManager.getInternalRoot(packageName, userId)
            val extApp = CloneFileManager.getExternalAppFilesDir(packageName, userId)
            val targets = listOf(
                File(internal, "files/ClientSettings"),
                File(extApp, "ClientSettings")
            )

            if (mode == SessionLightMode.DEFAULT && fpsLimit <= 0 && !headlessRenderFlags) {
                // Clean up custom flags when reverted to Default
                targets.forEach { dir ->
                    runCatching { File(dir, "ClientAppSettings.json").delete() }
                }
                return@runCatching true
            }

            val flags = JSONObject()
            val effectiveFps = when {
                fpsLimit > 0 -> fpsLimit.coerceIn(5, 120)
                mode == SessionLightMode.ULTRALIGHT -> 10
                mode == SessionLightMode.LIGHT -> 15
                else -> 30
            }
            flags.put("DFIntTaskSchedulerTargetFps", effectiveFps)

            if (mode == SessionLightMode.LIGHT || mode == SessionLightMode.ULTRALIGHT || headlessRenderFlags) {
                // Disable heavy post-processing, shadows, grass, and force lowest render quality
                flags.put("FFlagDisablePostFx", true)
                flags.put("FIntRenderShadowIntensity", 0)
                flags.put("DFIntDebugFRMQualityLevelOverride", 1)
                flags.put("FRMMinGrassDistance", 0)
                flags.put("FRMMaxGrassDistance", 0)
                flags.put("FFlagDebugDisableOTAMaterialUpgrade", true)
            }

            if (mode == SessionLightMode.ULTRALIGHT || headlessRenderFlags) {
                // Force lowest texture mipmaps & minimal geometry/voxel detail
                flags.put("DFFlagTextureQualityOverrideEnabled", true)
                flags.put("DFIntTextureQualityOverride", 0)
                flags.put("FFlagDebugForceFutureIsBrightPhase1", true)
                flags.put("DFIntCSGLevelOfDetailSwitchingDistance", 0)
                flags.put("DFIntCSGLevelOfDetailSwitchingDistanceL12", 0)
                flags.put("DFIntCSGLevelOfDetailSwitchingDistanceL23", 0)
                flags.put("DFIntCSGLevelOfDetailSwitchingDistanceL34", 0)
                flags.put("FIntTerrainArraySliceSize", 4)
            }

            val payload = flags.toString(2)
            targets.forEach { dir ->
                runCatching {
                    if (!dir.exists()) dir.mkdirs()
                    File(dir, "ClientAppSettings.json").writeText(payload)
                }
            }
            ActivityLogStore.log(
                LogEventType.SYSTEM,
                "Applied ${mode.label} FastFlags (${effectiveFps} FPS cap)",
                "$packageName#$userId",
                "$packageName #${userId + 1}"
            )
            true
        }.getOrDefault(false)
    }

    /**
     * Triggers Android's kernel memory trim on a running clone process (`io.nexusclone.app:p<userId>`)
     * to page out unused textures/buffers and keep RAM usage low when running many instances.
     */
    suspend fun trimCloneMemory(
        context: Context,
        userId: Int,
        level: RamTrimLevel
    ): Boolean {
        if (level == RamTrimLevel.OFF) return false
        if (ControlsBridge.activeMode.value == ControlsMode.NONE) return false
        val procName = "${context.packageName}:p$userId"
        val trimArg = when (level) {
            RamTrimLevel.BALANCED -> "RUNNING_LOW"
            RamTrimLevel.AGGRESSIVE -> "RUNNING_CRITICAL"
            RamTrimLevel.MAXIMUM -> "COMPLETE"
            RamTrimLevel.OFF -> return false
        }
        val (code, _) = ControlsBridge.execShell("am send-trim-memory $procName $trimArg 2>/dev/null")
        return code == 0
    }
}
