package com.universalworkspace.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Proper geometric Prism Workspace brand emblem matching the adaptive Android launcher icon.
 */
@Composable
fun PrismLogoMark(
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val radius = size * 0.28f
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF131B35), Color(0xFF0B1020))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(Color(0x667C9BFF), Color(0x334CD4B0), Color(0x558B5CF6))
                ),
                shape = RoundedCornerShape(radius)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize(0.68f)) {
            val w = this.size.width
            val h = this.size.height
            val gap = w * 0.085f
            val r = CornerRadius(w * 0.14f, w * 0.14f)

            val leftW = (w - gap) * 0.56f
            val rightX = leftW + gap
            val rightW = w - rightX
            val rightH = (h - gap) * 0.5f

            // Primary left pane
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(Color(0xFF7C9BFF), Color(0xFF4F6DF5)),
                    start = Offset.Zero,
                    end = Offset(leftW, h)
                ),
                topLeft = Offset.Zero,
                size = Size(leftW, h),
                cornerRadius = r
            )
            // Subtle header dots inside left pane
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = w * 0.04f,
                center = Offset(leftW * 0.28f, h * 0.16f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = w * 0.04f,
                center = Offset(leftW * 0.52f, h * 0.16f)
            )
            // Content hint bars
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(leftW * 0.18f, h * 0.34f),
                size = Size(leftW * 0.64f, h * 0.07f),
                cornerRadius = CornerRadius(h * 0.035f, h * 0.035f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.18f),
                topLeft = Offset(leftW * 0.18f, h * 0.48f),
                size = Size(leftW * 0.44f, h * 0.07f),
                cornerRadius = CornerRadius(h * 0.035f, h * 0.035f)
            )

            // Top-right pane (mint-teal)
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(Color(0xFF5EEAD4), Color(0xFF0D9488)),
                    start = Offset(rightX, 0f),
                    end = Offset(w, rightH)
                ),
                topLeft = Offset(rightX, 0f),
                size = Size(rightW, rightH),
                cornerRadius = r
            )
            // Tiny 4-point spark
            val scx = rightX + rightW * 0.5f
            val scy = rightH * 0.5f
            val sr = rightW * 0.26f
            val si = sr * 0.28f
            val spark = Path().apply {
                moveTo(scx, scy - sr)
                lineTo(scx + si, scy - si)
                lineTo(scx + sr, scy)
                lineTo(scx + si, scy + si)
                lineTo(scx, scy + sr)
                lineTo(scx - si, scy + si)
                lineTo(scx - sr, scy)
                lineTo(scx - si, scy - si)
                close()
            }
            drawPath(spark, color = Color.White.copy(alpha = 0.9f))

            // Bottom-right pane (violet)
            val brY = rightH + gap
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFC4B5FD), Color(0xFF7C3AED)),
                    start = Offset(rightX, brY),
                    end = Offset(w, h)
                ),
                topLeft = Offset(rightX, brY),
                size = Size(rightW, rightH),
                cornerRadius = r
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = rightW * 0.13f,
                center = Offset(rightX + rightW * 0.34f, brY + rightH * 0.5f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = rightW * 0.13f,
                center = Offset(rightX + rightW * 0.66f, brY + rightH * 0.5f)
            )
        }
    }
}

/**
 * Renders a recognizable geometric brand mark for built-in AI platforms,
 * falling back to a clean stylized monogram for productivity & custom web apps.
 */
@Composable
fun PlatformLogo(
    platformId: String,
    monogram: String,
    accentColorHex: Long,
    size: Dp = 40.dp,
    cornerRadius: Dp = 12.dp
) {
    val accent = Color(accentColorHex)
    val id = platformId.lowercase()

    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0.09f))
                )
            )
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        when (id) {
            "claude" -> Canvas(modifier = Modifier.fillMaxSize(0.58f)) {
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                val rOuter = this.size.minDimension / 2f
                val stroke = rOuter * 0.24f
                val rays = 8
                for (i in 0 until rays) {
                    val angle = (i * (360f / rays)) * (PI / 180.0)
                    val len = if (i % 2 == 0) rOuter else rOuter * 0.78f
                    drawLine(
                        color = accent,
                        start = Offset(c.x + (cos(angle) * rOuter * 0.16f).toFloat(), c.y + (sin(angle) * rOuter * 0.16f).toFloat()),
                        end = Offset(c.x + (cos(angle) * len).toFloat(), c.y + (sin(angle) * len).toFloat()),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
            "chatgpt" -> Canvas(modifier = Modifier.fillMaxSize(0.58f)) {
                val stroke = Stroke(width = this.size.minDimension * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val r = this.size.minDimension * 0.26f
                for (i in 0 until 6) {
                    rotate(degrees = i * 60f, pivot = Offset(cx, cy)) {
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(cx - r * 0.65f, cy - r * 1.5f),
                            size = Size(r * 1.3f, r * 1.9f),
                            cornerRadius = CornerRadius(r * 0.65f, r * 0.65f),
                            style = stroke
                        )
                    }
                }
            }
            "gemini" -> Canvas(modifier = Modifier.fillMaxSize(0.58f)) {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val r = this.size.minDimension * 0.5f
                val star = Path().apply {
                    moveTo(cx, cy - r)
                    quadraticTo(cx, cy, cx + r, cy)
                    quadraticTo(cx, cy, cx, cy + r)
                    quadraticTo(cx, cy, cx - r, cy)
                    quadraticTo(cx, cy, cx, cy - r)
                    close()
                }
                drawPath(
                    path = star,
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF60A5FA), Color(0xFF818CF8), Color(0xFF34D399))
                    )
                )
            }
            "perplexity" -> Canvas(modifier = Modifier.fillMaxSize(0.56f)) {
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                // Central vertical axis
                drawLine(accent, Offset(w / 2f, h * 0.08f), Offset(w / 2f, h * 0.92f), stroke.width, StrokeCap.Round)
                // Diamond prism
                val p = Path().apply {
                    moveTo(w / 2f, h * 0.16f)
                    lineTo(w * 0.86f, h * 0.5f)
                    lineTo(w / 2f, h * 0.84f)
                    lineTo(w * 0.14f, h * 0.5f)
                    close()
                }
                drawPath(p, color = accent, style = stroke)
                drawLine(accent, Offset(w * 0.18f, h * 0.22f), Offset(w * 0.82f, h * 0.78f), stroke.width * 0.8f, StrokeCap.Round)
                drawLine(accent, Offset(w * 0.82f, h * 0.22f), Offset(w * 0.18f, h * 0.78f), stroke.width * 0.8f, StrokeCap.Round)
            }
            "grok" -> Canvas(modifier = Modifier.fillMaxSize(0.54f)) {
                val w = this.size.width
                val h = this.size.height
                val stroke = w * 0.15f
                drawCircle(
                    color = accent,
                    radius = w * 0.36f,
                    center = Offset(w / 2f, h / 2f),
                    style = Stroke(width = stroke)
                )
                drawLine(
                    color = accent,
                    start = Offset(w * 0.12f, h * 0.88f),
                    end = Offset(w * 0.88f, h * 0.12f),
                    strokeWidth = stroke * 1.1f,
                    cap = StrokeCap.Round
                )
            }
            "deepseek" -> Canvas(modifier = Modifier.fillMaxSize(0.58f)) {
                val w = this.size.width
                val h = this.size.height
                val wave = Path().apply {
                    moveTo(w * 0.12f, h * 0.58f)
                    cubicTo(w * 0.22f, h * 0.16f, w * 0.74f, h * 0.16f, w * 0.86f, h * 0.54f)
                    cubicTo(w * 0.76f, h * 0.84f, w * 0.26f, h * 0.88f, w * 0.12f, h * 0.58f)
                    close()
                }
                drawPath(wave, color = accent)
                drawCircle(Color.White, radius = w * 0.08f, center = Offset(w * 0.64f, h * 0.45f))
            }
            "copilot" -> Canvas(modifier = Modifier.fillMaxSize(0.58f)) {
                val w = this.size.width
                val h = this.size.height
                val stroke = w * 0.18f
                drawArc(
                    brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF6366F1))),
                    startAngle = 150f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(w * 0.12f, h * 0.12f),
                    size = Size(w * 0.76f, h * 0.76f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF38BDF8))),
                    startAngle = -30f,
                    sweepAngle = 200f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.26f),
                    size = Size(w * 0.64f, h * 0.58f),
                    style = Stroke(width = stroke * 0.85f, cap = StrokeCap.Round)
                )
            }
            "mistral" -> Canvas(modifier = Modifier.fillMaxSize(0.54f)) {
                val w = this.size.width
                val h = this.size.height
                val unit = w / 5f
                val bars = listOf(
                    Triple(0f, 0f, Color(0xFFFACC15)),
                    Triple(4f, 0f, Color(0xFFFACC15)),
                    Triple(0f, 1f, Color(0xFFFB923C)),
                    Triple(1f, 1f, Color(0xFFFB923C)),
                    Triple(3f, 1f, Color(0xFFFB923C)),
                    Triple(4f, 1f, Color(0xFFFB923C)),
                    Triple(0f, 2f, Color(0xFFF97316)),
                    Triple(2f, 2f, Color(0xFFF97316)),
                    Triple(4f, 2f, Color(0xFFF97316)),
                    Triple(0f, 3f, Color(0xFFEA580C)),
                    Triple(4f, 3f, Color(0xFFEA580C))
                )
                bars.forEach { (col, row, color) ->
                    drawRect(
                        color = color,
                        topLeft = Offset(col * unit, h * 0.12f + row * unit),
                        size = Size(unit * 1.02f, unit * 1.02f)
                    )
                }
            }
            else -> Text(
                text = monogram.take(2).uppercase(),
                color = accent,
                fontSize = (size.value * 0.35f).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp
            )
        }
    }
}

/**
 * Clean, understated "from STG" creator signature pill.
 */
@Composable
fun StgBrandBadge(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .background(Color(0x1F6E8BFF))
            .border(0.8.dp, Color(0x4D6E8BFF), RoundedCornerShape(99.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF7C9BFF), Color(0xFF4CD4B0))
                    )
                )
        )
        Text(
            text = "from ",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF9AA7BD),
            fontWeight = FontWeight.Normal
        )
        Text(
            text = "STG",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFF1F5F9),
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
    }
}

