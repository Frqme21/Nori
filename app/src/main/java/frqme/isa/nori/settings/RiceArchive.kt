package frqme.isa.nori.settings

import android.appwidget.AppWidgetHost
import android.content.Context
import frqme.isa.nori.belt.TiltDirection
import frqme.isa.nori.homeicons.HomeIconItem
import frqme.isa.nori.homeicons.HomeIconStore
import frqme.isa.nori.homeicons.clamped
import frqme.isa.nori.homeicons.normalizeHomePageCount
import frqme.isa.nori.ui.home.DockSettings
import frqme.isa.nori.ui.home.DockSettingsStore
import frqme.isa.nori.ui.widgets.ClockTheme
import frqme.isa.nori.ui.widgets.SearchMode
import frqme.isa.nori.ui.widgets.clamped
import frqme.isa.nori.ui.widgets.deleteUnusedAppWidgetIds
import frqme.isa.nori.ui.widgets.VisualizerBackground
import frqme.isa.nori.ui.widgets.VisualizerShape
import frqme.isa.nori.ui.widgets.WidgetItem
import frqme.isa.nori.ui.widgets.WidgetSettingsStore
import frqme.isa.nori.ui.widgets.WidgetShape
import frqme.isa.nori.ui.widgets.WidgetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * One `.nori` implementation for every entry point: Settings export/import,
 * marketplace downloads and marketplace uploads all round-trip through here.
 */
object RiceArchive {
    /** Old archives have no page keys, so they resolve to a single page. */
    private fun highestPage(json: String): Int = runCatching {
        val array = JSONArray(json)
        (0 until array.length()).maxOf { index ->
            array.optJSONObject(index)?.optInt("page", 0) ?: 0
        }
    }.getOrDefault(0)

    /** Serialize the current launcher state into a .nori ZIP in memory. */
    fun export(
        context: Context,
        settings: LauncherSettings,
        dock: DockSettings,
        includeWallpapers: Boolean = true,
    ): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(BufferedOutputStream(bytes)).use { zos ->
            val rice = JSONObject()
            rice.put("version", 1)

            val ls = JSONObject()
            ls.put("beltSide", settings.beltSide.name)
            ls.put("dockVisible", settings.dockVisible)
            ls.put("iconPack", settings.iconPack.name)
            ls.put("iconPackPackage", settings.iconPackPackage ?: JSONObject.NULL)
            ls.put("iconCornerRadius", settings.iconCornerRadius.toDouble())
            ls.put("activeWallpaperId", settings.activeWallpaperId)
            ls.put("hiddenWallpaperIds", JSONArray(settings.hiddenWallpaperIds.toList()))
            ls.put("homeIconsEnabled", settings.homeIconsEnabled)
            ls.put("homePageCount", normalizeHomePageCount(settings.homePageCount))
            ls.put("homeIconSize", settings.homeIconSize.toDouble())
            ls.put("swipeDownNotifications", settings.swipeDownNotifications)
            ls.put("drawerStyle", settings.drawerStyle.name)
            ls.put("wallpaperSwitcherStyle", settings.wallpaperSwitcherStyle.name)
            ls.put("autoOpenKeyboard", settings.autoOpenKeyboard)
            ls.put("hiddenAppPackages", JSONArray(settings.hiddenAppPackages.toList()))
            ls.put("hideHiddenAppsEverywhere", settings.hideHiddenAppsEverywhere)
            ls.put("parallaxEnabled", settings.parallaxEnabled)
            ls.put("parallaxIntensity", settings.parallaxIntensity.toDouble())
            ls.put("hasCompletedOnboarding", settings.hasCompletedOnboarding)
            rice.put("launcherSettings", ls)

            val dockJson = JSONObject()
            dockJson.put("packages", JSONArray(dock.packages))
            dockJson.put("slotCount", dock.slotCount)
            dockJson.put("opacity", dock.opacity.toDouble())
            dockJson.put("blur", dock.blur.toDouble())
            dockJson.put("radius", dock.radius.toDouble())
            dockJson.put("wallpaperIndex", dock.wallpaperIndex)
            rice.put("dockSettings", dockJson)

            val hiPrefs = context.getSharedPreferences("nori_home_icons", Context.MODE_PRIVATE)
            rice.put("homeIconsJson", hiPrefs.getString("items", "[]") ?: "[]")
            val wPrefs = context.getSharedPreferences("nori_widgets", Context.MODE_PRIVATE)
            rice.put("widgetsJson", wPrefs.getString("items", "[]") ?: "[]")

            zos.putNextEntry(ZipEntry("rice.json"))
            zos.write(rice.toString(2).toByteArray())
            zos.closeEntry()

            if (includeWallpapers) {
                val wpDir = File(context.filesDir, "wallpapers")
                if (wpDir.exists() && wpDir.isDirectory) {
                    wpDir.listFiles()?.forEach { f ->
                        if (f.isFile) {
                            zos.putNextEntry(ZipEntry("wallpapers/" + f.name))
                            FileInputStream(f).use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                }
            }
        }
        return bytes.toByteArray()
    }

    /**
     * Restore a .nori archive, filtering apps the device does not have and
     * replacing missing dock slots. Wallpapers are written before settings so
     * the restored wallpaper id always resolves.
     */
    suspend fun applyImported(
        context: Context,
        bytes: ByteArray,
        settingsStore: LauncherSettingsStore,
        dockStore: DockSettingsStore,
        homeIconStore: HomeIconStore,
        widgetStore: WidgetSettingsStore,
        appWidgetHost: AppWidgetHost,
        onWallpapersReloaded: () -> Unit,
    ) = withContext(Dispatchers.IO) {
        ZipInputStream(BufferedInputStream(ByteArrayInputStream(bytes))).use { zis ->
            var entry = zis.nextEntry
            var riceJsonStr: String? = null
            while (entry != null) {
                val name = entry.name
                if (name == "rice.json") {
                    riceJsonStr = zis.readBytes().toString(Charsets.UTF_8)
                } else if (name.startsWith("wallpapers/") && !entry.isDirectory) {
                    val safeName = File(name).name
                    if (safeName.isNotBlank() && !safeName.contains("..")) {
                        val wpDir = File(context.filesDir, "wallpapers")
                        wpDir.mkdirs()
                        File(wpDir, safeName).outputStream().use { fos -> zis.copyTo(fos) }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }

            val raw = riceJsonStr ?: return@withContext
            val rice = JSONObject(raw)
            val installedPackages = installedLauncherPackages(context)
            val homeIconsRaw = rice.optString("homeIconsJson", "[]")
            val widgetsRaw = rice.optString("widgetsJson", "[]")

            if (rice.has("launcherSettings")) {
                val ls = rice.getJSONObject("launcherSettings")
                // If an archive predates the page-count key, infer it from any
                // page-tagged items so no imported page is silently hidden.
                val importedPageCount = normalizeHomePageCount(
                    maxOf(
                        if (ls.has("homePageCount")) ls.optInt("homePageCount", 1) else 1,
                        highestPage(homeIconsRaw) + 1,
                        highestPage(widgetsRaw) + 1,
                    ),
                )
                val newSettings = settingsStore.saved.copy(
                    beltSide = runCatching {
                        TiltDirection.valueOf(ls.optString("beltSide", "RIGHT"))
                    }.getOrDefault(TiltDirection.RIGHT),
                    dockVisible = ls.optBoolean("dockVisible", true),
                    iconPack = runCatching {
                        IconPackStyle.valueOf(ls.optString("iconPack", "SYSTEM"))
                    }.getOrDefault(IconPackStyle.SYSTEM),
                    iconPackPackage = if (ls.isNull("iconPackPackage")) null else ls.optString("iconPackPackage"),
                    iconCornerRadius = ls.optDouble("iconCornerRadius", 14.0).toFloat(),
                    activeWallpaperId = ls.optString("activeWallpaperId", "wall-1"),
                    hiddenWallpaperIds = runCatching {
                        val arr = ls.optJSONArray("hiddenWallpaperIds") ?: JSONArray()
                        (0 until arr.length()).map { arr.getString(it) }.toSet()
                    }.getOrDefault(emptySet()),
                    homeIconsEnabled = ls.optBoolean("homeIconsEnabled", false),
                    homePageCount = importedPageCount,
                    homeIconSize = ls.optDouble("homeIconSize", 48.0).toFloat(),
                    swipeDownNotifications = ls.optBoolean("swipeDownNotifications", true),
                    drawerStyle = runCatching {
                        DrawerStyle.valueOf(ls.optString("drawerStyle", "GRID"))
                    }.getOrDefault(DrawerStyle.GRID),
                    // Older rice files had no style key: keep Belt so imports
                    // never silently change the layout.
                    wallpaperSwitcherStyle = runCatching {
                        WallpaperSwitcherStyle.valueOf(
                            ls.optString("wallpaperSwitcherStyle", WallpaperSwitcherStyle.BELT.name),
                        )
                    }.getOrDefault(WallpaperSwitcherStyle.BELT),
                    autoOpenKeyboard = ls.optBoolean("autoOpenKeyboard", true),
                    hiddenAppPackages = runCatching {
                        val arr = ls.optJSONArray("hiddenAppPackages") ?: JSONArray()
                        (0 until arr.length())
                            .map { arr.optString(it) }
                            .filter { it.isNotBlank() }
                            .toSet()
                    }.getOrDefault(emptySet()),
                    hideHiddenAppsEverywhere = ls.optBoolean("hideHiddenAppsEverywhere", false),
                    parallaxEnabled = ls.optBoolean("parallaxEnabled", true),
                    parallaxIntensity = ls.optDouble("parallaxIntensity", 0.6)
                        .toFloat()
                        .coerceIn(0f, 1f),
                    // Older files predate onboarding; keep this device's state.
                    hasCompletedOnboarding = if (ls.has("hasCompletedOnboarding")) {
                        ls.optBoolean("hasCompletedOnboarding", false)
                    } else {
                        settingsStore.saved.hasCompletedOnboarding
                    },
                )
                settingsStore.save(newSettings)
            }

            if (rice.has("homeIconsJson")) {
                runCatching {
                    val arr = JSONArray(homeIconsRaw)
                    val items = (0 until arr.length()).mapNotNull { i ->
                        val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                        val isFolder = obj.optBoolean("isFolder", false)
                        val pkg = obj.optString("packageName", "")
                        if (!isFolder && pkg.isBlank()) return@mapNotNull null
                        val folderPkgs = obj.optJSONArray("folderPackages")?.let { a ->
                            (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }
                        } ?: emptyList()
                        HomeIconItem(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            packageName = pkg,
                            column = obj.optInt("column", 0),
                            row = obj.optInt("row", 0),
                            width = obj.optInt("width", 1),
                            height = obj.optInt("height", 1),
                            isFolder = isFolder,
                            folderName = obj.optString("folderName", "Folder"),
                            folderPackages = folderPkgs,
                            page = obj.optInt("page", 0),
                        ).clamped()
                    }
                    homeIconStore.save(sanitizeImportedIcons(items, installedPackages))
                }
            }

            val dockObj = rice.optJSONObject("dockSettings") ?: rice.optJSONObject("dock")
            val importedDock = if (dockObj != null) {
                val packages = dockObj.optJSONArray("packages")
                    ?.let { arr -> (0 until arr.length()).map { arr.optString(it) } }
                    ?.filter { it.isNotBlank() }
                    ?: dockStore.saved.packages
                DockSettings(
                    packages = packages,
                    slotCount = dockObj.optInt("slotCount", dockStore.saved.slotCount),
                    opacity = dockObj.optDouble("opacity", dockStore.saved.opacity.toDouble()).toFloat(),
                    blur = dockObj.optDouble("blur", dockStore.saved.blur.toDouble()).toFloat(),
                    radius = dockObj.optDouble("radius", dockStore.saved.radius.toDouble()).toFloat(),
                    wallpaperIndex = dockObj.optInt("wallpaperIndex", dockStore.saved.wallpaperIndex),
                )
            } else {
                dockStore.saved
            }
            dockStore.save(resolveImportedDock(context, importedDock))

            if (rice.has("widgetsJson")) {
                runCatching {
                    val arr = JSONArray(widgetsRaw)
                    val items = (0 until arr.length()).mapNotNull { i ->
                        val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                        val type = runCatching {
                            WidgetType.valueOf(obj.optString("type", WidgetType.CLOCK.name))
                        }.getOrNull() ?: return@mapNotNull null
                        WidgetItem(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            type = type,
                            column = obj.optInt("column", 0),
                            row = obj.optInt("row", 0),
                            width = obj.optInt("width", type.defaultWidth),
                            height = obj.optInt("height", type.defaultHeight),
                            shape = runCatching {
                                WidgetShape.valueOf(obj.optString("shape", WidgetShape.SOFT.name))
                            }.getOrDefault(WidgetShape.SOFT),
                            cornerRadius = obj.optDouble("cornerRadius", 20.0).toFloat(),
                            clockTheme = runCatching {
                                ClockTheme.valueOf(obj.optString("clockTheme", ClockTheme.PAPER.name))
                            }.getOrDefault(ClockTheme.PAPER),
                            clockScale = obj.optDouble("clockScale", 1.0).toFloat(),
                            clockGlass = obj.optBoolean("clockGlass", false),
                            clockBlur = obj.optDouble("clockBlur", 16.0).toFloat(),
                            showTime = obj.optBoolean("showTime", true),
                            showDate = obj.optBoolean("showDate", true),
                            showSeconds = obj.optBoolean("showSeconds", false),
                            showArtwork = obj.optBoolean("showArtwork", true),
                            showMediaInfo = obj.optBoolean("showMediaInfo", true),
                            showMediaControls = obj.optBoolean("showMediaControls", true),
                            showShortcutLabels = obj.optBoolean("showShortcutLabels", false),
                            shortcutPackages = obj.optJSONArray("shortcutPackages")?.let { a ->
                                (0 until a.length()).map { a.optString(it) }
                                    .filter { it.isNotBlank() }.distinct().take(4)
                            } ?: emptyList(),
                            visualizerShape = runCatching {
                                VisualizerShape.valueOf(
                                    obj.optString("visualizerShape", VisualizerShape.BARS.name),
                                )
                            }.getOrDefault(VisualizerShape.BARS),
                            visualizerBackground = runCatching {
                                VisualizerBackground.valueOf(
                                    obj.optString("visualizerBackground", VisualizerBackground.GLOW.name),
                                )
                            }.getOrDefault(VisualizerBackground.GLOW),
                            searchMode = runCatching {
                                SearchMode.valueOf(obj.optString("searchMode", SearchMode.APPS.name))
                            }.getOrDefault(SearchMode.APPS),
                            showAccentBorder = obj.optBoolean("showAccentBorder", true),
                            appWidgetId = obj.optInt("appWidgetId", -1),
                            page = obj.optInt("page", 0),
                        ).clamped().takeIf {
                            it.type != WidgetType.EXTERNAL || it.appWidgetId >= 0
                        }
                    }
                    widgetStore.save(items)
                    // Imported ids belong to another host; drop local bindings
                    // that are not in the restored layout.
                    appWidgetHost.deleteUnusedAppWidgetIds(items)
                }
            }

            withContext(Dispatchers.Main) { onWallpapersReloaded() }
        }
    }
}
