package io.nexusclone.recovery

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

object DisconnectOcrDetector {
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private val DISCONNECT_SIGNATURES = listOf(
        "disconnected",
        "error code: 277",
        "error code: 279",
        "error code: 267",
        "error code: 273",
        "error code: 278",
        "same account launched",
        "idle for 20 minutes",
        "lost connection",
        "please check your internet",
        "kicked from this experience",
        "you were kicked",
        "reconnect"
    )

    data class OcrResult(
        val disconnectDetected: Boolean,
        val matchedKeyword: String?,
        val rawText: String
    )

    suspend fun scanFrame(bitmap: Bitmap): OcrResult = suspendCancellableCoroutine { cont ->
        val safeCopy = runCatching { bitmap.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()
        if (safeCopy == null) {
            cont.resume(OcrResult(false, null, ""))
            return@suspendCancellableCoroutine
        }
        val image = InputImage.fromBitmap(safeCopy, 0)
        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                val text = visionText.text.orEmpty()
                val lower = text.lowercase()
                val match = DISCONNECT_SIGNATURES.firstOrNull { lower.contains(it) }
                safeCopy.recycle()
                if (cont.isActive) {
                    cont.resume(OcrResult(match != null, match, text.take(200)))
                }
            }
            .addOnFailureListener {
                safeCopy.recycle()
                if (cont.isActive) {
                    cont.resume(OcrResult(false, null, ""))
                }
            }
    }
}
