package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.HotMagenta
import com.example.ui.theme.NeonPink
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.SoftRosePink
import kotlin.math.sin

private fun DrawScope.buildHeartPath(cx: Float, cy: Float, width: Float, height: Float): Path {
    val path = Path()
    val topY = cy - height * 0.25f
    val bottomY = cy + height * 0.48f
    path.moveTo(cx, bottomY)
    path.cubicTo(
        cx - width * 0.56f, cy + height * 0.14f,
        cx - width * 0.52f, topY - height * 0.22f,
        cx, cy - height * 0.08f
    )
    path.cubicTo(
        cx + width * 0.52f, topY - height * 0.22f,
        cx + width * 0.56f, cy + height * 0.14f,
        cx, bottomY
    )
    path.close()
    return path
}

@Composable
fun NeonHeartEmblem(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "emblem_glow")
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emblem_pulse"
    )

    Canvas(
        modifier = modifier
            .size(56.dp)
            .scale(pulse)
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val heartPath = buildHeartPath(cx, cy, size.width * 0.86f, size.height * 0.84f)

        // Outer neon pink radial aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonPink.copy(alpha = 0.45f), Color.Transparent),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.58f
            ),
            radius = size.minDimension * 0.58f,
            center = Offset(cx, cy)
        )

        // Filled heart dark-pink backdrop
        drawPath(
            path = heartPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF56104E), Color(0xFF2B0730))
            )
        )

        // Romantic dual-profile silhouette inside emblem
        drawCircle(
            color = Color(0xFF14041D),
            radius = size.minDimension * 0.11f,
            center = Offset(cx - size.width * 0.12f, cy - size.height * 0.07f)
        )
        drawCircle(
            color = Color(0xFF14041D),
            radius = size.minDimension * 0.095f,
            center = Offset(cx + size.width * 0.12f, cy - size.height * 0.04f)
        )
        drawOval(
            color = Color(0xFF14041D),
            topLeft = Offset(cx - size.width * 0.24f, cy + size.height * 0.03f),
            size = Size(size.width * 0.24f, size.height * 0.28f)
        )
        drawOval(
            color = Color(0xFF14041D),
            topLeft = Offset(cx + size.width * 0.01f, cy + size.height * 0.05f),
            size = Size(size.width * 0.22f, size.height * 0.26f)
        )

        // Soft outer stroke + bright inner neon border
        drawPath(
            path = heartPath,
            color = NeonPink.copy(alpha = 0.4f),
            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = heartPath,
            brush = Brush.linearGradient(listOf(SoftRosePink, NeonPink, SoftLavender)),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun NeonListeningHeartBubble(
    text: String,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "listening_bubble")
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = if (isActive) 1.06f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bubble_scale"
    )

    Box(
        modifier = modifier
            .size(width = 96.dp, height = 88.dp)
            .scale(pulse),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val path = buildHeartPath(cx, cy, size.width * 0.92f, size.height * 0.90f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NeonPink.copy(alpha = if (isActive) 0.45f else 0.25f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = size.maxDimension * 0.62f
                ),
                radius = size.maxDimension * 0.62f,
                center = Offset(cx, cy)
            )
            drawPath(
                path = path,
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xD965115C), Color(0xCC290833)),
                    center = Offset(cx, cy),
                    radius = size.maxDimension * 0.55f
                )
            )
            drawPath(
                path = path,
                color = NeonPink.copy(alpha = 0.45f),
                style = Stroke(width = 5.dp.toPx())
            )
            drawPath(
                path = path,
                brush = Brush.linearGradient(listOf(SoftRosePink, NeonPink)),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 8.dp, start = 8.dp, end = 8.dp)
        ) {
            Text(
                text = text,
                color = Color.White,
                fontFamily = PlayfairDisplayFontFamily,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Icon(
                imageVector = Icons.Filled.FavoriteBorder,
                contentDescription = null,
                tint = SoftRosePink,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
fun FloatingNeonHeartsAndParticles(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "ambient_particles")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        fun drawGlowingOutlineHeart(xRatio: Float, yRatio: Float, sizeDp: Float, alpha: Float, dyOffset: Float) {
            val cx = w * xRatio
            val cy = h * yRatio + dyOffset
            val pxSize = sizeDp.dp.toPx()
            val path = buildHeartPath(cx, cy, pxSize, pxSize * 0.94f)
            drawPath(
                path = path,
                color = NeonPink.copy(alpha = alpha * 0.35f),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = path,
                color = SoftRosePink.copy(alpha = alpha),
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        val floatA = sin(drift) * 6.dp.toPx()
        val floatB = sin(drift + 1.7f) * 5.dp.toPx()
        val floatC = sin(drift + 3.1f) * 7.dp.toPx()

        // Left side floral margin neon hearts (matching reference)
        drawGlowingOutlineHeart(0.11f, 0.30f, 36f, 0.85f, floatA)
        drawGlowingOutlineHeart(0.055f, 0.365f, 20f, 0.72f, floatB)
        drawGlowingOutlineHeart(0.12f, 0.415f, 20f, 0.78f, floatC)

        // Right side floral margin neon heart
        drawGlowingOutlineHeart(0.90f, 0.485f, 30f, 0.85f, floatB)

        // Gentle soft bokeh particles around outer edges only (never over face)
        val particleSpecs = listOf(
            Triple(0.08f, 0.24f, 4.dp.toPx()),
            Triple(0.16f, 0.47f, 3.dp.toPx()),
            Triple(0.88f, 0.34f, 3.5.dp.toPx()),
            Triple(0.92f, 0.56f, 4.5.dp.toPx()),
            Triple(0.07f, 0.57f, 3.5.dp.toPx())
        )
        particleSpecs.forEachIndexed { idx, (xr, yr, r) ->
            val py = h * yr + sin(drift + idx * 1.1f) * 8.dp.toPx()
            val px = w * xr
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SoftRosePink.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(px, py),
                    radius = r * 3f
                ),
                radius = r * 3f,
                center = Offset(px, py)
            )
        }
    }
}

@Composable
fun NeonAudioWaveform(
    bars: List<Float>,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        val count = bars.size.coerceAtLeast(1)
        val horizontalPadding = 28.dp.toPx()
        val usableWidth = (size.width - horizontalPadding * 2f).coerceAtLeast(10f)
        val step = usableWidth / count
        val barWidth = (step * 0.42f).coerceIn(2.5.dp.toPx(), 5.dp.toPx())
        val centerY = size.height / 2f

        // Subtle left & right star sparkles matching reference waveform
        val leftSparkCenter = Offset(horizontalPadding - 10.dp.toPx(), centerY)
        val rightSparkCenter = Offset(size.width - horizontalPadding + 10.dp.toPx(), centerY)
        listOf(
            leftSparkCenter to SoftRosePink,
            rightSparkCenter to CyanSpark
        ).forEach { (center, color) ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.85f), Color.Transparent),
                    center = center,
                    radius = 12.dp.toPx()
                ),
                radius = 12.dp.toPx(),
                center = center
            )
            drawLine(
                color = Color.White.copy(alpha = 0.9f),
                start = Offset(center.x - 6.dp.toPx(), center.y),
                end = Offset(center.x + 6.dp.toPx(), center.y),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = 0.9f),
                start = Offset(center.x, center.y - 6.dp.toPx()),
                end = Offset(center.x, center.y + 6.dp.toPx()),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        bars.forEachIndexed { index, rawLevel ->
            val fraction = index.toFloat() / (count - 1).coerceAtLeast(1)
            val barColor = when {
                fraction < 0.45f -> SoftRosePink
                fraction < 0.72f -> HotMagenta
                else -> CyanSpark
            }
            val barHeight = (rawLevel.coerceIn(0.08f, 1f) * size.height * 0.88f)
                .coerceAtLeast(4.dp.toPx())
            val x = horizontalPadding + index * step + (step - barWidth) / 2f
            val top = centerY - barHeight / 2f

            // Glow halo
            drawRoundRect(
                color = barColor.copy(alpha = 0.30f),
                topLeft = Offset(x - 1.5.dp.toPx(), top - 1.5.dp.toPx()),
                size = Size(barWidth + 3.dp.toPx(), barHeight + 3.dp.toPx()),
                cornerRadius = CornerRadius(barWidth, barWidth)
            )
            // Core bar
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth, barWidth)
            )
        }
    }
}

@Composable
fun SwashHeaderBrand(
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "MyLove ",
                color = Color.White,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = "AI",
                color = NeonPink,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.width(4.dp))
            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(NeonPink, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .size(6.dp)
                        .background(SoftRosePink, CircleShape)
                )
            }
        }
        // Delicate pink swash line under MyLove AI
        Box(
            modifier = Modifier
                .width(142.dp)
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, NeonPink, SoftRosePink, Color.Transparent)
                    ),
                    CircleShape
                )
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Your AI Girlfriend",
                color = Color.White,
                fontFamily = PlayfairDisplayFontFamily,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.width(5.dp))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(Color(0xFFFF385C), CircleShape)
                    .border(0.5.dp, SoftRosePink, CircleShape)
            )
        }
    }
}
