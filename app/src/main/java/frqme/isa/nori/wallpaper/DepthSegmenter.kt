package frqme.isa.nori.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileInputStream
import kotlin.math.max

data class DepthSegmentResult(
    /** Full-frame transparent PNG: the detected subject over a clear background. */
    val cutout: Bitmap,
    val bounds: DepthBounds,
)

/** Runs ML Kit subject segmentation on a still wallpaper, off the main thread. */
object DepthSegmenter {
    private const val MAX_INPUT_DIMENSION = 1280

    suspend fun segment(context: Context, uri: Uri): DepthSegmentResult = withContext(Dispatchers.IO) {
        val bitmap = decodeScaled(context, uri)
            ?: throw IllegalStateException("Could not read that wallpaper")

        // Only the full-frame foreground bitmap is needed. Empty multi-subject
        // options make the beta ML Kit client throw during getClient(), so the
        // subject bounds are read from the cutout's opaque pixels instead.
        val options = SubjectSegmenterOptions.Builder()
            .enableForegroundBitmap()
            .build()
        var segmenter: SubjectSegmenter? = null

        try {
            segmenter = SubjectSegmentation.getClient(options)
            // The model is unbundled. With the manifest dependency tag this
            // normally finishes during install; awaiting here also covers a
            // delayed first download without racing the process call.
            Tasks.await(segmenter.getInitTask())
            val result = Tasks.await(segmenter.process(InputImage.fromBitmap(bitmap, 0)))
            val foreground = result.foregroundBitmap
                ?: throw IllegalStateException("No cutout was returned")

            val cutout = foreground.copy(Bitmap.Config.ARGB_8888, false)
            DepthSegmentResult(cutout = cutout, bounds = opaqueBounds(cutout))
        } finally {
            runCatching { segmenter?.close() }
            bitmap.recycle()
        }
    }

    /** Bounds of the visible subject in a full-frame transparent cutout. */
    private fun opaqueBounds(bitmap: Bitmap): DepthBounds {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        var minX = bitmap.width
        var minY = bitmap.height
        var maxX = -1
        var maxY = -1
        for (y in 0 until bitmap.height) {
            val row = y * bitmap.width
            for (x in 0 until bitmap.width) {
                if ((pixels[row + x] ushr 24) > 24) {
                    if (x < minX) minX = x
                    if (y < minY) minY = y
                    if (x > maxX) maxX = x
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX < 0 || maxY < 0) throw IllegalStateException("No clear subject found")
        return DepthBounds(
            left = minX.toFloat() / bitmap.width,
            top = minY.toFloat() / bitmap.height,
            right = (maxX + 1).toFloat() / bitmap.width,
            bottom = (maxY + 1).toFloat() / bitmap.height,
        )
    }

    private fun decodeScaled(context: Context, uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        readStream(context, uri) { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val longestEdge = max(bounds.outWidth, bounds.outHeight)
        val sample = max(1, (longestEdge + MAX_INPUT_DIMENSION - 1) / MAX_INPUT_DIMENSION)
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return readStream(context, uri) { BitmapFactory.decodeStream(it, null, options) }
    }

    private inline fun <T> readStream(context: Context, uri: Uri, block: (java.io.InputStream) -> T): T? {
        val stream = if (uri.scheme == "file") {
            uri.path?.let(::FileInputStream)
        } else {
            context.contentResolver.openInputStream(uri)
        } ?: return null
        return stream.use(block)
    }
}
