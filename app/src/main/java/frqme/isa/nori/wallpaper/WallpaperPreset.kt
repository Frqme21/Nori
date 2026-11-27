package frqme.isa.nori.wallpaper

import android.net.Uri
import androidx.annotation.DrawableRes

/**
 * A self-hosted wallpaper source. Nori draws all of these itself on its root
 * canvas instead of relying on the system wallpaper engine.
 */
sealed interface WallpaperSource {
    /** A bundled drawable (legacy, not used by default). */
    data class Resource(@param:DrawableRes val resId: Int) : WallpaperSource

    /** A user-picked or copied image file, delivered as a Uri. */
    data class ImageUri(val uri: Uri) : WallpaperSource

    /** A looping video wallpaper decoded by Media3 / ExoPlayer. */
    data class VideoUri(val uri: Uri) : WallpaperSource

    /** Flat fallback color. */
    data class Solid(val argb: Int) : WallpaperSource

    /** A procedural gradient. */
    data class Gradient(val argbColors: List<Int>) : WallpaperSource
}

/**
 * A complete wallpaper entry.
 */
data class WallpaperPreset(
    val id: String,
    val name: String,
    val source: WallpaperSource,
    /** Frosted-glass blur radius in dp applied to the wallpaper layer. */
    val blurRadius: Float = 0f,
    /** Procedural AGSL film-grain strength, 0f..1f. */
    val grainIntensity: Float = 0.08f,
)

fun defaultWallpaperPresetFrom(presets: List<WallpaperPreset>): WallpaperPreset? = presets.firstOrNull()

fun fallbackWallpaperPreset(): WallpaperPreset = WallpaperPreset(
    id = "fallback",
    name = "Default",
    source = WallpaperSource.Solid(0xFF0B1020.toInt()),
)
