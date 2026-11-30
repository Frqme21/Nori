package frqme.isa.nori.ui.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import frqme.isa.nori.R
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

internal data class WidgetProviderChoice(
    val info: AppWidgetProviderInfo,
    val label: String,
)

private data class ProviderEntry(
    val info: AppWidgetProviderInfo,
    val label: String,
    val appLabel: String,
    val preview: ImageBitmap?,
) {
    val searchKey: String = "$appLabel $label ${info.provider.packageName}".lowercase(Locale.getDefault())
}

/**
 * System widget picker. Providers are grouped by the app that owns them and
 * show the same preview bitmap the stock launcher uses.
 */
@Composable
internal fun SystemWidgetPickerDialog(
    accent: Color = Color.White,
    onDismiss: () -> Unit,
    onProviderChosen: (WidgetProviderChoice) -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val providers by produceState(initialValue = emptyList<ProviderEntry>(), context) {
        value = withContext(Dispatchers.Default) {
            val pm = context.packageManager
            val density = context.resources.displayMetrics.densityDpi
            AppWidgetManager.getInstance(context).installedProviders
                .map { info ->
                    val packageName = info.provider.packageName
                    val appLabel = runCatching {
                        val appInfo = pm.getApplicationInfo(packageName, 0)
                        pm.getApplicationLabel(appInfo).toString()
                    }.getOrDefault(packageName)
                    val label = runCatching { info.loadLabel(pm).toString() }
                        .getOrNull()
                        ?.takeIf { it.isNotBlank() }
                        ?: appLabel
                    val preview = runCatching {
                        info.loadPreviewImage(context, density)?.toBitmap()?.asImageBitmap()
                    }.getOrNull()
                    ProviderEntry(
                        info = info,
                        label = label,
                        appLabel = appLabel,
                        preview = preview,
                    )
                }
                .sortedWith(
                    compareBy<ProviderEntry> { it.appLabel.lowercase(Locale.getDefault()) }
                        .thenBy { it.label.lowercase(Locale.getDefault()) },
                )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.66f))
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .fillMaxWidth(0.92f)
                    .heightIn(max = 620.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xFF0C1220))
                    .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(26.dp))
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(18.dp),
            ) {
                Text(
                    text = stringResource(R.string.widget_picker_title),
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.widget_picker_subtitle),
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                )
                Spacer(Modifier.height(14.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    cursorBrush = SolidColor(accent),
                    textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.07f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    decorationBox = { inner ->
                        if (query.isBlank()) {
                            Text(
                                text = stringResource(R.string.widget_picker_search),
                                color = Color.White.copy(alpha = 0.38f),
                                fontSize = 13.sp,
                            )
                        }
                        inner()
                    },
                )
                Spacer(Modifier.height(12.dp))

                val filtered = remember(providers, query) {
                    providers.filter { it.searchKey.contains(query.trim().lowercase(Locale.getDefault())) }
                }
                val groups = remember(filtered) {
                    filtered.groupBy { it.appLabel }
                }
                LazyColumn(Modifier.fillMaxWidth()) {
                    if (groups.isEmpty()) {
                        item {
                            Box(
                                Modifier.fillMaxWidth().padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (providers.isEmpty()) {
                                        "No app widgets installed"
                                    } else {
                                        "No widgets match \"$query\""
                                    },
                                    color = Color.White.copy(alpha = 0.52f),
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                    groups.forEach { (appLabel, entries) ->
                        item(key = "header:$appLabel") {
                            Text(
                                text = appLabel,
                                color = accent.copy(alpha = 0.86f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                        items(entries, key = { it.info.provider.flattenToString() }) { entry ->
                            ProviderRow(entry, accent) {
                                onProviderChosen(
                                    WidgetProviderChoice(info = entry.info, label = entry.label),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderRow(
    entry: ProviderEntry,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.055f))
            .border(0.5.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val previewModifier = Modifier
            .size(width = 76.dp, height = 46.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.08f))
        val preview = entry.preview
        if (preview != null) {
            Image(
                bitmap = preview,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = previewModifier,
            )
        } else {
            Box(previewModifier, contentAlignment = Alignment.Center) {
                Text(
                    text = entry.appLabel.take(1).uppercase(Locale.getDefault()),
                    color = accent.copy(alpha = 0.8f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = entry.label,
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 13.sp,
                maxLines = 1,
            )
            Text(
                text = stringResource(R.string.widget_picker_size_format, entry.info.minWidth, entry.info.minHeight),
                color = Color.White.copy(alpha = 0.42f),
                fontSize = 10.sp,
            )
        }
    }
}
