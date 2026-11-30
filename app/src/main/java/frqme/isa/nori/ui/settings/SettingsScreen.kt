package frqme.isa.nori.ui.settings

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded._3dRotation
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import frqme.isa.nori.R
import frqme.isa.nori.homeicons.MAX_HOME_PAGES
import frqme.isa.nori.ui.glass.NoriGlassCard
import frqme.isa.nori.belt.TiltDirection
import frqme.isa.nori.iconpack.IconPackInfo
import frqme.isa.nori.settings.DrawerStyle
import frqme.isa.nori.settings.IconPackStyle
import frqme.isa.nori.settings.LauncherSettings
import frqme.isa.nori.settings.WallpaperSwitcherStyle
import kotlin.math.roundToInt

/** Minimal Settings surface using the same glass language as the dock/editor. */
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    hazeState: HazeState,
    accent: Color = Color.White,
    onBack: () -> Unit,
    onBeltSideToggle: () -> Unit,
    onWallpaperSwitcherStyleChange: (WallpaperSwitcherStyle) -> Unit,
    onDrawerStyleChange: (DrawerStyle) -> Unit,
    onAutoOpenKeyboardToggle: () -> Unit,
    onHomeIconsToggle: () -> Unit,
    onAddHomePage: () -> Unit,
    onRemoveLastPage: () -> Unit,
    canRemoveLastPage: Boolean,
    onSwipeDownNotificationsToggle: () -> Unit,
    onDockVisibleToggle: () -> Unit,
    onParallaxToggle: () -> Unit,
    onParallaxIntensityChange: (Float) -> Unit,
    onDepthWallpapersToggle: () -> Unit,
    iconPacks: List<IconPackInfo>,
    onIconPackChange: (IconPackStyle) -> Unit,
    onIconPackPackageChange: (String?) -> Unit,
    onIconCornerRadiusChange: (Float) -> Unit,
    onHomeIconSizeChange: (Float) -> Unit,
    dockPreview: @Composable () -> Unit,
    onOpenDockEditor: () -> Unit,
    onOpenWallpaperManager: () -> Unit,
    onOpenHiddenApps: () -> Unit,
    onExportRice: (Boolean) -> Unit,
    onImportRice: () -> Unit,
    onOpenMarketplace: () -> Unit,
    isDefaultLauncher: Boolean = false,
    onSetDefaultLauncher: () -> Unit = {},
    onReplayWalkthrough: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // While the corner slider is held, peel back the settings glass so the
    // real dock behind it can be seen changing live.
    var previewing by remember { mutableStateOf(false) }
    var includeWallpapers by remember { mutableStateOf(true) }
    val uriHandler = LocalUriHandler.current
    val reveal by animateFloatAsState(
        targetValue = if (previewing) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "icon-preview-reveal",
    )
    val dimAlpha by animateFloatAsState(
        targetValue = if (previewing) 0f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "icon-preview-dim",
    )

    Box(modifier.fillMaxSize()) {
        NoriGlassCard(
            hazeState = hazeState,
            shape = RectangleShape,
            tint = Color(0xFF070B14),
            opacity = if (previewing) 0f else 0.28f,
            blurRadius = if (previewing) 0.dp else 24.dp,
            accent = accent,
            // A hairline would ring the whole screen; the sheet is edge-to-edge.
            borderWidth = 0.dp,
            modifier = Modifier.fillMaxSize(),
        )

        // Keeps home gestures from firing through empty areas while this
        // sheet is leaving the screen.
        Box(
            Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        )

        // Live dock preview: shown only while the slider is held, so the
        // corner change can be judged on real icons instead of a thumbnail.
        if (previewing || reveal > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = reveal },
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
                    dockPreview()
                }
            }
        }

        LazyColumn(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = dimAlpha }
                        .padding(top = 18.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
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
                            text = stringResource(R.string.settings_title),
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.settings_subtitle),
                            color = Color.White.copy(alpha = 0.48f),
                            fontSize = 12.sp,
                        )
                    }
                }
            }

            item {
                SettingsSection(title = "Launcher", alpha = dimAlpha) {
                    DefaultLauncherRow(
                        isDefaultLauncher = isDefaultLauncher,
                        accent = accent,
                        onClick = onSetDefaultLauncher,
                    )
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_home_screens), alpha = dimAlpha) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Add,
                        title = stringResource(R.string.settings_add_home_page),
                        subtitle = stringResource(R.string.settings_add_home_page_subtitle, settings.homePageCount, MAX_HOME_PAGES),
                        onClick = onAddHomePage,
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Rounded.Delete,
                        title = stringResource(R.string.settings_remove_last_page),
                        subtitle = if (canRemoveLastPage) {
                            stringResource(R.string.settings_remove_last_page_empty, settings.homePageCount)
                        } else {
                            stringResource(R.string.settings_remove_last_page_blocked)
                        },
                        onClick = onRemoveLastPage,
                    )
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_appearance), alpha = dimAlpha) {
                    SettingsToggleRow(
                        icon = Icons.Rounded.SwapHoriz,
                        title = stringResource(R.string.settings_belt_side),
                        subtitle = if (settings.beltSide == TiltDirection.RIGHT) {
                            stringResource(R.string.settings_belt_side_right)
                        } else {
                            stringResource(R.string.settings_belt_side_left)
                        },
                        checked = settings.beltSide == TiltDirection.LEFT,
                        accent = accent,
                        onToggle = onBeltSideToggle,
                    )
                    SettingsDivider()
                    SwitcherStyleRow(
                        style = settings.wallpaperSwitcherStyle,
                        accent = accent,
                        onStyleChange = onWallpaperSwitcherStyleChange,
                    )
                    SettingsDivider()
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SettingsIcon(Icons.Rounded.GridView)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_drawer_style),
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 15.sp,
                            )
                            Text(
                                text = when (settings.drawerStyle) {
                                    DrawerStyle.SPOTLIGHT -> stringResource(R.string.settings_drawer_style_spotlight)
                                    DrawerStyle.CATEGORIES -> stringResource(R.string.settings_drawer_style_categories)
                                    DrawerStyle.GRID -> stringResource(R.string.settings_drawer_style_grid)
                                },
                                color = Color.White.copy(alpha = 0.46f),
                                fontSize = 11.sp,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DrawerStyle.entries.forEach { style ->
                                GlassChip(
                                    label = style.label,
                                    active = settings.drawerStyle == style,
                                    compact = true,
                                    onClick = { onDrawerStyleChange(style) },
                                )
                            }
                        }
                    }
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.Tune,
                        title = stringResource(R.string.settings_auto_open_keyboard),
                        subtitle = if (settings.autoOpenKeyboard) {
                            stringResource(R.string.settings_auto_open_keyboard_on)
                        } else {
                            stringResource(R.string.settings_auto_open_keyboard_off)
                        },
                        checked = settings.autoOpenKeyboard,
                        accent = accent,
                        onToggle = onAutoOpenKeyboardToggle,
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.GridView,
                        title = stringResource(R.string.settings_home_icons_title),
                        subtitle = if (settings.homeIconsEnabled) {
                            stringResource(R.string.settings_home_icons_subtitle_on)
                        } else {
                            stringResource(R.string.settings_home_icons_subtitle_off)
                        },
                        checked = settings.homeIconsEnabled,
                        accent = accent,
                        onToggle = onHomeIconsToggle,
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.NotificationsNone,
                        title = stringResource(R.string.settings_swipe_down_notifications),
                        subtitle = if (settings.swipeDownNotifications) {
                            stringResource(R.string.settings_swipe_down_notifications_on)
                        } else {
                            stringResource(R.string.settings_swipe_down_notifications_off)
                        },
                        checked = settings.swipeDownNotifications,
                        accent = accent,
                        onToggle = onSwipeDownNotificationsToggle,
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded._3dRotation,
                        title = stringResource(R.string.settings_3d_parallax),
                        subtitle = if (settings.parallaxEnabled) {
                            stringResource(R.string.settings_parallax_subtitle_on, (settings.parallaxIntensity * 100).roundToInt())
                        } else {
                            stringResource(R.string.settings_parallax_subtitle_off)
                        },
                        checked = settings.parallaxEnabled,
                        accent = accent,
                        onToggle = onParallaxToggle,
                    )
                    if (settings.parallaxEnabled) {
                        Column(
                            Modifier.padding(start = 42.dp, end = 6.dp, bottom = 6.dp),
                        ) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                Text(
                                    text = stringResource(R.string.settings_parallax_intensity),
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 13.sp,
                                )
                                Text(
                                    text = stringResource(R.string.settings_parallax_percent, (settings.parallaxIntensity * 100).roundToInt()),
                                    color = Color.White.copy(alpha = 0.55f),
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Slider(
                                value = settings.parallaxIntensity,
                                onValueChange = onParallaxIntensityChange,
                                valueRange = 0f..1f,
                                steps = 9,
                                colors = accentSliderColors(accent),
                            )
                        }
                    }
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.Layers,
                        title = stringResource(R.string.settings_depth_wallpapers_title),
                        subtitle = if (settings.depthWallpapersEnabled) {
                            stringResource(R.string.settings_depth_wallpapers_subtitle_on)
                        } else {
                            stringResource(R.string.settings_depth_wallpapers_subtitle_off)
                        },
                        checked = settings.depthWallpapersEnabled,
                        accent = accent,
                        onToggle = onDepthWallpapersToggle,
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Rounded.Wallpaper,
                        title = stringResource(R.string.settings_wallpaper_manager_title),
                        subtitle = stringResource(R.string.settings_wallpaper_manager_subtitle),
                        onClick = onOpenWallpaperManager,
                    )
                }
            }

            item {
                SettingsSection(title = "Icon packs", alpha = dimAlpha) {
                    Text(
                        text = stringResource(R.string.settings_icon_pack_builtin),
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(start = 42.dp, top = 4.dp, bottom = 6.dp),
                    )
                    Row(
                        Modifier.padding(start = 42.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconPackStyle.entries.forEach { pack ->
                            GlassChip(
                                label = pack.label,
                                active = settings.iconPackPackage == null && settings.iconPack == pack,
                                onClick = { onIconPackChange(pack) },
                            )
                        }
                    }
                    SettingsDivider()
                    Text(
                        text = stringResource(R.string.settings_icon_pack_installed),
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(start = 42.dp, top = 6.dp, bottom = 6.dp),
                    )
                    if (iconPacks.isEmpty()) {
                        Text(
                            text = stringResource(R.string.settings_no_icon_packs),
                            color = Color.White.copy(alpha = 0.4f),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(start = 42.dp, bottom = 6.dp),
                        )
                    } else {
                        LazyRow(
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                start = 42.dp,
                                end = 14.dp,
                                bottom = 6.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(iconPacks, key = { it.packageName }) { pack ->
                                GlassChip(
                                    label = pack.label,
                                    active = settings.iconPackPackage == pack.packageName,
                                    onClick = { onIconPackPackageChange(pack.packageName) },
                                )
                            }
                        }
                    }
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_icons_grid)) {
                    Column(
                        Modifier.padding(start = 42.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text(
                                text = stringResource(R.string.settings_icon_corner_sharpness),
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 13.sp,
                            )
                            Text(
                                text = stringResource(R.string.settings_icon_corner_dp, settings.iconCornerRadius.roundToInt()),
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Slider(
                            value = settings.iconCornerRadius,
                            onValueChange = {
                                previewing = true
                                onIconCornerRadiusChange(it)
                            },
                            onValueChangeFinished = { previewing = false },
                            valueRange = 0f..24f,
                            steps = 23,
                            colors = accentSliderColors(accent),
                        )
                        Spacer(Modifier.height(10.dp))
                        SettingsDivider()
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text(
                                text = stringResource(R.string.settings_default_icon_size),
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 13.sp,
                            )
                            Text(
                                text = stringResource(R.string.settings_icon_size_dp, settings.homeIconSize.roundToInt()),
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Slider(
                            value = settings.homeIconSize,
                            onValueChange = {
                                previewing = true
                                onHomeIconSizeChange(it)
                            },
                            onValueChangeFinished = { previewing = false },
                            valueRange = 28f..80f,
                            steps = 51,
                            colors = accentSliderColors(accent),
                        )
                        Spacer(Modifier.height(10.dp))
                        SettingsDivider()
                        Spacer(Modifier.height(6.dp))
                        SettingsActionRow(
                            icon = Icons.Rounded.VisibilityOff,
                            title = stringResource(R.string.settings_hidden_apps_title),
                            subtitle = if (settings.hiddenAppPackages.isEmpty()) {
                                stringResource(R.string.settings_hidden_apps_subtitle_none)
                            } else {
                                stringResource(R.string.settings_hidden_apps_subtitle_some, settings.hiddenAppPackages.size)
                            },
                            onClick = onOpenHiddenApps,
                        )
                    }
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_backup_rice), alpha = dimAlpha) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Storefront,
                        title = stringResource(R.string.settings_marketplace_title),
                        subtitle = stringResource(R.string.settings_marketplace_subtitle),
                        onClick = onOpenMarketplace,
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.Collections,
                        title = stringResource(R.string.settings_include_wallpapers),
                        subtitle = if (includeWallpapers) {
                            stringResource(R.string.settings_include_wallpapers_on)
                        } else {
                            stringResource(R.string.settings_include_wallpapers_off)
                        },
                        checked = includeWallpapers,
                        accent = accent,
                        onToggle = { includeWallpapers = !includeWallpapers },
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Rounded.FileUpload,
                        title = stringResource(R.string.settings_export_rice),
                        subtitle = stringResource(R.string.settings_export_rice_subtitle),
                        onClick = { onExportRice(includeWallpapers) },
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Rounded.FileDownload,
                        title = stringResource(R.string.settings_import_rice),
                        subtitle = stringResource(R.string.settings_import_rice_subtitle),
                        onClick = onImportRice,
                    )
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_dock_title), alpha = dimAlpha) {
                    SettingsToggleRow(
                        icon = Icons.Rounded.ViewStream,
                        title = stringResource(R.string.settings_show_dock_title),
                        subtitle = stringResource(R.string.settings_show_dock_subtitle),
                        checked = settings.dockVisible,
                        accent = accent,
                        onToggle = onDockVisibleToggle,
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        icon = Icons.Rounded.Tune,
                        title = stringResource(R.string.settings_customize_dock_title),
                        subtitle = stringResource(R.string.settings_customize_dock_subtitle),
                        onClick = onOpenDockEditor,
                    )
                }
            }

            item {
                Column(Modifier.graphicsLayer { alpha = dimAlpha }) {
                    Text(
                        text = stringResource(R.string.settings_about),
                        color = Color.White.copy(alpha = 0.52f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
                    )
                    NoriGlassCard(
                        hazeState = hazeState,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        opacity = 0.32f,
                        tint = Color(0xFF070B14),
                        blurRadius = 20.dp,
                        accent = accent,
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(accent.copy(alpha = 0.14f))
                                        .border(
                                            0.75.dp,
                                            accent.copy(alpha = 0.28f),
                                            RoundedCornerShape(13.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.settings_about_name),
                                        color = Color.White,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_about_version),
                                        color = Color.White.copy(alpha = 0.48f),
                                        fontSize = 11.sp,
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            AboutLinkRow(
                                icon = Icons.Rounded.Build,
                                title = stringResource(R.string.settings_github),
                                subtitle = stringResource(R.string.settings_github_subtitle),
                                accent = accent,
                                onClick = { uriHandler.openUri("https://github.com/Frqme21/Nori") },
                            )
                            SettingsDivider()
                            AboutLinkRow(
                                icon = Icons.Rounded.Favorite,
                                title = stringResource(R.string.settings_kofi),
                                subtitle = stringResource(R.string.settings_kofi_subtitle),
                                accent = accent,
                                onClick = { uriHandler.openUri("https://ko-fi.com/frqme") },
                            )
                            SettingsDivider()
                            AboutLinkRow(
                                icon = Icons.Rounded.Refresh,
                                title = stringResource(R.string.settings_replay_walkthrough),
                                subtitle = stringResource(R.string.settings_replay_walkthrough_subtitle),
                                accent = accent,
                                onClick = onReplayWalkthrough,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(28.dp)) }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    alpha: Float = 1f,
    content: @Composable () -> Unit,
) {
    Column(Modifier.graphicsLayer { this.alpha = alpha }) {
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.52f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
        )
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color.Black.copy(alpha = 0.14f))
                .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onToggle: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIcon(icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(text = title, color = Color.White.copy(alpha = 0.92f), fontSize = 15.sp)
            Text(text = subtitle, color = Color.White.copy(alpha = 0.46f), fontSize = 11.sp)
        }
        Spacer(Modifier.width(10.dp))
        GlassToggle(checked = checked, accent = accent, onToggle = onToggle)
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIcon(icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(text = title, color = Color.White.copy(alpha = 0.92f), fontSize = 15.sp)
            Text(text = subtitle, color = Color.White.copy(alpha = 0.46f), fontSize = 11.sp)
        }
        Image(
            painter = painterResource(R.drawable.ic_rail_chevron),
            contentDescription = null,
            colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.4f)),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun DefaultLauncherRow(
    isDefaultLauncher: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsIcon(Icons.Rounded.Home)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_set_default_launcher),
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 15.sp,
            )
            Text(
                text = if (isDefaultLauncher) "Active" else "Tap to choose Nori as home",
                color = if (isDefaultLauncher) accent else Color.White.copy(alpha = 0.46f),
                fontSize = 11.sp,
            )
        }
        if (isDefaultLauncher) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Active",
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
        } else {
            Image(
                painter = painterResource(R.drawable.ic_rail_chevron),
                contentDescription = null,
                colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.4f)),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun AboutLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.07f))
                .border(0.5.dp, accent.copy(alpha = 0.18f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent.copy(alpha = 0.86f),
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 14.sp,
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.46f),
                fontSize = 10.sp,
            )
        }
        Image(
            painter = painterResource(R.drawable.ic_rail_chevron),
            contentDescription = null,
            colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.32f)),
            modifier = Modifier.size(15.dp),
        )
    }
}

@Composable
private fun SettingsIcon(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(0.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.86f),
            modifier = Modifier.size(18.dp),
        )
    }
}

/** Material 3 switch, tinted with the wallpaper accent. */
@Composable
private fun GlassToggle(
    checked: Boolean,
    accent: Color,
    onToggle: () -> Unit,
) {
    Switch(
        checked = checked,
        onCheckedChange = { onToggle() },
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = accent,
            checkedBorderColor = accent.copy(alpha = 0.75f),
            uncheckedThumbColor = Color.White.copy(alpha = 0.85f),
            uncheckedTrackColor = Color.White.copy(alpha = 0.10f),
            uncheckedBorderColor = Color.White.copy(alpha = 0.20f),
        ),
    )
}

/** Material 3 slider colours keyed to the wallpaper accent. */
@Composable
private fun accentSliderColors(accent: Color) = SliderDefaults.colors(
    thumbColor = accent,
    activeTrackColor = accent,
    inactiveTrackColor = Color.White.copy(alpha = 0.12f),
    activeTickColor = Color.Transparent,
    inactiveTickColor = Color.Transparent,
)

@Composable
private fun SwitcherStyleRow(
    style: WallpaperSwitcherStyle,
    accent: Color,
    onStyleChange: (WallpaperSwitcherStyle) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingsIcon(Icons.Rounded.Wallpaper)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_wallpaper_switcher),
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 15.sp,
                )
                Text(
                    text = style.description,
                    color = Color.White.copy(alpha = 0.46f),
                    fontSize = 11.sp,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            WallpaperSwitcherStyle.entries.forEach { option ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    GlassChip(
                        label = option.shortLabel,
                        active = option == style,
                        compact = true,
                        onClick = { onStyleChange(option) },
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassChip(
    label: String,
    active: Boolean,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (active) Color.White.copy(alpha = 0.9f)
                else Color.White.copy(alpha = 0.08f),
            )
            .border(
                0.75.dp,
                Color.White.copy(alpha = if (active) 0.9f else 0.14f),
                RoundedCornerShape(50),
            )
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (compact) 9.dp else 14.dp,
                vertical = if (compact) 6.dp else 8.dp,
            ),
    ) {
        Text(
            text = label,
            color = if (active) Color(0xFF0F172A) else Color.White.copy(alpha = 0.72f),
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(0.5.dp)
            .background(Color.White.copy(alpha = 0.08f)),
    )
}
