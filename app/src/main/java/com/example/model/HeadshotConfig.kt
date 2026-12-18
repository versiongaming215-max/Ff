package com.example.model

import androidx.annotation.DrawableRes
import com.example.R

enum class SourceMode(val label: String, @DrawableRes val previewRes: Int? = null) {
    PROCEDURAL("Vector"),
    PRESET_INFERNO("Inferno", R.drawable.img_preset_inferno),
    PRESET_CYBER("Cyber", R.drawable.img_preset_cyber),
    PRESET_CRIMSON("Reaper", R.drawable.img_preset_crimson),
    PRESET_PHANTOM("Phantom", R.drawable.img_preset_phantom),
    CUSTOM_PHOTO("Photo")
}

enum class OperatorStyle(val label: String) {
    CYBER_STALKER("Stalker"),
    CRIMSON_REAPER("Reaper"),
    NEON_RONIN("Ronin"),
    GOLD_PHANTOM("Phantom")
}

enum class VisorStyle(val label: String) {
    DUAL_SLIT("Dual Slit"),
    TACTICAL_GOGGLES("Goggles"),
    VISOR_STRIP("Visor"),
    SKULL_GLOW("Skull")
}

enum class HeadshotPalette(
    val label: String,
    val primaryArgb: Int,
    val secondaryArgb: Int,
    val bgDarkArgb: Int,
    val bgMidArgb: Int
) {
    INFERNO(
        label = "Inferno",
        primaryArgb = 0xFFFF5722.toInt(),
        secondaryArgb = 0xFFFFB300.toInt(),
        bgDarkArgb = 0xFF0A0809.toInt(),
        bgMidArgb = 0xFF2B110A.toInt()
    ),
    CRIMSON(
        label = "Crimson",
        primaryArgb = 0xFFFF1744.toInt(),
        secondaryArgb = 0xFFFF616F.toInt(),
        bgDarkArgb = 0xFF090609.toInt(),
        bgMidArgb = 0xFF2D0A14.toInt()
    ),
    CYBER(
        label = "Cyber",
        primaryArgb = 0xFF00E5FF.toInt(),
        secondaryArgb = 0xFF2979FF.toInt(),
        bgDarkArgb = 0xFF060B12.toInt(),
        bgMidArgb = 0xFF082738.toInt()
    ),
    VIOLET(
        label = "Violet",
        primaryArgb = 0xFFD500F9.toInt(),
        secondaryArgb = 0xFF00E5FF.toInt(),
        bgDarkArgb = 0xFF090612.toInt(),
        bgMidArgb = 0xFF240B36.toInt()
    ),
    LIME(
        label = "Toxic",
        primaryArgb = 0xFF76FF03.toInt(),
        secondaryArgb = 0xFF00E676.toInt(),
        bgDarkArgb = 0xFF060D08.toInt(),
        bgMidArgb = 0xFF102A12.toInt()
    ),
    GOLD(
        label = "Heroic",
        primaryArgb = 0xFFFFB300.toInt(),
        secondaryArgb = 0xFFFFF176.toInt(),
        bgDarkArgb = 0xFF0B0906.toInt(),
        bgMidArgb = 0xFF2E2208.toInt()
    )
}

enum class FrameStyle(val label: String) {
    NONE("None"),
    NEON_RING("Neon Ring"),
    HEX_TECH("Hex Tech"),
    TACTICAL_SHIELD("Shield"),
    CREST_APEX("Apex Crest")
}

enum class HudOverlay(val label: String) {
    NONE("Clean"),
    CROSSHAIR("Crosshair"),
    LOCK_ON("Lock-On"),
    BRACKETS("Brackets"),
    CRIT_299("299 Crit")
}

enum class TagStyle(val label: String) {
    NONE("Hidden"),
    ANGLED_BANNER("Banner"),
    CYBER_PILL("Cyber Pill"),
    MINIMAL_SLASH("Slash")
}

data class HeadshotConfig(
    val sourceMode: SourceMode = SourceMode.PRESET_INFERNO,
    val operatorStyle: OperatorStyle = OperatorStyle.CYBER_STALKER,
    val visorStyle: VisorStyle = VisorStyle.DUAL_SLIT,
    val palette: HeadshotPalette = HeadshotPalette.INFERNO,
    val frameStyle: FrameStyle = FrameStyle.HEX_TECH,
    val hudOverlay: HudOverlay = HudOverlay.LOCK_ON,
    val tagStyle: TagStyle = TagStyle.ANGLED_BANNER,
    val gamerTag: String = "[FF] VIPER",
    val subtitle: String = "HEADSHOT ONLY",
    val showEmbers: Boolean = true,
    val showScanlines: Boolean = true,
    val showSpeedLines: Boolean = true,
    val showGlitch: Boolean = false,
    val showVignette: Boolean = true,
    val colorTintStrength: Float = 0.25f,
    val glowIntensity: Float = 0.85f,
    val animatePreview: Boolean = true,
    val seed: Int = 42
)

data class HeadshotPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val config: HeadshotConfig
)

data class ExportedHeadshot(
    val fileName: String,
    val filePath: String,
    val timestampMs: Long,
    val sizeBytes: Long
)

val CuratedPresets: List<HeadshotPreset> = listOf(
    HeadshotPreset(
        id = "inferno_ace",
        title = "Inferno Ace",
        subtitle = "Molten ninja • Hex frame • Lock-on",
        config = HeadshotConfig(
            sourceMode = SourceMode.PRESET_INFERNO,
            palette = HeadshotPalette.INFERNO,
            frameStyle = FrameStyle.HEX_TECH,
            hudOverlay = HudOverlay.LOCK_ON,
            tagStyle = TagStyle.ANGLED_BANNER,
            gamerTag = "INFERNO",
            subtitle = "HEROIC • S42",
            showEmbers = true,
            showScanlines = true,
            showSpeedLines = true,
            colorTintStrength = 0.18f,
            glowIntensity = 0.9f
        )
    ),
    HeadshotPreset(
        id = "cyber_sniper",
        title = "Cyber Sniper",
        subtitle = "Recon goggles • Neon ring • Brackets",
        config = HeadshotConfig(
            sourceMode = SourceMode.PRESET_CYBER,
            palette = HeadshotPalette.CYBER,
            frameStyle = FrameStyle.NEON_RING,
            hudOverlay = HudOverlay.BRACKETS,
            tagStyle = TagStyle.CYBER_PILL,
            gamerTag = "ZERO_AIM",
            subtitle = "ONE TAP PRO",
            showEmbers = true,
            showScanlines = true,
            showSpeedLines = false,
            showGlitch = true,
            colorTintStrength = 0.15f,
            glowIntensity = 0.95f
        )
    ),
    HeadshotPreset(
        id = "crimson_reaper",
        title = "Crimson 299",
        subtitle = "Skull outlaw • Shield • Red Crit",
        config = HeadshotConfig(
            sourceMode = SourceMode.PRESET_CRIMSON,
            palette = HeadshotPalette.CRIMSON,
            frameStyle = FrameStyle.TACTICAL_SHIELD,
            hudOverlay = HudOverlay.CRIT_299,
            tagStyle = TagStyle.ANGLED_BANNER,
            gamerTag = "REAPER.FF",
            subtitle = "MAX HEADSHOT",
            showEmbers = true,
            showScanlines = false,
            showSpeedLines = true,
            colorTintStrength = 0.2f,
            glowIntensity = 1.0f
        )
    ),
    HeadshotPreset(
        id = "golden_phantom",
        title = "Golden Apex",
        subtitle = "Samurai champion • Crest • Clean",
        config = HeadshotConfig(
            sourceMode = SourceMode.PRESET_PHANTOM,
            palette = HeadshotPalette.GOLD,
            frameStyle = FrameStyle.CREST_APEX,
            hudOverlay = HudOverlay.CROSSHAIR,
            tagStyle = TagStyle.MINIMAL_SLASH,
            gamerTag = "KAIRO",
            subtitle = "GRANDMASTER",
            showEmbers = true,
            showScanlines = false,
            showSpeedLines = false,
            colorTintStrength = 0.12f,
            glowIntensity = 0.85f
        )
    ),
    HeadshotPreset(
        id = "vector_ronin",
        title = "Vector Ronin",
        subtitle = "Pure procedural Canvas • Violet glow",
        config = HeadshotConfig(
            sourceMode = SourceMode.PROCEDURAL,
            operatorStyle = OperatorStyle.NEON_RONIN,
            visorStyle = VisorStyle.VISOR_STRIP,
            palette = HeadshotPalette.VIOLET,
            frameStyle = FrameStyle.HEX_TECH,
            hudOverlay = HudOverlay.CROSSHAIR,
            tagStyle = TagStyle.CYBER_PILL,
            gamerTag = "RONIN_X",
            subtitle = "VECTOR BUILD",
            showEmbers = true,
            showScanlines = true,
            showSpeedLines = true,
            glowIntensity = 1.0f
        )
    ),
    HeadshotPreset(
        id = "vector_toxic",
        title = "Toxic Skull",
        subtitle = "Pure procedural Canvas • Lime crit",
        config = HeadshotConfig(
            sourceMode = SourceMode.PROCEDURAL,
            operatorStyle = OperatorStyle.CRIMSON_REAPER,
            visorStyle = VisorStyle.SKULL_GLOW,
            palette = HeadshotPalette.LIME,
            frameStyle = FrameStyle.NEON_RING,
            hudOverlay = HudOverlay.CRIT_299,
            tagStyle = TagStyle.ANGLED_BANNER,
            gamerTag = "VENOM",
            subtitle = "SQUAD CAPTAIN",
            showEmbers = true,
            showScanlines = true,
            showSpeedLines = true,
            glowIntensity = 0.9f
        )
    )
)
