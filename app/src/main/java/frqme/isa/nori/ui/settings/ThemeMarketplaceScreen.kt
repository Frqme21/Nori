package frqme.isa.nori.ui.settings

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import dev.chrisbanes.haze.HazeState
import frqme.isa.nori.R
import frqme.isa.nori.ui.glass.NoriGlassCard
import frqme.isa.nori.workshop.WorkshopApi
import frqme.isa.nori.workshop.WorkshopAuthStore
import frqme.isa.nori.workshop.WorkshopTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max

private enum class ThemeSort { LATEST, POPULAR }

/** Theme Hub: a single-column, frosted feed of community .nori rices. */
@Composable
fun ThemeMarketplaceScreen(
    hazeState: HazeState,
    accent: Color,
    authTick: Int,
    onBack: () -> Unit,
    /** Applies a downloaded rice; returns null on success or an error message. */
    onUse: suspend (WorkshopTheme) -> String?,
    /** Saves the .nori into Downloads; null means success. */
    onDownload: suspend (WorkshopTheme) -> String?,
    /** One-tap export of the current launcher for uploads. */
    onExportCurrent: () -> ByteArray,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()

    var authVersion by remember { mutableIntStateOf(0) }
    val auth = remember(authTick, authVersion) { WorkshopAuthStore.load(context) }
    var showManage by remember { mutableStateOf(false) }
    var showLogin by remember { mutableStateOf(false) }
    var detailTheme by remember { mutableStateOf<WorkshopTheme?>(null) }

    BackHandler(enabled = detailTheme != null) { detailTheme = null }

    var themes by remember { mutableStateOf<List<WorkshopTheme>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf(TextFieldValue("")) }
    var sort by remember { mutableStateOf(ThemeSort.LATEST) }
    var busyId by remember { mutableStateOf<String?>(null) }
    val pullRefreshState = rememberPullToRefreshState()

    fun refresh(pullRefresh: Boolean = false) {
        scope.launch(Dispatchers.IO) {
            loading = true
            if (pullRefresh) isRefreshing = true
            loadError = null
            try {
                themes = WorkshopApi.listThemes()
            } catch (e: Exception) {
                loadError = e.message?.takeIf { it.isNotBlank() } ?: "Could not reach the Theme Hub"
            } finally {
                loading = false
                isRefreshing = false
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    fun applyTheme(theme: WorkshopTheme) {
        busyId = theme.id
        scope.launch {
            val error = onUse(theme)
            busyId = null
            if (error != null) onNotify("Could not apply ${theme.name}: $error")
        }
    }

    fun saveTheme(theme: WorkshopTheme) {
        busyId = theme.id
        scope.launch {
            val error = onDownload(theme)
            busyId = null
            if (error != null) onNotify("Could not download ${theme.name}: $error")
        }
    }

    val visibleThemes = remember(themes, query.text, sort) {
        val needle = query.text.trim().removePrefix("@").lowercase()
        val matched = if (needle.isBlank()) {
            themes
        } else {
            themes.filter { theme ->
                theme.name.contains(needle, true) ||
                    theme.description.contains(needle, true) ||
                    theme.author.removePrefix("@").contains(needle, true)
            }
        }
        if (sort == ThemeSort.POPULAR) matched.sortedByDescending { it.downloads } else matched
    }

    Box(modifier.fillMaxSize()) {
        NoriGlassCard(
            hazeState = hazeState,
            shape = RectangleShape,
            tint = Color(0xFF070B14),
            opacity = 0.32f,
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

        if (showManage && auth != null) {
            ManageRicesScreen(
                auth = auth,
                hazeState = hazeState,
                accent = accent,
                onBack = { showManage = false },
                onExportCurrent = onExportCurrent,
                onNotify = onNotify,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f))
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
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.marketplace_title),
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.marketplace_subtitle),
                            color = Color.White.copy(alpha = 0.48f),
                            fontSize = 12.sp,
                        )
                    }
                }

                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                    NoriGlassCard(
                        hazeState = hazeState,
                        shape = RoundedCornerShape(22.dp),
                        tint = Color(0xFF0B101B),
                        opacity = 0.52f,
                        accent = accent,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = "Search",
                                tint = accent,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Box(Modifier.weight(1f)) {
                                if (query.text.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.marketplace_search_hint),
                                        color = Color.White.copy(alpha = 0.38f),
                                        fontSize = 13.sp,
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = androidx.compose.ui.text.TextStyle(
                                        color = Color.White,
                                        fontSize = 13.sp,
                                    ),
                                    cursorBrush = androidx.compose.ui.graphics.SolidColor(accent),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (query.text.isNotEmpty()) {
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.marketplace_clear_search),
                                    tint = Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { query = TextFieldValue("") },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = sort == ThemeSort.LATEST,
                            onClick = { sort = ThemeSort.LATEST },
                            label = { Text(stringResource(R.string.marketplace_tab_latest), fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.White.copy(alpha = 0.07f),
                                labelColor = Color.White.copy(alpha = 0.68f),
                                selectedContainerColor = accent.copy(alpha = 0.22f),
                                selectedLabelColor = Color.White,
                            ),
                        )
                        FilterChip(
                            selected = sort == ThemeSort.POPULAR,
                            onClick = { sort = ThemeSort.POPULAR },
                            label = { Text(stringResource(R.string.marketplace_tab_popular), fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color.White.copy(alpha = 0.07f),
                                labelColor = Color.White.copy(alpha = 0.68f),
                                selectedContainerColor = accent.copy(alpha = 0.22f),
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = { refresh(pullRefresh = true) },
                    state = pullRefreshState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 18.dp),
                    indicator = {
                        PullToRefreshDefaults.Indicator(
                            state = pullRefreshState,
                            isRefreshing = isRefreshing,
                            modifier = Modifier.align(Alignment.TopCenter),
                            containerColor = Color(0xFF0B101B).copy(alpha = 0.92f),
                            color = accent,
                        )
                    },
                ) {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (loading) {
                            item {
                                Box(
                                    Modifier.fillMaxWidth().padding(vertical = 80.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(color = accent)
                                }
                            }
                        }
                        if (loadError != null) {
                            item {
                                NoriGlassCard(
                                    hazeState = hazeState,
                                    shape = RoundedCornerShape(24.dp),
                                    tint = Color(0xFF0B101B),
                                    opacity = 0.6f,
                                    accent = accent,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        Modifier.fillMaxWidth().padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = loadError.orEmpty(),
                                            color = Color.White.copy(alpha = 0.8f),
                                            fontSize = 13.sp,
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        Button(
                                            onClick = { refresh() },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = accent.copy(alpha = 0.2f),
                                                contentColor = Color.White,
                                            ),
                                        ) { Text(stringResource(R.string.marketplace_retry)) }
                                    }
                                }
                            }
                        }
                        if (!loading && loadError == null && visibleThemes.isEmpty()) {
                            item {
                                Box(
                                    Modifier.fillMaxWidth().padding(vertical = 80.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (query.text.isBlank()) {
                                            stringResource(R.string.marketplace_no_rices)
                                        } else {
                                            stringResource(R.string.marketplace_no_rices_search, query.text)
                                        },
                                        color = Color.White.copy(alpha = 0.55f),
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                        }
                        items(items = visibleThemes, key = { it.id }) { theme ->
                            ThemeCard(
                                theme = theme,
                                hazeState = hazeState,
                                accent = accent,
                                busy = busyId == theme.id,
                                onOpen = { detailTheme = theme },
                                onUse = { applyTheme(theme) },
                                onDownload = { saveTheme(theme) },
                            )
                        }
                        item { Spacer(Modifier.height(96.dp)) }
                    }
                }
            }

            ExtendedFloatingActionButton(
                onClick = {
                    if (auth == null) showLogin = true else showManage = true
                },
                icon = {
                    Icon(
                        imageVector = if (auth == null) Icons.Rounded.Upload else Icons.Rounded.Tune,
                        contentDescription = null,
                    )
               },
                text = {
                    Text(
                        text = if (auth == null) stringResource(R.string.marketplace_upload_new) else stringResource(R.string.manage_rices_title),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                containerColor = accent,
                contentColor = onAccent(accent),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 18.dp, bottom = 18.dp),
            )
        }

        if (showLogin) {
            Dialog(onDismissRequest = { showLogin = false }) {
                NoriGlassCard(
                    hazeState = null,
                    shape = RoundedCornerShape(28.dp),
                    tint = Color(0xFF0B101B),
                    opacity = 0.94f,
                    accent = accent,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Upload,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.marketplace_login_prompt),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.marketplace_no_account),
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                        )
                        Spacer(Modifier.height(22.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { showLogin = false },
                                modifier = Modifier.weight(1f),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    Color.White.copy(alpha = 0.18f),
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color.White.copy(alpha = 0.75f),
                                ),
                                shape = RoundedCornerShape(50),
                            ) { Text(stringResource(R.string.marketplace_not_now), fontSize = 12.sp) }
                            Button(
                                onClick = {
                                    showLogin = false
                                    runCatching {
                                        uriHandler.openUri(WorkshopAuthStore.loginUrl())
                                    }.onFailure { onNotify("Could not open the sign-in page") }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = onAccent(accent),
                                ),
                                shape = RoundedCornerShape(50),
                            ) { Text(stringResource(R.string.marketplace_sign_in), fontSize = 12.sp) }
                        }
                    }
                }
            }
        }

        detailTheme?.let { selected ->
            ThemeDetailScreen(
                theme = selected,
                hazeState = hazeState,
                accent = accent,
                busy = busyId == selected.id,
                onBack = { detailTheme = null },
                onUse = { applyTheme(selected) },
                onDownload = { saveTheme(selected) },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun ThemeCard(
    theme: WorkshopTheme,
    hazeState: HazeState,
    accent: Color,
    busy: Boolean,
    onOpen: () -> Unit,
    onUse: () -> Unit,
    onDownload: () -> Unit,
) {
    val preview = rememberThemePreview(theme.screenshotUrl)
    NoriGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(26.dp),
        tint = Color(0xFF0B101B),
        opacity = 0.48f,
        accent = accent,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF0B101B))
                .clickable(onClick = onOpen),
        ) {
            if (preview != null) {
                Image(
                    bitmap = preview,
                    contentDescription = "${theme.name} preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(accent.copy(alpha = 0.22f), Color(0xFF0B101B)),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Wallpaper,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.35f),
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
            // Scrim keeps overlaid text readable over any screenshot.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF070B14).copy(alpha = 0.05f),
                                Color(0xFF070B14).copy(alpha = 0.45f),
                                Color(0xFF070B14).copy(alpha = 0.92f),
                            ),
                        ),
                    ),
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    text = theme.name,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (theme.description.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = theme.description,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.12f))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color.White.copy(alpha = 0.8f))) { append("@") }
                                append(theme.author)
                            },
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(
                        Icons.Rounded.FileDownload,
                        contentDescription = "Downloads",
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = theme.downloads.toString(),
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onUse,
                        enabled = !busy,
                        modifier = Modifier.weight(1f).height(42.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = onAccent(accent),
                            disabledContainerColor = accent.copy(alpha = 0.35f),
                            disabledContentColor = onAccent(accent),
                        ),
                        shape = RoundedCornerShape(50),
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                color = onAccent(accent),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                        } else {
                            Text(stringResource(R.string.marketplace_use), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = onDownload,
                        enabled = !busy,
                        modifier = Modifier.weight(1f).height(42.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            Color.White.copy(alpha = 0.7f),
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White,
                            disabledContentColor = Color.White.copy(alpha = 0.4f),
                        ),
                        shape = RoundedCornerShape(50),
                    ) { Text(stringResource(R.string.marketplace_download), fontSize = 13.sp) }
                }
            }
        }
    }
}

/** Full-screen rice page: whole screenshot plus details and the same actions. */
@Composable
private fun ThemeDetailScreen(
    theme: WorkshopTheme,
    hazeState: HazeState,
    accent: Color,
    busy: Boolean,
    onBack: () -> Unit,
    onUse: () -> Unit,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val preview = rememberThemePreview(theme.screenshotUrl)
    Box(modifier.fillMaxSize()) {
        NoriGlassCard(
            hazeState = hazeState,
            shape = RectangleShape,
            tint = Color(0xFF070B14),
            opacity = 0.42f,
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
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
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
                Text(
                    text = stringResource(R.string.marketplace_rice_details),
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF0B101B)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (preview != null) {
                        Image(
                            bitmap = preview,
                            contentDescription = "${theme.name} screenshot",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Wallpaper,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = theme.name,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (theme.description.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = theme.description,
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.marketplace_by_author, theme.author),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Icon(
                        Icons.Rounded.FileDownload,
                        contentDescription = "Downloads",
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.marketplace_downloads, theme.downloads),
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                    )
                }
                Spacer(Modifier.height(26.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onUse,
                        enabled = !busy,
                        modifier = Modifier.weight(1f).height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = onAccent(accent),
                            disabledContainerColor = accent.copy(alpha = 0.35f),
                            disabledContentColor = onAccent(accent),
                        ),
                        shape = RoundedCornerShape(50),
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                color = onAccent(accent),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Text(stringResource(R.string.marketplace_use), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = onDownload,
                        enabled = !busy,
                        modifier = Modifier.weight(1f).height(48.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            Color.White.copy(alpha = 0.7f),
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White,
                            disabledContentColor = Color.White.copy(alpha = 0.4f),
                        ),
                        shape = RoundedCornerShape(50),
                    ) { Text(stringResource(R.string.marketplace_download), fontSize = 14.sp) }
                }
                Spacer(Modifier.height(96.dp))
            }
        }
    }
}

@Composable
private fun rememberThemePreview(url: String?): ImageBitmap? {
    var preview by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(url) {
        preview = null
        if (url.isNullOrBlank()) return@LaunchedEffect
        preview = withContext(Dispatchers.IO) {
            runCatching {
                val bytes = WorkshopApi.getExternalBytes(url)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                val scale = max(1, bounds.outWidth / 1280)
                val options = BitmapFactory.Options().apply { inSampleSize = scale }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
            }.getOrNull()
        }
    }
    return preview
}
