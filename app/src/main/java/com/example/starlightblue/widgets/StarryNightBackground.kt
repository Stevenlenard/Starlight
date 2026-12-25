package com.example.starlightblue.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
fun StarryNightBackground(
    modifier: Modifier = Modifier,
    showUpperWave: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // 1. Golden Yellow Swirling Sky Gradient Base
            val bgBrush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFE36E), // Warm Yellow
                    Color(0xFFFFD65A), // Star Gold
                    Color(0xFFFFF0A6)  // Moonlight Yellow
                )
            )
            drawRect(brush = bgBrush)

            // 2. Swirling Van Gogh Brushstrokes
            val strokePaint1 = Brush.linearGradient(
                colors = listOf(Color(0xFFFFFAED).copy(alpha = 0.45f), Color(0xFFEABF45).copy(alpha = 0.3f)),
                start = Offset(0f, 0f),
                end = Offset(width, height)
            )
            val path1 = Path().apply {
                moveTo(0f, height * 0.2f)
                cubicTo(width * 0.3f, height * 0.05f, width * 0.7f, height * 0.38f, width, height * 0.12f)
                lineTo(width, 0f)
                lineTo(0f, 0f)
                close()
            }
            drawPath(path1, brush = strokePaint1)

            // 3. Upper Wavy Blue Header
            if (showUpperWave) {
                val wavePath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(0f, height * 0.09f)
                    cubicTo(width * 0.3f, height * 0.13f, width * 0.7f, height * 0.04f, width, height * 0.10f)
                    lineTo(width, 0f)
                    close()
                }
                val waveBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF193F80), Color(0xFF102B5C))
                )
                drawPath(wavePath, brush = waveBrush)

                // Thin golden accent along upper wave edge
                val accentPath = Path().apply {
                    moveTo(0f, height * 0.09f)
                    cubicTo(width * 0.3f, height * 0.13f, width * 0.7f, height * 0.04f, width, height * 0.10f)
                }
                drawPath(accentPath, color = Color(0xFFFFD65A), style = Stroke(width = 3f))
            }

            // 4. Glowing Background Stars & Celestial Swirls (Positioned safely away from text areas)
            val starColors = listOf(Color(0xFFFFFFFF), Color(0xFFFFD65A), Color(0xFFFFF8DF))
            val starCenters = listOf(
                Offset(width * 0.65f, height * 0.06f),
                Offset(width * 0.92f, height * 0.22f),
                Offset(width * 0.08f, height * 0.38f), // Moved safely away from Explorer text
                Offset(width * 0.88f, height * 0.58f),
                Offset(width * 0.10f, height * 0.78f)
            )

            starCenters.forEachIndexed { index, center ->
                val radius = if (index % 2 == 0) 28f else 18f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(starColors[index % starColors.size].copy(alpha = 0.7f), Color.Transparent),
                        center = center,
                        radius = radius * 2.2f
                    ),
                    radius = radius * 2.2f,
                    center = center
                )
                drawCircle(
                    color = starColors[index % starColors.size],
                    radius = radius * 0.45f,
                    center = center
                )
            }
        }
        content()
    }
}
