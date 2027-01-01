package com.assetguard.app.util

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/** Bundled Latin recognizer: no unbundled Play Services model download is used. */
object OfflineOcr {
    suspend fun recognize(context: Context, imagePath: String): String {
        val recognizer = TextRecognition.getClient(
            TextRecognizerOptions.Builder(context.applicationContext).build()
        )
        return try {
            val image = InputImage.fromFilePath(
                context.applicationContext,
                Uri.fromFile(File(imagePath))
            )
            suspendCancellableCoroutine { continuation ->
                recognizer.process(image).addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        continuation.resume(task.result.text)
                    } else {
                        continuation.resumeWithException(
                            task.exception ?: IOException("Offline OCR failed")
                        )
                    }
                }
            }
        } finally {
            recognizer.close()
        }
    }
}
