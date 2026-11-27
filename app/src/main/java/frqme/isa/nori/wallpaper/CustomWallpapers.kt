package frqme.isa.nori.wallpaper

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object CustomWallpapers {
    fun dir(context: Context): File = File(context.filesDir, "wallpapers").also { it.mkdirs() }

    fun load(context: Context): List<WallpaperPreset> {
        val d = dir(context)
        if (!d.exists()) return emptyList()
        val files = d.listFiles { f ->
            f.isFile && (f.extension.lowercase() in listOf("jpg", "jpeg", "png", "webp", "heic", "heif"))
        }?.sortedBy { it.lastModified() } ?: return emptyList()
        return files.mapIndexed { index, file ->
            WallpaperPreset(
                id = "custom_${file.name}",
                name = "Wallpaper ${index + 1}",
                source = WallpaperSource.ImageUri(Uri.fromFile(file)),
            )
        }
    }

    fun addFromUri(context: Context, uri: Uri): WallpaperPreset? {
        return runCatching {
            val d = dir(context)
            val ext = context.contentResolver.getType(uri)?.let { mime ->
                when {
                    mime.contains("png") -> "png"
                    mime.contains("webp") -> "webp"
                    else -> "jpg"
                }
            } ?: "jpg"
            val name = "wp_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.$ext"
            val outFile = File(d, name)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            WallpaperPreset(
                id = "custom_$name",
                name = "Wallpaper", // will be renumbered on reload
                source = WallpaperSource.ImageUri(Uri.fromFile(outFile)),
            )
        }.getOrNull()
    }
}
