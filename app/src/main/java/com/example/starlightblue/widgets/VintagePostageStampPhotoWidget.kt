package com.example.starlightblue.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.starlightblue.theme.AppColors
import java.text.SimpleDateFormat
import java.util.*

class ScallopedStampShape(
    private val toothRadiusDp: Float = 4f,
    private val toothSpacingDp: Float = 12f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val r = toothRadiusDp * density.density
        val spacing = toothSpacingDp * density.density

        val path = Path().apply {
            // Start Top-Left
            moveTo(0f, 0f)

            // Top Edge (semicircular cutouts pointing inward)
            var x = spacing
            while (x < size.width) {
                lineTo(x - r, 0f)
                arcTo(
                    rect = Rect(x - r, -r, x + r, r),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = -180f,
                    forceMoveTo = false
                )
                x += spacing
            }
            lineTo(size.width, 0f)

            // Right Edge
            var y = spacing
            while (y < size.height) {
                lineTo(size.width, y - r)
                arcTo(
                    rect = Rect(size.width - r, y - r, size.width + r, y + r),
                    startAngleDegrees = 270f,
                    sweepAngleDegrees = -180f,
                    forceMoveTo = false
                )
                y += spacing
            }
            lineTo(size.width, size.height)

            // Bottom Edge
            x = size.width - spacing
            while (x > 0f) {
                lineTo(x + r, size.height)
                arcTo(
                    rect = Rect(x - r, size.height - r, x + r, size.height + r),
                    startAngleDegrees = 0f,
                    sweepAngleDegrees = -180f,
                    forceMoveTo = false
                )
                x -= spacing
            }
            lineTo(0f, size.height)

            // Left Edge
            y = size.height - spacing
            while (y > 0f) {
                lineTo(0f, y + r)
                arcTo(
                    rect = Rect(-r, y - r, r, y + r),
                    startAngleDegrees = 90f,
                    sweepAngleDegrees = -180f,
                    forceMoveTo = false
                )
                y -= spacing
            }
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun VintagePostageStampPhotoWidget(
    photoUri: String,
    caption: String?,
    timestamp: Long,
    modifier: Modifier = Modifier,
    rotation: Float = 0f,
    isSelected: Boolean = false,
    onClick: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val dateStr = remember(timestamp) {
        SimpleDateFormat("yyyy", Locale.getDefault()).format(Date(timestamp))
    }
    val stampShape = remember { ScallopedStampShape() }

    Box(modifier = modifier.rotate(rotation)) {
        Box(
            modifier = Modifier
                .shadow(elevation = if (isSelected) 10.dp else 4.dp, shape = stampShape)
                .clip(stampShape)
                .background(Color(0xFFFFF7E6)) // Aged Cream Stamp Paper
                .then(
                    if (isSelected) Modifier.border(2.5.dp, AppColors.ElectricBlue, stampShape) else Modifier
                )
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(8.dp)
                .width(175.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.2.dp, AppColors.DeepSapphire.copy(alpha = 0.6f))
                    .padding(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header Stamp Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = AppColors.DeepSapphire,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = "ST★RLIGHT",
                            style = TextStyle(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.DeepSapphire,
                                letterSpacing = 0.8.sp
                            )
                        )
                    }
                    Text(
                        text = dateStr,
                        style = TextStyle(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = AppColors.DeepSapphire
                        )
                    )
                }

                // Central Photo Frame
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(125.dp)
                        .border(1.dp, AppColors.DeepSapphire.copy(alpha = 0.5f))
                        .background(Color(0xFF1E293B))
                ) {
                    val imageModel = remember(photoUri) {
                        if (photoUri.startsWith("/")) {
                            java.io.File(photoUri)
                        } else {
                            photoUri
                        }
                    }
                    val painter = rememberAsyncImagePainter(model = imageModel)
                    Image(
                        painter = painter,
                        contentDescription = caption ?: "Vintage Stamp Photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    // Corner Cancellation Postmark Graphic (Circular Postmark + Wavy Lines)
                    Canvas(
                        modifier = Modifier
                            .size(40.dp)
                            .align(Alignment.BottomEnd)
                    ) {
                        val centerOffset = Offset(size.width * 0.7f, size.height * 0.7f)
                        drawCircle(
                            color = AppColors.DeepSapphire.copy(alpha = 0.65f),
                            radius = size.width / 2.5f,
                            center = centerOffset,
                            style = Stroke(width = 1.5f)
                        )
                        drawCircle(
                            color = AppColors.DeepSapphire.copy(alpha = 0.45f),
                            radius = size.width / 3.8f,
                            center = centerOffset,
                            style = Stroke(width = 1f)
                        )
                        // Wavy postmark cancellation line
                        val path = Path().apply {
                            moveTo(0f, size.height * 0.4f)
                            cubicTo(
                                size.width * 0.3f, size.height * 0.2f,
                                size.width * 0.6f, size.height * 0.6f,
                                size.width, size.height * 0.4f
                            )
                        }
                        drawPath(
                            path = path,
                            color = AppColors.DeepSapphire.copy(alpha = 0.5f),
                            style = Stroke(width = 1.2f)
                        )
                    }

                    if (onDelete != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                        ) {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier
                                    .size(22.dp)
                                    .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete Photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }

                if (!caption.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = AppColors.MidnightNavy
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }
            }
        }
    }
}
