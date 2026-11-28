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

    /**
     * A locally generated depth wallpaper. The background is the original
     * image; the cutout is a transparent PNG of the detected subject. Both are
     * drawn with the same crop so the cutout lines up with the background.
     */
    data class DepthImage(
        val backgroundUri: Uri,
        val cutoutUri: Uri,
        val bounds: DepthBounds,
    ) : WallpaperSource
}

/** Normalized 0f..1f bounds of the detected subject in the source image. */
data class DepthBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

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

/** Built-in starters so a fresh install always has a wallpaper to switch to. */
private val STARTER_WALLPAPERS: List<WallpaperPreset> = listOf(
    WallpaperPreset(
        id = "wall-1",
        name = "Dusk",
        source = WallpaperSource.Gradient(
            listOf(0xFF111B30.toInt(), 0xFF26415D.toInt(), 0xFF4E7B78.toInt()),
        ),
        grainIntensity = 0.06f,
    ),
    WallpaperPreset(
        id = "wall-2",
        name = "Ember",
        source = WallpaperSource.Gradient(
            listOf(0xFF241931.toInt(), 0xFF5C344B.toInt(), 0xFFA66757.toInt()),
        ),
        grainIntensity = 0.07f,
    ),
    WallpaperPreset(
        id = "wall-3",
        name = "Moss",
        source = WallpaperSource.Gradient(
            listOf(0xFF11241F.toInt(), 0xFF26463B.toInt(), 0xFF587C61.toInt()),
        ),
        grainIntensity = 0.06f,
    ),
)

fun starterWallpaperPresets(): List<WallpaperPreset> = STARTER_WALLPAPERS

fun fallbackWallpaperPreset(): WallpaperPreset = STARTER_WALLPAPERS.first()
