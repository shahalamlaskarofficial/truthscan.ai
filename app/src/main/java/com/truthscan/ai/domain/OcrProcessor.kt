package com.truthscan.ai.domain

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

object OcrProcessor {
    suspend fun extractTextFromImage(context: Context, uri: Uri): Result<String> {
        val image = runCatching { InputImage.fromFilePath(context, uri) }.getOrElse {
            return Result.failure(it)
        }
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        return suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val cleaned = visionText.text.trim()
                    if (cont.isActive) {
                        if (cleaned.isBlank()) {
                            cont.resume(Result.failure(IllegalStateException("No readable text detected in this screenshot.")))
                        } else {
                            cont.resume(Result.success(cleaned))
                        }
                    }
                    recognizer.close()
                }
                .addOnFailureListener { ex ->
                    if (cont.isActive) cont.resume(Result.failure(ex))
                    recognizer.close()
                }
        }
    }
}
