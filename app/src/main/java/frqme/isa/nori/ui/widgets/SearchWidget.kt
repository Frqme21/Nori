package frqme.isa.nori.ui.widgets

import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import frqme.isa.nori.R
import frqme.isa.nori.ui.glass.NoriGlassCard

private const val GOOGLE_APP = "com.google.android.googlequicksearchbox"

/** Slim bar height, shared with the editor's selection outline. */
internal val SEARCH_BAR_HEIGHT = 46.dp

/** Native search bar widget: Nori Spotlight or a Murine-style Google pill. */
@Composable
internal fun SearchWidget(
    item: WidgetItem,
    hazeState: HazeState,
    accent: Color,
    iconRadius: Float,
    selected: Boolean,
    onOpenAppSearch: () -> Unit,
) {
    val context = LocalContext.current
    // SOFT deliberately uses the launcher's icon radius so the bar agrees with
    // the home grid; PILL is a true fully-rounded capsule.
    val outerShape = if (item.shape == WidgetShape.PILL) {
        RoundedCornerShape(50)
    } else {
        RoundedCornerShape(iconRadius.dp)
    }
    val innerShape = if (item.shape == WidgetShape.PILL) {
        RoundedCornerShape(50)
    } else {
        RoundedCornerShape((iconRadius - 4f).coerceAtLeast(10f).dp)
    }
    val borderAccent = if (selected) Color.White else accent

    // A widget cell is a full grid row; the bar itself stays a slim QSB-height
    // capsule centred in that cell instead of inflating to fill it.
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        NoriGlassCard(
            hazeState = hazeState,
            shape = outerShape,
            tint = Color(0xFF0B101B),
            opacity = if (selected) 0.30f else 0.22f,
            blurRadius = 14.dp,
            accent = borderAccent,
            borderWidth = if (item.showAccentBorder) 1.dp else 0.dp,
            onClick = if (item.searchMode == SearchMode.APPS) onOpenAppSearch else null,
            modifier = Modifier
                .fillMaxWidth()
                .height(SEARCH_BAR_HEIGHT),
        ) {
            when (item.searchMode) {
                SearchMode.APPS -> {
                    Row(
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_widget_search),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.84f)),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = stringResource(R.string.search_widget_hint),
                            color = Color.White.copy(alpha = 0.62f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Light,
                            maxLines = 1,
                        )
                    }
                }

                SearchMode.GOOGLE -> {
                    // Murine's search bar uses a lighter inset plate plus a
                    // separate circular assistant button. Keep that silhouette:
                    // it reads as a slim search bar, not a fat widget card.
                    Row(
                        Modifier
                            .fillMaxSize()
                            .padding(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(innerShape)
                                .background(Color.White.copy(alpha = 0.07f))
                                .border(
                                    0.5.dp,
                                    Color.White.copy(alpha = 0.09f),
                                    innerShape,
                                ),
                        ) {
                            Row(
                                Modifier
                                    .fillMaxSize()
                                    .padding(start = 8.dp, end = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SearchTapZone(
                                    label = "Open Google",
                                    onClick = { openGoogleApp(context) },
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.search_widget_google_glyph),
                                        style = TextStyle(
                                            brush = Brush.linearGradient(
                                                listOf(
                                                    Color(0xFF4285F4),
                                                    Color(0xFF34A853),
                                                    Color(0xFFFBBC05),
                                                    Color(0xFFEA4335),
                                                ),
                                            ),
                                            fontSize = 21.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                }

                                Spacer(Modifier.width(6.dp))

                                SearchTapZone(
                                    label = "Google web search",
                                    onClick = { openGoogleWebSearch(context) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                ) {
                                    Text(
                                        text = stringResource(R.string.search_widget_google),
                                        color = Color.White.copy(alpha = 0.48f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Light,
                                        maxLines = 1,
                                    )
                                }

                                SearchActionIcon(
                                    icon = R.drawable.ic_widget_mic,
                                    label = "Google voice search",
                                    tint = Color.White.copy(alpha = 0.82f),
                                    onClick = { openGoogleVoice(context) },
                                )
                                SearchActionIcon(
                                    icon = R.drawable.ic_widget_lens,
                                    label = "Google Lens",
                                    tint = Color.White.copy(alpha = 0.82f),
                                    onClick = { openGoogleLens(context) },
                                )
                            }
                        }

                        Spacer(Modifier.width(5.dp))

                        SearchTapZone(
                            label = "Google AI Mode",
                            onClick = { openGoogleAi(context) },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(
                                    0.5.dp,
                                    Color.White.copy(alpha = 0.12f),
                                    CircleShape,
                                ),
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_widget_sparkle),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(accent),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchTapZone(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun SearchActionIcon(
    icon: Int,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    SearchTapZone(
        label = label,
        onClick = onClick,
        modifier = Modifier.size(28.dp),
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = label,
            colorFilter = ColorFilter.tint(tint),
            modifier = Modifier.size(16.dp),
        )
    }
}

private fun openGoogleApp(context: Context) {
    val launch = context.packageManager.getLaunchIntentForPackage(GOOGLE_APP)
    if (launch != null) {
        runCatching {
            context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
    }
    openUrl(context, "https://google.com")
}

private fun openGoogleWebSearch(context: Context) {
    val global = Intent(SearchManager.INTENT_ACTION_GLOBAL_SEARCH)
        .setPackage(GOOGLE_APP)
        .putExtra(SearchManager.QUERY, "")
    val web = Intent(Intent.ACTION_WEB_SEARCH).setPackage(GOOGLE_APP)
    val anyWeb = Intent(Intent.ACTION_WEB_SEARCH)
    val browser = Intent(Intent.ACTION_VIEW, Uri.parse("https://google.com"))
    if (!startFirst(context, listOf(global, web, anyWeb, browser))) {
        openUrl(context, "https://google.com")
    }
}

private fun openGoogleVoice(context: Context) {
    val voice = Intent(RecognizerIntent.ACTION_WEB_SEARCH)
        .setPackage(GOOGLE_APP)
        .putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH,
        )
    val anyVoice = Intent(RecognizerIntent.ACTION_WEB_SEARCH)
        .putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH,
        )
    val speech = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .setPackage(GOOGLE_APP)
        .putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH,
        )
    val browser = Intent(Intent.ACTION_VIEW, Uri.parse("https://google.com"))
    if (!startFirst(context, listOf(voice, anyVoice, speech, browser))) {
        openUrl(context, "https://google.com")
    }
}

private fun openGoogleLens(context: Context) {
    val lens = Intent(Intent.ACTION_VIEW, Uri.parse("google://lens")).setPackage(GOOGLE_APP)
    val anyLens = Intent(Intent.ACTION_VIEW, Uri.parse("google://lens"))
    val browser = Intent(Intent.ACTION_VIEW, Uri.parse("https://google.com"))
    startFirst(context, listOf(lens, anyLens, browser))
}

private fun openGoogleAi(context: Context) {
    // The Google App declares this URL and turns it into native AI Mode;
    // without the app the same intent simply lands in the default browser.
    openUrl(context, "https://google.com")
}

private fun openUrl(context: Context, url: String) {
    val uri = Uri.parse(url)
    val google = Intent(Intent.ACTION_VIEW, uri).setPackage(GOOGLE_APP)
    val browser = Intent(Intent.ACTION_VIEW, uri)
    startFirst(context, listOf(google, browser))
}

private fun startFirst(context: Context, intents: List<Intent>): Boolean {
    intents.forEach { intent ->
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return true
        } catch (_: ActivityNotFoundException) {
            // Try the next target.
        } catch (_: SecurityException) {
            // Package may be installed but not export this entry point.
        }
    }
    return false
}
