package com.sumanonline.sumanmovies.ui.screens.customization

import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.More
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.data.models.StreamingServer
import com.sumanonline.sumanmovies.ui.theme.AppAccent
import com.sumanonline.sumanmovies.ui.theme.LocalAmoledBlack
import com.sumanonline.sumanmovies.ui.theme.LocalAnimationSpeedScale
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.LocalThemeIsDark
import java.util.Locale

private data class Palette(val accent: AppAccent, val label: String, val start: Color, val end: Color)
private val palettes = listOf(
    Palette(AppAccent.SUNSET_GOLD, "Amber", Color(0xFFFF9500), Color(0xFF350B10)),
    Palette(AppAccent.MONO, "White", Color(0xFFF3F3F5), Color(0xFF303B4E)),
    Palette(AppAccent.CRIMSON_RED, "Crimson", Color(0xFFF2395B), Color(0xFF320619)),
    Palette(AppAccent.NEON_PURPLE, "Nebula", Color(0xFFA85AFF), Color(0xFF22074A)),
    Palette(AppAccent.ELECTRIC_CYAN, "Cyan", Color(0xFF22D3EE), Color(0xFF041C24)),
    Palette(AppAccent.EMERALD_MINT, "Emerald", Color(0xFF34D399), Color(0xFF031F16)),
    Palette(AppAccent.ROYAL_INDIGO, "Indigo", Color(0xFF6366F1), Color(0xFF0B0A28))
)
private val languages = listOf("system", "en-US", "hi-IN", "bn-IN", "ta-IN", "te-IN", "es-ES", "ja-JP")
private val cardShape = RoundedCornerShape(16.dp)
private val pageStrings = staticCompositionLocalOf<Resources> { error("Missing appearance resources") }

@Composable
private fun label(id: Int) = pageStrings.current.getString(id)

private val stroke: Color
    @Composable get() = if (LocalThemeIsDark.current) Color(0xFF282830) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)

private val innerDivider: Color
    @Composable get() = if (LocalThemeIsDark.current) Color(0xFF202028) else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)

private val secondary: Color
    @Composable get() = if (LocalThemeIsDark.current) Color(0xFFA0A0AC) else MaterialTheme.colorScheme.onSurfaceVariant

private val panel: Color
    @Composable get() = when {
        !LocalThemeIsDark.current -> MaterialTheme.colorScheme.surface
        LocalAmoledBlack.current -> Color(0xFF0A0A0D)
        else -> Color(0xFF101014)
    }

private val highlight: Color
    @Composable get() = when (val accent = LocalAppAccent.current) {
        AppAccent.SUNSET_GOLD -> Color(0xFFFFB600)
        AppAccent.MONO -> if (LocalThemeIsDark.current) Color.White else Color(0xFF172032)
        else -> accent.color
    }

private fun Color.ink() = if (luminance() > 0.18f) Color.Black else Color.White

@Composable
private fun duration() = (180 * LocalAnimationSpeedScale.current).toInt().coerceAtLeast(0)

@Composable
fun CustomizationScreen(viewModel: CustomizationViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val provider by viewModel.previewProvider.collectAsState()
    var languageSheet by rememberSaveable { mutableStateOf(false) }
    var barSheet by rememberSaveable { mutableStateOf(false) }
    var showAmoledToast by remember { mutableStateOf(false) }
    var amoledToastNonce by remember { mutableStateOf(0) }
    LaunchedEffect(amoledToastNonce) {
        if (amoledToastNonce > 0) {
            showAmoledToast = true
            kotlinx.coroutines.delay(4000L)
            showAmoledToast = false
        }
    }
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val strings = remember(config, state.selectedLanguage, context) {
        if (state.selectedLanguage == "system") context.resources
        else context.createConfigurationContext(Configuration(config).apply {
            setLocale(Locale.forLanguageTag(state.selectedLanguage))
        }).resources
    }
    val dark = LocalThemeIsDark.current
    val background = when {
        state.amoledBlack -> Color.Black
        dark -> Color(0xFF08080A)
        else -> MaterialTheme.colorScheme.background
    }
    CompositionLocalProvider(
        pageStrings provides strings,
        LocalContentColor provides (if (dark) Color.White else MaterialTheme.colorScheme.onBackground)
    ) {
        Box(
            modifier
                .fillMaxSize()
                .background(background)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .padding(horizontal = 14.dp)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onBack, Modifier.offset(x = (-6).dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, label(R.string.ap_back), Modifier.size(24.dp))
                    }
                    Text(
                        label(R.string.ap_title),
                        Modifier.semantics { heading() },
                        fontSize = 23.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 4.dp, bottom = 32.dp)
                ) {
                    Preview(provider ?: StreamingServer.HISTREAM)
                    Heading("Theme palette")
                    PaletteStrip(state.selectedAccent, viewModel::setAccent)
                    Heading("Display")
                    Group {
                        Toggle(
                            Icons.Outlined.DarkMode,
                            R.string.ap_amoled,
                            R.string.ap_black_hint,
                            state.amoledBlack,
                            viewModel::setAmoledBlack
                        )
                        DividerLine()
                        Navigation(
                            Icons.Outlined.Language,
                            R.string.ap_language,
                            languageName(state.selectedLanguage)
                        ) {
                            languageSheet = true
                        }
                        DividerLine()
                        Navigation(
                            Icons.Outlined.More,
                            R.string.ap_bottom,
                            barTitle(state.bottomBarStyle)
                        ) {
                            barSheet = true
                        }
                        DividerLine()
                        Toggle(
                            Icons.Outlined.Sell,
                            R.string.ap_labels,
                            null,
                            state.showLabels,
                            viewModel::setShowLabels
                        )
                    }
                    Heading("Visual effects")
                    Group {
                        Toggle(
                            Icons.Outlined.Layers,
                            R.string.ap_glass,
                            R.string.ap_glass_hint,
                            state.blurAndGlassEffect,
                            viewModel::setBlurAndGlassEffect
                        )
                        DividerLine()
                        Toggle(
                            Icons.Outlined.ViewInAr,
                            R.string.ap_depth,
                            R.string.ap_depth_hint,
                            state.card3DDepth,
                            viewModel::setCard3DDepth
                        )
                        DividerLine()
                        Toggle(
                            Icons.Outlined.Waves,
                            R.string.ap_aurora,
                            R.string.ap_aurora_hint,
                            state.auroraBackground,
                            viewModel::setAuroraBackground
                        )
                    }
                    Heading("Motion & theme")
                    Group {
                        Segments(
                            Icons.Outlined.Speed,
                            R.string.ap_speed,
                            listOf(R.string.ap_off, R.string.ap_fast, R.string.ap_normal, R.string.ap_smooth),
                            state.animationSpeed.ordinal
                        ) { viewModel.setAnimationSpeed(AnimationSpeed.entries[it]) }
                        DividerLine()
                        Segments(
                            Icons.Outlined.Palette,
                            R.string.ap_theme,
                            listOf(R.string.ap_system, R.string.ap_dark, R.string.ap_light),
                            state.appearanceMode.ordinal
                        ) { index ->
                            val selected = AppearanceMode.entries[index]
                            if (selected == AppearanceMode.LIGHT && state.amoledBlack) {
                                amoledToastNonce++
                            } else {
                                showAmoledToast = false
                                viewModel.setAppearanceMode(selected)
                            }
                        }
                    }
                }
            }
            AmoledGuardToast(
                visible = showAmoledToast,
                onDismiss = { showAmoledToast = false },
                onDisableAmoledAndSwitch = {
                    showAmoledToast = false
                    viewModel.setAmoledBlack(false)
                    viewModel.setAppearanceMode(AppearanceMode.LIGHT)
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 18.dp)
            )
        }
        if (languageSheet) {
            ChoiceSheet(
                heading = R.string.ap_language,
                options = languages,
                current = state.selectedLanguage,
                title = { languageName(it) },
                subtitle = {
                    if (it == "system" || it == "en-US") null
                    else Locale.forLanguageTag(it).getDisplayLanguage(Locale.ENGLISH)
                },
                dismiss = { languageSheet = false },
                apply = viewModel::setLanguage
            )
        }
        if (barSheet) {
            ChoiceSheet(
                heading = R.string.ap_bottom,
                options = BottomBarStyle.entries.map { it.name },
                current = state.bottomBarStyle.name,
                title = { barTitle(BottomBarStyle.valueOf(it)) },
                subtitle = { null },
                dismiss = { barSheet = false },
                apply = { viewModel.setBottomBarStyle(BottomBarStyle.valueOf(it)) }
            )
        }
    }
}

@Composable
private fun AmoledGuardToast(
    visible: Boolean,
    onDismiss: () -> Unit,
    onDisableAmoledAndSwitch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = duration()
    val accent = highlight
    val container = if (LocalThemeIsDark.current) Color(0xFF18181E) else MaterialTheme.colorScheme.surface
    val borderColor = if (LocalThemeIsDark.current) Color(0xFF34343E) else stroke
    val shape = RoundedCornerShape(16.dp)
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInVertically(
            animationSpec = tween(motion),
            initialOffsetY = { it / 2 }
        ) + fadeIn(animationSpec = tween(motion)),
        exit = slideOutVertically(
            animationSpec = tween(motion),
            targetOffsetY = { it / 2 }
        ) + fadeOut(animationSpec = tween(motion))
    ) {
        Row(
            Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .shadow(16.dp, shape, ambientColor = Color.Black.copy(alpha = 0.55f), spotColor = Color.Black.copy(alpha = 0.65f))
                .clip(shape)
                .background(container)
                .border(1.dp, borderColor, shape)
                .clickable(onClick = onDismiss)
                .padding(start = 12.dp, end = 10.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.DarkMode,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = accent
                )
            }
            Spacer(Modifier.width(11.dp))
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    "AMOLED Black is on",
                    fontSize = 13.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Disable AMOLED Black to turn on light mode.",
                    color = secondary,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                "Turn off",
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent)
                    .clickable(role = Role.Button, onClick = onDisableAmoledAndSwitch)
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                color = accent.ink(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun languageName(code: String): String {
    if (code == "system") return label(R.string.ap_default)
    val locale = Locale.forLanguageTag(code)
    return locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }
}

@Composable
private fun barTitle(style: BottomBarStyle): String {
    val layout = label(if (style.isFloating) R.string.ap_floating else R.string.ap_classic)
    val glow = label(if (style.hasGlow) R.string.ap_glow_on else R.string.ap_glow_off)
    return "$layout · $glow"
}

@Composable
private fun Preview(provider: StreamingServer) {
    val accent = highlight
    val motion = duration()
    val progress = remember { Animatable(0f) }
    var previewing by remember { mutableStateOf(false) }
    LaunchedEffect(previewing, motion) {
        if (previewing) {
            progress.snapTo(0f)
            if (motion > 0) progress.animateTo(1f, tween(motion * 12, easing = LinearEasing))
            else kotlinx.coroutines.delay(900)
            previewing = false
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(panel)
            .border(1.dp, stroke, cardShape)
            .clickable(role = Role.Button, onClickLabel = label(R.string.ap_preview)) { previewing = !previewing }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .fillMaxWidth(0.42f)
                .aspectRatio(1.85f)
                .clip(RoundedCornerShape(10.dp))
        ) {
            AsyncImage(
                model = R.drawable.appearance_preview,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            if (previewing) {
                Spacer(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(progress.value)
                        .height(3.5.dp)
                        .background(accent)
                )
            }
        }
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label(R.string.ap_preview), color = secondary, fontSize = 11.5.sp, lineHeight = 14.sp)
            Text(label(R.string.ap_stream), fontWeight = FontWeight.Bold, fontSize = 15.5.sp, lineHeight = 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${provider.displayName} · 1080p · 2.1 GB", color = secondary, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (previewing) Icons.Default.Pause else Icons.Default.PlayArrow,
                null,
                Modifier.size(21.dp),
                tint = accent.ink()
            )
        }
    }
}

@Composable
private fun PaletteStrip(current: AppAccent, choose: (AppAccent) -> Unit) {
    val index = palettes.indexOfFirst { it.accent == current }.coerceAtLeast(0)
    val scroll = rememberLazyListState(initialFirstVisibleItemIndex = (index - 2).coerceAtLeast(0))
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = ((maxWidth - 24.dp) / 4).coerceAtLeast(82.dp)
        LazyRow(
            Modifier.selectableGroup(),
            state = scroll,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(palettes, key = { it.accent.name }) { spec ->
                val active = spec.accent == current
                Box(
                    Modifier
                        .width(width)
                        .height(92.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(spec.start, spec.end)))
                        .border(
                            if (active) 2.dp else 1.dp,
                            if (active) highlight else Color.White.copy(alpha = 0.14f),
                            RoundedCornerShape(14.dp)
                        )
                        .selectable(active, role = Role.RadioButton) { choose(spec.accent) }
                        .padding(8.dp)
                ) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .size(18.dp)
                            .background(if (active) Color.White else Color.Black.copy(alpha = 0.28f), CircleShape)
                            .border(1.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (active) Icon(Icons.Default.Check, null, Modifier.size(13.dp), tint = Color.Black)
                    }
                    Icon(
                        Icons.Default.AutoAwesome,
                        null,
                        Modifier
                            .align(Alignment.Center)
                            .offset(y = (-6).dp)
                            .size(22.dp),
                        tint = if (spec.accent == AppAccent.MONO) Color(0xFF1C2736) else Color.White
                    )
                    Text(
                        spec.label,
                        Modifier.align(Alignment.BottomStart),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun Heading(title: String) {
    Text(
        text = title,
        color = highlight,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .padding(start = 6.dp, top = 22.dp, bottom = 10.dp)
            .semantics { heading() }
    )
}

@Composable
private fun Group(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(panel)
            .border(1.dp, stroke, cardShape),
        content = content
    )
}

@Composable
private fun DividerLine() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(0.6.dp)
            .background(innerDivider)
    )
}

@Composable
private fun RowScope.Preference(icon: ImageVector, title: Int, hint: Int? = null) {
    Icon(icon, null, Modifier.size(22.dp))
    Spacer(Modifier.width(16.dp))
    Column(Modifier.weight(1f).padding(end = 8.dp)) {
        Text(
            label(title),
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (hint != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                label(hint),
                color = secondary,
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun Toggle(icon: ImageVector, title: Int, hint: Int?, checked: Boolean, change: (Boolean) -> Unit) {
    val accent = highlight
    val animation = duration()
    val dark = LocalThemeIsDark.current
    val thumbOffset by animateDpAsState(if (checked) 22.dp else 3.dp, tween(animation), label = "Switch position")
    val trackBg by animateColorAsState(
        if (checked) accent else if (dark) Color(0xFF1F2128) else Color(0xFFDDE1E8),
        tween(animation),
        label = "Switch color"
    )
    val trackBorder = if (checked) Color.Transparent else if (dark) Color(0xFF3E404B) else Color(0xFFBCC2CD)
    val thumbColor = if (checked) {
        if (accent == Color.White) Color.Black else Color.White
    } else if (dark) {
        Color(0xFF7B7F8C)
    } else {
        Color.White
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = if (hint == null) 54.dp else 64.dp)
            .toggleable(checked, role = Role.Switch, onValueChange = change)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Preference(icon, title, hint)
        Box(
            Modifier
                .width(48.dp)
                .height(27.dp)
                .clip(CircleShape)
                .background(trackBg)
                .border(1.dp, trackBorder, CircleShape),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                Modifier
                    .offset(x = thumbOffset)
                    .size(21.dp)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}

@Composable
private fun Navigation(icon: ImageVector, title: Int, value: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Preference(icon, title)
        Text(
            value,
            Modifier.widthIn(max = 150.dp),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(4.dp))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(20.dp), tint = secondary)
    }
}

@Composable
private fun Segments(icon: ImageVector, title: Int, choices: List<Int>, current: Int, choose: (Int) -> Unit) {
    val accent = highlight
    Column(Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Preference(icon, title) }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .selectableGroup()
                .clip(RoundedCornerShape(12.dp))
                .background(LocalContentColor.current.copy(alpha = 0.04f))
                .border(1.dp, stroke, RoundedCornerShape(12.dp))
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            choices.forEachIndexed { index, id ->
                val selected = current == index
                val fill by animateColorAsState(
                    if (selected) accent else Color.Transparent,
                    tween(duration()),
                    label = "Segment selection"
                )
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(fill)
                        .selectable(selected, role = Role.RadioButton) { choose(index) }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label(id),
                        color = if (selected) accent.ink() else secondary,
                        fontSize = 13.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChoiceSheet(
    heading: Int,
    options: List<String>,
    current: String,
    title: @Composable (String) -> String,
    subtitle: (String) -> String?,
    dismiss: () -> Unit,
    apply: (String) -> Unit
) {
    var pending by rememberSaveable(current) { mutableStateOf(current) }
    val accent = highlight
    val height = LocalConfiguration.current.screenHeightDp.dp
    val list = rememberLazyListState(initialFirstVisibleItemIndex = (options.indexOf(current) - 2).coerceAtLeast(0))
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dark = LocalThemeIsDark.current
    ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = sheetState,
        containerColor = if (dark) Color(0xFF16181F) else MaterialTheme.colorScheme.surface,
        contentColor = if (dark) Color.White else MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(secondary.copy(alpha = 0.45f))
            )
        }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        label(heading),
                        Modifier
                            .padding(start = 36.dp)
                            .semantics { heading() },
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.5.sp
                    )
                }
                IconButton(dismiss) {
                    Icon(Icons.Default.Close, label(R.string.ap_close), Modifier.size(22.dp))
                }
            }
            LazyColumn(
                Modifier
                    .weight(1f, fill = false)
                    .heightIn(max = minOf(320.dp, height * 0.56f))
                    .selectableGroup(),
                state = list
            ) {
                items(options, key = { it }) { option ->
                    val selected = pending == option
                    val detail = subtitle(option)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = if (detail == null) 52.dp else 58.dp)
                            .selectable(selected, role = Role.RadioButton) { pending = option }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                title(option),
                                fontSize = 15.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                            )
                            if (detail != null) {
                                Spacer(Modifier.height(2.dp))
                                Text(detail, color = secondary, fontSize = 12.5.sp)
                            }
                        }
                        Box(
                            Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (selected) 2.dp else 1.5.dp,
                                    color = if (selected) accent else secondary.copy(alpha = 0.7f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Box(
                                    Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = innerDivider, thickness = 0.6.dp)
                }
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { apply(pending); dismiss() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = accent.ink())
            ) {
                Text(label(R.string.ap_apply), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}
