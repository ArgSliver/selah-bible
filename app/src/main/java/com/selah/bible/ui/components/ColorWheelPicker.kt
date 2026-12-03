package com.selah.bible.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.selah.bible.ui.theme.LocalSelahPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object ColorMath {

    fun rgbIntToHsv(argb: Int): FloatArray {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f

        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC

        val h = when {
            delta == 0f -> 0f
            maxC == r -> 60f * (((g - b) / delta) % 6f)
            maxC == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        val s = if (maxC == 0f) 0f else delta / maxC
        val v = maxC
        return floatArrayOf(h, s, v)
    }

    fun hsvToRgbInt(h: Float, s: Float, v: Float): Int {
        val hue = ((h % 360f) + 360f) % 360f
        val sat = s.coerceIn(0f, 1f)
        val valB = v.coerceIn(0f, 1f)

        val c = valB * sat
        val x = c * (1f - abs((hue / 60f) % 2f - 1f))
        val m = valB - c

        val (r1, g1, b1) = when {
            hue < 60f -> Triple(c, x, 0f)
            hue < 120f -> Triple(x, c, 0f)
            hue < 180f -> Triple(0f, c, x)
            hue < 240f -> Triple(0f, x, c)
            hue < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }

        val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun relativeLuminance(argb: Int): Float {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    fun contrastingOnColor(argb: Int): Color =
        if (relativeLuminance(argb) > 0.52f) Color(0xFF101012) else Color(0xFFFFFFFF)

    fun toHex(argb: Int): String = "#%06X".format(argb and 0xFFFFFF)
}

/**
 * Lightweight, zero-dependency HSV Color Wheel + Hue/Saturation/Brightness sliders.
 */
@Composable
fun SelahColorWheelPicker(
    selectedArgb: Int,
    onColorChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Color Picker"
) {
    val palette = LocalSelahPalette.current
    val initialHsv = remember(selectedArgb) { ColorMath.rgbIntToHsv(selectedArgb) }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember { mutableFloatStateOf(initialHsv[2]) }

    // Keep sliders synced if external target switches (e.g. switching Background -> Accent)
    LaunchedEffect(selectedArgb) {
        val currentComputed = ColorMath.hsvToRgbInt(hue, saturation, brightness)
        if ((currentComputed and 0xFFFFFF) != (selectedArgb and 0xFFFFFF)) {
            val fresh = ColorMath.rgbIntToHsv(selectedArgb)
            hue = fresh[0]
            saturation = fresh[1]
            brightness = fresh[2]
        }
    }

    val previewArgb = ColorMath.hsvToRgbInt(hue, saturation, brightness)
    val previewColor = Color(previewArgb)

    val wheelColors = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000)
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceAlt,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(previewColor)
                            .border(1.dp, palette.border, CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = ColorMath.toHex(previewArgb),
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Interactive HSV Color Wheel
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(172.dp)
                        .pointerInput(Unit) {
                            fun updateFromOffset(pos: Offset) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val radius = min(cx, cy).coerceAtLeast(1f)
                                val dx = pos.x - cx
                                val dy = pos.y - cy
                                val dist = hypot(dx, dy).coerceAtMost(radius)
                                val angleDeg = ((atan2(dy, dx) * 180.0 / PI).toFloat() + 360f) % 360f
                                hue = angleDeg
                                saturation = (dist / radius).coerceIn(0f, 1f)
                                onColorChanged(ColorMath.hsvToRgbInt(hue, saturation, brightness))
                            }
                            detectTapGestures { offset -> updateFromOffset(offset) }
                        }
                        .pointerInput(Unit) {
                            fun updateFromOffset(pos: Offset) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val radius = min(cx, cy).coerceAtLeast(1f)
                                val dx = pos.x - cx
                                val dy = pos.y - cy
                                val dist = hypot(dx, dy).coerceAtMost(radius)
                                val angleDeg = ((atan2(dy, dx) * 180.0 / PI).toFloat() + 360f) % 360f
                                hue = angleDeg
                                saturation = (dist / radius).coerceIn(0f, 1f)
                                onColorChanged(ColorMath.hsvToRgbInt(hue, saturation, brightness))
                            }
                            detectDragGestures { change, _ ->
                                change.consume()
                                updateFromOffset(change.position)
                            }
                        }
                ) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Hue ring sweep
                    drawCircle(
                        brush = Brush.sweepGradient(wheelColors, center = center),
                        radius = radius,
                        center = center
                    )
                    // Radial white saturation blend
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, Color.Transparent),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )
                    // Brightness dimming overlay
                    if (brightness < 1f) {
                        drawCircle(
                            color = Color.Black.copy(alpha = 1f - brightness),
                            radius = radius,
                            center = center
                        )
                    }
                    // Subtle rim
                    drawCircle(
                        color = palette.border,
                        radius = radius,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    // Active thumb indicator
                    val rad = hue * (PI / 180.0)
                    val thumbX = center.x + (cos(rad) * saturation * radius).toFloat()
                    val thumbY = center.y + (sin(rad) * saturation * radius).toFloat()
                    drawCircle(
                        color = previewColor,
                        radius = 10.dp.toPx(),
                        center = Offset(thumbX, thumbY)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 10.dp.toPx(),
                        center = Offset(thumbX, thumbY),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Hue Slider
            Text("Hue: ${hue.roundToInt()}°", color = palette.textSecondary, fontSize = 11.sp)
            Slider(
                value = hue,
                onValueChange = {
                    hue = it
                    onColorChanged(ColorMath.hsvToRgbInt(hue, saturation, brightness))
                },
                valueRange = 0f..360f,
                colors = SliderDefaults.colors(thumbColor = previewColor, activeTrackColor = previewColor)
            )

            // Saturation Slider
            Text("Saturation: ${(saturation * 100).roundToInt()}%", color = palette.textSecondary, fontSize = 11.sp)
            Slider(
                value = saturation,
                onValueChange = {
                    saturation = it
                    onColorChanged(ColorMath.hsvToRgbInt(hue, saturation, brightness))
                },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = previewColor, activeTrackColor = previewColor)
            )

            // Brightness Slider
            Text("Brightness: ${(brightness * 100).roundToInt()}%", color = palette.textSecondary, fontSize = 11.sp)
            Slider(
                value = brightness,
                onValueChange = {
                    brightness = it
                    onColorChanged(ColorMath.hsvToRgbInt(hue, saturation, brightness))
                },
                valueRange = 0.04f..1f,
                colors = SliderDefaults.colors(thumbColor = previewColor, activeTrackColor = previewColor)
            )
        }
    }
}
