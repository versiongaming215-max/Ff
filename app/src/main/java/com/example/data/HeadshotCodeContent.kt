package com.example.data

data class GuideSection(
    val number: String,
    val title: String,
    val body: String,
    val bullets: List<String> = emptyList()
)

object HeadshotCodeContent {
    val sections: List<GuideSection> = listOf(
        GuideSection(
            number = "01",
            title = "What \"FF Headshot\" Means",
            body = "In mobile gaming and Android design, \"FF headshot\" most commonly refers to a Free Fire–style 1:1 esports profile avatar: a high-contrast close-up portrait framed with glowing rim light, tactical crosshairs or crit indicators (like 299), rank borders, and a bold clan tag."
        ),
        GuideSection(
            number = "02",
            title = "Specs & Design Requirements",
            body = "Standardized output works seamlessly across in-game avatars, Discord, YouTube, and squad banners.",
            bullets = listOf(
                "Canvas: 1024 × 1024 px (1:1 square, ARGB_8888)",
                "Safe Zone: Inner 85% circle so circular profile crops keep eyes and tag visible",
                "Format: Lossless PNG exported to Pictures/FFHeadshot via MediaStore",
                "Animation: Smooth 60fps phase loop for breathing rim glow, drifting embers, and rotating lock-on arcs"
            )
        ),
        GuideSection(
            number = "03",
            title = "Step-by-Step Rendering Pipeline",
            body = "Every frame uses a deterministic 9-pass Canvas compositor so live Compose previews match the exported 1024×1024 PNG pixel-for-pixel.",
            bullets = listOf(
                "Pass 1: Radial energy backdrop + diagonal tactical grid",
                "Pass 2: Seeded speed lines radiating from behind the head",
                "Pass 3: Clipped portrait (procedural vector operator, art preset, or user photo)",
                "Pass 4: Optional CRT scanlines, glitch strips & palette grade wash",
                "Pass 5: Radial vignette for center-subject separation",
                "Pass 6: Rising ember sparks driven by continuous phase",
                "Pass 7: Headshot HUD (crosshair, lock-on arcs, brackets, or 299 crit)",
                "Pass 8: Frame crest (neon ring, hexagon, shield, or apex border)",
                "Pass 9: Gamer tag banner with bold display typography"
            )
        )
    )

    val kotlinSnippet: String = """
import android.graphics.*
import kotlin.math.*

data class FfHeadshotConfig(
    val accentColor: Int = 0xFFFF5722.toInt(),
    val secondaryColor: Int = 0xFFFFB300.toInt(),
    val bgDark: Int = 0xFF0A0809.toInt(),
    val bgMid: Int = 0xFF2B110A.toInt(),
    val gamerTag: String = "[FF] VIPER",
    val subtitle: String = "HEADSHOT ONLY",
    val showCrosshair: Boolean = true,
    val showCrit299: Boolean = false
)

object FfHeadshotGenerator {
    fun generate(
        sizePx: Int = 1024,
        config: FfHeadshotConfig = FfHeadshotConfig(),
        photo: Bitmap? = null,
        phase: Float = 0.25f
    ): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val s = sizePx.toFloat()
        val cx = s * 0.5f
        val cy = s * 0.5f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Radial gradient background
        paint.shader = RadialGradient(
            cx, cy * 0.88f, s * 0.72f,
            intArrayOf(config.accentColor, config.bgMid, config.bgDark),
            floatArrayOf(0f, 0.35f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, s, s, paint)
        paint.shader = null

        // 2. Center-cropped photo or procedural helmet silhouette
        if (photo != null) {
            val m = min(photo.width, photo.height)
            val src = Rect((photo.width - m) / 2, (photo.height - m) / 2,
                           (photo.width + m) / 2, (photo.height + m) / 2)
            canvas.drawBitmap(photo, src, RectF(0f, 0f, s, s), paint)
        } else {
            paint.color = 0xFF141A24.toInt()
            canvas.drawCircle(cx, s * 0.42f, s * 0.20f, paint)
            paint.color = config.accentColor
            canvas.drawRect(cx - s * 0.11f, s * 0.39f, cx + s * 0.11f, s * 0.42f, paint)
        }

        // 3. Tactical headshot crosshair overlay
        if (config.showCrosshair) {
            val eyeY = s * 0.395f
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = s * 0.007f
            paint.color = config.accentColor
            canvas.drawCircle(cx, eyeY, s * 0.16f, paint)
            paint.style = Paint.Style.FILL
            canvas.drawCircle(cx, eyeY, s * 0.012f, paint)
        }

        // 4. Optional red crit "299" badge
        if (config.showCrit299) {
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = s * 0.13f
            paint.typeface = Typeface.DEFAULT_BOLD
            paint.color = 0xFFFF1744.toInt()
            canvas.drawText("299", s * 0.72f, s * 0.24f, paint)
        }

        // 5. Neon circular frame
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = s * 0.014f
        paint.color = config.secondaryColor
        canvas.drawCircle(cx, cy, s * 0.46f, paint)

        // 6. Gamer tag badge
        paint.style = Paint.Style.FILL
        paint.color = 0xE60A0E15.toInt()
        canvas.drawRoundRect(
            RectF(cx - s * 0.34f, s * 0.79f, cx + s * 0.34f, s * 0.92f),
            s * 0.04f, s * 0.04f, paint
        )
        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = s * 0.064f
        paint.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(config.gamerTag.uppercase(), cx, s * 0.86f, paint)
        paint.color = config.secondaryColor
        paint.textSize = s * 0.025f
        canvas.drawText(config.subtitle.uppercase(), cx, s * 0.90f, paint)
        return out
    }
}
    """.trimIndent()

    val usageExample: String = """
// Generate a 1024x1024 FF headshot Bitmap off the main thread
val bitmap: Bitmap = withContext(Dispatchers.Default) {
    FfHeadshotGenerator.generate(
        sizePx = 1024,
        config = FfHeadshotConfig(
            gamerTag = "VIPER_FF",
            subtitle = "HEROIC • S42",
            showCrosshair = true,
            showCrit299 = true
        ),
        photo = userSelectedBitmap // or null for procedural mode
    )
}

// Display in Jetpack Compose
Image(
    bitmap = bitmap.asImageBitmap(),
    contentDescription = "Generated FF headshot"
)
    """.trimIndent()
}
