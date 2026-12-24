package com.universalworkspace.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.universalworkspace.app.ui.theme.PrismRadius
import com.universalworkspace.app.ui.theme.PrismTheme
import com.universalworkspace.app.ui.theme.PrismType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * PRISM Optical-Plane Monogram — Swiss modernist geometric identity.
 *
 * Three precision-sheared parallel planes represent isolated sessions refracted
 * from a single workspace chassis, anchored by a single Signal Vermilion datum plane.
 * Designed to scale cleanly from 16dp favicons to adaptive launcher icons and print.
 */
@Composable
fun PrismLogoMark(
    size: Dp = 48.dp,
    modifier: Modifier = Modifier,
    withContainer: Boolean = true,
    monochromeTint: Color? = null
) {
    val palette = PrismTheme.palette
    val radius = (size * 0.2f).coerceAtLeast(4.dp)
    val bgColor = if (palette.isDark) Color(0xFF141412) else Color(0xFF141411)
    val borderColor = if (palette.isDark) Color(0xFF31302A) else Color(0xFF2E2D28)
    val leadColor = monochromeTint ?: Color(0xFFFF5C28)
    val midColor = monochromeTint?.copy(alpha = 0.72f) ?: Color(0xFFF4F1EA)
    val rearColor = monochromeTint?.copy(alpha = 0.40f) ?: Color(0xFF8A867B)

    val canvasContent: @Composable (Modifier) -> Unit = { mod ->
        Canvas(modifier = mod) {
            val w = this.size.width
            val h = this.size.height

            // Three parallel precision-sheared architectural planes (isometric refraction)
            fun shearedPlane(leftX: Float, rightX: Float, topY: Float, botY: Float, skew: Float) =
                Path().apply {
                    moveTo(leftX + skew, topY)
                    lineTo(rightX + skew, topY)
                    lineTo(rightX - skew, botY)
                    lineTo(leftX - skew, botY)
                    close()
                }

            val skew = w * 0.14f
            // Rear plane (muted pewter)
            drawPath(
                path = shearedPlane(w * 0.56f, w * 0.80f, h * 0.10f, h * 0.72f, skew),
                color = rearColor
            )
            // Center plane (warm ivory)
            drawPath(
                path = shearedPlane(w * 0.34f, w * 0.60f, h * 0.19f, h * 0.81f, skew),
                color = midColor
            )
            // Leading calibrated plane (Signal Vermilion)
            drawPath(
                path = shearedPlane(w * 0.14f, w * 0.36f, h * 0.28f, h * 0.90f, skew),
                color = leadColor
            )
        }
    }

    if (withContainer) {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(radius))
                .background(bgColor)
                .border(1.dp, borderColor, RoundedCornerShape(radius)),
            contentAlignment = Alignment.Center
        ) {
            canvasContent(Modifier.fillMaxSize(0.68f))
        }
    } else {
        canvasContent(modifier.size(size))
    }
}

/**
 * Architectural horizontal wordmark lockup: PRISM symbol + tracked uppercase lettering + STG mark.
 */
@Composable
fun PrismLockup(
    modifier: Modifier = Modifier,
    symbolSize: Dp = 28.dp,
    showStgDivision: Boolean = true
) {
    val palette = PrismTheme.palette
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PrismLogoMark(size = symbolSize)
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = "PRISM",
                style = PrismType.wordmark,
                color = palette.textPrimary
            )
            if (showStgDivision) {
                Text(
                    text = "BY STG",
                    style = PrismType.monoMicro,
                    color = palette.textTertiary
                )
            }
        }
    }
}

/**
 * Clean architectural STG division mark — hairline rectangular stamp with vermilion register square.
 */
@Composable
fun StgBrandBadge(
    modifier: Modifier = Modifier
) {
    val palette = PrismTheme.palette
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(PrismRadius.micro))
            .background(palette.surface)
            .border(1.dp, palette.borderStrong, RoundedCornerShape(PrismRadius.micro))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .background(palette.accent)
        )
        Text(
            text = "FROM",
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = 1.4.sp,
            color = palette.textTertiary
        )
        Text(
            text = "STG",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.0.sp,
            color = palette.textPrimary
        )
    }
}

/**
 * Mature machined monochrome tiles with crisp geometric brand vector marks.
 * Uses restrained chassis surfaces + hairline borders instead of loud neon pastel boxes.
 */
@Composable
fun PlatformLogo(
    platformId: String,
    monogram: String,
    accentColorHex: Long,
    size: Dp = 40.dp,
    cornerRadius: Dp = PrismRadius.panel,
    isActive: Boolean = false
) {
    val palette = PrismTheme.palette
    val id = platformId.lowercase()
    val strokeInk = if (isActive) palette.accent else palette.textPrimary

    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(if (isActive) palette.accentSoft else palette.surfaceCard)
            .border(
                width = 1.dp,
                color = if (isActive) palette.accent.copy(alpha = 0.65f) else palette.borderStrong,
                shape = RoundedCornerShape(cornerRadius)
            ),
        contentAlignment = Alignment.Center
    ) {
        when (id) {
            "claude" -> Canvas(modifier = Modifier.fillMaxSize(0.52f)) {
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                val rOuter = this.size.minDimension / 2f
                val stroke = rOuter * 0.22f
                val rays = 8
                for (i in 0 until rays) {
                    val angle = (i * (360f / rays)) * (PI / 180.0)
                    val len = if (i % 2 == 0) rOuter else rOuter * 0.72f
                    drawLine(
                        color = strokeInk,
                        start = Offset(
                            c.x + (cos(angle) * rOuter * 0.20f).toFloat(),
                            c.y + (sin(angle) * rOuter * 0.20f).toFloat()
                        ),
                        end = Offset(
                            c.x + (cos(angle) * len).toFloat(),
                            c.y + (sin(angle) * len).toFloat()
                        ),
                        strokeWidth = stroke,
                        cap = StrokeCap.Butt
                    )
                }
            }
            "chatgpt" -> Canvas(modifier = Modifier.fillMaxSize(0.52f)) {
                val stroke = Stroke(width = this.size.minDimension * 0.12f, cap = StrokeCap.Square, join = StrokeJoin.Miter)
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val r = this.size.minDimension * 0.25f
                for (i in 0 until 6) {
                    rotate(degrees = i * 60f, pivot = Offset(cx, cy)) {
                        drawRoundRect(
                            color = strokeInk,
                            topLeft = Offset(cx - r * 0.62f, cy - r * 1.48f),
                            size = Size(r * 1.24f, r * 1.86f),
                            cornerRadius = CornerRadius(r * 0.62f, r * 0.62f),
                            style = stroke
                        )
                    }
                }
            }
            "gemini" -> Canvas(modifier = Modifier.fillMaxSize(0.50f)) {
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
                drawPath(path = star, color = strokeInk)
            }
            "perplexity" -> Canvas(modifier = Modifier.fillMaxSize(0.50f)) {
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Square, join = StrokeJoin.Miter)
                drawLine(strokeInk, Offset(w / 2f, h * 0.08f), Offset(w / 2f, h * 0.92f), stroke.width)
                val p = Path().apply {
                    moveTo(w / 2f, h * 0.16f)
                    lineTo(w * 0.86f, h * 0.5f)
                    lineTo(w / 2f, h * 0.84f)
                    lineTo(w * 0.14f, h * 0.5f)
                    close()
                }
                drawPath(p, color = strokeInk, style = stroke)
                drawLine(strokeInk, Offset(w * 0.18f, h * 0.22f), Offset(w * 0.82f, h * 0.78f), stroke.width * 0.85f)
                drawLine(strokeInk, Offset(w * 0.82f, h * 0.22f), Offset(w * 0.18f, h * 0.78f), stroke.width * 0.85f)
            }
            "grok" -> Canvas(modifier = Modifier.fillMaxSize(0.48f)) {
                val w = this.size.width
                val h = this.size.height
                val stroke = w * 0.14f
                drawCircle(
                    color = strokeInk,
                    radius = w * 0.36f,
                    center = Offset(w / 2f, h / 2f),
                    style = Stroke(width = stroke)
                )
                drawLine(
                    color = strokeInk,
                    start = Offset(w * 0.10f, h * 0.90f),
                    end = Offset(w * 0.90f, h * 0.10f),
                    strokeWidth = stroke * 1.15f,
                    cap = StrokeCap.Butt
                )
            }
            "deepseek" -> Canvas(modifier = Modifier.fillMaxSize(0.52f)) {
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(width = w * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val wave = Path().apply {
                    moveTo(w * 0.12f, h * 0.58f)
                    cubicTo(w * 0.22f, h * 0.18f, w * 0.72f, h * 0.18f, w * 0.86f, h * 0.54f)
                    cubicTo(w * 0.74f, h * 0.82f, w * 0.28f, h * 0.84f, w * 0.12f, h * 0.58f)
                    close()
                }
                drawPath(wave, color = strokeInk, style = stroke)
                drawCircle(strokeInk, radius = w * 0.08f, center = Offset(w * 0.62f, h * 0.45f))
            }
            "copilot" -> Canvas(modifier = Modifier.fillMaxSize(0.52f)) {
                val w = this.size.width
                val h = this.size.height
                val stroke = w * 0.15f
                drawArc(
                    color = strokeInk,
                    startAngle = 150f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(w * 0.12f, h * 0.12f),
                    size = Size(w * 0.76f, h * 0.76f),
                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
                drawArc(
                    color = strokeInk.copy(alpha = 0.65f),
                    startAngle = -30f,
                    sweepAngle = 200f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.26f),
                    size = Size(w * 0.64f, h * 0.58f),
                    style = Stroke(width = stroke * 0.85f, cap = StrokeCap.Butt)
                )
            }
            "mistral" -> Canvas(modifier = Modifier.fillMaxSize(0.48f)) {
                val w = this.size.width
                val h = this.size.height
                val unit = w / 5f
                val bars = listOf(
                    0f to 0f, 4f to 0f,
                    0f to 1f, 1f to 1f, 3f to 1f, 4f to 1f,
                    0f to 2f, 2f to 2f, 4f to 2f,
                    0f to 3f, 4f to 3f
                )
                bars.forEach { (col, row) ->
                    drawRect(
                        color = if (row == 0f && isActive) palette.accent else strokeInk,
                        topLeft = Offset(col * unit, h * 0.12f + row * unit),
                        size = Size(unit * 1.02f, unit * 1.02f)
                    )
                }
            }
            else -> Text(
                text = monogram.take(2).uppercase(),
                fontFamily = FontFamily.Monospace,
                color = strokeInk,
                fontSize = (size.value * 0.31f).sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp
            )
        }
    }
}

/**
 * Tiny color index dot representing a platform accent (used sparingly inside rails/strips).
 */
@Composable
fun PlatformIndexDot(accentColorHex: Long, size: Dp = 6.dp) {
    Spacer(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(1.5.dp))
            .background(Color(accentColorHex))
    )
}
