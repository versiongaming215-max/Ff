package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MotionPhotosOn
import androidx.compose.material.icons.filled.MotionPhotosPaused
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.FrameStyle
import com.example.model.HeadshotConfig
import com.example.model.HeadshotPalette
import com.example.model.HudOverlay
import com.example.model.OperatorStyle
import com.example.model.SourceMode
import com.example.model.TagStyle
import com.example.model.VisorStyle
import com.example.ui.HeadshotUiState
import com.example.ui.components.HeadshotPreviewCanvas

private enum class EditorTab(val label: String) {
    BASE("Base"),
    COLOR("Palette"),
    HUD("HUD & Frame"),
    FX("FX"),
    TAG("Gamer Tag")
}

@Composable
fun StudioScreen(
    uiState: HeadshotUiState,
    onUpdateConfig: ((HeadshotConfig) -> HeadshotConfig) -> Unit,
    onRandomize: () -> Unit,
    onImportPhoto: (Uri) -> Unit,
    onExportPng: () -> Unit,
    onSharePng: () -> Unit,
    modifier: Modifier = Modifier
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onImportPhoto(uri)
    }

    var activeTab by rememberSaveable { mutableStateOf(EditorTab.BASE) }
    val launchPhotoPicker = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
    ) {
        val isWide = maxWidth >= 720.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 460.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    StudioHeader(
                        config = uiState.config,
                        onRandomize = onRandomize,
                        onPickPhoto = launchPhotoPicker,
                        onToggleAnimate = {
                            onUpdateConfig { it.copy(animatePreview = !it.animatePreview) }
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                    HeadshotPreviewCanvas(
                        config = uiState.config,
                        sourceBitmap = uiState.activeBitmap,
                        displayTypeface = uiState.displayTypeface,
                        monoTypeface = uiState.monoTypeface,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))
                    ExportActionRow(
                        isExporting = uiState.isExporting,
                        accent = Color(uiState.config.palette.primaryArgb),
                        onExport = onExportPng,
                        onShare = onSharePng
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp)
                ) {
                    EditorTabStrip(
                        activeTab = activeTab,
                        accent = Color(uiState.config.palette.primaryArgb),
                        onSelectTab = { activeTab = it }
                    )
                    Spacer(Modifier.height(12.dp))
                    EditorTabPanel(
                        tab = activeTab,
                        config = uiState.config,
                        onUpdateConfig = onUpdateConfig,
                        onPickPhoto = launchPhotoPicker
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = 8.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    StudioHeader(
                        config = uiState.config,
                        onRandomize = onRandomize,
                        onPickPhoto = launchPhotoPicker,
                        onToggleAnimate = {
                            onUpdateConfig { it.copy(animatePreview = !it.animatePreview) }
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    HeadshotPreviewCanvas(
                        config = uiState.config,
                        sourceBitmap = uiState.activeBitmap,
                        displayTypeface = uiState.displayTypeface,
                        monoTypeface = uiState.monoTypeface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 320.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    EditorTabStrip(
                        activeTab = activeTab,
                        accent = Color(uiState.config.palette.primaryArgb),
                        onSelectTab = { activeTab = it }
                    )
                    Spacer(Modifier.height(12.dp))
                    EditorTabPanel(
                        tab = activeTab,
                        config = uiState.config,
                        onUpdateConfig = onUpdateConfig,
                        onPickPhoto = launchPhotoPicker
                    )
                }

                // Pinned Export / Share action bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    ExportActionRow(
                        isExporting = uiState.isExporting,
                        accent = Color(uiState.config.palette.primaryArgb),
                        onExport = onExportPng,
                        onShare = onSharePng,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioHeader(
    config: HeadshotConfig,
    onRandomize: () -> Unit,
    onPickPhoto: () -> Unit,
    onToggleAnimate: () -> Unit
) {
    val accent = Color(config.palette.primaryArgb)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "FF HEADSHOT",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Esports Avatar Studio • 1:1 PNG",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onToggleAnimate,
                modifier = Modifier.testTag("toggle_animate_button")
            ) {
                Icon(
                    imageVector = if (config.animatePreview) Icons.Filled.MotionPhotosOn else Icons.Filled.MotionPhotosPaused,
                    contentDescription = if (config.animatePreview) "Pause live pulse" else "Play live pulse",
                    tint = if (config.animatePreview) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = onPickPhoto,
                modifier = Modifier.testTag("pick_photo_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AddPhotoAlternate,
                    contentDescription = "Pick photo from gallery",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = onRandomize,
                modifier = Modifier.testTag("randomize_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Shuffle,
                    contentDescription = "Randomize headshot style",
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun EditorTabStrip(
    activeTab: EditorTab,
    accent: Color,
    onSelectTab: (EditorTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        EditorTab.entries.forEach { tab ->
            val selected = tab == activeTab
            Surface(
                color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onSelectTab(tab) }
                    .testTag("editor_tab_${tab.name.lowercase()}")
            ) {
                Text(
                    text = tab.label.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun EditorTabPanel(
    tab: EditorTab,
    config: HeadshotConfig,
    onUpdateConfig: ((HeadshotConfig) -> HeadshotConfig) -> Unit,
    onPickPhoto: () -> Unit
) {
    val accent = Color(config.palette.primaryArgb)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tab) {
                EditorTab.BASE -> {
                    SectionLabel("Portrait Source")
                    ChoiceChipRow(
                        items = SourceMode.entries,
                        selected = config.sourceMode,
                        accent = accent,
                        labelOf = { it.label },
                        onSelect = { mode ->
                            if (mode == SourceMode.CUSTOM_PHOTO) {
                                onPickPhoto()
                            } else {
                                onUpdateConfig { it.copy(sourceMode = mode) }
                            }
                        }
                    )

                    if (config.sourceMode == SourceMode.PROCEDURAL) {
                        SectionLabel("Vector Archetype")
                        ChoiceChipRow(
                            items = OperatorStyle.entries,
                            selected = config.operatorStyle,
                            accent = accent,
                            labelOf = { it.label },
                            onSelect = { style -> onUpdateConfig { it.copy(operatorStyle = style) } }
                        )
                        SectionLabel("Glowing Visor")
                        ChoiceChipRow(
                            items = VisorStyle.entries,
                            selected = config.visorStyle,
                            accent = accent,
                            labelOf = { it.label },
                            onSelect = { visor -> onUpdateConfig { it.copy(visorStyle = visor) } }
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Palette Tint Wash",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${(config.colorTintStrength * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent
                            )
                        }
                        Slider(
                            value = config.colorTintStrength,
                            onValueChange = { v -> onUpdateConfig { it.copy(colorTintStrength = v) } },
                            valueRange = 0f..0.7f,
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent
                            )
                        )
                    }
                }

                EditorTab.COLOR -> {
                    SectionLabel("Esports Color Theme")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeadshotPalette.entries.forEach { palette ->
                            val selected = palette == config.palette
                            val swatch = Color(palette.primaryArgb)
                            Surface(
                                color = if (selected) swatch.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) swatch else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onUpdateConfig { it.copy(palette = palette) } }
                                    .testTag("palette_${palette.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(swatch, Color(palette.secondaryArgb))
                                                )
                                            )
                                            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.background,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = palette.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Rim & Ember Glow",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${(config.glowIntensity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                    }
                    Slider(
                        value = config.glowIntensity,
                        onValueChange = { v -> onUpdateConfig { it.copy(glowIntensity = v) } },
                        valueRange = 0.1f..1.2f,
                        colors = SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent
                        )
                    )
                }

                EditorTab.HUD -> {
                    SectionLabel("Headshot HUD Overlay")
                    ChoiceChipRow(
                        items = HudOverlay.entries,
                        selected = config.hudOverlay,
                        accent = accent,
                        labelOf = { it.label },
                        onSelect = { hud -> onUpdateConfig { it.copy(hudOverlay = hud) } }
                    )
                    SectionLabel("Rank / Tier Frame")
                    ChoiceChipRow(
                        items = FrameStyle.entries,
                        selected = config.frameStyle,
                        accent = accent,
                        labelOf = { it.label },
                        onSelect = { frame -> onUpdateConfig { it.copy(frameStyle = frame) } }
                    )
                }

                EditorTab.FX -> {
                    ToggleRow(
                        title = "Ember Sparks",
                        subtitle = "Drifting glowing particles across portrait",
                        checked = config.showEmbers,
                        accent = accent,
                        onToggle = { checked -> onUpdateConfig { it.copy(showEmbers = checked) } }
                    )
                    ToggleRow(
                        title = "Radial Speed Lines",
                        subtitle = "Dynamic burst lines radiating behind head",
                        checked = config.showSpeedLines,
                        accent = accent,
                        onToggle = { checked -> onUpdateConfig { it.copy(showSpeedLines = checked) } }
                    )
                    ToggleRow(
                        title = "Tactical Scanlines",
                        subtitle = "Subtle CRT display texture overlay",
                        checked = config.showScanlines,
                        accent = accent,
                        onToggle = { checked -> onUpdateConfig { it.copy(showScanlines = checked) } }
                    )
                    ToggleRow(
                        title = "Glitch Bars",
                        subtitle = "Cyberpunk horizontal signal split",
                        checked = config.showGlitch,
                        accent = accent,
                        onToggle = { checked -> onUpdateConfig { it.copy(showGlitch = checked) } }
                    )
                    ToggleRow(
                        title = "Edge Vignette",
                        subtitle = "Deepens borders for center subject focus",
                        checked = config.showVignette,
                        accent = accent,
                        onToggle = { checked -> onUpdateConfig { it.copy(showVignette = checked) } }
                    )
                }

                EditorTab.TAG -> {
                    SectionLabel("Badge Style")
                    ChoiceChipRow(
                        items = TagStyle.entries,
                        selected = config.tagStyle,
                        accent = accent,
                        labelOf = { it.label },
                        onSelect = { style -> onUpdateConfig { it.copy(tagStyle = style) } }
                    )

                    OutlinedTextField(
                        value = config.gamerTag,
                        onValueChange = { value ->
                            onUpdateConfig { it.copy(gamerTag = value.take(14)) }
                        },
                        label = { Text("Gamer Tag / IGN") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gamer_tag_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            focusedLabelColor = accent,
                            cursorColor = accent
                        )
                    )
                    OutlinedTextField(
                        value = config.subtitle,
                        onValueChange = { value ->
                            onUpdateConfig { it.copy(subtitle = value.take(20)) }
                        },
                        label = { Text("Clan / Rank Subtitle") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subtitle_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            focusedLabelColor = accent,
                            cursorColor = accent
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun <T> ChoiceChipRow(
    items: List<T>,
    selected: T,
    accent: Color,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            val isSelected = item == selected
            Surface(
                color = if (isSelected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onSelect(item) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.AutoFixHigh,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = labelOf(item),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onToggle(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.background,
                checkedTrackColor = accent
            )
        )
    }
}

@Composable
private fun ExportActionRow(
    isExporting: Boolean,
    accent: Color,
    onExport: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onExport,
            enabled = !isExporting,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(vertical = 14.dp, horizontal = 18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = MaterialTheme.colorScheme.background
            ),
            modifier = Modifier
                .weight(1.4f)
                .testTag("export_png_button")
        ) {
            if (isExporting) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.background,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isExporting) "RENDERING..." else "EXPORT PNG",
                style = MaterialTheme.typography.labelLarge
            )
        }

        OutlinedButton(
            onClick = onShare,
            enabled = !isExporting,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            contentPadding = PaddingValues(vertical = 14.dp, horizontal = 16.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("share_png_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Share,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "SHARE",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
