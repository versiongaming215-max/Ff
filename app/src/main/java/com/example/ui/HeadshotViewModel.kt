package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.export.HeadshotExporter
import com.example.model.ExportedHeadshot
import com.example.model.FrameStyle
import com.example.model.HeadshotConfig
import com.example.model.HeadshotPalette
import com.example.model.HeadshotPreset
import com.example.model.HudOverlay
import com.example.model.OperatorStyle
import com.example.model.SourceMode
import com.example.model.TagStyle
import com.example.model.VisorStyle
import com.example.render.FfHeadshotRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

data class HeadshotUiState(
    val config: HeadshotConfig = HeadshotConfig(),
    val activeBitmap: Bitmap? = null,
    val presetBitmaps: Map<SourceMode, Bitmap> = emptyMap(),
    val customPhotoBitmap: Bitmap? = null,
    val history: List<ExportedHeadshot> = emptyList(),
    val isExporting: Boolean = false,
    val lastExportedPath: String? = null,
    val statusMessage: String? = null,
    val displayTypeface: Typeface = Typeface.DEFAULT_BOLD,
    val monoTypeface: Typeface = Typeface.MONOSPACE
)

class HeadshotViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val _uiState = MutableStateFlow(HeadshotUiState())
    val uiState: StateFlow<HeadshotUiState> = _uiState.asStateFlow()

    init {
        loadFontsAndAssets()
        refreshHistory()
    }

    private fun loadFontsAndAssets() {
        viewModelScope.launch {
            val displayTf = withContext(Dispatchers.IO) {
                runCatching { ResourcesCompat.getFont(appContext, R.font.chakra_petch) }
                    .getOrNull()
                    ?.let { Typeface.create(it, Typeface.BOLD) }
                    ?: Typeface.DEFAULT_BOLD
            }
            val monoTf = withContext(Dispatchers.IO) {
                runCatching { ResourcesCompat.getFont(appContext, R.font.jetbrains_mono) }
                    .getOrNull()
                    ?: Typeface.MONOSPACE
            }

            val loaded = mutableMapOf<SourceMode, Bitmap>()
            SourceMode.entries.forEach { mode ->
                mode.previewRes?.let { resId ->
                    HeadshotExporter.decodeResizedBitmap(appContext, resId, 1024)?.let { bmp ->
                        loaded[mode] = bmp
                    }
                }
            }

            _uiState.update { current ->
                current.copy(
                    displayTypeface = displayTf,
                    monoTypeface = monoTf,
                    presetBitmaps = loaded,
                    activeBitmap = resolveBitmap(current.config.sourceMode, loaded, current.customPhotoBitmap)
                )
            }
        }
    }

    private fun resolveBitmap(
        mode: SourceMode,
        presets: Map<SourceMode, Bitmap>,
        custom: Bitmap?
    ): Bitmap? = when (mode) {
        SourceMode.PROCEDURAL -> null
        SourceMode.CUSTOM_PHOTO -> custom
        else -> presets[mode]
    }

    fun updateConfig(transform: (HeadshotConfig) -> HeadshotConfig) {
        _uiState.update { state ->
            val updated = transform(state.config)
            state.copy(
                config = updated,
                activeBitmap = resolveBitmap(updated.sourceMode, state.presetBitmaps, state.customPhotoBitmap)
            )
        }
    }

    fun applyPreset(preset: HeadshotPreset) {
        _uiState.update { state ->
            state.copy(
                config = preset.config,
                activeBitmap = resolveBitmap(preset.config.sourceMode, state.presetBitmaps, state.customPhotoBitmap)
            )
        }
    }

    fun randomize() {
        val random = Random(System.currentTimeMillis())
        val modes = listOf(
            SourceMode.PROCEDURAL,
            SourceMode.PRESET_INFERNO,
            SourceMode.PRESET_CYBER,
            SourceMode.PRESET_CRIMSON,
            SourceMode.PRESET_PHANTOM
        )
        val pickedMode = modes.random(random)
        val palettes = HeadshotPalette.entries
        val frames = FrameStyle.entries
        val huds = HudOverlay.entries
        val tags = TagStyle.entries.filter { it != TagStyle.NONE }
        val operators = OperatorStyle.entries
        val visors = VisorStyle.entries
        val sampleNames = listOf("VIPER", "NOVA_FF", "PHANTOM", "REAPER", "KAIRO", "ZERO_X", "BLITZ", "SHADOW")
        val sampleSubs = listOf("HEADSHOT ONLY", "HEROIC • S42", "ONE TAP PRO", "GRANDMASTER", "MAX CRIT 299")

        updateConfig { current ->
            current.copy(
                sourceMode = pickedMode,
                operatorStyle = operators.random(random),
                visorStyle = visors.random(random),
                palette = palettes.random(random),
                frameStyle = frames.random(random),
                hudOverlay = huds.random(random),
                tagStyle = tags.random(random),
                gamerTag = sampleNames.random(random),
                subtitle = sampleSubs.random(random),
                showEmbers = random.nextFloat() > 0.15f,
                showScanlines = random.nextFloat() > 0.45f,
                showSpeedLines = random.nextFloat() > 0.35f,
                showGlitch = random.nextFloat() > 0.72f,
                seed = random.nextInt(1, 9999)
            )
        }
    }

    fun importPhoto(uri: Uri) {
        viewModelScope.launch {
            val decoded = HeadshotExporter.decodePickedPhoto(appContext, uri, 1024)
            if (decoded != null) {
                _uiState.update { state ->
                    val newConfig = state.config.copy(sourceMode = SourceMode.CUSTOM_PHOTO)
                    state.copy(
                        customPhotoBitmap = decoded,
                        config = newConfig,
                        activeBitmap = decoded,
                        statusMessage = "Photo loaded into Headshot Studio"
                    )
                }
            } else {
                _uiState.update { it.copy(statusMessage = "Could not load selected photo.") }
            }
        }
    }

    fun exportPng(shareAfter: Boolean = false) {
        val snapshot = _uiState.value
        if (snapshot.isExporting) return
        _uiState.update { it.copy(isExporting = true) }

        viewModelScope.launch {
            val rendered = withContext(Dispatchers.Default) {
                FfHeadshotRenderer.renderToBitmap(
                    config = snapshot.config,
                    sizePx = 1024,
                    sourceBitmap = snapshot.activeBitmap,
                    displayTypeface = snapshot.displayTypeface,
                    monoTypeface = snapshot.monoTypeface
                )
            }
            val result = HeadshotExporter.saveHeadshotPng(
                context = appContext,
                bitmap = rendered,
                tagPrefix = snapshot.config.gamerTag
            )
            rendered.recycle()

            result.onSuccess { exported ->
                refreshHistory()
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        lastExportedPath = exported.filePath,
                        statusMessage = if (shareAfter) null else "Saved 1024×1024 PNG to Pictures/FFHeadshot"
                    )
                }
                if (shareAfter) {
                    HeadshotExporter.sharePng(appContext, exported.filePath)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        statusMessage = err.localizedMessage ?: "Export failed."
                    )
                }
            }
        }
    }

    fun shareExisting(path: String) {
        HeadshotExporter.sharePng(appContext, path)
    }

    fun deleteHistoryItem(path: String) {
        viewModelScope.launch {
            HeadshotExporter.deleteExport(path)
            refreshHistory()
        }
    }

    fun refreshHistory() {
        viewModelScope.launch {
            val items = HeadshotExporter.loadHistory(appContext)
            _uiState.update { it.copy(history = items) }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
