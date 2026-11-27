package frqme.isa.nori.wallpaper

import android.net.Uri
import androidx.annotation.DrawableRes
import frqme.isa.nori.R

/**
 * A self-hosted wallpaper source. Nori draws all of these itself on its root
 * canvas instead of relying on the system wallpaper engine, which is what
 * unlocks real-time RenderEffect blur and AGSL shaders behind the UI.
 */
sealed interface WallpaperSource {
    /** A bundled drawable, e.g. a shipped default wallpaper. */
    data class Resource(@param:DrawableRes val resId: Int) : WallpaperSource

    /** A user-picked still image, delivered as a content Uri. */
    data class ImageUri(val uri: Uri) : WallpaperSource

    /** A looping video wallpaper decoded by Media3 / ExoPlayer. */
    data class VideoUri(val uri: Uri) : WallpaperSource

    /** Flat fallback color, useful while a source is loading or unavailable. */
    data class Solid(val argb: Int) : WallpaperSource

    /** A procedural gradient drawn directly by Compose (no raster asset needed). */
    data class Gradient(val argbColors: List<Int>) : WallpaperSource
}

/**
 * A complete preset ("rice") slot. Later phases extend this with clock
 * typography, icon tint and border style for `.nori` export.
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

/** Seed presets for the belt. Each one is a full visual profile. */
fun seedPresets(): List<WallpaperPreset> = listOf(
    WallpaperPreset(
        id = "wall-1",
        name = "Wall 01",
        source = WallpaperSource.Resource(R.drawable.wall_1),
    ),
    WallpaperPreset(
        id = "wall-2",
        name = "Wall 02",
        source = WallpaperSource.Resource(R.drawable.wall_2),
        blurRadius = 4f,
        grainIntensity = 0.1f,
    ),
    WallpaperPreset(
        id = "wall-3",
        name = "Wall 03",
        source = WallpaperSource.Resource(R.drawable.wall_3),
    ),
    WallpaperPreset(
        id = "wall-3-alt",
        name = "Wall 03b",
        source = WallpaperSource.Resource(R.drawable.wall_3_alt),
        blurRadius = 6f,
    ),
    WallpaperPreset(
        id = "wall-4",
        name = "Wall 04",
        source = WallpaperSource.Resource(R.drawable.wall_4),
        grainIntensity = 0.06f,
    ),
)

fun defaultWallpaperPreset(): WallpaperPreset = seedPresets().first()
