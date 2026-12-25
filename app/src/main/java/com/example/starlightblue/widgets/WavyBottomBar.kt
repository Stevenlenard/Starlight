package com.example.starlightblue.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun WavyBottomBar(
    tabs: List<Triple<String, ImageVector, Boolean>>, // Title, Icon, Selected
    onTabSelected: (Int) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Pronounced organic Van Gogh wave along the top edge
            val wavePath = Path().apply {
                moveTo(0f, 35f)
                cubicTo(width * 0.2f, 0f, width * 0.4f, 55f, width * 0.6f, 18f)
                cubicTo(width * 0.8f, -15f, width * 0.92f, 45f, width, 25f)
                lineTo(width, height)
                lineTo(0f, height)
                close()
            }

            val bgBrush = Brush.verticalGradient(
                colors = listOf(Color(0xFF102B5C), Color(0xFF07152F))
            )
            drawPath(wavePath, brush = bgBrush)

            // Golden accent line along top wave edge
            val linePath = Path().apply {
                moveTo(0f, 35f)
                cubicTo(width * 0.2f, 0f, width * 0.4f, 55f, width * 0.6f, 18f)
                cubicTo(width * 0.8f, -15f, width * 0.92f, 45f, width, 25f)
            }
            drawPath(linePath, color = Color(0xFFFFD65A), style = Stroke(width = 4f))
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 24.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, (title, icon, selected) ->
                val color = if (selected) Color(0xFFFFD65A) else Color(0xFFFFF8DF)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onTabSelected(index) }
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = color,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelSmall.copy(color = color, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                    )
                }
            }
        }
    }
}
