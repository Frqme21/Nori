package frqme.isa.nori.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import frqme.isa.nori.R
import frqme.isa.nori.drawer.AppInfo
import frqme.isa.nori.ui.glass.NoriGlassCard
import java.util.Locale

/** Manage which installed apps stay out of the drawer and categories. */
@Composable
fun HiddenAppsScreen(
    apps: List<AppInfo>,
    hiddenPackages: Set<String>,
    hideEverywhere: Boolean,
    hazeState: HazeState,
    accent: Color = Color.White,
    onBack: () -> Unit,
    onToggleHidden: (String, Boolean) -> Unit,
    onToggleHideEverywhere: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val visible = remember(apps, query) {
        val needle = query.trim().lowercase(Locale.getDefault())
        if (needle.isBlank()) apps else apps.filter { it.searchKey.contains(needle) }
    }

    Box(modifier.fillMaxSize().navigationBarsPadding()) {
        NoriGlassCard(
            hazeState = hazeState,
            shape = RectangleShape,
            tint = Color(0xFF070B14),
            opacity = 0.3f,
            blurRadius = 24.dp,
            accent = accent,
            borderWidth = 0.dp,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        )

        LazyColumn(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 18.dp),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_rail_back),
                            contentDescription = "Back",
                            colorFilter = ColorFilter.tint(Color.White),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.hidden_apps_title),
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.hidden_apps_count, hiddenPackages.size),
                            color = Color.White.copy(alpha = 0.48f),
                            fontSize = 11.sp,
                        )
                    }
                }
            }

            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.16f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                        .padding(14.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.hidden_apps_hide_everywhere),
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 14.sp,
                            )
                            Text(
                                text = if (hideEverywhere) {
                                    "Hidden apps cannot be found in Spotlight either"
                                } else {
                                    "Hidden apps still appear in explicit Spotlight searches"
                                },
                                color = Color.White.copy(alpha = 0.44f),
                                fontSize = 10.sp,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Switch(
                            checked = hideEverywhere,
                            onCheckedChange = onToggleHideEverywhere,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF0F172A),
                                checkedTrackColor = accent,
                                uncheckedThumbColor = Color.White.copy(alpha = 0.72f),
                                uncheckedTrackColor = Color.White.copy(alpha = 0.16f),
                            ),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        cursorBrush = SolidColor(accent),
                        textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = 0.07f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        decorationBox = { inner ->
                            if (query.isBlank()) {
                                Text(
                                    text = stringResource(R.string.hidden_apps_search),
                                    color = Color.White.copy(alpha = 0.38f),
                                    fontSize = 12.sp,
                                )
                            }
                            inner()
                        },
                    )
                }
            }

            item { Spacer(Modifier.height(14.dp)) }

            items(visible, key = { it.packageName }) { app ->
                val checked = app.packageName in hiddenPackages
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onToggleHidden(app.packageName, !checked) }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        bitmap = app.icon,
                        contentDescription = null,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = app.label,
                            color = Color.White.copy(alpha = if (checked) 0.56f else 0.92f),
                            fontSize = 13.sp,
                            maxLines = 1,
                        )
                        Text(
                            text = app.packageName,
                            color = Color.White.copy(alpha = 0.32f),
                            fontSize = 9.sp,
                            maxLines = 1,
                        )
                    }
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onToggleHidden(app.packageName, it) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = accent,
                            uncheckedColor = Color.White.copy(alpha = 0.4f),
                        ),
                    )
                }
            }

            item { Spacer(Modifier.height(28.dp)) }
        }
    }
}
