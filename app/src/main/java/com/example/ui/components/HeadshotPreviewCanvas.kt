package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.example.model.HeadshotConfig
import com.example.render.FfHeadshotRenderer

@Composable
fun HeadshotPreviewCanvas(
    config: HeadshotConfig,
    sourceBitmap: Bitmap?,
    displayTypeface: Typeface,
    monoTypeface: Typeface,
    modifier: Modifier = Modifier,
    showBadge: Boolean = true
) {
    val phase = if (config.animatePreview) {
        val transition = rememberInfiniteTransition(label = "headshot_pulse")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
        animated
    } else {
        0.25f
    }

    val shape = RoundedCornerShape(18.dp)
    val accentColor = Color(config.palette.primaryArgb)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(Color(config.palette.bgDarkArgb))
            .border(1.5.dp, accentColor.copy(alpha = 0.45f), shape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawIntoCanvas { composeCanvas ->
                FfHeadshotRenderer.render(
                    canvas = composeCanvas.nativeCanvas,
                    size = size.minDimension,
                    config = config,
                    sourceBitmap = sourceBitmap,
                    phase = phase,
                    displayTypeface = displayTypeface,
                    monoTypeface = monoTypeface
                )
            }
        }

        if (showBadge) {
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .border(
                        width = 1.dp,
                        color = accentColor.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(6.dp)
                    )
            ) {
                Text(
                    text = if (config.animatePreview) "LIVE • 1024PX" else "1024×1024 PNG",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
