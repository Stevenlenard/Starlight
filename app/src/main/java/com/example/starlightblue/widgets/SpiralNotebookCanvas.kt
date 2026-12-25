package com.example.starlightblue.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.starlightblue.theme.AppColors

@Composable
fun SpiralNotebookCanvas(
    modifier: Modifier = Modifier,
    paperStyle: String = "Classic Notebook", // "Classic Notebook", "Vintage Paper", "Lined Notebook", "Dotted Paper", "Sapphire Scrapbook", "Plain Cream Paper"
    content: @Composable BoxScope.() -> Unit
) {
    val paperColor = when (paperStyle) {
        "Dotted Paper" -> Color(0xFFFBF9F1)
        "Vintage Paper" -> Color(0xFFF6ECC9)
        "Sapphire Scrapbook" -> Color(0xFF0B192C)
        "Lined Notebook" -> Color(0xFFFAF7EE)
        "Plain Cream Paper" -> Color(0xFFFFFBF0)
        else -> Color(0xFFFFFDF5) // Classic Notebook / Warm Ivory Paper
    }

    val isDarkBackground = paperStyle == "Sapphire Scrapbook"

    // Outer framing card representing the physical spiral notebook
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(16.dp, shape = RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = paperColor),
        border = androidx.compose.foundation.BorderStroke(
            2.dp,
            if (isDarkBackground) AppColors.StarGold else Color(0xFFC5B391)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 850.dp)
        ) {
            // Left Spiral Binding Column with Punch Holes & 3D Metallic Double Wire Coils
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .fillMaxHeight()
                    .background(
                        if (isDarkBackground) Color(0xFF071120) else Color(0xFFEFE2C8)
                    )
                    .border(
                        1.dp,
                        if (isDarkBackground) AppColors.StarGold.copy(alpha = 0.5f) else Color(0xFFCEBD9C)
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val ringSpacing = 34f
                    val ringCount = (size.height / ringSpacing).toInt()
                    val holeCenterX = 23f

                    for (i in 0 until ringCount) {
                        val holeCenterY = i * ringSpacing + 24f

                        // 1. Oval Punch Hole (Dark Shadow Rim + Deep Hole Interior)
                        drawCircle(
                            color = Color(0xFF0F172A).copy(alpha = 0.8f),
                            radius = 8f,
                            center = Offset(holeCenterX, holeCenterY)
                        )
                        drawCircle(
                            color = if (isDarkBackground) Color(0xFF020617) else Color(0xFF1E1005),
                            radius = 6.2f,
                            center = Offset(holeCenterX, holeCenterY)
                        )

                        // 2. Metallic 3D Double Wire Coil Wrapping Over the Paper Margin
                        val path = Path().apply {
                            moveTo(holeCenterX - 16f, holeCenterY - 4f)
                            cubicTo(
                                holeCenterX - 28f, holeCenterY - 14f,
                                holeCenterX - 28f, holeCenterY + 14f,
                                holeCenterX + 14f, holeCenterY + 5f
                            )
                        }

                        // Base Wire Drop Shadow
                        drawPath(
                            path = path,
                            color = Color.Black.copy(alpha = 0.6f),
                            style = Stroke(width = 5.5f)
                        )

                        // Outer Wire (Metallic Dark Slate / Gold Wire Body)
                        val wireColor = if (isDarkBackground) AppColors.StarGold else Color(0xFF1E293B)
                        drawPath(
                            path = path,
                            color = wireColor,
                            style = Stroke(width = 4.2f)
                        )

                        // Inner Wire Metallic Reflection Highlight Shine
                        val highlightColor = if (isDarkBackground) Color(0xFFFFF5C0) else Color(0xFFF8FAFC)
                        drawPath(
                            path = path,
                            color = highlightColor.copy(alpha = 0.95f),
                            style = Stroke(width = 2f)
                        )
                    }
                }
            }

            // Main Notebook Page Surface
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 14.dp, vertical = 18.dp)
            ) {
                // Draw Paper Ruling Lines, Vertical Red Margin, or Dot Grid
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val lineSpacing = 36f
                    val lineCount = (size.height / lineSpacing).toInt()

                    when (paperStyle) {
                        "Dotted Paper" -> {
                            for (i in 1 until lineCount) {
                                for (j in 1 until (size.width / lineSpacing).toInt()) {
                                    drawCircle(
                                        color = Color(0xFF475569).copy(alpha = 0.5f),
                                        radius = 2f,
                                        center = Offset(j * lineSpacing, i * lineSpacing)
                                    )
                                }
                            }
                        }
                        "Sapphire Scrapbook" -> {
                            // Gold horizontal ruling lines
                            for (i in 1 until lineCount) {
                                val y = i * lineSpacing
                                drawLine(
                                    color = AppColors.StarGold.copy(alpha = 0.4f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.5f
                                )
                            }
                        }
                        "Vintage Paper" -> {
                            // Sepia horizontal ruling lines + sepia left margin
                            for (i in 1 until lineCount) {
                                val y = i * lineSpacing
                                drawLine(
                                    color = Color(0xFFB45309).copy(alpha = 0.4f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.5f
                                )
                            }
                            drawLine(
                                color = Color(0xFFB45309).copy(alpha = 0.6f),
                                start = Offset(20f, 0f),
                                end = Offset(20f, size.height),
                                strokeWidth = 2.5f
                            )
                        }
                        "Lined Notebook" -> {
                            // Soft blue horizontal ruling lines
                            for (i in 1 until lineCount) {
                                val y = i * lineSpacing
                                drawLine(
                                    color = Color(0xFF0284C7).copy(alpha = 0.45f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.5f
                                )
                            }
                        }
                        "Plain Cream Paper" -> {
                            // Soft margin line only
                            drawLine(
                                color = Color(0xFF64748B).copy(alpha = 0.45f),
                                start = Offset(20f, 0f),
                                end = Offset(20f, size.height),
                                strokeWidth = 2f
                            )
                        }
                        else -> { // "Classic Notebook"
                            // Red Left Margin Line + Blue-Gray Horizontal Ruling Lines
                            for (i in 1 until lineCount) {
                                val y = i * lineSpacing
                                drawLine(
                                    color = Color(0xFF475569).copy(alpha = 0.45f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.5f
                                )
                            }
                            // Classic Red Vertical Margin Line
                            drawLine(
                                color = Color(0xFFEF4444).copy(alpha = 0.75f),
                                start = Offset(20f, 0f),
                                end = Offset(20f, size.height),
                                strokeWidth = 2.5f
                            )
                        }
                    }
                }

                // Child composables (completely transparent backgrounds so lines remain 100% visible)
                content()
            }
        }
    }
}
