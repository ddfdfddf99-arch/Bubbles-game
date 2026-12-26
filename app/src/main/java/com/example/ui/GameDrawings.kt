package com.example.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.game.BubbleColor
import com.example.game.BubbleKind
import com.example.game.CharacterMood
import com.example.game.WoodenBumper
import com.example.ui.theme.CyanProgressStart
import com.example.ui.theme.HoneyDeep
import com.example.ui.theme.HoneyGlow
import com.example.ui.theme.PotDark
import com.example.ui.theme.PotLight
import com.example.ui.theme.PotMid
import com.example.ui.theme.StarGold
import com.example.ui.theme.WoodBorder
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

fun DrawScope.drawGlossyBubble(
    center: Offset,
    radius: Float,
    color: BubbleColor,
    kind: BubbleKind,
    timeSec: Float,
    alpha: Float = 1f,
    drawSymbol: Boolean = true
) {
    when (kind) {
        BubbleKind.RAINBOW -> drawRainbowOrb(center, radius, timeSec, alpha)
        BubbleKind.BOMB_POWER -> drawFireBombOrb(center, radius, timeSec, alpha)
        BubbleKind.ROCKET_POWER -> drawRocketOrb(center, radius, timeSec, alpha)
        BubbleKind.BOMB_HAZARD -> drawHazardBomb(center, radius, timeSec, alpha)
        BubbleKind.BARREL_HAZARD -> drawPowderBarrel(center, radius, alpha)
        BubbleKind.EGG -> drawCrackedEgg(center, radius, color, alpha)
        BubbleKind.CHICK -> drawChickPod(center, radius, color, timeSec, alpha)
        BubbleKind.GOLDEN -> drawGoldenBubble(center, radius, timeSec, alpha)
        BubbleKind.STAR -> drawStarBubble(center, radius, timeSec, alpha)
        BubbleKind.NORMAL -> drawNormalBubble(center, radius, color, alpha, drawSymbol)
    }
}

private fun DrawScope.drawNormalBubble(
    center: Offset,
    radius: Float,
    color: BubbleColor,
    alpha: Float,
    drawSymbol: Boolean
) {
    // 1. Soft grounded ambient drop shadow
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color.Black.copy(alpha = 0.28f * alpha),
                0.68f to color.dark.copy(alpha = 0.24f * alpha),
                1.0f to Color.Transparent
            ),
            center = Offset(center.x, center.y + radius * 0.11f),
            radius = radius * 1.16f
        ),
        radius = radius * 1.16f,
        center = Offset(center.x, center.y + radius * 0.11f)
    )

    // 2. Multi-stop optical 3D glass sphere gradient
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = 0.94f * alpha),
                0.16f to color.light.copy(alpha = alpha),
                0.48f to color.mid.copy(alpha = alpha),
                0.84f to color.dark.copy(alpha = alpha),
                0.96f to color.dark.copy(alpha = 0.92f * alpha),
                1.0f to color.light.copy(alpha = 0.72f * alpha)
            ),
            center = Offset(center.x - radius * 0.30f, center.y - radius * 0.32f),
            radius = radius * 1.44f
        ),
        radius = radius,
        center = center
    )

    // 3. Subtle inner glass caustic ring for depth
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                0.76f to Color.Transparent,
                0.92f to Color.White.copy(alpha = 0.22f * alpha),
                1.0f to Color.Transparent
            ),
            center = center,
            radius = radius
        ),
        radius = radius * 0.96f,
        center = center
    )

    // 4. Inner emblem for instant visual charm & colorblind accessibility
    if (drawSymbol) {
        drawBubbleEmblem(center, radius, color, alpha)
    }

    // 5. Lower curved bounce reflection gradient
    drawArc(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                color.light.copy(alpha = 0.34f * alpha),
                Color.White.copy(alpha = 0.56f * alpha)
            ),
            startY = center.y + radius * 0.10f,
            endY = center.y + radius * 0.92f
        ),
        startAngle = 22f,
        sweepAngle = 122f,
        useCenter = false,
        topLeft = Offset(center.x - radius * 0.79f, center.y - radius * 0.78f),
        size = Size(radius * 1.58f, radius * 1.58f),
        style = Stroke(width = radius * 0.15f, cap = StrokeCap.Round)
    )

    // 6. Soft specular bloom halo + crisp top-left studio highlight
    withTransform({
        rotate(-35f, pivot = Offset(center.x - radius * 0.35f, center.y - radius * 0.38f))
    }) {
        drawOval(
            color = Color.White.copy(alpha = 0.26f * alpha),
            topLeft = Offset(center.x - radius * 0.62f, center.y - radius * 0.56f),
            size = Size(radius * 0.56f, radius * 0.34f)
        )
        drawOval(
            color = Color.White.copy(alpha = 0.88f * alpha),
            topLeft = Offset(center.x - radius * 0.54f, center.y - radius * 0.51f),
            size = Size(radius * 0.40f, radius * 0.22f)
        )
    }

    // 7. Dual micro-glint catchlights
    drawCircle(
        color = Color.White.copy(alpha = 0.80f * alpha),
        radius = radius * 0.085f,
        center = Offset(center.x - radius * 0.12f, center.y - radius * 0.57f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.62f * alpha),
        radius = radius * 0.042f,
        center = Offset(center.x - radius * 0.56f, center.y - radius * 0.14f)
    )

    // 8. Razor-sharp inner highlight bezel + dark-tinted outer rim
    drawCircle(
        color = Color.White.copy(alpha = 0.28f * alpha),
        radius = radius * 0.94f,
        center = center,
        style = Stroke(width = (radius * 0.032f).coerceAtLeast(0.8f))
    )
    drawCircle(
        color = color.dark.copy(alpha = 0.62f * alpha),
        radius = radius,
        center = center,
        style = Stroke(width = (radius * 0.062f).coerceAtLeast(1.1f))
    )
}

private fun DrawScope.drawBubbleEmblem(
    center: Offset,
    radius: Float,
    color: BubbleColor,
    alpha: Float
) {
    val c = color.iconColor.copy(alpha = 0.42f * alpha)
    when (color) {
        BubbleColor.RED -> {
            // 4-petal flower
            val r = radius * 0.22f
            for (i in 0..3) {
                val a = (i * 90.0 + 45.0) * PI / 180.0
                drawCircle(
                    color = c,
                    radius = r,
                    center = Offset(
                        center.x + cos(a).toFloat() * radius * 0.22f,
                        center.y + sin(a).toFloat() * radius * 0.22f
                    )
                )
            }
            drawCircle(color = color.light.copy(alpha = 0.4f * alpha), radius = r * 0.5f, center = center)
        }
        BubbleColor.YELLOW -> {
            // 6-petal daisy
            val r = radius * 0.17f
            for (i in 0..5) {
                val a = (i * 60.0) * PI / 180.0
                drawCircle(
                    color = c,
                    radius = r,
                    center = Offset(
                        center.x + cos(a).toFloat() * radius * 0.25f,
                        center.y + sin(a).toFloat() * radius * 0.25f
                    )
                )
            }
            drawCircle(color = color.light.copy(alpha = 0.5f * alpha), radius = r * 0.7f, center = center)
        }
        BubbleColor.GREEN -> {
            // Curved leaf with center vein
            val p = Path().apply {
                moveTo(center.x - radius * 0.34f, center.y + radius * 0.26f)
                quadraticTo(center.x - radius * 0.16f, center.y - radius * 0.38f, center.x + radius * 0.34f, center.y - radius * 0.28f)
                quadraticTo(center.x + radius * 0.22f, center.y + radius * 0.36f, center.x - radius * 0.34f, center.y + radius * 0.26f)
                close()
            }
            drawPath(p, color = c)
            drawLine(
                color = color.light.copy(alpha = 0.38f * alpha),
                start = Offset(center.x - radius * 0.28f, center.y + radius * 0.22f),
                end = Offset(center.x + radius * 0.26f, center.y - radius * 0.22f),
                strokeWidth = radius * 0.06f,
                cap = StrokeCap.Round
            )
        }
        BubbleColor.BLUE -> {
            // 3-leaf clover
            val r = radius * 0.2f
            val angles = listOf(-90.0, 30.0, 150.0)
            for (deg in angles) {
                val a = deg * PI / 180.0
                drawCircle(
                    color = c,
                    radius = r,
                    center = Offset(
                        center.x + cos(a).toFloat() * radius * 0.2f,
                        center.y + sin(a).toFloat() * radius * 0.2f - radius * 0.03f
                    )
                )
            }
            drawLine(
                color = c,
                start = Offset(center.x, center.y + radius * 0.08f),
                end = Offset(center.x - radius * 0.08f, center.y + radius * 0.42f),
                strokeWidth = radius * 0.11f,
                cap = StrokeCap.Round
            )
        }
        BubbleColor.PURPLE -> {
            // Cute butterfly
            drawOval(
                color = c,
                topLeft = Offset(center.x - radius * 0.42f, center.y - radius * 0.28f),
                size = Size(radius * 0.38f, radius * 0.34f)
            )
            drawOval(
                color = c,
                topLeft = Offset(center.x + radius * 0.04f, center.y - radius * 0.28f),
                size = Size(radius * 0.38f, radius * 0.34f)
            )
            drawOval(
                color = c,
                topLeft = Offset(center.x - radius * 0.30f, center.y + radius * 0.02f),
                size = Size(radius * 0.28f, radius * 0.28f)
            )
            drawOval(
                color = c,
                topLeft = Offset(center.x + radius * 0.02f, center.y + radius * 0.02f),
                size = Size(radius * 0.28f, radius * 0.28f)
            )
        }
    }
}

private fun DrawScope.drawCrackedEgg(
    center: Offset,
    radius: Float,
    color: BubbleColor,
    alpha: Float
) {
    val eggW = radius * 1.72f
    val eggH = radius * 1.98f
    val tl = Offset(center.x - eggW / 2f, center.y - eggH / 2f)

    // Soft pastel egg fill
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = alpha), color.light.copy(alpha = alpha), color.mid.copy(alpha = alpha)),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.32f),
            radius = radius * 1.5f
        ),
        topLeft = tl,
        size = Size(eggW, eggH)
    )

    // Cute speckles
    drawCircle(color.dark.copy(alpha = 0.48f * alpha), radius * 0.12f, Offset(center.x - radius * 0.35f, center.y - radius * 0.38f))
    drawCircle(color.dark.copy(alpha = 0.42f * alpha), radius * 0.09f, Offset(center.x + radius * 0.28f, center.y - radius * 0.48f))
    drawCircle(color.dark.copy(alpha = 0.42f * alpha), radius * 0.11f, Offset(center.x - radius * 0.24f, center.y + radius * 0.46f))
    drawCircle(color.dark.copy(alpha = 0.42f * alpha), radius * 0.08f, Offset(center.x + radius * 0.32f, center.y + radius * 0.35f))

    // Zigzag shell crack
    val crack = Path().apply {
        moveTo(center.x - eggW * 0.46f, center.y + radius * 0.05f)
        lineTo(center.x - radius * 0.35f, center.y - radius * 0.14f)
        lineTo(center.x - radius * 0.05f, center.y + radius * 0.14f)
        lineTo(center.x + radius * 0.25f, center.y - radius * 0.12f)
        lineTo(center.x + eggW * 0.46f, center.y + radius * 0.10f)
    }
    drawPath(crack, color = WoodBorder.copy(alpha = 0.72f * alpha), style = Stroke(width = radius * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Specular shine
    drawOval(
        color = Color.White.copy(alpha = 0.72f * alpha),
        topLeft = Offset(center.x - radius * 0.46f, center.y - radius * 0.72f),
        size = Size(radius * 0.36f, radius * 0.22f)
    )
    drawOval(
        color = color.dark.copy(alpha = 0.65f * alpha),
        topLeft = tl,
        size = Size(eggW, eggH),
        style = Stroke(width = (radius * 0.08f).coerceAtLeast(1.4f))
    )
}

private fun DrawScope.drawChickPod(
    center: Offset,
    radius: Float,
    color: BubbleColor,
    timeSec: Float,
    alpha: Float
) {
    // Glowing outer hex badge
    val hex = Path().apply {
        for (i in 0..5) {
            val a = (i * 60.0 - 30.0) * PI / 180.0
            val hx = center.x + cos(a).toFloat() * radius * 1.18f
            val hy = center.y + sin(a).toFloat() * radius * 1.18f
            if (i == 0) moveTo(hx, hy) else lineTo(hx, hy)
        }
        close()
    }
    drawPath(hex, color = color.mid.copy(alpha = 0.92f * alpha))
    drawPath(hex, color = Color.White.copy(alpha = 0.85f * alpha), style = Stroke(width = radius * 0.12f))

    // Inner bouncy chick
    val bob = sin(timeSec * 5f + center.x * 0.1f) * radius * 0.06f
    val cCenter = Offset(center.x, center.y + bob)

    // Chick body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF59D), Color(0xFFFFD54F), Color(0xFFFFA000)),
            center = Offset(cCenter.x - radius * 0.18f, cCenter.y - radius * 0.2f),
            radius = radius * 0.95f
        ),
        radius = radius * 0.66f,
        center = cCenter
    )
    // Cute tuft on head
    drawCircle(Color(0xFFFFD54F), radius * 0.16f, Offset(cCenter.x - radius * 0.08f, cCenter.y - radius * 0.65f))
    drawCircle(Color(0xFFFFE082), radius * 0.14f, Offset(cCenter.x + radius * 0.12f, cCenter.y - radius * 0.62f))
    // Big sparkling eyes
    drawCircle(Color(0xFF2B1B10), radius * 0.12f, Offset(cCenter.x - radius * 0.22f, cCenter.y - radius * 0.10f))
    drawCircle(Color(0xFF2B1B10), radius * 0.12f, Offset(cCenter.x + radius * 0.22f, cCenter.y - radius * 0.10f))
    drawCircle(Color.White, radius * 0.048f, Offset(cCenter.x - radius * 0.25f, cCenter.y - radius * 0.14f))
    drawCircle(Color.White, radius * 0.048f, Offset(cCenter.x + radius * 0.19f, cCenter.y - radius * 0.14f))
    // Rosy cheeks
    drawCircle(Color(0xFFFF8A80).copy(alpha = 0.7f), radius * 0.1f, Offset(cCenter.x - radius * 0.36f, cCenter.y + radius * 0.12f))
    drawCircle(Color(0xFFFF8A80).copy(alpha = 0.7f), radius * 0.1f, Offset(cCenter.x + radius * 0.36f, cCenter.y + radius * 0.12f))
    // Orange beak
    val beak = Path().apply {
        moveTo(cCenter.x - radius * 0.13f, cCenter.y + radius * 0.06f)
        lineTo(cCenter.x + radius * 0.13f, cCenter.y + radius * 0.06f)
        lineTo(cCenter.x, cCenter.y + radius * 0.25f)
        close()
    }
    drawPath(beak, Color(0xFFFF6F00))

    // Translucent bubble shell over the chick
    drawCircle(
        color = Color.White.copy(alpha = 0.22f * alpha),
        radius = radius * 0.90f,
        center = center,
        style = Stroke(width = radius * 0.08f)
    )
    drawOval(
        color = Color.White.copy(alpha = 0.6f * alpha),
        topLeft = Offset(center.x - radius * 0.56f, center.y - radius * 0.64f),
        size = Size(radius * 0.34f, radius * 0.20f)
    )
}

private fun DrawScope.drawRainbowOrb(
    center: Offset,
    radius: Float,
    timeSec: Float,
    alpha: Float
) {
    rotate(timeSec * 65f, pivot = center) {
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    Color(0xFFFF4D6D), Color(0xFFFFD52E), Color(0xFF4ADE80),
                    Color(0xFF00D2FF), Color(0xFFA855F7), Color(0xFFFF4D6D)
                ),
                center = center
            ),
            radius = radius,
            center = center,
            alpha = alpha
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.85f * alpha), Color.Transparent),
            center = Offset(center.x - radius * 0.3f, center.y - radius * 0.32f),
            radius = radius * 0.9f
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.9f * alpha),
        radius = radius,
        center = center,
        style = Stroke(width = (radius * 0.1f).coerceAtLeast(2f))
    )
}

private fun DrawScope.drawFireBombOrb(
    center: Offset,
    radius: Float,
    timeSec: Float,
    alpha: Float
) {
    val pulse = 1f + sin(timeSec * 12f) * 0.07f
    drawCircle(
        color = Color(0xFFFF8F00).copy(alpha = 0.35f * alpha),
        radius = radius * 1.24f * pulse,
        center = center
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFF8D), Color(0xFFFF9100), Color(0xFFD50000), Color(0xFF4A0000)),
            center = Offset(center.x, center.y - radius * 0.15f),
            radius = radius * 1.15f
        ),
        radius = radius,
        center = center,
        alpha = alpha
    )
    drawCircle(
        color = StarGold.copy(alpha = 0.9f * alpha),
        radius = radius * 0.45f,
        center = center,
        style = Stroke(width = radius * 0.14f)
    )
    drawCircle(Color.White.copy(alpha = 0.85f * alpha), radius * 0.14f, Offset(center.x - radius * 0.32f, center.y - radius * 0.34f))
}

private fun DrawScope.drawRocketOrb(
    center: Offset,
    radius: Float,
    timeSec: Float,
    alpha: Float
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFE0F7FA), CyanProgressStart, Color(0xFF01579B)),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
            radius = radius * 1.3f
        ),
        radius = radius,
        center = center,
        alpha = alpha
    )
    // Left & right arrows showing horizontal clear
    val wingW = radius * 0.65f
    val leftArrow = Path().apply {
        moveTo(center.x - wingW, center.y)
        lineTo(center.x - radius * 0.16f, center.y - radius * 0.34f)
        lineTo(center.x - radius * 0.16f, center.y + radius * 0.34f)
        close()
    }
    val rightArrow = Path().apply {
        moveTo(center.x + wingW, center.y)
        lineTo(center.x + radius * 0.16f, center.y - radius * 0.34f)
        lineTo(center.x + radius * 0.16f, center.y + radius * 0.34f)
        close()
    }
    val glow = 0.82f + 0.18f * sin(timeSec * 10f)
    drawPath(leftArrow, Color.White.copy(alpha = glow * alpha))
    drawPath(rightArrow, Color.White.copy(alpha = glow * alpha))
    drawCircle(Color.White.copy(alpha = 0.85f * alpha), radius, center, style = Stroke(width = radius * 0.08f))
}

private fun DrawScope.drawGoldenBubble(
    center: Offset,
    radius: Float,
    timeSec: Float,
    alpha: Float
) {
    val pulse = 1f + sin(timeSec * 5.2f) * 0.06f
    // Warm outer golden halo
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFFFFE57F).copy(alpha = 0.45f * alpha),
                0.65f to Color(0xFFFFB300).copy(alpha = 0.24f * alpha),
                1.0f to Color.Transparent
            ),
            center = center,
            radius = radius * 1.38f * pulse
        ),
        radius = radius * 1.38f * pulse,
        center = center
    )

    // Metallic 3D gold sphere
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFFFFFFFF).copy(alpha = 0.96f * alpha),
                0.20f to Color(0xFFFFF59D).copy(alpha = alpha),
                0.52f to Color(0xFFFFCA28).copy(alpha = alpha),
                0.85f to Color(0xFFE68900).copy(alpha = alpha),
                1.0f to Color(0xFF9C5400).copy(alpha = alpha)
            ),
            center = Offset(center.x - radius * 0.30f, center.y - radius * 0.32f),
            radius = radius * 1.42f
        ),
        radius = radius,
        center = center
    )

    // Inner gleaming coin ring
    drawCircle(
        color = Color(0xFFFFF8E1).copy(alpha = 0.65f * alpha),
        radius = radius * 0.72f,
        center = center,
        style = Stroke(width = (radius * 0.07f).coerceAtLeast(1.3f))
    )

    // Rotating subtle gold sparkle crown/diamond emblem
    withTransform({
        rotate(sin(timeSec * 2.4f) * 8f, pivot = center)
    }) {
        val crown = Path().apply {
            moveTo(center.x - radius * 0.36f, center.y + radius * 0.20f)
            lineTo(center.x - radius * 0.42f, center.y - radius * 0.14f)
            lineTo(center.x - radius * 0.16f, center.y + radius * 0.02f)
            lineTo(center.x, center.y - radius * 0.28f)
            lineTo(center.x + radius * 0.16f, center.y + radius * 0.02f)
            lineTo(center.x + radius * 0.42f, center.y - radius * 0.14f)
            lineTo(center.x + radius * 0.36f, center.y + radius * 0.20f)
            close()
        }
        drawPath(crown, color = Color(0xFF7B3F00).copy(alpha = 0.48f * alpha))
        drawPath(
            path = crown,
            color = Color(0xFFFFFDE7).copy(alpha = 0.94f * alpha),
            style = Stroke(width = (radius * 0.055f).coerceAtLeast(1.1f), join = StrokeJoin.Round)
        )
    }

    // Specular oval highlight + sparkle dot
    withTransform({
        rotate(-35f, pivot = Offset(center.x - radius * 0.34f, center.y - radius * 0.36f))
    }) {
        drawOval(
            color = Color.White.copy(alpha = 0.90f * alpha),
            topLeft = Offset(center.x - radius * 0.54f, center.y - radius * 0.50f),
            size = Size(radius * 0.42f, radius * 0.21f)
        )
    }
    val twinkle = 0.55f + 0.45f * sin(timeSec * 8f)
    drawCircle(
        color = Color.White.copy(alpha = twinkle * alpha),
        radius = radius * 0.11f,
        center = Offset(center.x + radius * 0.42f, center.y - radius * 0.42f)
    )

    // Razor-sharp amber rim
    drawCircle(
        color = Color(0xFF7B3F00).copy(alpha = 0.72f * alpha),
        radius = radius,
        center = center,
        style = Stroke(width = (radius * 0.07f).coerceAtLeast(1.3f))
    )
}

private fun DrawScope.drawStarBubble(
    center: Offset,
    radius: Float,
    timeSec: Float,
    alpha: Float
) {
    val pulse = 1f + sin(timeSec * 6.0f) * 0.07f
    // Luminous starlight aura
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFF80DEEA).copy(alpha = 0.42f * alpha),
                0.60f to Color(0xFFFFD54F).copy(alpha = 0.25f * alpha),
                1.0f to Color.Transparent
            ),
            center = center,
            radius = radius * 1.42f * pulse
        ),
        radius = radius * 1.42f * pulse,
        center = center
    )

    // Royal crystal sapphire-teal glass sphere
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFFFFFFFF).copy(alpha = 0.94f * alpha),
                0.20f to Color(0xFFB3E5FC).copy(alpha = alpha),
                0.55f to Color(0xFF0288D1).copy(alpha = alpha),
                0.88f to Color(0xFF1A237E).copy(alpha = alpha),
                1.0f to Color(0xFF80DEEA).copy(alpha = 0.85f * alpha)
            ),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.30f),
            radius = radius * 1.42f
        ),
        radius = radius,
        center = center
    )

    // Spinning 5-point golden star emblem in the center
    withTransform({
        rotate((timeSec * 28f) % 360f, pivot = center)
    }) {
        val starPath = Path()
        val outerR = radius * 0.56f
        val innerR = radius * 0.25f
        for (i in 0 until 10) {
            val a = (-90.0 + i * 36.0) * PI / 180.0
            val r = if (i % 2 == 0) outerR else innerR
            val px = center.x + cos(a).toFloat() * r
            val py = center.y + sin(a).toFloat() * r
            if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
        }
        starPath.close()
        drawPath(
            path = starPath,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFFFFEE58), Color(0xFFFFA000)),
                center = Offset(center.x - radius * 0.08f, center.y - radius * 0.08f),
                radius = outerR * 1.2f
            ),
            alpha = alpha
        )
        drawPath(
            path = starPath,
            color = Color(0xFFFFF8E1).copy(alpha = 0.95f * alpha),
            style = Stroke(width = (radius * 0.05f).coerceAtLeast(1.0f), join = StrokeJoin.Round)
        )
    }

    // Glossy specular oval
    withTransform({
        rotate(-35f, pivot = Offset(center.x - radius * 0.35f, center.y - radius * 0.37f))
    }) {
        drawOval(
            color = Color.White.copy(alpha = 0.78f * alpha),
            topLeft = Offset(center.x - radius * 0.54f, center.y - radius * 0.50f),
            size = Size(radius * 0.38f, radius * 0.20f)
        )
    }

    // Dual-glow precision bezel
    drawCircle(
        color = StarGold.copy(alpha = 0.85f * alpha),
        radius = radius,
        center = center,
        style = Stroke(width = (radius * 0.075f).coerceAtLeast(1.4f))
    )
}

private fun DrawScope.drawHazardBomb(
    center: Offset,
    radius: Float,
    timeSec: Float,
    alpha: Float
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF90A4AE), Color(0xFF37474F), Color(0xFF102027)),
            center = Offset(center.x - radius * 0.3f, center.y - radius * 0.3f),
            radius = radius * 1.3f
        ),
        radius = radius * 0.92f,
        center = center,
        alpha = alpha
    )
    // Cap + fuse
    drawRect(
        color = Color(0xFF546E7A),
        topLeft = Offset(center.x - radius * 0.24f, center.y - radius * 1.04f),
        size = Size(radius * 0.48f, radius * 0.22f)
    )
    drawLine(
        color = Color(0xFFD7CCC8),
        start = Offset(center.x, center.y - radius * 1.04f),
        end = Offset(center.x + radius * 0.24f, center.y - radius * 1.24f),
        strokeWidth = radius * 0.10f,
        cap = StrokeCap.Round
    )
    val sparkR = radius * (0.14f + 0.06f * sin(timeSec * 18f))
    drawCircle(StarGold, sparkR, Offset(center.x + radius * 0.26f, center.y - radius * 1.26f))
    drawOval(
        color = Color.White.copy(alpha = 0.55f * alpha),
        topLeft = Offset(center.x - radius * 0.48f, center.y - radius * 0.48f),
        size = Size(radius * 0.32f, radius * 0.18f)
    )
}

private fun DrawScope.drawPowderBarrel(
    center: Offset,
    radius: Float,
    alpha: Float
) {
    val w = radius * 1.56f
    val h = radius * 1.72f
    val tl = Offset(center.x - w / 2f, center.y - h / 2f)

    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF6D4C41), Color(0xFFBC6C25), Color(0xFF8D5524), Color(0xFF5D4037)),
            startX = tl.x,
            endX = tl.x + w
        ),
        topLeft = tl,
        size = Size(w, h),
        cornerRadius = CornerRadius(radius * 0.42f, radius * 0.42f),
        alpha = alpha
    )
    // Iron bands
    drawRect(Color(0xFF455A64), Offset(tl.x, center.y - radius * 0.48f), Size(w, radius * 0.18f))
    drawRect(Color(0xFF455A64), Offset(tl.x, center.y + radius * 0.30f), Size(w, radius * 0.18f))
    // Explosive X mark
    drawLine(Color(0xFF3E2723), Offset(center.x - radius * 0.24f, center.y - radius * 0.18f), Offset(center.x + radius * 0.24f, center.y + radius * 0.22f), strokeWidth = radius * 0.11f, cap = StrokeCap.Round)
    drawLine(Color(0xFF3E2723), Offset(center.x + radius * 0.24f, center.y - radius * 0.18f), Offset(center.x - radius * 0.24f, center.y + radius * 0.22f), strokeWidth = radius * 0.11f, cap = StrokeCap.Round)
    drawRoundRect(
        color = WoodBorder.copy(alpha = 0.7f),
        topLeft = tl,
        size = Size(w, h),
        cornerRadius = CornerRadius(radius * 0.42f, radius * 0.42f),
        style = Stroke(width = (radius * 0.08f).coerceAtLeast(1.4f))
    )
}

fun DrawScope.drawWoodenBumper(
    bumper: WoodenBumper,
    boardLeft: Float,
    boardTop: Float,
    boardWidth: Float
) {
    val x1 = boardLeft + bumper.x1 * boardWidth
    val y1 = boardTop + bumper.y1 * boardWidth
    val x2 = boardLeft + bumper.x2 * boardWidth
    val y2 = boardTop + bumper.y2 * boardWidth
    val len = hypot(x2 - x1, y2 - y1)
    val thick = bumper.thicknessNorm * boardWidth
    val angleDeg = (atan2(y2 - y1, x2 - x1) * 180.0 / PI).toFloat()

    withTransform({
        translate(left = x1, top = y1)
        rotate(degrees = angleDeg, pivot = Offset.Zero)
    }) {
        // Drop shadow
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.26f),
            topLeft = Offset(0f, -thick / 2f + 4f),
            size = Size(len, thick),
            cornerRadius = CornerRadius(thick * 0.25f, thick * 0.25f)
        )
        // Main wood body
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFE09F46), Color(0xFFB56A1E), Color(0xFF7D430C)),
                startY = -thick / 2f,
                endY = thick / 2f
            ),
            topLeft = Offset(0f, -thick / 2f),
            size = Size(len, thick),
            cornerRadius = CornerRadius(thick * 0.25f, thick * 0.25f)
        )
        // Metal straps & rivets every ~thick * 2.2
        val step = (thick * 2.2f).coerceAtLeast(24f)
        var sx = step * 0.5f
        while (sx < len - step * 0.2f) {
            drawRect(
                color = Color(0xFFB0BEC5),
                topLeft = Offset(sx - 5f, -thick / 2f),
                size = Size(10f, thick)
            )
            drawCircle(Color(0xFF455A64), 2.8f, Offset(sx, -thick * 0.24f))
            drawCircle(Color(0xFF455A64), 2.8f, Offset(sx, thick * 0.24f))
            sx += step
        }
        // Border
        drawRoundRect(
            color = WoodBorder,
            topLeft = Offset(0f, -thick / 2f),
            size = Size(len, thick),
            cornerRadius = CornerRadius(thick * 0.25f, thick * 0.25f),
            style = Stroke(width = 2.4f)
        )
    }
}

fun DrawScope.drawHoneyPots(
    boardLeft: Float,
    potTopY: Float,
    boardWidth: Float,
    potHeight: Float,
    bounces: List<Float>
) {
    val potW = boardWidth / 5f
    val labels = listOf("50", "100", "250", "100", "50")
    for (i in 0..4) {
        val bounce = bounces.getOrElse(i) { 0f }
        val lift = sin(bounce * PI.toFloat()) * potHeight * 0.14f
        val cx = boardLeft + (i + 0.5f) * potW
        val w = potW * 0.94f
        val h = potHeight * 0.92f
        val topY = potTopY - lift

        // Pot body
        val potPath = Path().apply {
            moveTo(cx - w * 0.42f, topY + h * 0.16f)
            quadraticTo(cx - w * 0.55f, topY + h * 0.62f, cx - w * 0.38f, topY + h)
            lineTo(cx + w * 0.38f, topY + h)
            quadraticTo(cx + w * 0.55f, topY + h * 0.62f, cx + w * 0.42f, topY + h * 0.16f)
            close()
        }
        drawPath(
            potPath,
            brush = Brush.horizontalGradient(
                colors = listOf(PotDark, PotLight, PotMid, PotDark),
                startX = cx - w * 0.5f,
                endX = cx + w * 0.5f
            )
        )
        drawPath(potPath, color = WoodBorder, style = Stroke(width = 2.4f))

        // Vertical wood stave lines
        drawLine(PotDark.copy(alpha = 0.5f), Offset(cx - w * 0.18f, topY + h * 0.25f), Offset(cx - w * 0.16f, topY + h * 0.96f), 2f)
        drawLine(PotDark.copy(alpha = 0.5f), Offset(cx + w * 0.18f, topY + h * 0.25f), Offset(cx + w * 0.16f, topY + h * 0.96f), 2f)

        // Glowing honey rim
        drawOval(
            color = if (i == 2) Color(0xFFFFEA61) else HoneyGlow,
            topLeft = Offset(cx - w * 0.42f, topY),
            size = Size(w * 0.84f, h * 0.30f)
        )
        drawOval(
            color = HoneyDeep,
            topLeft = Offset(cx - w * 0.35f, topY + h * 0.05f),
            size = Size(w * 0.70f, h * 0.19f)
        )
        drawOval(
            color = WoodBorder,
            topLeft = Offset(cx - w * 0.42f, topY),
            size = Size(w * 0.84f, h * 0.30f),
            style = Stroke(width = 2.2f)
        )
        // Small center gem dot for the 250 jackpot pot
        if (i == 2) {
            drawCircle(
                color = StarGold.copy(alpha = 0.4f + bounce * 0.4f),
                radius = w * 0.2f,
                center = Offset(cx, topY + h * 0.58f)
            )
        }
        // Avoid unused warning
        @Suppress("UNUSED_VARIABLE")
        val _lbl = labels[i]
    }
}

/**
 * Cute original animated Mother Hen mascot wearing blue denim overalls!
 */
fun DrawScope.drawMotherHen(
    baseCenter: Offset,
    scale: Float,
    mood: CharacterMood,
    timeSec: Float,
    vocalState: com.example.game.HenVocalState = com.example.game.HenVocalState()
) {
    val speakBounce = if (vocalState.isHenSpeaking) -vocalState.beakOpen * 6f * scale else 0f
    val bob = speakBounce + when (mood) {
        CharacterMood.WIN, CharacterMood.EXCITED -> -kotlin.math.abs(sin(timeSec * 8f)) * 18f * scale
        CharacterMood.HAPPY -> -kotlin.math.abs(sin(timeSec * 6f)) * 10f * scale
        CharacterMood.LOSE -> 6f * scale
        else -> sin(timeSec * 2.8f) * 3.5f * scale
    }
    val sway = vocalState.headTiltDeg + when (mood) {
        CharacterMood.WIN -> sin(timeSec * 7f) * 5f
        CharacterMood.LOSE -> -6f
        else -> sin(timeSec * 1.6f) * 1.8f
    }
    val blink = (timeSec % 4.2f) > 4.05f
    val happyEyes = (mood == CharacterMood.WIN) || (vocalState.isHenSpeaking && vocalState.happyEyes)

    withTransform({
        translate(left = baseCenter.x, top = baseCenter.y + bob)
        rotate(sway, pivot = Offset.Zero)
    }) {
        val s = scale

        // Tail feathers
        drawOval(Color(0xFFFFF5F8), Offset(-58f * s, -48f * s), Size(38f * s, 26f * s))
        drawOval(Color.White, Offset(-64f * s, -62f * s), Size(34f * s, 24f * s))
        drawOval(Color(0xFF472005).copy(alpha = 0.25f), Offset(-58f * s, -48f * s), Size(38f * s, 26f * s), style = Stroke(2f * s))

        // Feet
        drawOval(Color(0xFFFF8F00), Offset(-26f * s, -8f * s), Size(22f * s, 10f * s))
        drawOval(Color(0xFFFF8F00), Offset(4f * s, -8f * s), Size(22f * s, 10f * s))

        // Soft chubby pink-and-white body
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0xFFFFF0F5), Color(0xFFFCE4EC)),
                center = Offset(-8f * s, -66f * s),
                radius = 58f * s
            ),
            topLeft = Offset(-42f * s, -104f * s),
            size = Size(84f * s, 96f * s)
        )
        drawOval(
            color = Color(0xFF5A3B22).copy(alpha = 0.55f),
            topLeft = Offset(-42f * s, -104f * s),
            size = Size(84f * s, 96f * s),
            style = Stroke(2.2f * s)
        )

        // Blue denim overalls
        val overalls = Path().apply {
            moveTo(-36f * s, -54f * s)
            lineTo(36f * s, -54f * s)
            quadraticTo(42f * s, -12f * s, 22f * s, -8f * s)
            lineTo(-22f * s, -8f * s)
            quadraticTo(-42f * s, -12f * s, -36f * s, -54f * s)
            close()
        }
        drawPath(
            overalls,
            brush = Brush.verticalGradient(listOf(Color(0xFF42A5F5), Color(0xFF1565C0)))
        )
        drawPath(overalls, Color(0xFF0D47A1), style = Stroke(2.2f * s))
        // Straps & pocket
        drawRect(Color(0xFF1E88E5), Offset(-24f * s, -74f * s), Size(9f * s, 24f * s))
        drawRect(Color(0xFF1E88E5), Offset(15f * s, -74f * s), Size(9f * s, 24f * s))
        drawCircle(Color(0xFFFFCA28), 3.6f * s, Offset(-19.5f * s, -52f * s))
        drawCircle(Color(0xFFFFCA28), 3.6f * s, Offset(19.5f * s, -52f * s))
        drawRoundRect(
            color = Color(0xFFFFD54F),
            topLeft = Offset(-13f * s, -42f * s),
            size = Size(26f * s, 18f * s),
            cornerRadius = CornerRadius(5f * s, 5f * s)
        )

        // Right cheering wing synced with voice flap
        val vocalWing = vocalState.wingFlap * -28f
        val wingAngle = vocalWing + when (mood) {
            CharacterMood.WIN, CharacterMood.EXCITED -> -58f + sin(timeSec * 14f) * 18f
            CharacterMood.HAPPY -> -42f + sin(timeSec * 10f) * 10f
            CharacterMood.LOSE -> 22f
            else -> -12f + sin(timeSec * 3f) * 5f
        }
        withTransform({
            rotate(wingAngle, pivot = Offset(30f * s, -72f * s))
        }) {
            drawOval(Color(0xFFFFF5F8), Offset(24f * s, -98f * s), Size(28f * s, 44f * s))
            drawOval(Color(0xFF5A3B22).copy(alpha = 0.5f), Offset(24f * s, -98f * s), Size(28f * s, 44f * s), style = Stroke(2f * s))
        }

        // Red scarf
        val scarf = Path().apply {
            moveTo(-26f * s, -78f * s)
            quadraticTo(0f, -60f * s, 26f * s, -78f * s)
            lineTo(20f * s, -86f * s)
            quadraticTo(0f, -76f * s, -20f * s, -86f * s)
            close()
        }
        drawPath(scarf, Color(0xFFE53935))

        // Head subtly tilted when clucking
        withTransform({
            rotate(vocalState.headTiltDeg * 0.7f, pivot = Offset(0f, -86f * s))
        }) {
            // Soft pink-white head
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, Color(0xFFFFF2F6)),
                    center = Offset(-4f * s, -116f * s),
                    radius = 36f * s
                ),
                radius = 30f * s,
                center = Offset(0f, -110f * s)
            )
            drawCircle(Color(0xFF5A3B22).copy(alpha = 0.55f), 30f * s, Offset(0f, -110f * s), style = Stroke(2.2f * s))

            // Red comb on top
            drawCircle(Color(0xFFE53935), 11f * s, Offset(-9f * s, -140f * s))
            drawCircle(Color(0xFFEF5350), 13f * s, Offset(2f * s, -145f * s))
            drawCircle(Color(0xFFD32F2F), 10f * s, Offset(13f * s, -138f * s))

            // Wattle
            drawCircle(Color(0xFFE53935), 6.5f * s, Offset(-5f * s, -92f * s))
            drawCircle(Color(0xFFD32F2F), 6.5f * s, Offset(5f * s, -92f * s))

            // Big sparkling green cartoon eyes!
            if (blink || happyEyes) {
                drawArc(Color(0xFF1B5E20), 180f, 180f, false, Offset(-17f * s, -121f * s), Size(12f * s, 9f * s), style = Stroke(2.8f * s, cap = StrokeCap.Round))
                drawArc(Color(0xFF1B5E20), 180f, 180f, false, Offset(5f * s, -121f * s), Size(12f * s, 9f * s), style = Stroke(2.8f * s, cap = StrokeCap.Round))
            } else {
                // Big green iris + dark pupil + sparkle highlight
                drawCircle(Color(0xFF2E7D32), 6.6f * s, Offset(-11f * s, -116f * s))
                drawCircle(Color(0xFF2E7D32), 6.6f * s, Offset(11f * s, -116f * s))
                drawCircle(Color(0xFF66BB6A), 4.4f * s, Offset(-11f * s, -116f * s))
                drawCircle(Color(0xFF66BB6A), 4.4f * s, Offset(11f * s, -116f * s))
                drawCircle(Color(0xFF1B2E1E), 2.8f * s, Offset(-11f * s, -116f * s))
                drawCircle(Color(0xFF1B2E1E), 2.8f * s, Offset(11f * s, -116f * s))
                drawCircle(Color.White, 2.2f * s, Offset(-13f * s, -118f * s))
                drawCircle(Color.White, 2.2f * s, Offset(9f * s, -118f * s))
            }

            // Soft rosy cheeks
            drawCircle(Color(0xFFFF80AB).copy(alpha = 0.65f), 6f * s, Offset(-20f * s, -106f * s))
            drawCircle(Color(0xFFFF80AB).copy(alpha = 0.65f), 6f * s, Offset(20f * s, -106f * s))

            // Synchronized animated opening/closing yellow beak!
            val openAmt = vocalState.beakOpen.coerceIn(0f, 1f) * 9f * s
            if (openAmt > 1.2f * s) {
                // Open mouth dark interior while clucking
                drawOval(
                    color = Color(0xFFB71C1C),
                    topLeft = Offset(-7.5f * s, -105f * s),
                    size = Size(15f * s, 6f * s + openAmt)
                )
                // Upper beak lifted slightly
                val upper = Path().apply {
                    moveTo(-10f * s, -107f * s)
                    lineTo(10f * s, -107f * s)
                    lineTo(0f, -103f * s - openAmt * 0.45f)
                    close()
                }
                val lower = Path().apply {
                    moveTo(-8.5f * s, -103f * s)
                    lineTo(8.5f * s, -103f * s)
                    lineTo(0f, -95f * s + openAmt * 0.65f)
                    close()
                }
                drawPath(upper, Color(0xFFFFCA28))
                drawPath(upper, Color(0xFFBF360C), style = Stroke(1.4f * s))
                drawPath(lower, Color(0xFFFF9800))
                drawPath(lower, Color(0xFFBF360C), style = Stroke(1.4f * s))
            } else {
                val beak = Path().apply {
                    if (mood == CharacterMood.LOSE) {
                        moveTo(-9f * s, -102f * s)
                        lineTo(9f * s, -102f * s)
                        lineTo(0f, -95f * s)
                        close()
                    } else {
                        moveTo(-10f * s, -107f * s)
                        lineTo(10f * s, -107f * s)
                        lineTo(0f, -96f * s)
                        close()
                    }
                }
                drawPath(beak, Color(0xFFFFCA28))
                drawPath(beak, Color(0xFFBF360C), style = Stroke(1.6f * s))
            }
        }
    }
}

/**
 * Cute small yellow baby chick bobbing cheerfully beside the launcher!
 */
fun DrawScope.drawBabyChickMascot(
    baseCenter: Offset,
    scale: Float,
    mood: CharacterMood,
    timeSec: Float,
    vocalState: com.example.game.HenVocalState = com.example.game.HenVocalState()
) {
    val chirpBounce = if (vocalState.isChickSpeaking) -vocalState.chickBeakOpen * 8f * scale else 0f
    val hop = chirpBounce + when (mood) {
        CharacterMood.WIN, CharacterMood.EXCITED -> -kotlin.math.abs(sin(timeSec * 9.5f)) * 16f * scale
        CharacterMood.HAPPY -> -kotlin.math.abs(sin(timeSec * 7f)) * 9f * scale
        CharacterMood.LOSE -> 3f * scale
        else -> sin(timeSec * 3.8f + 1.2f) * 3f * scale
    }
    withTransform({
        translate(left = baseCenter.x, top = baseCenter.y + hop)
    }) {
        val s = scale
        drawOval(Color(0xFFFF8F00), Offset(-14f * s, -6f * s), Size(11f * s, 6f * s))
        drawOval(Color(0xFFFF8F00), Offset(3f * s, -6f * s), Size(11f * s, 6f * s))
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFF59D), Color(0xFFFFD54F), Color(0xFFFFB300)),
                center = Offset(-6f * s, -30f * s),
                radius = 30f * s
            ),
            radius = 22f * s,
            center = Offset(0f, -24f * s)
        )
        drawCircle(Color(0xFF8D6E63).copy(alpha = 0.55f), 22f * s, Offset(0f, -24f * s), style = Stroke(1.8f * s))
        // Tuft
        drawCircle(Color(0xFFFFD54F), 5f * s, Offset(-2f * s, -47f * s))
        drawCircle(Color(0xFFFFE082), 4f * s, Offset(4f * s, -45f * s))
        // Eyes
        drawCircle(Color(0xFF2B1B10), 3.6f * s, Offset(-8f * s, -28f * s))
        drawCircle(Color(0xFF2B1B10), 3.6f * s, Offset(8f * s, -28f * s))
        drawCircle(Color.White, 1.4f * s, Offset(-9f * s, -29f * s))
        drawCircle(Color.White, 1.4f * s, Offset(7f * s, -29f * s))
        // Cheeks
        drawCircle(Color(0xFFFF8A80).copy(alpha = 0.7f), 3.5f * s, Offset(-14f * s, -21f * s))
        drawCircle(Color(0xFFFF8A80).copy(alpha = 0.7f), 3.5f * s, Offset(14f * s, -21f * s))
        // Chirp beak animation
        val open = vocalState.chickBeakOpen.coerceIn(0f, 1f) * 5f * s
        if (open > 1f * s) {
            drawOval(Color(0xFFB71C1C), Offset(-3.5f * s, -21f * s), Size(7f * s, 4f * s + open))
        }
        val beak = Path().apply {
            moveTo(-4.5f * s, -22f * s)
            lineTo(4.5f * s, -22f * s)
            lineTo(0f, -16f * s + open * 0.5f)
            close()
        }
        drawPath(beak, Color(0xFFFF6F00))
    }
}
