package com.example.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.game.EnvParticleKind
import com.example.game.EnvironmentProfile
import com.example.game.RiverSpec
import com.example.game.WaterfallSpec
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal data class EnvParticleSeed(
    val x0: Float,
    val y0: Float,
    val speedX: Float,
    val speedY: Float,
    val sizeNorm: Float,
    val phase: Float,
    val hueShift: Float
)

internal fun DrawScope.drawProceduralDesertBase(timeSec: Float, windScale: Float, showShadows: Boolean) {
    val w = size.width
    val h = size.height
    // Golden desert sky gradient
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF4FC3F7), Color(0xFFFFCC80), Color(0xFFFFE0B2), Color(0xFFFFB74D))
        )
    )
    // Glowing blazing desert sun
    val sunCenter = Offset(w * 0.78f, h * 0.16f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFDE7), Color(0xCCFFE082), Color.Transparent),
            center = sunCenter,
            radius = w * 0.34f
        ),
        radius = w * 0.34f,
        center = sunCenter
    )
    drawCircle(color = Color(0xFFFFF59D), radius = w * 0.08f, center = sunCenter)

    // Back 3D shaded dunes
    drawDuneLayer(h * 0.42f, h * 0.07f, Color(0xFFE6A15C), Color(0xFFC87D32), 0.25f)
    drawDuneLayer(h * 0.56f, h * 0.09f, Color(0xFFF2B66D), Color(0xFFCC8236), 1.4f)
    // Oasis sparkling pool nestled between mid dunes
    val oasisCenter = Offset(w * 0.28f, h * 0.70f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF4DD0E1), Color(0xFF0097A7), Color(0x88006064)),
            center = oasisCenter,
            radius = w * 0.22f
        ),
        topLeft = Offset(oasisCenter.x - w * 0.22f, oasisCenter.y - h * 0.045f),
        size = Size(w * 0.44f, h * 0.09f)
    )
    drawDuneLayer(h * 0.74f, h * 0.08f, Color(0xFFFFCA80), Color(0xFFD68D3E), 2.7f)

    // Swaying oasis palm tree
    val sway = sin(timeSec * 1.4f) * 0.03f * windScale
    val base = Offset(w * 0.16f, h * 0.74f)
    val top = Offset(w * (0.19f + sway), h * 0.48f)
    if (showShadows) {
        drawOval(Color(0x336D4C41), Offset(base.x - 18f, base.y - 6f), Size(w * 0.24f, 22f))
    }
    drawLine(Color(0xFF795548), base, top, strokeWidth = 18f, cap = StrokeCap.Round)
    for (i in 0..4) {
        val ang = -2.6f + i * 1.05f + sin(timeSec * 2.1f + i) * 0.12f * windScale
        val tip = Offset(top.x + cos(ang) * w * 0.14f, top.y + sin(ang) * h * 0.07f + 16f)
        val leafPath = Path().apply {
            moveTo(top.x, top.y)
            quadraticTo((top.x + tip.x) * 0.5f, top.y - 22f, tip.x, tip.y)
            quadraticTo((top.x + tip.x) * 0.5f, top.y + 8f, top.x, top.y)
            close()
        }
        drawPath(leafPath, Color(0xFF43A047))
    }

    // Swaying desert cactus
    val cx = w * 0.80f
    val cy = h * 0.77f
    val cSway = sin(timeSec * 0.9f) * 4f * windScale
    drawLine(Color(0xFF2E7D32), Offset(cx, cy), Offset(cx + cSway, cy - h * 0.13f), strokeWidth = 24f, cap = StrokeCap.Round)
    drawLine(Color(0xFF388E3C), Offset(cx + cSway * 0.4f, cy - h * 0.06f), Offset(cx + cSway - 26f, cy - h * 0.09f), strokeWidth = 15f, cap = StrokeCap.Round)
    drawLine(Color(0xFF388E3C), Offset(cx + cSway * 0.6f, cy - h * 0.08f), Offset(cx + cSway + 24f, cy - h * 0.12f), strokeWidth = 15f, cap = StrokeCap.Round)
}

private fun DrawScope.drawDuneLayer(baseY: Float, amp: Float, lightCol: Color, darkCol: Color, phase: Float) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(0f, h)
        lineTo(0f, baseY)
        cubicTo(
            w * 0.30f, baseY - amp * (1f + 0.3f * sin(phase)),
            w * 0.62f, baseY + amp * (0.7f + 0.25f * cos(phase)),
            w, baseY - amp * 0.35f
        )
        lineTo(w, h)
        close()
    }
    drawPath(path, Brush.verticalGradient(listOf(lightCol, darkCol), startY = baseY - amp, endY = h))
}

internal fun DrawScope.drawProceduralSnowBase(timeSec: Float, windScale: Float, showShadows: Boolean) {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1A3A6E), Color(0xFF5C8DC8), Color(0xFFB3E5FC), Color(0xFFE3F2FD))
        )
    )
    // Soft winter moon/sun glow
    val glowPos = Offset(w * 0.24f, h * 0.16f)
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0x88E1F5FE), Color.Transparent), glowPos, w * 0.32f),
        radius = w * 0.32f,
        center = glowPos
    )
    // Towering snow-capped mountain peaks
    val peaks = listOf(
        Triple(0.22f, 0.26f, Color(0xFF90A4AE)),
        Triple(0.54f, 0.20f, Color(0xFF78909C)),
        Triple(0.84f, 0.30f, Color(0xFF90A4AE))
    )
    peaks.forEach { (pxNorm, topNorm, shade) ->
        val px = w * pxNorm
        val py = h * topNorm
        val halfW = w * 0.38f
        val basePath = Path().apply {
            moveTo(px, py)
            lineTo(px - halfW, h * 0.72f)
            lineTo(px + halfW, h * 0.72f)
            close()
        }
        drawPath(basePath, Brush.linearGradient(listOf(Color(0xFFECEFF1), shade), Offset(px - 30f, py), Offset(px + halfW * 0.5f, h * 0.72f)))
        // Crisp snow cap highlight
        val capPath = Path().apply {
            moveTo(px, py)
            lineTo(px - halfW * 0.34f, py + h * 0.14f)
            lineTo(px - 10f, py + h * 0.11f)
            lineTo(px + 12f, py + h * 0.15f)
            lineTo(px + halfW * 0.34f, py + h * 0.13f)
            close()
        }
        drawPath(capPath, Color(0xFFFFFFFF))
    }
    // Snowy valley floor
    val floor = Path().apply {
        moveTo(0f, h * 0.64f)
        quadraticTo(w * 0.5f, h * 0.56f, w, h * 0.65f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(floor, Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFBBDEFB)), startY = h * 0.58f, endY = h))

    // Swaying frost-covered pine trees
    val pines = listOf(0.12f to 0.74f, 0.24f to 0.70f, 0.88f to 0.78f)
    pines.forEachIndexed { idx, (xN, yN) ->
        val bx = w * xN
        val by = h * yN
        val sway = sin(timeSec * 1.4f + idx) * 6f * windScale
        if (showShadows) drawOval(Color(0x28546E7A), Offset(bx - 26f, by - 6f), Size(64f, 16f))
        drawRect(Color(0xFF5D4037), Offset(bx - 6f, by - 24f), Size(12f, 26f))
        for (tier in 0..2) {
            val ty = by - 26f - tier * 30f
            val tw = 42f - tier * 9f
            val p = Path().apply {
                moveTo(bx + sway * (tier + 1) * 0.5f, ty - 38f)
                lineTo(bx - tw, ty)
                lineTo(bx + tw, ty)
                close()
            }
            drawPath(p, if (tier == 2) Color(0xFF2E7D32) else Color(0xFF1B5E20))
            // Snow frosting on branches
            val frost = Path().apply {
                moveTo(bx + sway * (tier + 1) * 0.5f, ty - 38f)
                lineTo(bx - tw * 0.55f, ty - 16f)
                lineTo(bx + tw * 0.55f, ty - 16f)
                close()
            }
            drawPath(frost, Color(0xEEFFFFFF))
        }
    }
}

internal fun DrawScope.drawSunlightRays(timeSec: Float, accent: Color) {
    val w = size.width
    val h = size.height
    val origin = Offset(w * 0.86f, -h * 0.08f)
    withTransform({
        rotate(degrees = sin(timeSec * 0.25f) * 8f, pivot = origin)
    }) {
        for (i in 0..4) {
            val spread = 0.08f + i * 0.14f
            val alpha = 0.06f + 0.03f * sin(timeSec * 0.9f + i * 1.3f)
            val rayPath = Path().apply {
                moveTo(origin.x, origin.y)
                lineTo(w * (1f - spread - 0.16f), h * 0.95f)
                lineTo(w * (1f - spread), h * 0.95f)
                close()
            }
            drawPath(
                rayPath,
                Brush.linearGradient(
                    colors = listOf(Color(0xFFFFFDE7).copy(alpha = alpha * 1.8f), accent.copy(alpha = alpha * 0.4f), Color.Transparent),
                    start = origin,
                    end = Offset(w * (1f - spread), h * 0.9f)
                )
            )
        }
    }
}

internal fun DrawScope.drawDriftingClouds(timeSec: Float, windSpeed: Float) {
    val w = size.width
    val h = size.height
    val cloudDefs = listOf(
        Triple(0.0f, 0.11f, 0.20f),
        Triple(0.36f, 0.18f, 0.26f),
        Triple(0.72f, 0.09f, 0.18f)
    )
    cloudDefs.forEachIndexed { i, (startX, yN, scale) ->
        val progress = ((startX + timeSec * (0.018f + i * 0.005f) * windSpeed) % 1.45f) - 0.22f
        val cx = w * progress
        val cy = h * yN
        val r = w * scale * 0.28f
        val alpha = 0.42f
        drawCircle(Color.White.copy(alpha = alpha), r * 0.85f, Offset(cx - r * 0.8f, cy + r * 0.18f))
        drawCircle(Color.White.copy(alpha = alpha * 1.15f), r * 1.05f, Offset(cx, cy - r * 0.12f))
        drawCircle(Color.White.copy(alpha = alpha), r * 0.8f, Offset(cx + r * 0.85f, cy + r * 0.20f))
    }
}

internal fun DrawScope.drawDriftingFog(timeSec: Float, windSpeed: Float) {
    val w = size.width
    val h = size.height
    for (i in 0..2) {
        val drift = ((timeSec * (0.022f + i * 0.009f) * windSpeed + i * 0.35f) % 1.6f) - 0.3f
        val cy = h * (0.34f + i * 0.17f)
        val rx = w * (0.48f + i * 0.08f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.06f), Color.Transparent),
                center = Offset(w * drift, cy),
                radius = rx
            ),
            topLeft = Offset(w * drift - rx, cy - h * 0.09f),
            size = Size(rx * 2f, h * 0.18f)
        )
    }
}

internal fun DrawScope.drawHeatShimmer(timeSec: Float) {
    val w = size.width
    val h = size.height
    for (i in 0..5) {
        val y = h * (0.44f + i * 0.075f)
        val path = Path().apply {
            moveTo(0f, y)
            var x = 0f
            while (x <= w) {
                val dy = sin(x * 0.025f + timeSec * 4.5f + i * 1.4f) * 6f
                lineTo(x, y + dy)
                x += 36f
            }
        }
        drawPath(path, Color(0x28FFF8E1), style = Stroke(width = 3.5f))
    }
}

/**
 * True-pivot 3D shaded rotating windmill blades with bevelled wooden slats and soft cast shadow.
 */
internal fun DrawScope.drawRotating3dWindmill(
    pivotNorm: Offset,
    radiusNorm: Float,
    timeSec: Float,
    speed: Float,
    showShadow: Boolean
) {
    val pivot = Offset(size.width * pivotNorm.x, size.height * pivotNorm.y)
    val radius = size.minDimension * radiusNorm
    val angleDeg = (timeSec * 34f * speed) % 360f

    if (showShadow) {
        val shadowPivot = Offset(pivot.x + 10f, pivot.y + 14f)
        rotate(degrees = angleDeg, pivot = shadowPivot) {
            for (i in 0..3) {
                rotate(degrees = i * 90f, pivot = shadowPivot) {
                    drawRoundRect(
                        color = Color(0x363E2723),
                        topLeft = Offset(shadowPivot.x - radius * 0.15f, shadowPivot.y),
                        size = Size(radius * 0.30f, radius * 1.02f),
                        cornerRadius = CornerRadius(radius * 0.09f)
                    )
                }
            }
        }
    }

    rotate(degrees = angleDeg, pivot = pivot) {
        for (i in 0..3) {
            rotate(degrees = i * 90f, pivot = pivot) {
                val bladeLeft = pivot.x - radius * 0.15f
                val bladeW = radius * 0.30f
                // 3D orange-gold beveled blade
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFFFFB74D), Color(0xFFF57C00), Color(0xFFE65100)),
                        startX = bladeLeft,
                        endX = bladeLeft + bladeW
                    ),
                    topLeft = Offset(bladeLeft, pivot.y + radius * 0.08f),
                    size = Size(bladeW, radius * 0.94f),
                    cornerRadius = CornerRadius(radius * 0.09f)
                )
                // Inner recessed wooden cross slats for real depth
                drawRoundRect(
                    color = Color(0x88BF360C),
                    topLeft = Offset(bladeLeft + bladeW * 0.22f, pivot.y + radius * 0.28f),
                    size = Size(bladeW * 0.56f, radius * 0.16f),
                    cornerRadius = CornerRadius(4f)
                )
                drawRoundRect(
                    color = Color(0x88BF360C),
                    topLeft = Offset(bladeLeft + bladeW * 0.22f, pivot.y + radius * 0.54f),
                    size = Size(bladeW * 0.56f, radius * 0.16f),
                    cornerRadius = CornerRadius(4f)
                )
                drawRoundRect(
                    color = Color(0x44FFFDE7),
                    topLeft = Offset(bladeLeft + bladeW * 0.14f, pivot.y + radius * 0.12f),
                    size = Size(bladeW * 0.14f, radius * 0.84f),
                    cornerRadius = CornerRadius(4f)
                )
            }
        }
    }
    // Central glossy 3D hub
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFE082), Color(0xFFE65100), Color(0xFF4E342E)),
            center = Offset(pivot.x - radius * 0.04f, pivot.y - radius * 0.04f),
            radius = radius * 0.22f
        ),
        radius = radius * 0.17f,
        center = pivot
    )
}

/**
 * Animated 3D shooting water fountain with upward sparkling arcs, falling droplets, splashes, and mist.
 */
internal fun DrawScope.drawAnimatedFountain(pivotNorm: Offset, timeSec: Float, speed: Float) {
    val w = size.width
    val h = size.height
    val cx = w * pivotNorm.x
    val cy = h * pivotNorm.y
    val jetH = h * 0.095f

    // Soft glowing splash mist at base
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x66FFFFFF), Color(0x28B3E5FC), Color.Transparent),
            center = Offset(cx, cy + h * 0.12f),
            radius = w * 0.22f
        ),
        topLeft = Offset(cx - w * 0.22f, cy + h * 0.06f),
        size = Size(w * 0.44f, h * 0.12f)
    )

    // Central shooting plume
    val plumePulse = 0.88f + 0.16f * sin(timeSec * 6.5f * speed)
    drawLine(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xAAFFFFFF), Color(0xDDF0F8FF), Color(0x8881D4FA)),
            startY = cy - jetH * plumePulse,
            endY = cy + h * 0.02f
        ),
        start = Offset(cx, cy + h * 0.02f),
        end = Offset(cx, cy - jetH * plumePulse),
        strokeWidth = 9f,
        cap = StrokeCap.Round
    )

    // 8 symmetrical parabolic falling water arcs
    for (i in 0 until 8) {
        val side = if (i % 2 == 0) -1f else 1f
        val spread = (0.045f + (i / 2) * 0.025f) * w
        val p = Path().apply {
            moveTo(cx, cy - jetH * 0.72f * plumePulse)
            quadraticTo(cx + side * spread * 0.65f, cy - jetH * 1.15f, cx + side * spread, cy + h * 0.11f)
        }
        drawPath(p, Color(0xAAE1F5FE), style = Stroke(width = 3.2f, cap = StrokeCap.Round))
    }

    // Individual sparkling falling water droplets
    for (i in 0 until 22) {
        val u = ((timeSec * 1.35f * speed) + i * 0.095f) % 1f
        val side = if (i % 2 == 0) -1f else 1f
        val spread = (0.03f + (i % 5) * 0.032f) * w
        val x = cx + side * spread * u
        val y = (cy - jetH * 0.55f) - sin(u * PI.toFloat()) * jetH * 0.7f + u * u * h * 0.19f
        val alpha = (1f - u * 0.55f).coerceIn(0f, 1f)
        drawCircle(Color.White.copy(alpha = alpha), radius = 2.6f + (i % 2) * 1.6f, center = Offset(x, y))
    }

    // Expanding concentric pool ripples
    for (rIdx in 0..2) {
        val ru = ((timeSec * 0.7f * speed) + rIdx * 0.33f) % 1f
        val rx = w * (0.05f + ru * 0.17f)
        val ry = h * (0.015f + ru * 0.038f)
        drawOval(
            color = Color.White.copy(alpha = (1f - ru) * 0.62f),
            topLeft = Offset(cx - rx, cy + h * 0.12f - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = 2.2f)
        )
    }
}

internal fun DrawScope.drawWaterfall(spec: WaterfallSpec, timeSec: Float, speed: Float, isFrozen: Boolean) {
    val w = size.width
    val h = size.height
    val top = Offset(w * spec.topCenter.x, h * spec.topCenter.y)
    val bot = Offset(w * spec.bottomCenter.x, h * spec.bottomCenter.y)
    val halfW = w * spec.widthNorm * 0.5f

    val streamPath = Path().apply {
        moveTo(top.x - halfW * 0.72f, top.y)
        lineTo(top.x + halfW * 0.72f, top.y)
        lineTo(bot.x + halfW, bot.y)
        lineTo(bot.x - halfW, bot.y)
        close()
    }
    drawPath(
        streamPath,
        Brush.verticalGradient(
            colors = if (isFrozen) listOf(Color(0x88E1F5FE), Color(0x66B3E5FC), Color(0x88FFFFFF))
            else listOf(Color(0x66E1F5FE), Color(0x884FC3F7), Color(0x99E1F5FE)),
            startY = top.y,
            endY = bot.y
        )
    )

    // Animated rushing vertical foam streaks
    val streakCount = if (isFrozen) 4 else 8
    val flowRate = if (isFrozen) 0.45f else 1.85f * speed
    for (i in 0 until streakCount) {
        val lane = (i.toFloat() / (streakCount - 1).coerceAtLeast(1)) - 0.5f
        val u = ((timeSec * flowRate) + i * 0.27f) % 1f
        val sy = top.y + (bot.y - top.y) * u
        val len = (bot.y - top.y) * 0.22f
        val sx = top.x + (bot.x - top.x) * u + lane * halfW * (1.1f + u * 0.5f)
        drawLine(
            color = Color.White.copy(alpha = (1f - abs(u - 0.5f) * 1.4f).coerceIn(0.15f, 0.85f)),
            start = Offset(sx, sy),
            end = Offset(sx, (sy + len).coerceAtMost(bot.y)),
            strokeWidth = 2.8f + (i % 2) * 1.6f,
            cap = StrokeCap.Round
        )
    }

    // Soft rising mist splash clouds at waterfall base
    for (m in -1..1) {
        val bob = sin(timeSec * 2.2f + m) * 5f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x88FFFFFF), Color(0x28E1F5FE), Color.Transparent),
                center = Offset(bot.x + m * halfW * 0.55f, bot.y + bob),
                radius = halfW * 0.9f
            ),
            radius = halfW * 0.9f,
            center = Offset(bot.x + m * halfW * 0.55f, bot.y + bob)
        )
    }
}

internal fun DrawScope.drawFlowingRiver(
    spec: RiverSpec,
    timeSec: Float,
    speed: Float,
    showFish: Boolean
) {
    val w = size.width
    val h = size.height
    val rows = 10
    for (r in 0 until rows) {
        val u = (r.toFloat() / rows + timeSec * 0.16f * speed) % 1f
        val y = h * (spec.topY + (spec.bottomY - spec.topY) * u)
        val leftX = w * (spec.leftTopX + (spec.leftBottomX - spec.leftTopX) * u)
        val rightX = w * (spec.rightTopX + (spec.rightBottomX - spec.rightTopX) * u)
        val wave = Path().apply {
            moveTo(leftX, y)
            val span = rightX - leftX
            val steps = 5
            for (s in 1..steps) {
                val su = s.toFloat() / steps
                val wy = y + sin(su * 8f + timeSec * 3.8f * speed + r) * (2.5f + u * 4.5f)
                lineTo(leftX + span * su, wy)
            }
        }
        val alpha = (0.28f + 0.35f * sin(u * PI.toFloat())).coerceIn(0.1f, 0.72f)
        drawPath(wave, spec.waveColor.copy(alpha = alpha), style = Stroke(width = 1.8f + u * 2.8f, cap = StrokeCap.Round))

        // Twinkling sun reflection sparkles
        if (r % 2 == 0) {
            val glintX = leftX + (rightX - leftX) * (0.2f + 0.6f * ((sin(timeSec * 1.4f + r * 2.1f) + 1f) * 0.5f))
            drawLine(
                spec.shimmerColor.copy(alpha = alpha * 0.9f),
                Offset(glintX - 10f - u * 10f, y),
                Offset(glintX + 10f + u * 10f, y),
                strokeWidth = 2.0f + u * 1.6f,
                cap = StrokeCap.Round
            )
        }
    }

    // Swimming colorful little fish & water ripples
    if (showFish && spec.hasFish) {
        val fishColors = listOf(Color(0xFFFF8A65), Color(0xFFFFD54F), Color(0xFF4DD0E1))
        for (f in 0..2) {
            val u = 0.25f + f * 0.24f
            val y = h * (spec.topY + (spec.bottomY - spec.topY) * u) + sin(timeSec * 2.6f + f * 2f) * 7f
            val leftX = w * (spec.leftTopX + (spec.leftBottomX - spec.leftTopX) * u) + 18f
            val rightX = w * (spec.rightTopX + (spec.rightBottomX - spec.rightTopX) * u) - 18f
            if (rightX <= leftX + 20f) continue
            val swim = ((sin(timeSec * (0.45f + f * 0.12f) * speed + f * 1.7f) + 1f) * 0.5f)
            val dir = if (cos(timeSec * (0.45f + f * 0.12f) * speed + f * 1.7f) >= 0f) 1f else -1f
            val fx = leftX + (rightX - leftX) * swim
            val fishLen = 11f + u * 10f
            // Subtle ripple ring around swimming fish
            val rr = ((timeSec * 0.8f + f * 0.4f) % 1f) * 20f + 8f
            drawOval(
                color = Color.White.copy(alpha = (1f - rr / 28f).coerceIn(0f, 0.42f)),
                topLeft = Offset(fx - rr, y - rr * 0.36f),
                size = Size(rr * 2f, rr * 0.72f),
                style = Stroke(1.4f)
            )
            // Fish silhouette + wagging tail
            val body = Path().apply {
                moveTo(fx + dir * fishLen * 0.55f, y)
                quadraticTo(fx, y - fishLen * 0.38f, fx - dir * fishLen * 0.45f, y)
                quadraticTo(fx, y + fishLen * 0.38f, fx + dir * fishLen * 0.55f, y)
                close()
            }
            drawPath(body, fishColors[f % fishColors.size].copy(alpha = 0.78f))
            val tailWag = sin(timeSec * 12f + f) * 4f
            val tail = Path().apply {
                moveTo(fx - dir * fishLen * 0.4f, y)
                lineTo(fx - dir * fishLen * 0.88f, y - 5f + tailWag)
                lineTo(fx - dir * fishLen * 0.88f, y + 5f + tailWag)
                close()
            }
            drawPath(tail, fishColors[f % fishColors.size].copy(alpha = 0.78f))
        }
    }
}

internal fun DrawScope.drawSwingingLanterns(pivots: List<Offset>, timeSec: Float, windScale: Float) {
    val w = size.width
    val h = size.height
    pivots.forEachIndexed { idx, pNorm ->
        val pivot = Offset(w * pNorm.x, h * pNorm.y)
        val swing = sin(timeSec * 1.4f + idx * 1.8f) * 9f * windScale
        rotate(degrees = swing, pivot = pivot) {
            drawLine(Color(0xAA4E342E), pivot, Offset(pivot.x, pivot.y + 34f), strokeWidth = 2.2f)
            val bulb = Offset(pivot.x, pivot.y + 42f)
            val glowPulse = 0.85f + 0.18f * sin(timeSec * 3.5f + idx)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x99FFF59D), Color(0x44FFB74D), Color.Transparent),
                    center = bulb,
                    radius = 52f * glowPulse
                ),
                radius = 52f * glowPulse,
                center = bulb
            )
            drawCircle(Color(0xFFFFF59D), radius = 7.5f, center = bulb)
        }
    }
}

internal fun DrawScope.drawFlickeringTorches(pivots: List<Offset>, timeSec: Float) {
    val w = size.width
    val h = size.height
    pivots.forEachIndexed { idx, pNorm ->
        val pos = Offset(w * pNorm.x, h * pNorm.y)
        val flick = 0.85f + 0.25f * sin(timeSec * 14f + idx * 2.4f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x99FFEB3B), Color(0x55FF9800), Color.Transparent),
                center = pos,
                radius = 38f * flick
            ),
            radius = 38f * flick,
            center = pos
        )
        drawCircle(Color(0xFFFFE082), radius = 5.5f * flick, center = Offset(pos.x + sin(timeSec * 19f + idx) * 1.8f, pos.y - 3f))
    }
}

internal fun DrawScope.drawGlowMushroomsPulse(timeSec: Float) {
    val w = size.width
    val h = size.height
    val spots = listOf(
        Offset(0.14f, 0.56f) to Color(0xFF4FC3F7),
        Offset(0.86f, 0.48f) to Color(0xFFFFB74D),
        Offset(0.24f, 0.34f) to Color(0xFFCE93D8),
        Offset(0.76f, 0.36f) to Color(0xFF80DEEA)
    )
    spots.forEachIndexed { i, (p, col) ->
        val pulse = 0.72f + 0.28f * sin(timeSec * 1.8f + i * 1.5f)
        val c = Offset(w * p.x, h * p.y)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(col.copy(alpha = 0.30f * pulse), Color.Transparent),
                center = c,
                radius = w * 0.16f * pulse
            ),
            radius = w * 0.16f * pulse,
            center = c
        )
    }
}

internal fun DrawScope.drawSwayingForegroundFlora(timeSec: Float, windScale: Float, accent: Color) {
    val w = size.width
    val h = size.height
    val bladeCount = 12
    for (i in 0 until bladeCount) {
        val bx = w * (0.04f + (i.toFloat() / (bladeCount - 1)) * 0.92f)
        val by = h * 0.96f
        val height = h * (0.048f + (i % 3) * 0.014f)
        val sway = sin(timeSec * 2.1f + i * 0.7f) * 14f * windScale
        val path = Path().apply {
            moveTo(bx, by)
            quadraticTo(bx + sway * 0.45f, by - height * 0.55f, bx + sway, by - height)
        }
        drawPath(path, accent.copy(alpha = 0.35f), style = Stroke(width = 3.2f, cap = StrokeCap.Round))
    }
}

internal fun DrawScope.drawFlyingBirds(timeSec: Float, speed: Float, count: Int) {
    val w = size.width
    val h = size.height
    for (i in 0 until count) {
        val travel = ((timeSec * (0.055f + i * 0.018f) * speed) + i * 0.31f) % 1.35f - 0.17f
        val bx = w * travel
        val by = h * (0.14f + (i % 3) * 0.085f) + sin(timeSec * 2.4f + i * 1.9f) * 12f
        val wingY = sin(timeSec * (9.5f + i * 1.1f)) * 9f
        val span = 12f + (i % 2) * 5f
        val path = Path().apply {
            moveTo(bx - span, by + wingY)
            quadraticTo(bx - span * 0.45f, by - 5f, bx, by)
            quadraticTo(bx + span * 0.45f, by - 5f, bx + span, by + wingY)
        }
        drawPath(path, Color(0xCC263238), style = Stroke(width = 2.4f, cap = StrokeCap.Round))
    }
}

internal fun DrawScope.drawButterfliesAndBees(timeSec: Float, speed: Float, hasBees: Boolean) {
    val w = size.width
    val h = size.height
    val colors = listOf(Color(0xFFFF80AB), Color(0xFFFFD54F), Color(0xFF4FC3F7), Color(0xFFCE93D8))
    for (i in 0..3) {
        val cx = w * (0.16f + ((i * 0.24f + sin(timeSec * 0.45f * speed + i * 1.7f) * 0.18f).coerceIn(0.06f, 0.94f)))
        val cy = h * (0.42f + (i % 3) * 0.14f + cos(timeSec * 0.85f * speed + i * 2.1f) * 0.09f)
        val flap = abs(sin(timeSec * (11f + i * 1.4f))) * 9f + 2f
        val col = colors[i % colors.size]
        drawOval(col.copy(alpha = 0.88f), Offset(cx - flap - 1f, cy - 6f), Size(flap, 11f))
        drawOval(col.copy(alpha = 0.88f), Offset(cx + 1f, cy - 6f), Size(flap, 11f))
        drawCircle(Color(0xFF4E342E), 2.1f, Offset(cx, cy))
    }
    if (hasBees) {
        for (b in 0..2) {
            val bx = w * (0.28f + b * 0.22f + sin(timeSec * 1.1f * speed + b * 2.6f) * 0.12f)
            val by = h * (0.50f + cos(timeSec * 1.9f * speed + b * 1.8f) * 0.08f)
            val wf = abs(sin(timeSec * 28f + b)) * 6f + 1.5f
            drawOval(Color(0xAAFFFFFF), Offset(bx - 5f, by - wf - 2f), Size(5f, wf))
            drawOval(Color(0xAAFFFFFF), Offset(bx + 1f, by - wf - 2f), Size(5f, wf))
            drawOval(Color(0xFFFFD600), Offset(bx - 5.5f, by - 3.5f), Size(11f, 7f))
            drawLine(Color(0xFF212121), Offset(bx - 1f, by - 3f), Offset(bx - 1f, by + 3f), strokeWidth = 1.6f)
            drawLine(Color(0xFF212121), Offset(bx + 2.5f, by - 3f), Offset(bx + 2.5f, by + 3f), strokeWidth = 1.6f)
        }
    }
}

internal fun DrawScope.drawForestBunny(timeSec: Float) {
    val w = size.width
    val h = size.height
    val hopCycle = (timeSec * 0.55f) % 1f
    val bx = w * (0.12f + 0.16f * ((sin(timeSec * 0.22f) + 1f) * 0.5f))
    val by = h * 0.78f - abs(sin(hopCycle * PI.toFloat())) * 14f
    // Cute tiny glowing forest creature silhouette
    drawCircle(Color(0xDDFFF8E1), radius = 9f, center = Offset(bx, by))
    drawCircle(Color(0xDDFFF8E1), radius = 6.5f, center = Offset(bx + 5f, by - 8f))
    drawOval(Color(0xDDFFF8E1), Offset(bx + 2f, by - 21f), Size(3.8f, 10f))
    drawOval(Color(0xDDFFF8E1), Offset(bx + 6f, by - 20f), Size(3.8f, 10f))
    drawCircle(Color(0xFF3E2723), 1.4f, Offset(bx + 8.5f, by - 9f))
}

internal fun DrawScope.drawEnvParticles(
    profile: EnvironmentProfile,
    seeds: List<EnvParticleSeed>,
    timeSec: Float,
    speed: Float,
    windScale: Float
) {
    val w = size.width
    val h = size.height
    val baseColor = profile.particleColor
    seeds.forEach { s ->
        when (profile.particleKind) {
            EnvParticleKind.FIREFLIES -> {
                val x = w * ((s.x0 + sin(timeSec * s.speedX * speed + s.phase) * 0.08f).coerceIn(0.02f, 0.98f))
                val y = h * ((s.y0 + cos(timeSec * s.speedY * speed + s.phase) * 0.06f).coerceIn(0.05f, 0.92f))
                val glow = 0.35f + 0.65f * ((sin(timeSec * 3.1f + s.phase) + 1f) * 0.5f)
                val r = size.minDimension * s.sizeNorm * 1.4f
                drawCircle(baseColor.copy(alpha = 0.25f * glow), r * 2.6f, Offset(x, y))
                drawCircle(Color(0xFFFFFFE0).copy(alpha = glow), r * 0.85f, Offset(x, y))
            }
            EnvParticleKind.SNOWFLAKES -> {
                val y = h * ((s.y0 + timeSec * (0.08f + s.speedY * 0.06f) * speed) % 1.08f - 0.04f)
                val x = w * ((s.x0 + timeSec * 0.04f * windScale + sin(timeSec * 1.8f + s.phase) * 0.035f) % 1.0f + 1.0f) % w
                val r = size.minDimension * s.sizeNorm
                drawCircle(Color.White.copy(alpha = 0.84f), r, Offset(x, y))
            }
            EnvParticleKind.SAND -> {
                val x = w * ((s.x0 + timeSec * (0.28f + s.speedX * 0.22f) * speed * windScale) % 1.1f - 0.05f)
                val y = h * ((s.y0 + sin(timeSec * 2.2f + s.phase) * 0.03f) % 1.0f)
                val len = 10f + s.sizeNorm * w * 3.2f
                drawLine(
                    baseColor.copy(alpha = 0.42f),
                    Offset(x, y),
                    Offset(x + len, y - 2.5f),
                    strokeWidth = 2.0f,
                    cap = StrokeCap.Round
                )
            }
            EnvParticleKind.MIST, EnvParticleKind.SPORES -> {
                val x = w * ((s.x0 + timeSec * 0.025f * windScale + sin(timeSec + s.phase) * 0.04f) % 1f + 1f) % w
                val y = h * ((s.y0 - timeSec * 0.03f * speed) % 1f + 1f) % h
                val r = size.minDimension * s.sizeNorm * 2.0f
                drawCircle(baseColor.copy(alpha = 0.24f), r, Offset(x, y))
            }
            EnvParticleKind.LEAVES, EnvParticleKind.PETALS, EnvParticleKind.BLOSSOMS -> {
                val y = h * ((s.y0 + timeSec * (0.065f + s.speedY * 0.055f) * speed) % 1.12f - 0.06f)
                val drift = (s.x0 + timeSec * 0.035f * windScale + sin(timeSec * 1.9f + s.phase) * 0.055f)
                val x = w * ((drift % 1f + 1f) % 1f)
                val rot = (timeSec * 90f + s.phase * 60f) % 360f
                val r = size.minDimension * s.sizeNorm * 1.45f
                rotate(degrees = rot, pivot = Offset(x, y)) {
                    drawOval(
                        color = baseColor.copy(alpha = 0.80f),
                        topLeft = Offset(x - r, y - r * 0.55f),
                        size = Size(r * 2f, r * 1.1f)
                    )
                }
            }
        }
    }
}
