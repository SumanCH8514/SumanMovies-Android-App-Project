package com.sumanonline.sumanmovies.ui.screens.customization

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.ui.theme.AppAccent
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent

private data class PaletteCardSpec(
    val accent: AppAccent,
    val label: String,
    val gradientColors: List<Color>,
    val contentColor: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizationScreen(
    viewModel: CustomizationViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val accent = LocalAppAccent.current.color
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var showLanguageSheet by remember { mutableStateOf(false) }
    var showBottomBarSheet by remember { mutableStateOf(false) }

    val paletteCards = remember {
        listOf(
            PaletteCardSpec(
                accent = AppAccent.MONO,
                label = "WHITE",
                gradientColors = listOf(Color(0xFFF3F4F6), Color(0xFF9CA3AF), Color(0xFF374151)),
                contentColor = Color(0xFF111827)
            ),
            PaletteCardSpec(
                accent = AppAccent.CRIMSON_RED,
                label = "CRIMSON",
                gradientColors = listOf(Color(0xFFF43F5E), Color(0xFF9F1239), Color(0xFF280612)),
                contentColor = Color.White
            ),
            PaletteCardSpec(
                accent = AppAccent.NEON_PURPLE,
                label = "NEBULA",
                gradientColors = listOf(Color(0xFFA855F7), Color(0xFF5B21B6), Color(0xFF140729)),
                contentColor = Color.White
            ),
            PaletteCardSpec(
                accent = AppAccent.SUNSET_GOLD,
                label = "GOLD",
                gradientColors = listOf(Color(0xFFFBBF24), Color(0xFFB45309), Color(0xFF231102)),
                contentColor = Color.White
            ),
            PaletteCardSpec(
                accent = AppAccent.ELECTRIC_CYAN,
                label = "CYAN",
                gradientColors = listOf(Color(0xFF22D3EE), Color(0xFF0E7490), Color(0xFF041C24)),
                contentColor = Color.White
            ),
            PaletteCardSpec(
                accent = AppAccent.EMERALD_MINT,
                label = "EMERALD",
                gradientColors = listOf(Color(0xFF34D399), Color(0xFF047857), Color(0xFF031F16)),
                contentColor = Color.White
            ),
            PaletteCardSpec(
                accent = AppAccent.ROYAL_INDIGO,
                label = "INDIGO",
                gradientColors = listOf(Color(0xFF6366F1), Color(0xFF3730A3), Color(0xFF0B0A28)),
                contentColor = Color.White
            )
        )
    }

    val languageOptions = remember {
        listOf(
            "en-US" to "English",
            "hi-IN" to "Hindi (हिन्दी)",
            "bn-IN" to "Bengali (বাংলা)",
            "ta-IN" to "Tamil (தமிழ்)",
            "te-IN" to "Telugu (తెలుగు)",
            "es-ES" to "Spanish (Español)",
            "ja-JP" to "Japanese (日本語)"
        )
    }
    val selectedLanguageLabel = languageOptions.firstOrNull { it.first == state.selectedLanguage }?.second ?: "English"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = "Appearance & Themes",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomInset + 28.dp)
            ) {
                item {
                    SectionHeader(
                        title = "SELECT THEME PALETTE",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(paletteCards, key = { it.accent.name }) { spec ->
                            val isSelected = state.selectedAccent == spec.accent
                            Box(
                                modifier = Modifier
                                    .width(114.dp)
                                    .height(158.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Brush.verticalGradient(spec.gradientColors))
                                    .border(
                                        BorderStroke(
                                            width = if (isSelected) 2.2.dp else 1.dp,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                        ),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable { viewModel.setAccent(spec.accent) }
                                    .padding(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) Color.White
                                            else Color.Black.copy(alpha = 0.35f)
                                        )
                                        .border(
                                            1.dp,
                                            if (isSelected) Color.White else Color.White.copy(alpha = 0.25f),
                                            CircleShape
                                        )
                                        .align(Alignment.TopEnd),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = Color.Black,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }

                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = spec.contentColor.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .size(30.dp)
                                        .align(Alignment.Center)
                                        .padding(bottom = 6.dp)
                                )

                                Text(
                                    text = spec.label,
                                    color = spec.contentColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.7.sp,
                                    modifier = Modifier.align(Alignment.BottomStart)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))
                }

                item {
                    SectionHeader(
                        title = "DISPLAY PREFERENCES",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                                RoundedCornerShape(16.dp)
                            )
                    ) {
                        PreferenceSwitchRow(
                            title = "AMOLED Black",
                            subtitle = "Override the app theme with pure black",
                            checked = state.amoledBlack,
                            accent = accent,
                            onCheckedChange = { viewModel.setAmoledBlack(it) }
                        )
                        PreferenceDivider()
                        PreferenceNavigationRow(
                            title = "App Language",
                            subtitle = selectedLanguageLabel,
                            onClick = { showLanguageSheet = true }
                        )
                        PreferenceDivider()
                        PreferenceNavigationRow(
                            title = "Bottom Bar Style",
                            subtitle = state.bottomBarStyle.title,
                            onClick = { showBottomBarSheet = true }
                        )
                        PreferenceDivider()
                        PreferenceSwitchRow(
                            title = "Blur & Glass Effect",
                            subtitle = "Blur backgrounds & glass bars",
                            checked = state.blurAndGlassEffect,
                            accent = accent,
                            onCheckedChange = { viewModel.setBlurAndGlassEffect(it) }
                        )
                        PreferenceDivider()
                        PreferenceSwitchRow(
                            title = "3D Card Depth",
                            subtitle = "3D shadow & shine on posters",
                            checked = state.card3DDepth,
                            accent = accent,
                            onCheckedChange = { viewModel.setCard3DDepth(it) }
                        )
                        PreferenceDivider()
                        PreferenceSwitchRow(
                            title = "Aurora Background",
                            subtitle = "Animated color glow in background",
                            checked = state.auroraBackground,
                            accent = accent,
                            onCheckedChange = { viewModel.setAuroraBackground(it) }
                        )
                        PreferenceDivider()
                        PreferenceSwitchRow(
                            title = "Show Labels",
                            subtitle = "Show titles on tabs & posters",
                            checked = state.showLabels,
                            accent = accent,
                            onCheckedChange = { viewModel.setShowLabels(it) }
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))
                }

                item {
                    SectionHeader(
                        title = "MOTION & TRANSITIONS",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                                RoundedCornerShape(16.dp)
                            )
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Speed,
                                    contentDescription = "Animation Speed",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "Animation Speed",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${state.animationSpeed.label} speed",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimationSpeed.entries.forEach { speed ->
                                val isSelected = state.animationSpeed == speed
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(
                                            if (isSelected) Color.White else Color.Transparent
                                        )
                                        .clickable { viewModel.setAnimationSpeed(speed) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = speed.label,
                                        color = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))
                }

                item {
                    SectionHeader(
                        title = if (state.amoledBlack) "THEME WHEN AMOLED IS OFF" else "APPEARANCE MODE",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                                RoundedCornerShape(16.dp)
                            )
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            AppearanceMode.DEVICE to "System",
                            AppearanceMode.DARK to "Dark",
                            AppearanceMode.LIGHT to "Light"
                        ).forEach { (mode, label) ->
                            val selected = state.appearanceMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) accent else Color.Transparent)
                                    .clickable { viewModel.setAppearanceMode(mode) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showLanguageSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showLanguageSheet = false },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = bottomInset + 24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "App Language",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(onClick = { showLanguageSheet = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    languageOptions.forEach { (code, label) ->
                        val selected = state.selectedLanguage == code
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) accent.copy(alpha = 0.14f) else Color.Transparent)
                                .clickable {
                                    viewModel.setLanguage(code)
                                    showLanguageSheet = false
                                }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        if (showBottomBarSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showBottomBarSheet = false },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = bottomInset + 24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Bottom Bar Style",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(onClick = { showBottomBarSheet = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    BottomBarStyle.entries.forEach { style ->
                        val selected = state.bottomBarStyle == style
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) accent.copy(alpha = 0.14f) else Color.Transparent)
                                .clickable {
                                    viewModel.setBottomBarStyle(style)
                                    showBottomBarSheet = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.title,
                                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                                Text(
                                    text = style.subtitle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp
                                )
                            }
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = modifier
    )
}

@Composable
private fun PreferenceDivider() {
    HorizontalDivider(
        thickness = 0.8.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    )
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (accent == Color.White) Color.Black else Color.White,
                checkedTrackColor = accent,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
            )
        )
    }
}

@Composable
private fun PreferenceNavigationRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
