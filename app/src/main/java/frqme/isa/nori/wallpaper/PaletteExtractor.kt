package frqme.isa.nori.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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

    fun fromBitmap(bitmap: Bitmap, maxColors: Int = 5): List<Int> {
        val size = 72
        val small = Bitmap.createScaledBitmap(bitmap, size, size, true)
        val pixels = IntArray(size * size)
        small.getPixels(pixels, 0, size, 0, 0, size, size)
        if (small !== bitmap) small.recycle()

        val quantized = QuantizerCelebi.quantize(pixels, 128)
        return Score.score(quantized).take(maxColors)
    }

    /** Converts ARGB colors to their HCT representation for dots / tinting. */
    fun hct(argb: Int): Hct = Hct.fromInt(argb)

    private val fallback = listOf(0xFF4F46E5.toInt(), 0xFF0F766E.toInt(), 0xFFE11D48.toInt())
}
