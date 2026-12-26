package com.example.ui

import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.BackgroundTheme
import com.example.game.BubbleKind
import com.example.game.EnvironmentAnimationManager
import com.example.game.GamePhase
import com.example.game.GameProgress
import com.example.game.GameViewModel
import com.example.game.HexGrid
import com.example.game.LevelGenerator
import com.example.game.LiveGameState
import com.example.game.ObjectiveType
import com.example.game.PowerUpType
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CreamBorder
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.CreamSurfaceAlt
import com.example.ui.theme.CyanProgressEnd
import com.example.ui.theme.CyanProgressStart
import com.example.ui.theme.DarkTextOnCream
import com.example.ui.theme.HeartRed
import com.example.ui.theme.PlayGreenDark
import com.example.ui.theme.PlayGreenMid
import com.example.ui.theme.PlayGreenTop
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.SkyBlueDark
import com.example.ui.theme.SkyBlueMid
import com.example.ui.theme.SkyBlueTop
import com.example.ui.theme.SoftTextOnCream
import com.example.ui.theme.StarEmpty
import com.example.ui.theme.StarGold
import com.example.ui.theme.WoodBevelHighlight
import com.example.ui.theme.WoodBorder
import com.example.ui.theme.WoodPillDark
import com.example.ui.theme.WoodTopDark
import com.example.ui.theme.WoodTopLight
import com.example.ui.theme.WoodTopMid
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

fun backgroundDrawableFor(theme: BackgroundTheme): Int =
    EnvironmentAnimationManager.drawableFor(theme)

@Composable
fun GameScreen(
    state: LiveGameState,
    progress: GameProgress,
    viewModel: GameViewModel
) {
    val strings = viewModel.strings()
    val vocalState by viewModel.henVocalState.collectAsStateWithLifecycle()
    BackHandler {
        if (state.phase == GamePhase.PLAYING) {
            viewModel.togglePause()
        } else {
            viewModel.navigateBack()
        }
    }

    // Smooth 60fps simulation driver paused automatically when in Pause dialog
    LaunchedEffect(state.phase) {
        if (state.phase == GamePhase.PAUSED) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = (now - lastNanos) / 1_000_000_000f
                    viewModel.stepFrame(dt)
                }
                lastNanos = now
            }
        }
    }

    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
    }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Universal 3D animated environment background (pauses automatically when game is paused)
        AnimatedEnvironmentBackground(
            theme = progress.settings.backgroundTheme,
            envSettings = progress.settings.envAnimation,
            paused = state.phase == GamePhase.PAUSED
        )

        // Subtle sky readability scrim when twilight is off so glossy bubbles pop brightly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = if (progress.settings.backgroundTheme == BackgroundTheme.TWILIGHT) 0.14f else 0.08f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.05f)
                        )
                    )
                )
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // --- TOP WOODEN HUD BAR ---
            GameTopHud(
                state = state,
                progress = progress,
                onPause = { viewModel.togglePause() }
            )

            // --- MIDDLE PLAYFIELD CANVAS ---
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(state.phase, canvasSize) {
                        detectDragGestures(
                            onDragStart = { pos ->
                                if (canvasSize.width == 0) return@detectDragGestures
                                val metrics = computeBoardMetrics(canvasSize.width.toFloat(), canvasSize.height.toFloat())
                                val lx = metrics.boardLeft + HexGrid.LAUNCHER_X * metrics.boardWidth
                                val ly = metrics.boardTop + HexGrid.LAUNCHER_Y * metrics.boardWidth
                                val angle = atan2(pos.y - ly, pos.x - lx)
                                if (pos.y < ly + metrics.bubbleRadius * 1.6f) {
                                    viewModel.setAimAngle(angle, isAiming = true)
                                }
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val pos = change.position
                                val metrics = computeBoardMetrics(canvasSize.width.toFloat(), canvasSize.height.toFloat())
                                val lx = metrics.boardLeft + HexGrid.LAUNCHER_X * metrics.boardWidth
                                val ly = metrics.boardTop + HexGrid.LAUNCHER_Y * metrics.boardWidth
                                if (pos.y < ly + metrics.bubbleRadius * 2.2f) {
                                    val angle = atan2(pos.y - ly, pos.x - lx)
                                    viewModel.setAimAngle(angle, isAiming = true)
                                } else {
                                    viewModel.cancelAim()
                                }
                            },
                            onDragEnd = {
                                val current = viewModel.gameState.value
                                if (current != null && current.isAiming) {
                                    viewModel.shootBubble(current.aimAngleRad)
                                }
                            },
                            onDragCancel = { viewModel.cancelAim() }
                        )
                    }
                    .pointerInput(state.phase, canvasSize) {
                        detectTapGestures { pos ->
                            if (canvasSize.width == 0) return@detectTapGestures
                            val metrics = computeBoardMetrics(canvasSize.width.toFloat(), canvasSize.height.toFloat())
                            val lx = metrics.boardLeft + HexGrid.LAUNCHER_X * metrics.boardWidth
                            val ly = metrics.boardTop + HexGrid.LAUNCHER_Y * metrics.boardWidth
                            val distToLauncher = kotlin.math.hypot(pos.x - lx, pos.y - ly)
                            val henX = metrics.boardLeft + metrics.boardWidth * 0.16f
                            val chickX = metrics.boardLeft + metrics.boardWidth * 0.85f
                            val mascotFloorY = ly + metrics.bubbleRadius * 1.15f
                            val nearHen = kotlin.math.hypot(pos.x - henX, pos.y - (mascotFloorY - metrics.bubbleRadius * 1.4f)) < metrics.bubbleRadius * 2.1f
                            val nearChick = kotlin.math.hypot(pos.x - chickX, pos.y - (mascotFloorY - metrics.bubbleRadius * 0.7f)) < metrics.bubbleRadius * 1.6f
                            if (nearHen || nearChick) {
                                viewModel.onMascotTapped()
                            } else if (distToLauncher < metrics.bubbleRadius * 1.85f) {
                                viewModel.swapNextBubble()
                            } else if (pos.y < ly - metrics.bubbleRadius * 0.4f) {
                                val angle = atan2(pos.y - ly, pos.x - lx)
                                viewModel.shootBubble(angle)
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize().testTag("game_board_canvas")) {
                    val m = computeBoardMetrics(size.width, size.height)
                    val shakeX = if (state.screenShake > 0f) sin(state.elapsedTime * 75f) * 9f * state.screenShake else 0f
                    val shakeY = if (state.screenShake > 0f) cos(state.elapsedTime * 68f) * 6f * state.screenShake else 0f

                    withTransform({
                        translate(left = shakeX, top = shakeY)
                    }) {
                        // Top wooden ceiling beam anchor
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(WoodTopLight, WoodTopDark),
                                startY = m.boardTop - 10f,
                                endY = m.boardTop + 2f
                            ),
                            topLeft = Offset(m.boardLeft - 8f, (m.boardTop - 10f).coerceAtLeast(0f)),
                            size = Size(m.boardWidth + 16f, 12f)
                        )

                        // Danger line subtle dashed cue near bottom row
                        val dangerY = m.boardTop + (HexGrid.DANGER_ROW * HexGrid.ROW_STEP) * m.boardWidth
                        val dashCount = 18
                        val dashW = m.boardWidth / dashCount
                        val lineAlpha = if (state.cells.any { it.row >= HexGrid.DANGER_ROW - 2 }) 0.52f else 0.16f
                        for (i in 0 until dashCount step 2) {
                            drawLine(
                                color = HeartRed.copy(alpha = lineAlpha),
                                start = Offset(m.boardLeft + i * dashW, dangerY),
                                end = Offset(m.boardLeft + (i + 1) * dashW, dangerY),
                                strokeWidth = 3f,
                                cap = StrokeCap.Round
                            )
                        }

                        // Wooden Bumpers
                        state.level.bumpers.forEach { bumper ->
                            drawWoodenBumper(bumper, m.boardLeft, m.boardTop, m.boardWidth)
                        }

                        // Rocket row-clear energy beams
                        state.rocketBeams.forEach { beam ->
                            val frac = (beam.age / beam.duration).coerceIn(0f, 1f)
                            val beamY = m.boardTop + beam.y * m.boardWidth
                            val h = m.bubbleRadius * 1.9f * (1f - frac * 0.5f)
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, CyanProgressStart.copy(alpha = 0.85f * (1f - frac)), Color.White.copy(alpha = 1f - frac), Color.Transparent),
                                    startY = beamY - h,
                                    endY = beamY + h
                                ),
                                topLeft = Offset(m.boardLeft, beamY - h),
                                size = Size(m.boardWidth, h * 2f)
                            )
                        }

                        // Grid Bubbles
                        state.cells.forEach { cell ->
                            val (nx, ny) = HexGrid.cellCenter(cell.row, cell.col)
                            val c = Offset(m.boardLeft + nx * m.boardWidth, m.boardTop + ny * m.boardWidth)
                            drawGlossyBubble(
                                center = c,
                                radius = m.bubbleRadius * 0.99f,
                                color = cell.color,
                                kind = cell.kind,
                                timeSec = state.elapsedTime
                            )
                        }

                        // Shockwave rings
                        state.shockwaves.forEach { sw ->
                            val frac = (sw.age / sw.duration).coerceIn(0f, 1f)
                            val c = Offset(m.boardLeft + sw.x * m.boardWidth, m.boardTop + sw.y * m.boardWidth)
                            drawCircle(
                                color = sw.color.copy(alpha = (1f - frac) * 0.85f),
                                radius = m.bubbleRadius * (0.6f + frac * sw.maxRadiusFactor),
                                center = c,
                                style = Stroke(width = (1f - frac) * 14f + 2f)
                            )
                        }

                        // Popping bubble expand-fade animations
                        state.popEffects.forEach { pop ->
                            val frac = (pop.age / pop.duration).coerceIn(0f, 1f)
                            val c = Offset(m.boardLeft + pop.x * m.boardWidth, m.boardTop + pop.y * m.boardWidth)
                            drawCircle(
                                color = pop.color.light.copy(alpha = (1f - frac) * 0.7f),
                                radius = m.bubbleRadius * (1f + frac * 0.65f),
                                center = c,
                                style = Stroke(width = (1f - frac) * 8f + 1f)
                            )
                        }

                        // Dotted multi-bounce aiming trajectory
                        val launcherPos = Offset(
                            m.boardLeft + HexGrid.LAUNCHER_X * m.boardWidth,
                            m.boardTop + HexGrid.LAUNCHER_Y * m.boardWidth
                        )
                        if (state.phase == GamePhase.PLAYING && state.activeShot == null) {
                            val aim = HexGrid.computeAimTrajectory(
                                startX = HexGrid.LAUNCHER_X,
                                startY = HexGrid.LAUNCHER_Y,
                                angleRad = state.aimAngleRad,
                                cells = state.cells,
                                bumpers = state.level.bumpers
                            )
                            val dotColor = when (state.currentKind) {
                                BubbleKind.RAINBOW -> StarGold
                                BubbleKind.BOMB_POWER -> Color(0xFFFF8F00)
                                BubbleKind.ROCKET_POWER -> CyanProgressStart
                                else -> state.currentColor.mid
                            }
                            val flowOffset = (state.elapsedTime * 3.8f) % 1f
                            aim.points.forEachIndexed { idx, (px, py) ->
                                val o = Offset(m.boardLeft + px * m.boardWidth, m.boardTop + py * m.boardWidth)
                                val dotSize = (m.bubbleRadius * 0.24f) * (1f - (idx / (aim.points.size + 6f)) * 0.3f)
                                val pulse = 0.72f + 0.28f * sin((idx * 0.6f) - flowOffset * 2f * PI.toFloat())
                                drawCircle(
                                    color = Color.White.copy(alpha = if (state.isAiming) 0.92f else 0.55f),
                                    radius = dotSize * 1.28f,
                                    center = o
                                )
                                drawCircle(
                                    color = dotColor.copy(alpha = (if (state.isAiming) 0.98f else 0.65f) * pulse),
                                    radius = dotSize,
                                    center = o
                                )
                            }
                            // Impact starburst reticle
                            if (aim.impactPoint != null) {
                                val ip = Offset(
                                    m.boardLeft + aim.impactPoint.first * m.boardWidth,
                                    m.boardTop + aim.impactPoint.second * m.boardWidth
                                )
                                val glowR = m.bubbleRadius * (0.62f + 0.14f * sin(state.elapsedTime * 11f))
                                drawCircle(
                                    color = Color.White.copy(alpha = if (state.isAiming) 0.85f else 0.4f),
                                    radius = glowR,
                                    center = ip,
                                    style = Stroke(width = 4f)
                                )
                                drawCircle(
                                    color = StarGold.copy(alpha = if (state.isAiming) 0.75f else 0.35f),
                                    radius = glowR * 0.45f,
                                    center = ip
                                )
                            }
                        }

                        // Cute animated Mother Hen (left) and Baby Chick (right) safely clear of trajectory!
                        val mascotScale = (m.boardWidth / 390f).coerceIn(0.68f, 1.15f)
                        val mascotFloorY = launcherPos.y + m.bubbleRadius * 1.15f
                        val henPos = Offset(m.boardLeft + m.boardWidth * 0.16f, mascotFloorY)
                        val chickPos = Offset(m.boardLeft + m.boardWidth * 0.85f, mascotFloorY)
                        drawMotherHen(
                            baseCenter = henPos,
                            scale = mascotScale * 0.90f,
                            mood = state.characterMood,
                            timeSec = state.elapsedTime,
                            vocalState = vocalState
                        )
                        drawBabyChickMascot(
                            baseCenter = chickPos,
                            scale = mascotScale * 0.95f,
                            mood = state.characterMood,
                            timeSec = state.elapsedTime,
                            vocalState = vocalState
                        )

                        // Animated speech caption above Mother Hen when speaking
                        vocalState.speechCaption?.let { cap ->
                            if (vocalState.isHenSpeaking || vocalState.wingFlap > 0f) {
                                textPaint.textSize = (m.bubbleRadius * 0.54f).coerceAtLeast(18f)
                                val bx = henPos.x + m.bubbleRadius * 0.35f
                                val by = henPos.y - (155f * mascotScale * 0.9f)
                                val pillW = (cap.length * textPaint.textSize * 0.58f).coerceAtLeast(92f)
                                val pillH = textPaint.textSize * 1.55f
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.95f),
                                    topLeft = Offset(bx - pillW / 2f, by - pillH * 0.72f),
                                    size = Size(pillW, pillH),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(22f, 22f)
                                )
                                drawRoundRect(
                                    color = WoodTopMid,
                                    topLeft = Offset(bx - pillW / 2f, by - pillH * 0.72f),
                                    size = Size(pillW, pillH),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(22f, 22f),
                                    style = Stroke(width = 3f)
                                )
                                textPaint.color = DarkTextOnCream.toArgb()
                                drawContext.canvas.nativeCanvas.drawText(cap, bx, by + pillH * 0.08f, textPaint)
                            }
                        }

                        // Cute speech caption above Baby Chick when chirping back!
                        vocalState.chickCaption?.let { cap ->
                            if (vocalState.isChickSpeaking) {
                                textPaint.textSize = (m.bubbleRadius * 0.46f).coerceAtLeast(15f)
                                val cx = chickPos.x - m.bubbleRadius * 0.1f
                                val cy = chickPos.y - (70f * mascotScale)
                                val pillW = (cap.length * textPaint.textSize * 0.58f).coerceAtLeast(72f)
                                val pillH = textPaint.textSize * 1.5f
                                drawRoundRect(
                                    color = Color(0xFFFFF8DC).copy(alpha = 0.96f),
                                    topLeft = Offset(cx - pillW / 2f, cy - pillH * 0.72f),
                                    size = Size(pillW, pillH),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(20f, 20f)
                                )
                                drawRoundRect(
                                    color = StarGold,
                                    topLeft = Offset(cx - pillW / 2f, cy - pillH * 0.72f),
                                    size = Size(pillW, pillH),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(20f, 20f),
                                    style = Stroke(width = 2.6f)
                                )
                                textPaint.color = DarkTextOnCream.toArgb()
                                drawContext.canvas.nativeCanvas.drawText(cap, cx, cy + pillH * 0.08f, textPaint)
                            }
                        }

                        // 5 Wooden Honey Catching Pots along the bottom of the playfield
                        val potHeight = (size.height - mascotFloorY + 6f).coerceIn(m.bubbleRadius * 1.4f, m.bubbleRadius * 2.5f)
                        val potTopY = size.height - potHeight * 0.95f
                        drawHoneyPots(
                            boardLeft = m.boardLeft,
                            potTopY = potTopY,
                            boardWidth = m.boardWidth,
                            potHeight = potHeight,
                            bounces = state.potBounce
                        )

                        // Pot bonus numbers
                        val potLabels = listOf("50", "100", "250", "100", "50")
                        textPaint.textSize = (m.bubbleRadius * 0.56f).coerceAtLeast(18f)
                        potLabels.forEachIndexed { idx, txt ->
                            val tx = m.boardLeft + (idx + 0.5f) * (m.boardWidth / 5f)
                            val ty = potTopY + potHeight * 0.66f
                            textPaint.color = WoodBorder.toArgb()
                            drawContext.canvas.nativeCanvas.drawText(txt, tx + 1.5f, ty + 2f, textPaint)
                            textPaint.color = (if (idx == 2) StarGold else Color.White).toArgb()
                            drawContext.canvas.nativeCanvas.drawText(txt, tx, ty, textPaint)
                        }

                        // Wooden Launcher Cannon base + rotating ring
                        val aimDeg = (state.aimAngleRad * 180.0 / PI).toFloat() + 90f
                        withTransform({
                            translate(launcherPos.x, launcherPos.y)
                            rotate(aimDeg, Offset.Zero)
                        }) {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(listOf(WoodTopDark, WoodBevelHighlight, WoodTopDark)),
                                topLeft = Offset(-m.bubbleRadius * 0.62f, -m.bubbleRadius * 1.48f),
                                size = Size(m.bubbleRadius * 1.24f, m.bubbleRadius * 1.2f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f)
                            )
                            drawRoundRect(
                                color = WoodBorder,
                                topLeft = Offset(-m.bubbleRadius * 0.62f, -m.bubbleRadius * 1.48f),
                                size = Size(m.bubbleRadius * 1.24f, m.bubbleRadius * 1.2f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f),
                                style = Stroke(width = 3f)
                            )
                        }

                        // Glowing halo around loaded launcher bubble
                        val haloR = m.bubbleRadius * (1.28f + 0.08f * sin(state.elapsedTime * 6f))
                        drawCircle(
                            color = Color.White.copy(alpha = 0.45f),
                            radius = haloR,
                            center = launcherPos,
                            style = Stroke(width = 6f)
                        )
                        drawCircle(
                            color = PlayGreenTop.copy(alpha = 0.25f),
                            radius = haloR * 1.1f,
                            center = launcherPos
                        )

                        // Loaded bubble in cannon
                        if (state.activeShot == null && state.movesLeft > 0) {
                            drawGlossyBubble(
                                center = launcherPos,
                                radius = m.bubbleRadius * 1.04f,
                                color = state.currentColor,
                                kind = state.currentKind,
                                timeSec = state.elapsedTime
                            )
                        }

                        // Active flying shot with motion trail
                        state.activeShot?.let { shot ->
                            shot.trail.forEachIndexed { i, (tx, ty) ->
                                val f = (i + 1).toFloat() / shot.trail.size
                                drawCircle(
                                    color = shot.color.light.copy(alpha = f * 0.35f),
                                    radius = m.bubbleRadius * (0.35f + f * 0.4f),
                                    center = Offset(m.boardLeft + tx * m.boardWidth, m.boardTop + ty * m.boardWidth)
                                )
                            }
                            drawGlossyBubble(
                                center = Offset(m.boardLeft + shot.x * m.boardWidth, m.boardTop + shot.y * m.boardWidth),
                                radius = m.bubbleRadius * 1.02f,
                                color = shot.color,
                                kind = shot.kind,
                                timeSec = state.elapsedTime
                            )
                        }

                        // Falling detached bubbles dropping into honey pots
                        state.fallingBubbles.forEach { fb ->
                            val o = Offset(m.boardLeft + fb.x * m.boardWidth, m.boardTop + fb.y * m.boardWidth)
                            rotate(fb.rotation * 57.3f, pivot = o) {
                                drawGlossyBubble(o, m.bubbleRadius * 0.96f, fb.color, fb.kind, state.elapsedTime)
                            }
                        }

                        // Particles & celebratory confetti
                        state.particles.forEach { p ->
                            val frac = (p.life / p.maxLife).coerceIn(0f, 1f)
                            val o = Offset(m.boardLeft + p.x * m.boardWidth, m.boardTop + p.y * m.boardWidth)
                            val sz = p.size * m.boardWidth
                            if (p.isConfetti) {
                                rotate(p.rotation, pivot = o) {
                                    drawRect(
                                        color = p.color.copy(alpha = frac),
                                        topLeft = Offset(o.x - sz, o.y - sz * 0.5f),
                                        size = Size(sz * 2f, sz)
                                    )
                                }
                            } else {
                                drawCircle(
                                    color = p.color.copy(alpha = frac),
                                    radius = sz * (0.5f + frac * 0.6f),
                                    center = o
                                )
                            }
                        }

                        // Floating score / combo popups
                        state.floatingTexts.forEach { ft ->
                            val frac = (ft.age / ft.duration).coerceIn(0f, 1f)
                            val alpha = (1f - frac * frac).coerceIn(0f, 1f)
                            val x = m.boardLeft + ft.x * m.boardWidth
                            val y = m.boardTop + ft.y * m.boardWidth
                            textPaint.textSize = (m.bubbleRadius * 0.95f * ft.scale).coerceAtLeast(28f)
                            textPaint.color = android.graphics.Color.argb((alpha * 220).toInt(), 71, 32, 5)
                            drawContext.canvas.nativeCanvas.drawText(ft.text, x + 2.5f, y + 3.5f, textPaint)
                            textPaint.color = ft.color.copy(alpha = alpha).toArgb()
                            drawContext.canvas.nativeCanvas.drawText(ft.text, x, y, textPaint)
                        }
                    }
                }

                // Remaining Moves pill floating right under the cannon left/right safely
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = WoodPillDark.copy(alpha = 0.92f),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .border(2.dp, WoodBevelHighlight, RoundedCornerShape(20.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = strings.moves,
                            style = MaterialTheme.typography.labelMedium,
                            color = WoodBevelHighlight
                        )
                        Text(
                            text = "${state.movesLeft}",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (state.movesLeft <= 5) HeartRed else Color.White
                        )
                    }
                }

                // Gentle Level 1 Tutorial tip banner
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.showTutorialHint && state.phase == GamePhase.PLAYING,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                        .offset(y = 32.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CreamSurface.copy(alpha = 0.96f),
                        shadowElevation = 8.dp,
                        modifier = Modifier.border(2.5.dp, WoodTopMid, RoundedCornerShape(20.dp))
                    ) {
                        Text(
                            text = strings.tutorialHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkTextOnCream,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // --- BOTTOM WOODEN POWER-UP DOCK ---
            GameBottomDock(
                state = state,
                progress = progress,
                onSwapNext = { viewModel.swapNextBubble() },
                onUsePowerUp = { viewModel.activatePowerUp(it) }
            )
        }

        // --- PAUSE DIALOG ---
        if (state.phase == GamePhase.PAUSED) {
            PauseOverlayDialog(
                strings = strings,
                musicOn = progress.settings.musicEnabled,
                sfxOn = progress.settings.sfxEnabled,
                onResume = { viewModel.togglePause() },
                onRestart = { viewModel.restartCurrentLevel() },
                onToggleMusic = { viewModel.toggleMusic() },
                onToggleSfx = { viewModel.toggleSfx() },
                onMainMenu = { viewModel.navigateTo(com.example.game.AppRoute.Menu) }
            )
        }

        // --- WIN CELEBRATION DIALOG ---
        if (state.phase == GamePhase.WIN) {
            WinOverlayDialog(
                levelNumber = state.level.levelNumber,
                stars = state.earnedStars,
                score = state.score,
                coinsEarned = state.earnedCoins,
                goldensCollected = state.goldensCollected,
                starsCollected = state.starsCollected,
                autoNextLevel = progress.settings.autoNextLevel,
                strings = strings,
                hasNextLevel = state.level.levelNumber < LevelGenerator.MAX_LEVEL,
                onToggleAutoNext = { viewModel.toggleAutoNextLevel() },
                onNext = { viewModel.playNextLevel() },
                onReplay = { viewModel.restartCurrentLevel() },
                onHome = { viewModel.navigateTo(com.example.game.AppRoute.Menu) }
            )
        }

        // --- GAME OVER DIALOG ---
        if (state.phase == GamePhase.GAME_OVER) {
            GameOverOverlayDialog(
                score = state.score,
                bestScore = progress.bestScore,
                strings = strings,
                onRetry = { viewModel.restartCurrentLevel() },
                onHome = { viewModel.navigateTo(com.example.game.AppRoute.Menu) }
            )
        }
    }
}

private data class BoardMetrics(
    val boardLeft: Float,
    val boardTop: Float,
    val boardWidth: Float,
    val bubbleRadius: Float
)

private fun computeBoardMetrics(width: Float, height: Float): BoardMetrics {
    // Keep crisp portrait board proportions even on tablets / wide foldables
    val maxBoardW = minOf(width - 12f, height * 0.72f)
    val boardW = maxBoardW.coerceAtLeast(180f)
    val boardLeft = (width - boardW) / 2f
    val boardTop = 10f
    return BoardMetrics(
        boardLeft = boardLeft,
        boardTop = boardTop,
        boardWidth = boardW,
        bubbleRadius = boardW * HexGrid.BUBBLE_RADIUS
    )
}

@Composable
private fun GameTopHud(
    state: LiveGameState,
    progress: GameProgress,
    onPause: () -> Unit
) {
    val palette = EnvironmentAnimationManager.uiPaletteFor(progress.settings.backgroundTheme)
    val maxStarScore = state.level.starThresholds.third.coerceAtLeast(1)
    val ratio by animateFloatAsState(
        targetValue = (state.score.toFloat() / maxStarScore).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "star_bar"
    )
    val starsHit = state.starsAchieved

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(listOf(palette.barTop, palette.barMid, palette.barBottom))
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .border(0.75.dp, palette.borderGlow.copy(alpha = 0.55f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Row 1: Ultra-slim small-caps HUD row (Pause + Score/Best + Level + Coins + Hearts)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Keep full 48dp accessible touch area while drawing a sleek compact 30dp visual circle!
            IconButton(
                onClick = onPause,
                modifier = Modifier.testTag("pause_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(palette.pillBackground)
                        .border(1.2.dp, palette.borderGlow, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = stringResource(R.string.cd_pause),
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            HudPill(palette) {
                CompactStatText("PTS", "${state.score}", palette.labelMuted, Color.White)
                Spacer(Modifier.width(5.dp))
                CompactStatText("BST", "${progress.bestScore}", palette.labelMuted, palette.accentValue)
            }

            HudPill(palette) {
                CompactStatText("LV", "%,d".format(state.level.levelNumber), palette.labelMuted, palette.accentValue)
            }

            HudPill(palette) {
                Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = stringResource(R.string.cd_coins),
                    tint = CoinGold,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = "${progress.coins}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 0.2.sp
                )
            }

            HudPill(palette) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = stringResource(R.string.cd_lives),
                    tint = HeartRed,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = "${progress.lives}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        // Row 2: Razor-slim star progress strip + objective counter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(15.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.pillBackground)
                        .border(0.8.dp, palette.borderGlow.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(ratio)
                            .height(7.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Brush.horizontalGradient(listOf(palette.progressStart, palette.progressEnd)))
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (s in 1..3) {
                        val lit = starsHit >= s
                        val sc by animateFloatAsState(
                            targetValue = if (lit) 1.16f else 0.88f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "hud_star_$s"
                        )
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (lit) StarGold else StarEmpty,
                            modifier = Modifier.size(13.dp).scale(sc)
                        )
                    }
                }
            }

            if (state.level.bonusWaves > 0) {
                HudPill(palette) {
                    CompactStatText(
                        "W",
                        "${(state.waveIndex + 1).coerceAtMost(state.level.bonusWaves + 1)}/${state.level.bonusWaves + 1}",
                        palette.labelMuted,
                        StarGold
                    )
                }
            }
            if (state.level.bonusWaves > 0) {
                HudPill(palette) {
                    CompactStatText(
                        "W",
                        "${(state.waveIndex + 1).coerceAtMost(state.level.bonusWaves + 1)}/${state.level.bonusWaves + 1}",
                        palette.labelMuted,
                        StarGold
                    )
                }
            }
            val objIcon = when (state.level.objectiveType) {
                ObjectiveType.RESCUE_CHICKS -> "🐤"
                ObjectiveType.COLLECT_EGGS -> "🥚"
                ObjectiveType.CLEAR_ALL -> "🫧"
            }
            val done = (state.level.targetCount - state.objectiveRemaining).coerceAtLeast(0)
            HudPill(palette) {
                Text(text = objIcon, fontSize = 11.sp)
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "$done/${state.level.targetCount}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun CompactStatText(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color
) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = label,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = labelColor,
            letterSpacing = 0.5.sp
        )
        Spacer(Modifier.width(2.dp))
        Text(
            text = value,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            letterSpacing = 0.1.sp
        )
    }
}

@Composable
private fun HudPill(
    palette: com.example.game.UiHudPalette,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.pillBackground)
            .border(0.9.dp, palette.borderGlow.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}

@Composable
private fun GameBottomDock(
    state: LiveGameState,
    progress: GameProgress,
    onSwapNext: () -> Unit,
    onUsePowerUp: (PowerUpType) -> Unit
) {
    val palette = EnvironmentAnimationManager.uiPaletteFor(progress.settings.backgroundTheme)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(palette.barTop, palette.barMid, palette.barBottom)))
            .border(0.75.dp, palette.borderGlow.copy(alpha = 0.50f))
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        // Next Bubble Swap Button
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(54.dp)
                .clip(CircleShape)
                .background(WoodPillDark)
                .border(2.5.dp, WoodBevelHighlight, CircleShape)
                .clickable(onClick = onSwapNext)
                .testTag("swap_bubble_button"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(34.dp)) {
                drawGlossyBubble(
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.minDimension * 0.44f,
                    color = state.nextColor,
                    kind = BubbleKind.NORMAL,
                    timeSec = 0f,
                    drawSymbol = true
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(PlayGreenMid)
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = stringResource(R.string.cd_swap_bubble),
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        // Power-Up Buttons
        PowerUpDockButton(
            type = PowerUpType.RAINBOW,
            icon = Icons.Rounded.AutoAwesome,
            tint = Color(0xFFFFD54F),
            bgBrush = Brush.radialGradient(listOf(Color(0xFFFF5252), Color(0xFF00BCD4), Color(0xFF8E24AA))),
            count = progress.powerUps.rainbow,
            active = state.activePowerUp == PowerUpType.RAINBOW,
            onClick = { onUsePowerUp(PowerUpType.RAINBOW) }
        )
        PowerUpDockButton(
            type = PowerUpType.BOMB,
            icon = Icons.Rounded.LocalFireDepartment,
            tint = Color.White,
            bgBrush = Brush.radialGradient(listOf(Color(0xFFFFEA00), Color(0xFFFF6D00), Color(0xFFB71C1C))),
            count = progress.powerUps.bomb,
            active = state.activePowerUp == PowerUpType.BOMB,
            onClick = { onUsePowerUp(PowerUpType.BOMB) }
        )
        PowerUpDockButton(
            type = PowerUpType.ROCKET,
            icon = Icons.Rounded.RocketLaunch,
            tint = Color.White,
            bgBrush = Brush.radialGradient(listOf(CyanProgressStart, SkyBlueMid, SkyBlueDark)),
            count = progress.powerUps.rocket,
            active = state.activePowerUp == PowerUpType.ROCKET,
            onClick = { onUsePowerUp(PowerUpType.ROCKET) }
        )
        PowerUpDockButton(
            type = PowerUpType.COLOR_CHANGER,
            icon = Icons.Rounded.ColorLens,
            tint = Color.White,
            bgBrush = Brush.radialGradient(listOf(Color(0xFFEA80FC), PurpleAccent, Color(0xFF4A148C))),
            count = progress.powerUps.colorChanger,
            active = false,
            onClick = { onUsePowerUp(PowerUpType.COLOR_CHANGER) }
        )
        PowerUpDockButton(
            type = PowerUpType.UNDO,
            icon = Icons.Rounded.Undo,
            tint = Color.White,
            bgBrush = Brush.radialGradient(listOf(PlayGreenTop, PlayGreenMid, PlayGreenDark)),
            count = progress.powerUps.undo,
            active = false,
            enabled = state.canUndo,
            onClick = { onUsePowerUp(PowerUpType.UNDO) }
        )
    }
}

@Composable
private fun PowerUpDockButton(
    type: PowerUpType,
    icon: ImageVector,
    tint: Color,
    bgBrush: Brush,
    count: Int,
    active: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (active) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pu_${type.name}"
    )

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .scale(scale)
            .size(52.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("powerup_${type.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .shadow(if (active) 10.dp else 4.dp, CircleShape)
                .clip(CircleShape)
                .background(bgBrush)
                .border(
                    width = if (active) 3.5.dp else 2.dp,
                    color = if (active) StarGold else Color.White.copy(alpha = if (enabled) 0.9f else 0.35f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = type.title,
                tint = tint.copy(alpha = if (enabled && count > 0) 1f else 0.45f),
                modifier = Modifier.size(25.dp)
            )
        }

        // Quantity counter badge
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(22.dp)
                .clip(CircleShape)
                .background(if (count > 0) PurpleAccent else Color(0xFF616161))
                .border(1.5.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                color = Color.White
            )
        }
    }
}

@Composable
private fun PauseOverlayDialog(
    strings: com.example.game.LocalizedStrings,
    musicOn: Boolean,
    sfxOn: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleSfx: () -> Unit,
    onMainMenu: () -> Unit
) {
    Dialog(
        onDismissRequest = onResume,
        properties = DialogProperties(dismissOnClickOutside = false)
    ) {
        WoodenCardDialog(title = strings.pause) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CircleToggleButton(
                    icon = if (musicOn) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                    label = strings.music,
                    active = musicOn,
                    onClick = onToggleMusic,
                    testTag = "pause_music_toggle"
                )
                CircleToggleButton(
                    icon = if (sfxOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                    label = strings.soundEffects,
                    active = sfxOn,
                    onClick = onToggleSfx,
                    testTag = "pause_sfx_toggle"
                )
            }
            Spacer(Modifier.height(14.dp))
            GlossyActionButton(
                text = strings.resume,
                icon = Icons.Rounded.PlayArrow,
                topColor = PlayGreenTop,
                bottomColor = PlayGreenDark,
                testTag = "resume_button",
                onClick = onResume
            )
            Spacer(Modifier.height(10.dp))
            GlossyActionButton(
                text = strings.restart,
                icon = Icons.Rounded.Refresh,
                topColor = SkyBlueTop,
                bottomColor = SkyBlueDark,
                testTag = "restart_button",
                onClick = onRestart
            )
            Spacer(Modifier.height(10.dp))
            GlossyActionButton(
                text = strings.mainMenu,
                icon = Icons.Rounded.Home,
                topColor = WoodTopLight,
                bottomColor = WoodTopDark,
                testTag = "pause_home_button",
                onClick = onMainMenu
            )
        }
    }
}

@Composable
private fun WinOverlayDialog(
    levelNumber: Int,
    stars: Int,
    score: Int,
    coinsEarned: Int,
    goldensCollected: Int,
    starsCollected: Int,
    autoNextLevel: Boolean,
    strings: com.example.game.LocalizedStrings,
    hasNextLevel: Boolean,
    onToggleAutoNext: () -> Unit,
    onNext: () -> Unit,
    onReplay: () -> Unit,
    onHome: () -> Unit
) {
    var secondsLeft by remember(levelNumber) { androidx.compose.runtime.mutableIntStateOf(3) }
    var countdownPaused by remember(levelNumber) { mutableStateOf(false) }

    LaunchedEffect(levelNumber, autoNextLevel, hasNextLevel, countdownPaused) {
        if (hasNextLevel && autoNextLevel && !countdownPaused) {
            secondsLeft = 3
            while (secondsLeft > 0) {
                kotlinx.coroutines.delay(1000L)
                secondsLeft--
            }
            onNext()
        }
    }

    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        WoodenCardDialog(title = strings.victory) {
            Text(
                text = "${strings.levelComplete} #$levelNumber",
                style = MaterialTheme.typography.titleMedium,
                color = SoftTextOnCream
            )
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 1..3) {
                    val lit = i <= stars
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = if (lit) StarGold else Color(0xFFD7C8B5),
                        modifier = Modifier.size(if (i == 2) 56.dp else 44.dp)
                    )
                }
            }
            if (goldensCollected > 0 || starsCollected > 0) {
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (goldensCollected > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFFF3CD))
                                .border(1.dp, CoinGold, RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text("👑 Gold x$goldensCollected", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7B3F00))
                        }
                    }
                    if (starsCollected > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFE0F7FA))
                                .border(1.dp, SkyBlueTop, RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text("★ Star x$starsCollected", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF01579B))
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CreamSurfaceAlt)
                    .border(1.5.dp, CreamBorder, RoundedCornerShape(16.dp))
                    .padding(vertical = 12.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(strings.score, style = MaterialTheme.typography.labelMedium, color = SoftTextOnCream)
                    Text("$score", style = MaterialTheme.typography.headlineMedium, color = DarkTextOnCream)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(strings.coinsEarned, style = MaterialTheme.typography.labelMedium, color = SoftTextOnCream)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MonetizationOn, null, tint = CoinGold, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("+$coinsEarned", style = MaterialTheme.typography.headlineMedium, color = DarkTextOnCream)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            if (hasNextLevel) {
                val nextLabel = if (autoNextLevel && !countdownPaused && secondsLeft > 0) {
                    "${strings.nextLevel} (${secondsLeft}s)"
                } else {
                    strings.nextLevel
                }
                GlossyActionButton(
                    text = nextLabel,
                    icon = Icons.Rounded.PlayArrow,
                    topColor = PlayGreenTop,
                    bottomColor = PlayGreenDark,
                    testTag = "next_level_button",
                    onClick = onNext
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val autoActive = autoNextLevel && !countdownPaused
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (autoActive) PlayGreenMid.copy(alpha = 0.14f) else CreamSurfaceAlt,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .border(1.dp, if (autoActive) PlayGreenMid else CreamBorder, RoundedCornerShape(14.dp))
                            .clickable {
                                countdownPaused = false
                                onToggleAutoNext()
                            }
                            .testTag("win_auto_next_toggle")
                    ) {
                        Text(
                            text = if (autoActive) "Auto Next: ON (${secondsLeft}s)" else "Auto Next: OFF",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (autoActive) PlayGreenDark else SoftTextOnCream,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlossyActionButton(
                    text = strings.replay,
                    icon = Icons.Rounded.Refresh,
                    topColor = SkyBlueTop,
                    bottomColor = SkyBlueDark,
                    modifier = Modifier.weight(1f),
                    testTag = "win_replay_button",
                    onClick = onReplay
                )
                GlossyActionButton(
                    text = strings.home,
                    icon = Icons.Rounded.Home,
                    topColor = WoodTopLight,
                    bottomColor = WoodTopDark,
                    modifier = Modifier.weight(1f),
                    testTag = "win_home_button",
                    onClick = onHome
                )
            }
        }
    }
}

@Composable
private fun GameOverOverlayDialog(
    score: Int,
    bestScore: Int,
    strings: com.example.game.LocalizedStrings,
    onRetry: () -> Unit,
    onHome: () -> Unit
) {
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        WoodenCardDialog(title = strings.gameOver) {
            Text(
                text = strings.outOfMoves,
                style = MaterialTheme.typography.bodyLarge,
                color = SoftTextOnCream,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CreamSurfaceAlt)
                    .border(1.5.dp, CreamBorder, RoundedCornerShape(16.dp))
                    .padding(vertical = 12.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(strings.score, style = MaterialTheme.typography.labelMedium, color = SoftTextOnCream)
                    Text("$score", style = MaterialTheme.typography.headlineMedium, color = DarkTextOnCream)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(strings.bestScore, style = MaterialTheme.typography.labelMedium, color = SoftTextOnCream)
                    Text("$bestScore", style = MaterialTheme.typography.headlineMedium, color = HeartRed)
                }
            }
            Spacer(Modifier.height(16.dp))
            GlossyActionButton(
                text = strings.retry,
                icon = Icons.Rounded.Refresh,
                topColor = PlayGreenTop,
                bottomColor = PlayGreenDark,
                testTag = "retry_button",
                onClick = onRetry
            )
            Spacer(Modifier.height(10.dp))
            GlossyActionButton(
                text = strings.home,
                icon = Icons.Rounded.Home,
                topColor = WoodTopLight,
                bottomColor = WoodTopDark,
                testTag = "gameover_home_button",
                onClick = onHome
            )
        }
    }
}

@Composable
fun WoodenCardDialog(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = CreamSurface,
        shadowElevation = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(4.dp, WoodTopMid, RoundedCornerShape(28.dp))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(WoodTopLight, WoodTopDark)))
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                content()
            }
        }
    }
}

@Composable
fun GlossyActionButton(
    text: String,
    icon: ImageVector?,
    topColor: Color,
    bottomColor: Color,
    modifier: Modifier = Modifier,
    testTag: String = "",
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(6.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .border(2.5.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            if (icon != null) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CircleToggleButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .testTag(testTag)
                .size(56.dp)
                .clip(CircleShape)
                .background(if (active) PlayGreenMid else Color(0xFFB0BEC5))
                .border(2.5.dp, Color.White, CircleShape)
        ) {
            Icon(icon, label, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = DarkTextOnCream)
    }
}
