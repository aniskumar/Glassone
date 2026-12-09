package com.glassone.ui.lockscreen

import android.graphics.Bitmap
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Produces a transparent-background "subject" bitmap, same size as the wallpaper, drawn over the clock. */
object DepthSegmenter {
    suspend fun cutout(src: Bitmap): Bitmap = withContext(Dispatchers.Default) {
        val soft = src.copy(Bitmap.Config.ARGB_8888, false)
        runCatching { mlkit(soft) }.getOrNull() ?: luminanceCutout(soft)   // fallback if ML Kit model is unavailable
    }

    private suspend fun mlkit(src: Bitmap): Bitmap = suspendCancellableCoroutine { c ->
        val seg = SubjectSegmentation.getClient(SubjectSegmenterOptions.Builder().enableForegroundBitmap().build())
        seg.process(InputImage.fromBitmap(src, 0))
            .addOnSuccessListener { r ->
                val fb = r.foregroundBitmap
                if (fb != null) c.resume(fb) else c.resumeWithException(IllegalStateException("no subject"))
                seg.close()
            }
            .addOnFailureListener { c.resumeWithException(it); seg.close() }
    }

    /** Bitmap fallback: bright pixels on a dark wallpaper count as the subject (works for line-art/dark wallpapers). */
    private fun luminanceCutout(src: Bitmap): Bitmap {
        val w = src.width; val h = src.height
        val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val p = px[i]
            val lum = (0.299f * ((p shr 16) and 255) + 0.587f * ((p shr 8) and 255) + 0.114f * (p and 255)) / 255f
            val a = ((lum - .12f) / .16f).coerceIn(0f, 1f)
            px[i] = ((a * 255).toInt() shl 24) or (p and 0x00FFFFFF)
        }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
    }
}
