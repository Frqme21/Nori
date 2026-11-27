package frqme.isa.nori.iconpack

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.res.ResourcesCompat
import frqme.isa.nori.drawer.rasterize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream

data class IconPackInfo(
    val packageName: String,
    val label: String,
)

/**
 * Finds installed icon packs and resolves their appfilter mappings. Packs
 * normally ship an `appfilter.xml` (or `drawable.xml`) in assets; we also
 * accept an `appfilter` XML resource. Anything that declares item mappings is
 * treated as a usable pack.
 */
object IconPackRepository {
    fun findInstalled(context: Context): List<IconPackInfo> {
        val pm = context.packageManager
        return pm.getInstalledApplications(0)
            .filter { it.packageName != context.packageName && it.enabled }
            .mapNotNull { app ->
                runCatching {
                    val packContext = context.createPackageContext(app.packageName, 0)
                    val hasMappings = hasAsset(packContext, "appfilter.xml") ||
                        hasAsset(packContext, "drawable.xml") ||
                        packContext.resources.getIdentifier("appfilter", "xml", app.packageName) != 0
                    if (hasMappings) {
                        IconPackInfo(app.packageName, pm.getApplicationLabel(app).toString())
                    } else {
                        null
                    }
                }.getOrNull()
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun hasAsset(context: Context, name: String): Boolean = try {
        context.assets.open(name).use { true }
    } catch (_: Exception) {
        false
    }
}

/** Loads one pack's component-to-drawable map and rasterizes its icons. */
class IconPackLoader(
    context: Context,
    private val packageName: String,
) {
    private val packContext = context.createPackageContext(packageName, 0)
    private val resources = packContext.resources
    private val mappings: Map<String, String> by lazy { readMappings() }

    fun drawableNameFor(packageName: String, className: String): String? =
        mappings["$packageName/$className"]

    fun icon(drawableName: String, px: Int): ImageBitmap? {
        val name = drawableName.substringBeforeLast('.')
        val id = resources.getIdentifier(name, "drawable", this.packageName)
            .takeIf { it != 0 }
            ?: resources.getIdentifier(name, "mipmap", this.packageName)
        if (id == 0) return null
        val drawable: Drawable = ResourcesCompat.getDrawable(resources, id, null) ?: return null
        return runCatching { rasterize(drawable, px) }.getOrNull()
    }

    private fun readMappings(): Map<String, String> {
        val result = mutableMapOf<String, String>()
        for (name in listOf("appfilter.xml", "drawable.xml")) {
            try {
                packContext.assets.open(name).use { parse(it, result) }
            } catch (_: Exception) {
            }
        }
        val resId = resources.getIdentifier("appfilter", "xml", packageName)
        if (resId != 0) {
            runCatching {
                val parser = resources.getXml(resId)
                parse(parser, result)
            }
        }
        return result
    }

    private fun parse(input: InputStream, result: MutableMap<String, String>) {
        val parser = XmlPullParserFactory.newInstance().newPullParser().apply {
            setInput(input, null)
        }
        readItems(parser, result)
    }

    private fun parse(parser: XmlPullParser, result: MutableMap<String, String>) {
        readItems(parser, result)
    }

    private fun readItems(parser: XmlPullParser, result: MutableMap<String, String>) {
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                val component = parser.getAttributeValue(null, "component")
                val drawable = parser.getAttributeValue(null, "drawable")
                if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                    result[normalize(component)] = drawable
                }
            }
            event = parser.next()
        }
    }

    private fun normalize(component: String): String = component
        .removePrefix("ComponentInfo{")
        .removeSuffix("}")
        .trim()
}

@Composable
fun rememberInstalledIconPacks(): List<IconPackInfo> {
    val context = LocalContext.current
    val packs = remember { mutableStateOf(emptyList<IconPackInfo>()) }
    LaunchedEffect(context) {
        packs.value = withContext(Dispatchers.IO) { IconPackRepository.findInstalled(context) }
    }
    return packs.value
}
