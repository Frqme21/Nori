package frqme.isa.nori.workshop

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

/** One published .nori theme. Field names are tolerant across Worker versions. */
data class WorkshopTheme(
    val id: String,
    val name: String,
    val description: String,
    val author: String,
    val downloads: Int,
    val screenshotUrl: String?,
    val fileUrl: String?,
)

class WorkshopApiException(message: String) : IOException(message)

/** Pure HttpURLConnection + org.json: no networking SDK in the APK. */
object WorkshopApi {
    fun listThemes(): List<WorkshopTheme> {
        val raw = request("$WORKSHOP_API_URL/themes", "GET")
        if (raw.isEmpty()) return emptyList()
        val root = JSONTokener(String(raw, Charsets.UTF_8)).nextValue()
        val array = when (root) {
            is JSONArray -> root
            is JSONObject -> root.optJSONArray("themes")
                ?: root.optJSONArray("items")
                ?: root.optJSONArray("results")
                ?: root.optJSONArray("data")
                ?: JSONArray()
            else -> JSONArray()
        }
        return (0 until array.length()).mapNotNull { i ->
            val obj = array.optJSONObject(i) ?: return@mapNotNull null
            val id = firstText(obj, "id", "_id", "themeId", "slug") ?: return@mapNotNull null
            WorkshopTheme(
                id = id,
                name = firstText(obj, "name", "title", "riceName") ?: "Untitled rice", // Internal fallback, not user-facing
                description = firstText(obj, "description", "desc", "subtitle").orEmpty(),
                author = firstText(
                    obj, "author", "username", "githubUsername", "github", "user",
                    "owner", "owner_username", "ownerUsername",
                )
                    ?.removePrefix("@")
                    ?.let { if (it.contains('/')) it.substringAfterLast('/') else it }
                    ?: "creator",
                downloads = firstText(obj, "downloads", "downloadCount", "download_count", "count")
                    ?.toIntOrNull() ?: 0,
                screenshotUrl = firstText(
                    obj, "preview_url", "previewUrl", "screenshot_url", "screenshotUrl",
                    "image_url", "imageUrl", "image", "preview", "thumbnail_url",
                    "thumbnailUrl", "thumbnail",
                ),
                fileUrl = firstText(
                    obj, "nori_url", "noriUrl", "download_url", "downloadUrl",
                    "file_url", "fileUrl", "config_url", "configUrl",
                    "archiveUrl", "url", "file", "nori",
                ),
            )
        }
    }

    fun downloadTheme(theme: ThemeRef): ByteArray =
        getExternalBytes(theme.downloadUrl ?: "/themes/${encode(theme.id)}/download")

    /** Screenshots are hosted externally; resolve relative Worker paths too. */
    fun getExternalBytes(urlText: String): ByteArray {
        val full = when {
            urlText.startsWith("http://", true) || urlText.startsWith("https://", true) -> urlText
            urlText.startsWith("/") -> "$WORKSHOP_API_URL$urlText"
            else -> "$WORKSHOP_API_URL/$urlText"
        }
        return request(full, "GET")
    }

    fun uploadTheme(
        token: String,
        name: String,
        description: String,
        noriBytes: ByteArray,
        screenshotBytes: ByteArray?,
    ) {
        val multipart = multipart(
            fields = mapOf("name" to name, "description" to description),
            files = buildList {
                add(Part("file", "rice.nori", "application/zip", noriBytes))
                if (screenshotBytes != null) {
                    add(Part("preview", "preview.jpg", "image/jpeg", screenshotBytes))
                }
            },
        )
        request(
            "$WORKSHOP_API_URL/themes", "POST", token = token,
            body = multipart.first, contentType = multipart.second,
        )
    }

    fun updateTheme(
        token: String,
        id: String,
        name: String,
        description: String,
        noriBytes: ByteArray?,
        screenshotBytes: ByteArray?,
    ) {
        val multipart = multipart(
            fields = mapOf("name" to name, "description" to description),
            files = buildList {
                if (noriBytes != null) add(Part("file", "rice.nori", "application/zip", noriBytes))
                if (screenshotBytes != null) {
                    add(Part("preview", "preview.jpg", "image/jpeg", screenshotBytes))
                }
            },
        )
        request(
            "$WORKSHOP_API_URL/themes/${encode(id)}", "PUT", token = token,
            body = multipart.first, contentType = multipart.second,
        )
    }

    fun deleteTheme(token: String, id: String) {
        request("$WORKSHOP_API_URL/themes/${encode(id)}", "DELETE", token = token)
    }

    /** Download target resolved from the feed entry or the standard endpoint. */
    data class ThemeRef(val id: String, val downloadUrl: String? = null)

    private data class Part(
        val name: String,
        val filename: String,
        val contentType: String,
        val bytes: ByteArray,
    )

    private fun multipart(
        fields: Map<String, String>,
        files: List<Part>,
    ): Pair<ByteArray, String> {
        val boundary = "----NoriRice" + UUID.randomUUID().toString().replace("-", "")
        val out = ByteArrayOutputStream()
        fun write(text: String) = out.write(text.toByteArray(Charsets.UTF_8))
        fields.forEach { (key, value) ->
            write("--$boundary\r\n")
            write("Content-Disposition: form-data; name=\"$key\"\r\n\r\n")
            write("$value\r\n")
        }
        files.forEach { part ->
            write("--$boundary\r\n")
            write("Content-Disposition: form-data; name=\"${part.name}\"; filename=\"${part.filename}\"\r\n")
            write("Content-Type: ${part.contentType}\r\n\r\n")
            out.write(part.bytes)
            write("\r\n")
        }
        write("--$boundary--\r\n")
        return out.toByteArray() to "multipart/form-data; boundary=$boundary"
    }

    private fun request(
        urlText: String,
        method: String,
        token: String? = null,
        body: ByteArray? = null,
        contentType: String? = null,
    ): ByteArray {
        val connection = URL(urlText).openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = 20_000
        connection.readTimeout = 30_000
        connection.instanceFollowRedirects = true
        if (token != null) {
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("X-Auth-Token", token)
        }
        if (contentType != null) connection.setRequestProperty("Content-Type", contentType)
        if (body != null) {
            connection.doOutput = true
            connection.outputStream.use { it.write(body) }
        }
        try {
            val code = connection.responseCode
            val input = if (code in 200..299) connection.inputStream else connection.errorStream
            val bytes = input?.use { it.readBytes() } ?: ByteArray(0)
            if (code !in 200..299) {
                val detail = String(bytes, Charsets.UTF_8).take(180)
                    .replace(Regex("\\s+"), " ")
                throw WorkshopApiException("Server returned $code${if (detail.isBlank()) "" else ": $detail"}")
            }
            return bytes
        } finally {
            connection.disconnect()
        }
    }

    /** Accept string values, numbers and nested `{ url: ... }` objects. */
    private fun firstText(obj: JSONObject, vararg keys: String): String? {
        keys.forEach { key ->
            val value = obj.opt(key) ?: return@forEach
            when (value) {
                is String -> if (value.isNotBlank()) return value
                is Number -> return value.toString()
                is JSONObject -> {
                    value.optString("url").takeIf { it.isNotBlank() }?.let { return it }
                    value.optString("uri").takeIf { it.isNotBlank() }?.let { return it }
                }
            }
        }
        return null
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
