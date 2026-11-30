package frqme.isa.nori.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import frqme.isa.nori.R
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID

/**
 * Local-only storage for generated depth wallpapers.
 *
 * These files live outside [CustomWallpapers.dir] so a generated cutout is
 * never picked up as an ordinary image wallpaper, and outside `.nori` exports
 * until depth data gets a portable format.
 */
object DepthWallpapers {
    private const val ID_PREFIX = "depth_"

    fun dir(context: Context): File = File(context.filesDir, "depth-wallpapers").also { it.mkdirs() }

    fun load(context: Context): List<WallpaperPreset> {
        val directory = dir(context)
        val metadata = directory.listFiles { file ->
            file.isFile && file.extension.equals("json", ignoreCase = true)
        }?.sortedBy { it.lastModified() } ?: return emptyList()

        return metadata.mapNotNull { file ->
            runCatching {
                val json = JSONObject(file.readText())
                val id = json.optString("id").takeIf { it.startsWith(ID_PREFIX) } ?: return@runCatching null
                val backgroundName = json.optString("background").takeIf { it.isNotBlank() } ?: return@runCatching null
                val cutoutName = json.optString("cutout").takeIf { it.isNotBlank() } ?: return@runCatching null
                val background = File(directory, backgroundName).takeIf { it.isFile } ?: return@runCatching null
                val cutout = File(directory, cutoutName).takeIf { it.isFile } ?: return@runCatching null
                if (!isInside(directory, background) || !isInside(directory, cutout)) return@runCatching null
                WallpaperPreset(
                    id = id,
                    name = json.optString("name").ifBlank { context.getString(R.string.depth_wallpaper_default_name) },
                    source = WallpaperSource.DepthImage(
                        backgroundUri = Uri.fromFile(background),
                        cutoutUri = Uri.fromFile(cutout),
                        bounds = DepthBounds(
                            left = json.optDouble("left", 0.0).toFloat().coerceIn(0f, 1f),
                            top = json.optDouble("top", 0.0).toFloat().coerceIn(0f, 1f),
                            right = json.optDouble("right", 1.0).toFloat().coerceIn(0f, 1f),
                            bottom = json.optDouble("bottom", 1.0).toFloat().coerceIn(0f, 1f),
                        ),
                    ),
                )
            }.getOrNull()
        }
    }

    fun save(
        context: Context,
        source: WallpaperPreset,
        cutout: Bitmap,
        bounds: DepthBounds,
    ): WallpaperPreset? {
        val imageUri = (source.source as? WallpaperSource.ImageUri)?.uri ?: return null
        val directory = dir(context)
        val id = "${ID_PREFIX}${UUID.randomUUID()}"
        val extension = extensionFor(context, imageUri)
        val background = File(directory, "${id}_base.$extension")
        val cutoutFile = File(directory, "${id}_cutout.png")
        val metadata = File(directory, "$id.json")

        return runCatching {
            if (!copyTo(context, imageUri, background)) return@runCatching null
            FileOutputStream(cutoutFile).use { out ->
                if (!cutout.compress(Bitmap.CompressFormat.PNG, 100, out)) return@runCatching null
            }
            val normalized = DepthBounds(
                left = bounds.left.coerceIn(0f, 1f),
                top = bounds.top.coerceIn(0f, 1f),
                right = bounds.right.coerceIn(0f, 1f),
                bottom = bounds.bottom.coerceIn(0f, 1f),
            )
            val json = JSONObject()
                .put("id", id)
                .put("name", "${source.name} Depth")
                .put("background", background.name)
                .put("cutout", cutoutFile.name)
                .put("left", normalized.left.toDouble())
                .put("top", normalized.top.toDouble())
                .put("right", normalized.right.toDouble())
                .put("bottom", normalized.bottom.toDouble())
            metadata.writeText(json.toString())
            WallpaperPreset(
                id = id,
                name = json.getString("name"),
                source = WallpaperSource.DepthImage(
                    backgroundUri = Uri.fromFile(background),
                    cutoutUri = Uri.fromFile(cutoutFile),
                    bounds = normalized,
                ),
            )
        }.getOrElse { exception ->
            runCatching {
                background.delete()
                cutoutFile.delete()
                metadata.delete()
            }
            exception.printStackTrace()
            null
        }
    }

    fun delete(context: Context, id: String): Boolean {
        if (!id.startsWith(ID_PREFIX)) return false
        val name = id.removePrefix(ID_PREFIX)
        if (name.isBlank() || name.contains('/') || name.contains('\\') || name.contains("..")) return false
        val directory = dir(context).canonicalFile
        val files = listOf(
            File(directory, "$id.json"),
            File(directory, "${id}_base.jpg"),
            File(directory, "${id}_base.jpeg"),
            File(directory, "${id}_base.png"),
            File(directory, "${id}_base.webp"),
            File(directory, "${id}_base.heic"),
            File(directory, "${id}_base.heif"),
            File(directory, "${id}_cutout.png"),
        )
        var removed = false
        files.forEach { file ->
            val canonical = file.canonicalFile
            if (canonical.parentFile?.canonicalPath == directory.canonicalPath && canonical.exists()) {
                removed = canonical.delete() || removed
            }
        }
        return removed
    }

    private fun isInside(directory: File, file: File): Boolean =
        file.canonicalFile.parentFile?.canonicalPath == directory.canonicalFile.canonicalPath

    private fun extensionFor(context: Context, uri: Uri): String {
        val fromMime = context.contentResolver.getType(uri)?.lowercase()?.let { mime ->
            when {
                mime.contains("png") -> "png"
                mime.contains("webp") -> "webp"
                mime.contains("heic") -> "heic"
                mime.contains("heif") -> "heif"
                else -> null
            }
        }
        return fromMime ?: uri.path?.substringAfterLast('.', "")?.lowercase()
            ?.takeIf { it in setOf("jpg", "jpeg", "png", "webp", "heic", "heif") }
            ?: "jpg"
    }

    private fun copyTo(context: Context, uri: Uri, destination: File): Boolean {
        val input = if (uri.scheme == "file") {
            uri.path?.let(::FileInputStream)
        } else {
            context.contentResolver.openInputStream(uri)
        } ?: return false
        input.use { stream ->
            FileOutputStream(destination).use { output -> stream.copyTo(output) }
        }
        return destination.length() > 0L
    }
}
