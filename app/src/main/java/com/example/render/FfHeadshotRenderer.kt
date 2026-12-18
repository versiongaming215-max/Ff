package com.example.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.model.FrameStyle
import com.example.model.HeadshotConfig
import com.example.model.HudOverlay
import com.example.model.OperatorStyle
import com.example.model.SourceMode
import com.example.model.TagStyle
import com.example.model.VisorStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Thread-safe pure Android Canvas rendering engine for 1:1 esports FF headshots.
 * Draws identically for both live Compose previews and 1024x1024 PNG export.
 */
object FfHeadshotRenderer {

    private class RenderScratch {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()
        val rect = RectF()
        val srcRect = Rect()
        val dstRect = RectF()
    }

    private val previewScratch = RenderScratch()

    fun render(
        canvas: Canvas,
        size: Float,
        config: HeadshotConfig,
        sourceBitmap: Bitmap? = null,
        phase: Float = 0f,
        displayTypeface: Typeface = Typeface.DEFAULT_BOLD,
        monoTypeface: Typeface = Typeface.MONOSPACE
    ) {
        renderInternal(canvas, size, config, sourceBitmap, phase, displayTypeface, monoTypeface, previewScratch)
    }

    fun renderToBitmap(
        config: HeadshotConfig,
        sizePx: Int = 1024,
        sourceBitmap: Bitmap? = null,
        displayTypeface: Typeface = Typeface.DEFAULT_BOLD,
        monoTypeface: Typeface = Typeface.MONOSPACE
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        renderInternal(
            canvas = canvas,
            size = sizePx.toFloat(),
            config = config,
            sourceBitmap = sourceBitmap,
            phase = 0.25f,
            displayTypeface = displayTypeface,
            monoTypeface = monoTypeface,
            s = RenderScratch()
        )
        return bitmap
    }

    private fun renderInternal(
        canvas: Canvas,
        size: Float,
        config: HeadshotConfig,
        sourceBitmap: Bitmap?,
        phase: Float,
        displayTypeface: Typeface,
        monoTypeface: Typeface,
        s: RenderScratch
    ) {
        if (size <= 0f) return
        val cx = size * 0.5f
        val cy = size * 0.5f
        val pulse = 0.85f + 0.15f * sin(phase * 2f * PI.toFloat())
        val glowStrength = (config.glowIntensity * pulse).coerceIn(0f, 1.3f)

        val saveCount = canvas.save()
        canvas.clipRect(0f, 0f, size, size)

        // 1. Background energy radial gradient & optional diagonal grid
        drawBackground(canvas, size, cx, cy, config, glowStrength, s)

        // 2. Speed lines behind character
        if (config.showSpeedLines) {
            drawSpeedLines(canvas, size, cx, cy, config, phase, s)
        }

        // 3. Base portrait: procedural operator vector or cropped raster image
        val shouldClipFrame = config.frameStyle == FrameStyle.NEON_RING ||
            config.frameStyle == FrameStyle.HEX_TECH ||
            config.frameStyle == FrameStyle.TACTICAL_SHIELD

        val baseSave = canvas.save()
        if (shouldClipFrame) {
            clipToFrameShape(canvas, size, cx, cy, config.frameStyle, s)
        }

        if (config.sourceMode != SourceMode.PROCEDURAL && sourceBitmap != null) {
            drawCenterCroppedBitmap(canvas, size, sourceBitmap, config, s)
        } else {
            drawProceduralOperator(canvas, size, cx, cy, config, glowStrength, s)
        }

        // Subtle color-grade wash over raster portrait so palette stays cohesive
        if (config.sourceMode != SourceMode.PROCEDURAL && config.colorTintStrength > 0.01f) {
            s.paint.reset()
            s.paint.isAntiAlias = true
            s.paint.color = withAlpha(config.palette.primaryArgb, config.colorTintStrength * 0.45f)
            canvas.drawRect(0f, 0f, size, size, s.paint)

            s.paint.shader = RadialGradient(
                cx,
                cy * 0.85f,
                size * 0.65f,
                intArrayOf(
                    Color.TRANSPARENT,
                    withAlpha(config.palette.bgDarkArgb, config.colorTintStrength * 0.9f)
                ),
                floatArrayOf(0.4f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, size, size, s.paint)
            s.paint.shader = null
        }

        // 4. Optional CRT scanlines & glitch strips
        if (config.showScanlines) {
            drawScanlines(canvas, size, s)
        }
        if (config.showGlitch) {
            drawGlitchStrips(canvas, size, config, phase, s)
        }

        // 5. Atmospheric vignette
        if (config.showVignette) {
            drawVignette(canvas, size, cx, cy, config, s)
        }

        canvas.restoreToCount(baseSave)

        // 6. Floating ember sparks
        if (config.showEmbers) {
            drawEmbers(canvas, size, config, phase, glowStrength, s)
        }

        // 7. Tactical Headshot HUD Overlay (crosshair, lock-on, brackets, 299 crit)
        drawHudOverlay(canvas, size, cx, config, phase, monoTypeface, displayTypeface, s)

        // 8. Esports Rank / Tier Frame
        drawFrameOverlay(canvas, size, cx, cy, config, glowStrength, phase, s)

        // 9. Gamer Tag & Clan Subtitle Badge
        drawTagBadge(canvas, size, cx, config, displayTypeface, monoTypeface, s)

        canvas.restoreToCount(saveCount)
    }

    private fun drawBackground(
        canvas: Canvas,
        size: Float,
        cx: Float,
        cy: Float,
        config: HeadshotConfig,
        glowStrength: Float,
        s: RenderScratch
    ) {
        s.paint.reset()
        s.paint.isAntiAlias = true
        s.paint.shader = RadialGradient(
            cx,
            cy * 0.88f,
            size * 0.72f,
            intArrayOf(
                blendColors(config.palette.bgMidArgb, config.palette.primaryArgb, 0.35f * glowStrength.coerceAtMost(1f)),
                config.palette.bgMidArgb,
                config.palette.bgDarkArgb
            ),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, size, size, s.paint)
        s.paint.shader = null

        s.paint.color = withAlpha(config.palette.primaryArgb, 0.08f)
        s.paint.style = Paint.Style.STROKE
        s.paint.strokeWidth = size * 0.0022f
        val step = size / 10f
        var x = -size
        while (x < size * 2f) {
            canvas.drawLine(x, 0f, x - size * 0.45f, size, s.paint)
            x += step
        }
        s.paint.style = Paint.Style.FILL
    }

    private fun drawSpeedLines(
        canvas: Canvas,
        size: Float,
        cx: Float,
        cy: Float,
        config: HeadshotConfig,
        phase: Float,
        s: RenderScratch
    ) {
        val rng = Random(config.seed * 31 + 7)
        s.paint.reset()
        s.paint.isAntiAlias = true
        s.paint.style = Paint.Style.STROKE
        val count = 26
        val drift = phase * 360f * 0.04f
        for (i in 0 until count) {
            val angleDeg = (i * (360f / count)) + rng.nextFloat() * 8f + drift
            val rad = angleDeg * (PI / 180.0)
            val innerR = size * (0.28f + rng.nextFloat() * 0.14f)
            val outerR = size * (0.62f + rng.nextFloat() * 0.25f)
            val alpha = 0.08f + rng.nextFloat() * 0.18f
            s.paint.color = withAlpha(
                if (i % 3 == 0) config.palette.secondaryArgb else config.palette.primaryArgb,
                alpha
            )
            s.paint.strokeWidth = size * (0.002f + rng.nextFloat() * 0.0045f)
            canvas.drawLine(
                cx + (cos(rad) * innerR).toFloat(),
                cy + (sin(rad) * innerR).toFloat(),
                cx + (cos(rad) * outerR).toFloat(),
                cy + (sin(rad) * outerR).toFloat(),
                s.paint
            )
        }
        s.paint.style = Paint.Style.FILL
    }

    private fun drawCenterCroppedBitmap(
        canvas: Canvas,
        size: Float,
        bitmap: Bitmap,
        config: HeadshotConfig,
        s: RenderScratch
    ) {
        val bw = bitmap.width
        val bh = bitmap.height
        val minDim = min(bw, bh)
        val left = (bw - minDim) / 2
        val top = (bh - minDim) / 2
        s.srcRect.set(left, top, left + minDim, top + minDim)
        val inset = if (config.frameStyle == FrameStyle.NONE) 0f else size * 0.03f
        s.dstRect.set(inset, inset, size - inset, size - inset)
        s.paint.reset()
        s.paint.isAntiAlias = true
        s.paint.isFilterBitmap = true
        canvas.drawBitmap(bitmap, s.srcRect, s.dstRect, s.paint)
    }

    private fun drawProceduralOperator(
        canvas: Canvas,
        size: Float,
        cx: Float,
        cy: Float,
        config: HeadshotConfig,
        glowStrength: Float,
        s: RenderScratch
    ) {
        val accent = config.palette.primaryArgb
        val secondary = config.palette.secondaryArgb
        val armorDark = blendColors(0xFF0E131B.toInt(), config.palette.bgDarkArgb, 0.5f)
        val armorMid = blendColors(0xFF1D2533.toInt(), config.palette.bgMidArgb, 0.35f)
        val armorLight = blendColors(0xFF334157.toInt(), secondary, 0.16f)

        s.paint.reset()
        s.paint.isAntiAlias = true
        s.paint.shader = RadialGradient(
            cx,
            cy * 0.85f,
            size * 0.36f,
            intArrayOf(withAlpha(accent, 0.45f * glowStrength), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy * 0.85f, size * 0.36f, s.paint)
        s.paint.shader = null

        if (config.operatorStyle == OperatorStyle.NEON_RONIN || config.operatorStyle == OperatorStyle.GOLD_PHANTOM) {
            s.path.reset()
            s.path.moveTo(cx - size * 0.11f, size * 0.25f)
            s.path.lineTo(cx - size * 0.24f, size * 0.09f)
            s.path.lineTo(cx - size * 0.17f, size * 0.27f)
            s.path.close()
            s.path.moveTo(cx + size * 0.11f, size * 0.25f)
            s.path.lineTo(cx + size * 0.24f, size * 0.09f)
            s.path.lineTo(cx + size * 0.17f, size * 0.27f)
            s.path.close()
            s.paint.color = if (config.operatorStyle == OperatorStyle.GOLD_PHANTOM) secondary else armorMid
            canvas.drawPath(s.path, s.paint)

            s.paint.style = Paint.Style.STROKE
            s.paint.strokeWidth = size * 0.005f
            s.paint.color = withAlpha(accent, 0.85f)
            canvas.drawPath(s.path, s.paint)
            s.paint.style = Paint.Style.FILL
        }

        // Shoulders & armored torso silhouette
        s.path.reset()
        s.path.moveTo(cx - size * 0.46f, size * 1.02f)
        s.path.lineTo(cx - size * 0.38f, size * 0.71f)
        s.path.lineTo(cx - size * 0.20f, size * 0.62f)
        s.path.lineTo(cx + size * 0.20f, size * 0.62f)
        s.path.lineTo(cx + size * 0.38f, size * 0.71f)
        s.path.lineTo(cx + size * 0.46f, size * 1.02f)
        s.path.close()
        s.paint.shader = LinearGradient(
            cx - size * 0.4f, size * 0.65f,
            cx + size * 0.4f, size * 1.0f,
            intArrayOf(armorMid, armorDark, armorMid),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(s.path, s.paint)
        s.paint.shader = null

        s.paint.style = Paint.Style.STROKE
        s.paint.strokeWidth = size * 0.008f
        s.paint.color = withAlpha(accent, 0.75f * glowStrength.coerceAtMost(1f))
        s.path.reset()
        s.path.moveTo(cx - size * 0.41f, size * 0.84f)
        s.path.lineTo(cx - size * 0.38f, size * 0.71f)
        s.path.lineTo(cx - size * 0.20f, size * 0.62f)
        s.path.moveTo(cx + size * 0.41f, size * 0.84f)
        s.path.lineTo(cx + size * 0.38f, size * 0.71f)
        s.path.lineTo(cx + size * 0.20f, size * 0.62f)
        canvas.drawPath(s.path, s.paint)
        s.paint.style = Paint.Style.FILL

        // Chest harness straps
        s.paint.color = armorDark
        s.path.reset()
        s.path.moveTo(cx - size * 0.14f, size * 0.62f)
        s.path.lineTo(cx - size * 0.08f, size * 1.0f)
        s.path.lineTo(cx - size * 0.20f, size * 1.0f)
        s.path.lineTo(cx - size * 0.24f, size * 0.65f)
        s.path.close()
        s.path.moveTo(cx + size * 0.14f, size * 0.62f)
        s.path.lineTo(cx + size * 0.08f, size * 1.0f)
        s.path.lineTo(cx + size * 0.20f, size * 1.0f)
        s.path.lineTo(cx + size * 0.24f, size * 0.65f)
        s.path.close()
        canvas.drawPath(s.path, s.paint)

        s.paint.color = accent
        canvas.drawRect(cx - size * 0.06f, size * 0.75f, cx + size * 0.06f, size * 0.764f, s.paint)

        // Hood / Collar wrap
        s.path.reset()
        s.path.moveTo(cx - size * 0.23f, size * 0.68f)
        s.path.quadTo(cx - size * 0.28f, size * 0.42f, cx - size * 0.17f, size * 0.22f)
        s.path.quadTo(cx, size * 0.11f, cx + size * 0.17f, size * 0.22f)
        s.path.quadTo(cx + size * 0.28f, size * 0.42f, cx + size * 0.23f, size * 0.68f)
        s.path.quadTo(cx, size * 0.74f, cx - size * 0.23f, size * 0.68f)
        s.path.close()
        s.paint.shader = LinearGradient(
            cx, size * 0.14f,
            cx, size * 0.72f,
            intArrayOf(armorLight, armorMid, armorDark),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(s.path, s.paint)
        s.paint.shader = null

        s.paint.style = Paint.Style.STROKE
        s.paint.strokeWidth = size * 0.009f
        s.paint.shader = LinearGradient(
            cx - size * 0.24f, size * 0.25f,
            cx + size * 0.24f, size * 0.25f,
            intArrayOf(accent, secondary, accent),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(s.path, s.paint)
        s.paint.shader = null
        s.paint.style = Paint.Style.FILL

        // Inner shadowed face plate
        s.path.reset()
        s.path.moveTo(cx - size * 0.145f, size * 0.31f)
        s.path.quadTo(cx, size * 0.24f, cx + size * 0.145f, size * 0.31f)
        s.path.lineTo(cx + size * 0.135f, size * 0.50f)
        s.path.lineTo(cx + size * 0.075f, size * 0.605f)
        s.path.lineTo(cx, size * 0.635f)
        s.path.lineTo(cx - size * 0.075f, size * 0.605f)
        s.path.lineTo(cx - size * 0.135f, size * 0.50f)
        s.path.close()
        s.paint.color = 0xFF0A0D13.toInt()
        canvas.drawPath(s.path, s.paint)

        // Metallic ballistic jaw mask
        s.path.reset()
        s.path.moveTo(cx - size * 0.132f, size * 0.455f)
        s.path.lineTo(cx, size * 0.485f)
        s.path.lineTo(cx + size * 0.132f, size * 0.455f)
        s.path.lineTo(cx + size * 0.105f, size * 0.575f)
        s.path.lineTo(cx, size * 0.63f)
        s.path.lineTo(cx - size * 0.105f, size * 0.575f)
        s.path.close()
        s.paint.shader = LinearGradient(
            cx - size * 0.12f, size * 0.46f,
            cx + size * 0.12f, size * 0.62f,
            intArrayOf(armorMid, armorDark, armorLight),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(s.path, s.paint)
        s.paint.shader = null

        s.paint.style = Paint.Style.STROKE
        s.paint.strokeWidth = size * 0.004f
        s.paint.color = withAlpha(secondary, 0.55f)
        canvas.drawLine(cx, size * 0.488f, cx, size * 0.62f, s.paint)
        s.paint.color = withAlpha(accent, 0.7f)
        canvas.drawLine(cx - size * 0.075f, size * 0.535f, cx - size * 0.025f, size * 0.55f, s.paint)
        canvas.drawLine(cx + size * 0.075f, size * 0.535f, cx + size * 0.025f, size * 0.55f, s.paint)
        s.paint.style = Paint.Style.FILL

        drawProceduralVisor(canvas, size, cx, config.visorStyle, accent, secondary, glowStrength, s)

        // Forehead tactical crest bar
        s.paint.color = withAlpha(secondary, 0.85f)
        s.path.reset()
        s.path.moveTo(cx - size * 0.04f, size * 0.285f)
        s.path.lineTo(cx, size * 0.315f)
        s.path.lineTo(cx + size * 0.04f, size * 0.285f)
        s.path.lineTo(cx, size * 0.298f)
        s.path.close()
        canvas.drawPath(s.path, s.paint)
    }

    private fun drawProceduralVisor(
        canvas: Canvas,
        size: Float,
        cx: Float,
        visorStyle: VisorStyle,
        accent: Int,
        secondary: Int,
        glowStrength: Float,
        s: RenderScratch
    ) {
        val eyeY = size * 0.405f

        s.paint.reset()
        s.paint.isAntiAlias = true
        s.paint.shader = RadialGradient(
            cx,
            eyeY,
            size * 0.21f,
            intArrayOf(
                withAlpha(accent, 0.65f * glowStrength.coerceAtMost(1f)),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, eyeY, size * 0.21f, s.paint)
        s.paint.shader = null

        val coreColor = blendColors(Color.WHITE, secondary, 0.32f)
        when (visorStyle) {
            VisorStyle.DUAL_SLIT -> {
                s.path.reset()
                s.path.moveTo(cx - size * 0.10f, eyeY - size * 0.015f)
                s.path.lineTo(cx - size * 0.024f, eyeY + size * 0.010f)
                s.path.lineTo(cx - size * 0.036f, eyeY + size * 0.025f)
                s.path.lineTo(cx - size * 0.095f, eyeY + size * 0.008f)
                s.path.close()
                s.path.moveTo(cx + size * 0.10f, eyeY - size * 0.015f)
                s.path.lineTo(cx + size * 0.024f, eyeY + size * 0.010f)
                s.path.lineTo(cx + size * 0.036f, eyeY + size * 0.025f)
                s.path.lineTo(cx + size * 0.095f, eyeY + size * 0.008f)
                s.path.close()
                s.paint.color = accent
                canvas.drawPath(s.path, s.paint)

                s.paint.color = coreColor
                s.paint.strokeWidth = size * 0.008f
                s.paint.style = Paint.Style.STROKE
                canvas.drawLine(cx - size * 0.088f, eyeY - size * 0.002f, cx - size * 0.034f, eyeY + size * 0.013f, s.paint)
                canvas.drawLine(cx + size * 0.088f, eyeY - size * 0.002f, cx + size * 0.034f, eyeY + size * 0.013f, s.paint)
                s.paint.style = Paint.Style.FILL
            }
            VisorStyle.TACTICAL_GOGGLES -> {
                s.rect.set(cx - size * 0.118f, eyeY - size * 0.032f, cx - size * 0.014f, eyeY + size * 0.03f)
                s.paint.color = withAlpha(accent, 0.9f)
                canvas.drawRoundRect(s.rect, size * 0.014f, size * 0.014f, s.paint)
                s.rect.set(cx + size * 0.014f, eyeY - size * 0.032f, cx + size * 0.118f, eyeY + size * 0.03f)
                canvas.drawRoundRect(s.rect, size * 0.014f, size * 0.014f, s.paint)
                s.paint.color = coreColor
                canvas.drawCircle(cx - size * 0.066f, eyeY, size * 0.016f, s.paint)
                canvas.drawCircle(cx + size * 0.066f, eyeY, size * 0.016f, s.paint)
                s.paint.color = accent
                canvas.drawRect(cx - size * 0.02f, eyeY - size * 0.01f, cx + size * 0.02f, eyeY + size * 0.008f, s.paint)
            }
            VisorStyle.VISOR_STRIP -> {
                s.path.reset()
                s.path.moveTo(cx - size * 0.132f, eyeY - size * 0.024f)
                s.path.lineTo(cx + size * 0.132f, eyeY - size * 0.024f)
                s.path.lineTo(cx + size * 0.114f, eyeY + size * 0.028f)
                s.path.lineTo(cx, eyeY + size * 0.040f)
                s.path.lineTo(cx - size * 0.114f, eyeY + size * 0.028f)
                s.path.close()
                s.paint.color = accent
                canvas.drawPath(s.path, s.paint)
                s.paint.color = coreColor
                canvas.drawRect(cx - size * 0.105f, eyeY - size * 0.005f, cx + size * 0.105f, eyeY + size * 0.010f, s.paint)
            }
            VisorStyle.SKULL_GLOW -> {
                s.paint.color = accent
                canvas.drawCircle(cx - size * 0.056f, eyeY + size * 0.002f, size * 0.032f, s.paint)
                canvas.drawCircle(cx + size * 0.056f, eyeY + size * 0.002f, size * 0.032f, s.paint)
                s.paint.color = coreColor
                canvas.drawCircle(cx - size * 0.056f, eyeY + size * 0.002f, size * 0.014f, s.paint)
                canvas.drawCircle(cx + size * 0.056f, eyeY + size * 0.002f, size * 0.014f, s.paint)
                s.paint.color = withAlpha(coreColor, 0.85f)
                canvas.drawRect(cx - size * 0.16f, eyeY - size * 0.003f, cx + size * 0.16f, eyeY + size * 0.005f, s.paint)
                s.path.reset()
                s.path.moveTo(cx, size * 0.455f)
                s.path.lineTo(cx - size * 0.018f, size * 0.488f)
                s.path.lineTo(cx + size * 0.018f, size * 0.488f)
                s.path.close()
                s.paint.color = withAlpha(accent, 0.65f)
                canvas.drawPath(s.path, s.paint)
            }
        }
    }

    private fun drawScanlines(canvas: Canvas, size: Float, s: RenderScratch) {
        s.paint.reset()
        s.paint.color = withAlpha(Color.BLACK, 0.16f)
        val step = (size / 95f).coerceAtLeast(3f)
        var y = 0f
        while (y < size) {
            canvas.drawRect(0f, y, size, y + step * 0.42f, s.paint)
            y += step
        }
    }

    private fun drawGlitchStrips(
        canvas: Canvas,
        size: Float,
        config: HeadshotConfig,
        phase: Float,
        s: RenderScratch
    ) {
        val rng = Random(config.seed * 17 + (phase * 4).toInt())
        s.paint.reset()
        for (i in 0 until 5) {
            val y = size * (0.18f + rng.nextFloat() * 0.64f)
            val h = size * (0.006f + rng.nextFloat() * 0.014f)
            val w = size * (0.18f + rng.nextFloat() * 0.45f)
            val x = rng.nextFloat() * (size - w)
            s.paint.color = withAlpha(
                if (i % 2 == 0) config.palette.secondaryArgb else config.palette.primaryArgb,
                0.28f
            )
            canvas.drawRect(x, y, x + w, y + h, s.paint)
        }
    }

    private fun drawVignette(
        canvas: Canvas,
        size: Float,
        cx: Float,
        cy: Float,
        config: HeadshotConfig,
        s: RenderScratch
    ) {
        s.paint.reset()
        s.paint.isAntiAlias = true
        s.paint.shader = RadialGradient(
            cx,
            cy,
            size * 0.68f,
            intArrayOf(
                Color.TRANSPARENT,
                withAlpha(config.palette.bgDarkArgb, 0.62f)
            ),
            floatArrayOf(0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, size, size, s.paint)
        s.paint.shader = null
    }

    private fun drawEmbers(
        canvas: Canvas,
        size: Float,
        config: HeadshotConfig,
        phase: Float,
        glowStrength: Float,
        s: RenderScratch
    ) {
        val rng = Random(config.seed * 97 + 13)
        s.paint.reset()
        s.paint.isAntiAlias = true
        for (i in 0 until 32) {
            val baseX = rng.nextFloat()
            val baseY = rng.nextFloat()
            val speed = 0.25f + rng.nextFloat() * 0.65f
            val y = ((baseY - phase * speed) % 1f + 1f) % 1f
            val sway = sin((phase * 2f * PI + i).toDouble()).toFloat() * 0.018f
            val px = (baseX + sway) * size
            val py = y * size
            val r = size * (0.003f + rng.nextFloat() * 0.0065f)
            val color = if (i % 3 == 0) config.palette.secondaryArgb else config.palette.primaryArgb
            s.paint.color = withAlpha(color, (0.35f + rng.nextFloat() * 0.55f) * glowStrength.coerceAtMost(1f))
            canvas.drawCircle(px, py, r, s.paint)
            s.paint.color = withAlpha(Color.WHITE, 0.7f * glowStrength.coerceAtMost(1f))
            canvas.drawCircle(px, py, r * 0.4f, s.paint)
        }
    }

    private fun drawHudOverlay(
        canvas: Canvas,
        size: Float,
        cx: Float,
        config: HeadshotConfig,
        phase: Float,
        monoTypeface: Typeface,
        displayTypeface: Typeface,
        s: RenderScratch
    ) {
        val accent = config.palette.primaryArgb
        val secondary = config.palette.secondaryArgb
        when (config.hudOverlay) {
            HudOverlay.NONE -> Unit
            HudOverlay.CROSSHAIR -> {
                val targetY = size * 0.39f
                val r = size * 0.16f
                s.paint.reset()
                s.paint.isAntiAlias = true
                s.paint.style = Paint.Style.STROKE
                s.paint.strokeWidth = size * 0.006f
                s.paint.color = withAlpha(accent, 0.85f)
                canvas.drawCircle(cx, targetY, r, s.paint)

                val gap = size * 0.048f
                val armLen = size * 0.22f
                s.paint.color = withAlpha(Color.WHITE, 0.82f)
                s.paint.strokeWidth = size * 0.0045f
                canvas.drawLine(cx - armLen, targetY, cx - gap, targetY, s.paint)
                canvas.drawLine(cx + gap, targetY, cx + armLen, targetY, s.paint)
                canvas.drawLine(cx, targetY - armLen, cx, targetY - gap, s.paint)
                canvas.drawLine(cx, targetY + gap, cx, targetY + armLen, s.paint)

                s.paint.style = Paint.Style.FILL
                s.paint.color = accent
                canvas.drawCircle(cx, targetY, size * 0.011f, s.paint)
            }
            HudOverlay.LOCK_ON -> {
                val targetY = size * 0.395f
                val outerR = size * 0.22f
                s.paint.reset()
                s.paint.isAntiAlias = true
                s.paint.style = Paint.Style.STROKE
                s.paint.strokeWidth = size * 0.007f
                s.paint.color = withAlpha(accent, 0.9f)

                val rot = phase * 360f * 0.25f
                s.rect.set(cx - outerR, targetY - outerR, cx + outerR, targetY + outerR)
                for (arcStart in listOf(0f, 90f, 180f, 270f)) {
                    canvas.drawArc(s.rect, arcStart + 16f + rot, 58f, false, s.paint)
                }

                s.paint.strokeWidth = size * 0.004f
                s.paint.color = withAlpha(secondary, 0.85f)
                val d = size * 0.06f
                s.path.reset()
                s.path.moveTo(cx, targetY - d)
                s.path.lineTo(cx + d, targetY)
                s.path.lineTo(cx, targetY + d)
                s.path.lineTo(cx - d, targetY)
                s.path.close()
                canvas.drawPath(s.path, s.paint)

                s.paint.style = Paint.Style.FILL
                s.paint.typeface = monoTypeface
                s.paint.textSize = size * 0.026f
                s.paint.color = withAlpha(secondary, 0.95f)
                canvas.drawText("LOCK • HS 99%", cx + size * 0.14f, targetY - size * 0.18f, s.paint)
            }
            HudOverlay.BRACKETS -> {
                val m = size * 0.14f
                val len = size * 0.08f
                s.paint.reset()
                s.paint.isAntiAlias = true
                s.paint.style = Paint.Style.STROKE
                s.paint.strokeWidth = size * 0.01f
                s.paint.color = accent
                canvas.drawLine(m, m, m + len, m, s.paint)
                canvas.drawLine(m, m, m, m + len, s.paint)
                canvas.drawLine(size - m, m, size - m - len, m, s.paint)
                canvas.drawLine(size - m, m, size - m, m + len, s.paint)
                canvas.drawLine(m, size - m * 1.45f, m + len, size - m * 1.45f, s.paint)
                canvas.drawLine(m, size - m * 1.45f, m, size - m * 1.45f - len, s.paint)
                canvas.drawLine(size - m, size - m * 1.45f, size - m - len, size - m * 1.45f, s.paint)
                canvas.drawLine(size - m, size - m * 1.45f, size - m, size - m * 1.45f - len, s.paint)

                s.paint.style = Paint.Style.FILL
                s.paint.typeface = monoTypeface
                s.paint.textSize = size * 0.025f
                s.paint.color = withAlpha(Color.WHITE, 0.85f)
                canvas.drawText("REC ● 1024PX", m + size * 0.016f, m + size * 0.042f, s.paint)
            }
            HudOverlay.CRIT_299 -> {
                val numX = size * 0.72f
                val numY = size * 0.25f - sin(phase * 2f * PI.toFloat()) * size * 0.01f
                s.paint.reset()
                s.paint.isAntiAlias = true
                s.paint.typeface = displayTypeface
                s.paint.textAlign = Paint.Align.CENTER
                s.paint.textSize = size * 0.135f
                s.paint.style = Paint.Style.STROKE
                s.paint.strokeWidth = size * 0.018f
                s.paint.color = Color.BLACK
                canvas.drawText("299", numX, numY, s.paint)

                s.paint.style = Paint.Style.FILL
                s.paint.color = 0xFFFF1F3D.toInt()
                canvas.drawText("299", numX, numY, s.paint)

                s.paint.textSize = size * 0.032f
                s.paint.color = Color.WHITE
                canvas.drawText("HEADSHOT", numX, numY + size * 0.042f, s.paint)

                val hy = size * 0.39f
                val hs = size * 0.055f
                val hg = size * 0.018f
                s.paint.style = Paint.Style.STROKE
                s.paint.strokeWidth = size * 0.008f
                s.paint.color = 0xFFFF1744.toInt()
                canvas.drawLine(cx - hs, hy - hs, cx - hg, hy - hg, s.paint)
                canvas.drawLine(cx + hs, hy - hs, cx + hg, hy - hg, s.paint)
                canvas.drawLine(cx - hs, hy + hs, cx - hg, hy + hg, s.paint)
                canvas.drawLine(cx + hs, hy + hs, cx + hg, hy + hg, s.paint)
                s.paint.style = Paint.Style.FILL
            }
        }
    }

    private fun clipToFrameShape(
        canvas: Canvas,
        size: Float,
        cx: Float,
        cy: Float,
        frameStyle: FrameStyle,
        s: RenderScratch
    ) {
        s.path.reset()
        when (frameStyle) {
            FrameStyle.NEON_RING -> s.path.addCircle(cx, cy, size * 0.455f, Path.Direction.CW)
            FrameStyle.HEX_TECH -> addHexagonPath(s.path, cx, cy, size * 0.47f)
            FrameStyle.TACTICAL_SHIELD -> addShieldPath(s.path, size, cx)
            else -> return
        }
        canvas.clipPath(s.path)
    }

    private fun drawFrameOverlay(
        canvas: Canvas,
        size: Float,
        cx: Float,
        cy: Float,
        config: HeadshotConfig,
        glowStrength: Float,
        phase: Float,
        s: RenderScratch
    ) {
        val accent = config.palette.primaryArgb
        val secondary = config.palette.secondaryArgb
        s.paint.reset()
        s.paint.isAntiAlias = true
        s.paint.style = Paint.Style.STROKE

        when (config.frameStyle) {
            FrameStyle.NONE -> Unit
            FrameStyle.NEON_RING -> {
                val r = size * 0.455f
                s.paint.strokeWidth = size * 0.022f
                s.paint.color = withAlpha(accent, 0.35f * glowStrength.coerceAtMost(1f))
                canvas.drawCircle(cx, cy, r, s.paint)

                s.paint.strokeWidth = size * 0.011f
                s.paint.shader = LinearGradient(
                    0f, 0f, size, size,
                    intArrayOf(accent, secondary, accent),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, r, s.paint)
                s.paint.shader = null

                s.paint.strokeWidth = size * 0.005f
                s.paint.color = Color.WHITE
                s.rect.set(cx - size * 0.478f, cy - size * 0.478f, cx + size * 0.478f, cy + size * 0.478f)
                val rot = phase * 360f
                canvas.drawArc(s.rect, rot, 64f, false, s.paint)
                canvas.drawArc(s.rect, rot + 180f, 64f, false, s.paint)
            }
            FrameStyle.HEX_TECH -> {
                s.path.reset()
                addHexagonPath(s.path, cx, cy, size * 0.47f)
                s.paint.strokeWidth = size * 0.024f
                s.paint.color = withAlpha(accent, 0.32f * glowStrength.coerceAtMost(1f))
                canvas.drawPath(s.path, s.paint)

                s.paint.strokeWidth = size * 0.012f
                s.paint.shader = LinearGradient(
                    0f, 0f, size, size,
                    intArrayOf(secondary, accent, secondary),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawPath(s.path, s.paint)
                s.paint.shader = null
            }
            FrameStyle.TACTICAL_SHIELD -> {
                s.path.reset()
                addShieldPath(s.path, size, cx)
                s.paint.strokeWidth = size * 0.024f
                s.paint.color = withAlpha(accent, 0.36f * glowStrength.coerceAtMost(1f))
                canvas.drawPath(s.path, s.paint)

                s.paint.strokeWidth = size * 0.012f
                s.paint.shader = LinearGradient(
                    cx, 0f, cx, size,
                    intArrayOf(secondary, accent),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawPath(s.path, s.paint)
                s.paint.shader = null
            }
            FrameStyle.CREST_APEX -> {
                val inset = size * 0.042f
                s.paint.strokeWidth = size * 0.011f
                s.paint.color = withAlpha(accent, 0.92f)
                canvas.drawRect(inset, inset, size - inset, size - inset, s.paint)
                val inner = size * 0.062f
                s.paint.strokeWidth = size * 0.004f
                s.paint.color = withAlpha(secondary, 0.72f)
                canvas.drawRect(inner, inner, size - inner, size - inner, s.paint)
                s.paint.style = Paint.Style.FILL
                val gemR = size * 0.022f
                for (pt in listOf(
                    inset to inset,
                    (size - inset) to inset,
                    inset to (size - inset),
                    (size - inset) to (size - inset)
                )) {
                    s.path.reset()
                    s.path.moveTo(pt.first, pt.second - gemR)
                    s.path.lineTo(pt.first + gemR, pt.second)
                    s.path.lineTo(pt.first, pt.second + gemR)
                    s.path.lineTo(pt.first - gemR, pt.second)
                    s.path.close()
                    s.paint.color = secondary
                    canvas.drawPath(s.path, s.paint)
                }
            }
        }
        s.paint.style = Paint.Style.FILL
    }

    private fun drawTagBadge(
        canvas: Canvas,
        size: Float,
        cx: Float,
        config: HeadshotConfig,
        displayTypeface: Typeface,
        monoTypeface: Typeface,
        s: RenderScratch
    ) {
        if (config.tagStyle == TagStyle.NONE) return
        val tag = config.gamerTag.trim().uppercase().ifBlank { "PLAYER" }
        val sub = config.subtitle.trim().uppercase()
        val accent = config.palette.primaryArgb
        val secondary = config.palette.secondaryArgb
        val bannerTop = size * 0.78f
        val bannerBottom = size * 0.925f
        val bannerMidY = (bannerTop + bannerBottom) * 0.5f

        s.paint.reset()
        s.paint.isAntiAlias = true

        when (config.tagStyle) {
            TagStyle.ANGLED_BANNER -> {
                val halfW = size * 0.36f
                val slant = size * 0.036f
                s.path.reset()
                s.path.moveTo(cx - halfW + slant, bannerTop)
                s.path.lineTo(cx + halfW + slant, bannerTop)
                s.path.lineTo(cx + halfW - slant, bannerBottom)
                s.path.lineTo(cx - halfW - slant, bannerBottom)
                s.path.close()

                s.paint.color = withAlpha(0xFF0A0E15.toInt(), 0.92f)
                canvas.drawPath(s.path, s.paint)

                s.paint.style = Paint.Style.STROKE
                s.paint.strokeWidth = size * 0.008f
                s.paint.color = accent
                canvas.drawPath(s.path, s.paint)
                s.paint.style = Paint.Style.FILL

                s.path.reset()
                s.path.moveTo(cx - halfW + slant, bannerTop)
                s.path.lineTo(cx - halfW + slant + size * 0.025f, bannerTop)
                s.path.lineTo(cx - halfW - slant + size * 0.025f, bannerBottom)
                s.path.lineTo(cx - halfW - slant, bannerBottom)
                s.path.close()
                s.paint.color = accent
                canvas.drawPath(s.path, s.paint)
            }
            TagStyle.CYBER_PILL -> {
                s.rect.set(cx - size * 0.35f, bannerTop, cx + size * 0.35f, bannerBottom)
                s.paint.color = withAlpha(0xFF080C12.toInt(), 0.9f)
                canvas.drawRoundRect(s.rect, size * 0.07f, size * 0.07f, s.paint)
                s.paint.style = Paint.Style.STROKE
                s.paint.strokeWidth = size * 0.007f
                s.paint.color = secondary
                canvas.drawRoundRect(s.rect, size * 0.07f, size * 0.07f, s.paint)
                s.paint.style = Paint.Style.FILL
            }
            TagStyle.MINIMAL_SLASH -> {
                s.paint.shader = LinearGradient(
                    0f, bannerTop, 0f, size,
                    intArrayOf(Color.TRANSPARENT, withAlpha(0xFF06090F.toInt(), 0.88f)),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, bannerTop - size * 0.04f, size, size, s.paint)
                s.paint.shader = null
                s.paint.color = accent
                canvas.drawRect(cx - size * 0.14f, bannerTop + size * 0.008f, cx + size * 0.14f, bannerTop + size * 0.017f, s.paint)
            }
            TagStyle.NONE -> return
        }

        s.paint.typeface = displayTypeface
        s.paint.textAlign = Paint.Align.CENTER
        s.paint.textSize = size * 0.068f
        s.paint.color = Color.WHITE
        val tagY = if (sub.isNotEmpty()) bannerMidY - size * 0.002f else bannerMidY + size * 0.024f
        canvas.drawText(tag.take(14), cx, tagY, s.paint)

        if (sub.isNotEmpty()) {
            s.paint.typeface = monoTypeface
            s.paint.textSize = size * 0.026f
            s.paint.color = secondary
            canvas.drawText(sub.take(20), cx, bannerBottom - size * 0.028f, s.paint)
        }
    }

    private fun addHexagonPath(path: Path, cx: Float, cy: Float, radius: Float) {
        for (i in 0..5) {
            val angle = (PI / 3.0 * i) - (PI / 2.0)
            val x = cx + (radius * cos(angle)).toFloat()
            val y = cy + (radius * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    private fun addShieldPath(path: Path, size: Float, cx: Float) {
        path.moveTo(cx, size * 0.045f)
        path.lineTo(size * 0.90f, size * 0.17f)
        path.lineTo(size * 0.86f, size * 0.64f)
        path.quadTo(size * 0.78f, size * 0.87f, cx, size * 0.96f)
        path.quadTo(size * 0.22f, size * 0.87f, size * 0.14f, size * 0.64f)
        path.lineTo(size * 0.10f, size * 0.17f)
        path.close()
    }

    private fun withAlpha(color: Int, alpha: Float): Int {
        val a = (alpha.coerceIn(0f, 1f) * 255).toInt()
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun blendColors(c1: Int, c2: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val inv = 1f - t
        return Color.argb(
            (Color.alpha(c1) * inv + Color.alpha(c2) * t).toInt(),
            (Color.red(c1) * inv + Color.red(c2) * t).toInt(),
            (Color.green(c1) * inv + Color.green(c2) * t).toInt(),
            (Color.blue(c1) * inv + Color.blue(c2) * t).toInt()
        )
    }

    fun rotateBitmapIfNeeded(bitmap: Bitmap, degrees: Float): Bitmap {
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
