package frqme.isa.nori.drawer

import android.content.pm.ApplicationInfo
import android.os.Build
import java.util.Locale

/** Categories used by the bento drawer view. */
enum class AppCategory(val label: String) {
    SOCIAL("Social"),
    UTILITIES("Utilities"),
    MEDIA("Media"),
    PRODUCTIVITY("Productivity"),
    GAMES("Games"),
    TOOLS("Tools"),
}

/**
 * Best-effort classification for installed apps. Android's own
 * [ApplicationInfo.category] wins; package-name and system-flag heuristics
 * cover the many apps that leave it undefined.
 */
object AppCategories {
    fun from(packageName: String, info: ApplicationInfo?): AppCategory {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && info != null) {
            when (info.category) {
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_IMAGE,
                -> return AppCategory.MEDIA
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_MAPS,
                ApplicationInfo.CATEGORY_NEWS,
                ApplicationInfo.CATEGORY_PRODUCTIVITY,
                -> return AppCategory.PRODUCTIVITY
            }
        }

        val pkg = packageName.lowercase(Locale.ROOT)
        val flags = info?.flags ?: 0
        val isSystem = flags and (
            ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
            ) != 0
        if (
            isSystem ||
            pkg.startsWith("com.android.") ||
            pkg.startsWith("android.") ||
            pkg == "com.google.android.gms" ||
            pkg.contains(".systemui") ||
            pkg.contains(".launcher")
        ) {
            return AppCategory.UTILITIES
        }

        if (hasAny(
                pkg,
                "whatsapp",
                "discord",
                "telegram",
                "instagram",
                "facebook",
                "snapchat",
                "twitter",
                "reddit",
                "messenger",
                "wechat",
                "linkedin",
                "signal",
            )
        ) {
            return AppCategory.SOCIAL
        }

        if (hasAny(
                pkg,
                "game",
                "minecraft",
                "roblox",
                "fortnite",
                "steam",
                "playstation",
                "xbox",
                "nintendo",
            )
        ) {
            return AppCategory.GAMES
        }

        if (hasAny(
                pkg,
                "camera",
                "gallery",
                "photo",
                "video",
                "music",
                "spotify",
                "youtube",
                "netflix",
                "vlc",
                "media",
                "player",
                "audacity",
                "podcast",
            )
        ) {
            return AppCategory.MEDIA
        }

        if (hasAny(
                pkg,
                "calendar",
                "gmail",
                "mail",
                "docs",
                "sheets",
                "slides",
                "office",
                "notes",
                "notepad",
                "evernote",
                "notion",
                "obsidian",
                "todo",
                "task",
                "drive",
                "dropbox",
                "onedrive",
            )
        ) {
            return AppCategory.PRODUCTIVITY
        }

        if (hasAny(
                pkg,
                "browser",
                "chrome",
                "firefox",
                "terminal",
                "keyboard",
                "file",
                "manager",
                "battery",
                "wifi",
                "bluetooth",
                "flashlight",
                "calculator",
                "scanner",
                "cleaner",
                "booster",
                "vpn",
            )
        ) {
            return AppCategory.TOOLS
        }

        return AppCategory.TOOLS
    }

    private fun hasAny(pkg: String, vararg tokens: String): Boolean =
        tokens.any { pkg.contains(it) }
}
