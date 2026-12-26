package io.nexusclone.recovery

import android.graphics.Bitmap

data class OcrScanResult(
    val disconnectDetected: Boolean,
    val matchedKeyword: String = "",
    val rawText: String = ""
)

/**
 * Lightweight zero-dependency fallback after replacing heavy ML Kit (~20 MB)
 * with direct Roblox internal log inspection in RobloxLogInspector.
 */
object DisconnectOcrDetector {
    @Suppress("UNUSED_PARAMETER")
    suspend fun scanFrame(bitmap: Bitmap): OcrScanResult {
        return OcrScanResult(disconnectDetected = false)
    }
}
