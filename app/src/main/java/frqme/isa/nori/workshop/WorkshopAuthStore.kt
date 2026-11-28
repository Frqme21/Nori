package frqme.isa.nori.workshop

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import org.json.JSONObject

/** GitHub sign-in state returned by the Worker's nori://auth redirect. */
data class WorkshopAuth(
    val token: String,
    val username: String,
    val avatarUrl: String = "",
)

object WorkshopAuthStore {
    private const val PREFS = "nori_workshop_auth"
    private const val KEY_TOKEN = "token"
    private const val KEY_USERNAME = "username"
    private const val KEY_AVATAR = "avatar"

    @Volatile
    var current: WorkshopAuth? = null
        private set

    /** Login opens in the browser, which redirects back to nori://auth. */
    fun loginUrl(): String = "$WORKSHOP_API_URL/auth/github/login"

    fun load(context: Context): WorkshopAuth? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val token = prefs.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }
        if (token == null) {
            current = null
            return null
        }
        val auth = WorkshopAuth(
            token = token,
            username = prefs.getString(KEY_USERNAME, null)?.takeIf { it.isNotBlank() }
                ?: usernameFromJwt(token)
                ?: "creator",
            avatarUrl = prefs.getString(KEY_AVATAR, null).orEmpty(),
        )
        current = auth
        return auth
    }

    fun save(context: Context, token: String, username: String, avatarUrl: String) {
        val auth = WorkshopAuth(
            token = token.trim(),
            username = username.trim().removePrefix("@")
                .ifBlank { usernameFromJwt(token) ?: "creator" },
            avatarUrl = avatarUrl.trim(),
        )
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_TOKEN, auth.token)
            .putString(KEY_USERNAME, auth.username)
            .putString(KEY_AVATAR, auth.avatarUrl)
            .apply()
        current = auth
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        current = null
    }

    /** Called from MainActivity for ACTION_VIEW on nori://auth. */
    fun consume(intent: Intent?): WorkshopAuth? {
        val uri = intent?.data ?: return null
        if (uri.scheme?.equals("nori", ignoreCase = true) != true) return null
        val token = firstParam(uri, "token", "access_token", "jwt", "session")
            ?: intent.getStringExtra("token")
            ?: return null
        if (token.isBlank()) return null

        val username = firstParam(uri, "username", "login", "user", "github", "githubUsername")
            ?: usernameFromJwt(token)
            ?: "creator"
        val avatar = firstParam(uri, "avatar", "avatar_url", "avatarUrl", "photo", "image")
            ?: intent.getStringExtra("avatar").orEmpty()
        val auth = WorkshopAuth(token.trim(), username.trim().removePrefix("@"), avatar.trim())
        current = auth
        return auth
    }

    /** Some redirects put the values in the fragment instead of the query. */
    private fun firstParam(uri: Uri, vararg names: String): String? {
        names.forEach { name ->
            uri.getQueryParameter(name)?.takeIf { it.isNotBlank() }?.let { return it }
        }
        val fragment = uri.fragment?.takeIf { it.isNotBlank() } ?: return null
        val fake = Uri.parse("nori://auth?$fragment")
        names.forEach { name ->
            fake.getQueryParameter(name)?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return null
    }

    /** Fallback display name when the callback only carries a signed token. */
    private fun usernameFromJwt(token: String): String? = runCatching {
        val parts = token.split('.')
        if (parts.size < 2) return null
        val padded = parts[1] + "=".repeat((4 - parts[1].length % 4) % 4)
        val payload = String(Base64.decode(padded, Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8)
        val json = JSONObject(payload)
        listOf("login", "username", "name", "sub").firstNotNullOfOrNull { key ->
            json.optString(key).takeIf { it.isNotBlank() }
        }
    }.getOrNull()
}
