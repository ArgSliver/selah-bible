package com.selah.bible.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import com.selah.bible.data.SelahHoliday
import com.selah.bible.ui.theme.LocalSelahPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class SeasonalParticle(
    val xFrac: Float,
    val yOffset: Float,
    val radiusDp: Float,
    val speedFracPerSec: Float,
    val swayAmpPx: Float,
    val swayFreq: Float,
    val phase: Float,
    val alpha: Float,
    val tintIndex: Int,
    val spinDegPerSec: Float
)

/**
 * Lightweight, GPU-only seasonal ambient overlay.
 * Only animates when [holiday] != null and [enabled] == true (zero CPU/battery cost on normal days).
 * Does not intercept touch events.
 */
@Composable
fun SeasonalAmbientOverlay(
    holiday: SelahHoliday?,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    if (holiday == null || !enabled) return

    val palette = LocalSelahPalette.current
    val isDark = palette.isDark

    val particles = remember(holiday) {
        val rng = Random(holiday.ordinal * 7919 + 1225)
        val count = when (holiday) {
            SelahHoliday.CHRISTMAS -> 30
            SelahHoliday.THANKSGIVING -> 18
            SelahHoliday.PALM_SUNDAY -> 20
            SelahHoliday.EASTER -> 22
        }
        List(count) {
            SeasonalParticle(
                xFrac = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                radiusDp = when (holiday) {
                    SelahHoliday.CHRISTMAS -> 1.8f + rng.nextFloat() * 3.4f
                    SelahHoliday.THANKSGIVING -> 5.0f + rng.nextFloat() * 4.5f
                    SelahHoliday.PALM_SUNDAY -> 4.2f + rng.nextFloat() * 4.0f
                    SelahHoliday.EASTER -> 2.4f + rng.nextFloat() * 4.2f
                },
                speedFracPerSec = when (holiday) {
                    SelahHoliday.CHRISTMAS -> 0.032f + rng.nextFloat() * 0.042f
                    SelahHoliday.THANKSGIVING -> 0.026f + rng.nextFloat() * 0.034f
                    SelahHoliday.PALM_SUNDAY -> 0.022f + rng.nextFloat() * 0.028f
                    SelahHoliday.EASTER -> 0.018f + rng.nextFloat() * 0.026f
                },
                swayAmpPx = 10f + rng.nextFloat() * 24f,
                swayFreq = 0.45f + rng.nextFloat() * 0.75f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                alpha = when (holiday) {
                    SelahHoliday.CHRISTMAS -> if (isDark) 0.28f + rng.nextFloat() * 0.44f else 0.30f + rng.nextFloat() * 0.38f
                    SelahHoliday.THANKSGIVING -> 0.24f + rng.nextFloat() * 0.34f
                    SelahHoliday.PALM_SUNDAY -> 0.22f + rng.nextFloat() * 0.30f
                    SelahHoliday.EASTER -> 0.18f + rng.nextFloat() * 0.30f
                },
                tintIndex = rng.nextInt(4),
                spinDegPerSec = (rng.nextFloat() - 0.5f) * 34f
            )
        }
    }

    var elapsedSec by remember(holiday) { mutableFloatStateOf(0f) }

    LaunchedEffect(holiday, enabled) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSec += dt
                }
                lastNanos = frameNanos
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val density = density

        when (holiday) {
            SelahHoliday.CHRISTMAS -> {
                val snowColor = if (isDark) Color(0xFFEAF6FF) else Color(0xFF7FAFD4)
                for (p in particles) {
                    val yFrac = (p.yOffset + elapsedSec * p.speedFracPerSec) % 1.08f - 0.04f
                    val x = (p.xFrac * w) + sin(elapsedSec * p.swayFreq + p.phase) * p.swayAmpPx
                    val y = yFrac * h
                    val r = p.radiusDp * density
                    val c = snowColor.copy(alpha = p.alpha)

                    drawCircle(color = c, radius = r, center = Offset(x, y))
                    // Subtle 6-point crystal glint on larger flakes
                    if (p.radiusDp >= 4.0f) {
                        val arm = r * 1.65f
                        for (k in 0..2) {
                            val ang = (k * 60f + elapsedSec * p.spinDegPerSec) * (PI.toFloat() / 180f)
                            val dx = cos(ang) * arm
                            val dy = sin(ang) * arm
                            drawLine(
                                color = snowColor.copy(alpha = p.alpha * 0.55f),
                                start = Offset(x - dx, y - dy),
                                end = Offset(x + dx, y + dy),
                                strokeWidth = 1f * density
                            )
                        }
                    }
                }
            }

            SelahHoliday.THANKSGIVING -> {
                val leafColors = listOf(
                    Color(0xFFD97724),
                    Color(0xFFC44D29),
                    Color(0xFFE3A639),
                    Color(0xFF9C4A2D)
                )
                for (p in particles) {
                    val yFrac = (p.yOffset + elapsedSec * p.speedFracPerSec) % 1.12f - 0.06f
                    val x = (p.xFrac * w) + sin(elapsedSec * p.swayFreq + p.phase) * (p.swayAmpPx * 1.4f)
                    val y = yFrac * h
                    val r = p.radiusDp * density
                    val col = leafColors[p.tintIndex % leafColors.size].copy(alpha = p.alpha)
                    val angle = elapsedSec * p.spinDegPerSec + p.phase * 57f

                    rotate(degrees = angle, pivot = Offset(x, y)) {
                        val leaf = Path().apply {
                            moveTo(x, y - r)
                            quadraticTo(x + r * 0.9f, y - r * 0.1f, x, y + r)
                            quadraticTo(x - r * 0.9f, y - r * 0.1f, x, y - r)
                            close()
                        }
                        drawPath(leaf, color = col)
                    }
                }
            }

            SelahHoliday.PALM_SUNDAY -> {
                val palmColors = listOf(
                    Color(0xFF6FA85D),
                    Color(0xFF8AB96B),
                    Color(0xFF568B4C),
                    Color(0xFFDAB65C)
                )
                for (p in particles) {
                    val yFrac = (p.yOffset + elapsedSec * p.speedFracPerSec) % 1.10f - 0.05f
                    val x = (p.xFrac * w) + sin(elapsedSec * p.swayFreq + p.phase) * (p.swayAmpPx * 1.25f)
                    val y = yFrac * h
                    val r = p.radiusDp * density
                    val col = palmColors[p.tintIndex % palmColors.size].copy(alpha = p.alpha)
                    val angle = sin(elapsedSec * 0.8f + p.phase) * 28f + p.spinDegPerSec

                    rotate(degrees = angle, pivot = Offset(x, y)) {
                        val frond = Path().apply {
                            moveTo(x, y - r * 1.35f)
                            quadraticTo(x + r * 0.55f, y, x, y + r * 1.35f)
                            quadraticTo(x - r * 0.55f, y, x, y - r * 1.35f)
                            close()
                        }
                        drawPath(frond, color = col)
                    }
                }
            }

            SelahHoliday.EASTER -> {
                // Soft warm dawn glow from top center
                val pulse = 0.06f + 0.03f * sin(elapsedSec * 0.7f)
                val rayBrush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFD875).copy(alpha = if (isDark) pulse * 1.5f else pulse * 1.8f),
                        Color(0xFFFFE7A3).copy(alpha = pulse * 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, 0f),
                    radius = w * 0.95f
                )
                drawRect(brush = rayBrush)

                // Gentle rising golden light motes
                val moteColors = listOf(
                    Color(0xFFFFD97D),
                    Color(0xFFFFEAB0),
                    Color(0xFFF2C14E),
                    Color(0xFFFFF3CC)
                )
                for (p in particles) {
                    val raw = (p.yOffset - elapsedSec * p.speedFracPerSec)
                    val yFrac = ((raw % 1.08f) + 1.08f) % 1.08f - 0.04f
                    val x = (p.xFrac * w) + sin(elapsedSec * p.swayFreq + p.phase) * p.swayAmpPx
                    val y = yFrac * h
                    val r = p.radiusDp * density
                    val shimmer = 0.65f + 0.35f * sin(elapsedSec * 1.8f + p.phase)
                    val col = moteColors[p.tintIndex % moteColors.size].copy(alpha = p.alpha * shimmer)
                    drawCircle(color = col, radius = r, center = Offset(x, y))
                }
            }
        }
    }
}
