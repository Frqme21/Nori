package frqme.isa.nori.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.MediaMetadataRetriever
import com.materialkolor.hct.Hct
import com.materialkolor.quantize.QuantizerCelebi
import com.materialkolor.score.Score

/**
 * Extracts a ranked HCT palette from a wallpaper source using Material Color
 * Utilities. The returned ARGB colors are already ordered by Score, so index
 * 0 is the best candidate for an accent / clock tint.
 */
object PaletteExtractor {

    fun forPreset(context: Context, preset: WallpaperPreset): List<Int> = when (val source = preset.source) {
        is WallpaperSource.Gradient -> source.argbColors
        is WallpaperSource.Solid -> listOf(source.argb)
        is WallpaperSource.ImageUri -> runCatching {
            context.contentResolver.openInputStream(source.uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)?.let(::fromBitmap)
            }
        }.getOrNull().orEmpty().ifEmpty { fallback }

        is WallpaperSource.DepthImage -> runCatching {
            context.contentResolver.openInputStream(source.backgroundUri)?.use { stream ->
                BitmapFactory.decodeStream(stream)?.let(::fromBitmap)
            }
        }.getOrNull().orEmpty().ifEmpty { fallback }

        is WallpaperSource.VideoUri -> runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, source.uri)
                retriever.getFrameAtTime(0)?.let(::fromBitmap)
            } finally {
                retriever.release()
            }
        }.getOrNull().orEmpty().ifEmpty { fallback }

        is WallpaperSource.Resource -> runCatching {
            context.resources.openRawResource(source.resId).use { stream ->
                BitmapFactory.decodeStream(stream)?.let(::fromBitmap)
            }
        }.getOrNull().orEmpty().ifEmpty { fallback }
    }

    fun topRegionLuminance(context: Context, preset: WallpaperPreset): Float? {
        val bmp = when (val source = preset.source) {
            is WallpaperSource.Gradient -> null
            is WallpaperSource.Solid -> null
            is WallpaperSource.ImageUri -> runCatching {
                context.contentResolver.openInputStream(source.uri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
            is WallpaperSource.DepthImage -> runCatching {
                context.contentResolver.openInputStream(source.backgroundUri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
            is WallpaperSource.VideoUri -> runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, source.uri)
                    retriever.getFrameAtTime(0)
                } finally {
                    retriever.release()
                }
            }.getOrNull()
            is WallpaperSource.Resource -> runCatching {
                context.resources.openRawResource(source.resId).use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        } ?: return null
        return try {
            val w = bmp.width
            val hCount = (bmp.height * 0.25f).toInt().coerceAtLeast(1)
            val wCount = bmp.width
            val pixels = IntArray(wCount * hCount)
            bmp.getPixels(pixels, 0, wCount, 0, 0, wCount, hCount)
            var sum = 0f
            for (px in pixels) {
                val r = (px shr 16 and 0xFF) / 255f
                val g = (px shr 8 and 0xFF) / 255f
                val b = (px and 0xFF) / 255f
                val lum = 0.2126f * r + 0.7152f * g + 0.0722f * b
                sum += lum
            }
            sum / pixels.size.toFloat()
        } finally {
            bmp.recycle()
        }
    }

    fun fromBitmap(bitmap: Bitmap, maxColors: Int = 5): List<Int> {
        val size = 72
        val small = Bitmap.createScaledBitmap(bitmap, size, size, true)
        val pixels = IntArray(size * size)
        small.getPixels(pixels, 0, size, 0, 0, size, size)
        if (small !== bitmap) small.recycle()

        // Check if wallpaper is monochrome/grayscale
        var satSum = 0f
        val hsv = FloatArray(3)
        for (p in pixels) {
            Color.colorToHSV(p, hsv)
            satSum += hsv[1]
        }
        val avgSat = satSum / pixels.size
        if (avgSat < 0.08f) {
            // Neutral monochrome palette: dark charcoal + crisp light gray/white
            return listOf(0xFF2A2A2C.toInt(), 0xFFE8E8E8.toInt(), 0xFF6B6B6B.toInt()).take(maxColors)
        }

        val quantized = QuantizerCelebi.quantize(pixels, 128)
        return Score.score(quantized).take(maxColors)
    }

    /** Converts ARGB colors to their HCT representation for dots / tinting. */
    fun hct(argb: Int): Hct = Hct.fromInt(argb)

    private val fallback = listOf(0xFF4F46E5.toInt(), 0xFF0F766E.toInt(), 0xFFE11D48.toInt())
}
