package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.game.GameProgress
import com.example.game.GameViewModel
import com.example.game.LevelGenerator
import com.example.game.LevelTier
import com.example.game.ObjectiveType
import com.example.ui.theme.CreamBorder
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.CreamSurfaceAlt
import com.example.ui.theme.DarkTextOnCream
import com.example.ui.theme.PlayGreenDark
import com.example.ui.theme.PlayGreenMid
import com.example.ui.theme.PlayGreenTop
import com.example.ui.theme.SkyBlueDark
import com.example.ui.theme.SkyBlueMid
import com.example.ui.theme.SkyBlueTop
import com.example.ui.theme.SoftTextOnCream
import com.example.ui.theme.StarGold
import com.example.ui.theme.WoodBevelHighlight
import com.example.ui.theme.WoodBorder
import com.example.ui.theme.WoodPillDark
import com.example.ui.theme.WoodTopDark
import com.example.ui.theme.WoodTopLight
import com.example.ui.theme.WoodTopMid
import kotlinx.coroutines.launch
import kotlin.math.sin

@Composable
fun LevelMapScreen(
    progress: GameProgress,
    viewModel: GameViewModel
) {
    BackHandler { viewModel.navigateBack() }
    val strings = viewModel.strings()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var previewLevel by remember { mutableStateOf<Int?>(null) }
    var showJumpDialog by remember { mutableStateOf(false) }

    val pulse by rememberInfiniteTransition(label = "cur_lvl").animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "pulse"
    )

    // Scroll straight to the player's current level
    LaunchedEffect(progress.currentLevel) {
        val targetIdx = (progress.currentLevel - 3).coerceAtLeast(0)
        listState.scrollToItem(targetIdx)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedEnvironmentBackground(
            theme = progress.settings.backgroundTheme,
            envSettings = progress.settings.envAnimation
        )
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.12f)))

        Column(modifier = Modifier.fillMaxSize()) {
            // Wooden Top Header
            ScreenWoodenHeader(
                title = "${strings.levels} (1M)",
                trailingContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PlayGreenMid,
                            modifier = Modifier
                                .border(1.5.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                                .clickable { showJumpDialog = true }
                                .testTag("jump_level_button")
                        ) {
                            Text(
                                text = "Jump #",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(WoodPillDark)
                                .border(1.5.dp, WoodBorder, RoundedCornerShape(16.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Star, null, tint = StarGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${progress.totalStars}", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    }
                },
                onBack = { viewModel.navigateBack() }
            )

            // Quick Chapter Jump Bar spanning 1..1,000,000
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WoodPillDark.copy(alpha = 0.85f))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val chapters = listOf(
                    "Easy 1" to 0,
                    "Med 11" to 10,
                    "Chal 26" to 25,
                    "Hard 51" to 50,
                    "Expert 76" to 75,
                    "Master 101" to 100,
                    "1K" to 999,
                    "10K" to 9_999,
                    "100K" to 99_999,
                    "1M" to 999_999
                )
                chapters.forEach { (label, idx) ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CreamSurface.copy(alpha = 0.94f),
                        modifier = Modifier
                            .clickable { scope.launch { listState.scrollToItem(idx) } }
                            .border(1.5.dp, WoodBevelHighlight, RoundedCornerShape(16.dp))
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = DarkTextOnCream,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Virtualized Scrollable Winding Trail Map (1,000,000 Levels!)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentPadding = PaddingValues(vertical = 20.dp, horizontal = 24.dp)
            ) {
                items(
                    count = LevelGenerator.MAX_LEVEL,
                    key = { index -> index }
                ) { index ->
                    val levelNum = index + 1
                    val unlocked = levelNum <= progress.unlockedLevel
                    val isCurrent = levelNum == progress.currentLevel
                    val stars = progress.levelStars[levelNum] ?: 0
                    val tier = LevelTier.forLevel(levelNum)

                    // Chapter banner divider at tier starts
                    if (levelNum in listOf(1, 2, 11, 26, 51, 76, 101, 1_001, 100_001)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = WoodTopDark.copy(alpha = 0.94f),
                                modifier = Modifier.border(2.dp, StarGold, RoundedCornerShape(18.dp))
                            ) {
                                Text(
                                    text = "${tier.label} • ${"%,d".format(tier.startLevel)}–${"%,d".format(tier.endLevel)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StarGold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    val xBias = sin(index * 0.85) * 0.34 // gentle S-curve trail
                    val nextBias = sin((index + 1) * 0.85) * 0.34

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                    ) {
                        // Dotted winding path connecting node to next node
                        if (index < LevelGenerator.MAX_LEVEL - 1) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val start = Offset((0.5f + xBias.toFloat()) * w, h * 0.45f)
                                val end = Offset((0.5f + nextBias.toFloat()) * w, h * 1.45f)
                                drawLine(
                                    color = if (unlocked) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.35f),
                                    start = start,
                                    end = end,
                                    strokeWidth = 10f,
                                    cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 18f))
                                )
                            }
                        }

                        // Level Node Button positioned along S-curve
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(
                                    start = if (xBias > 0) (xBias * 260).dp else 0.dp,
                                    end = if (xBias < 0) (-xBias * 260).dp else 0.dp
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            val labelText = formatCompactLevel(levelNum)
                            val nodeShape = RoundedCornerShape(32.dp)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .scale(if (isCurrent) pulse else 1f)
                                        .height(62.dp)
                                        .shadow(if (unlocked) 8.dp else 2.dp, nodeShape)
                                        .clip(nodeShape)
                                        .background(
                                            when {
                                                isCurrent -> Brush.verticalGradient(listOf(PlayGreenTop, PlayGreenDark))
                                                unlocked && stars >= 3 -> Brush.verticalGradient(listOf(Color(0xFFFFEA61), Color(0xFFF57C00)))
                                                unlocked -> Brush.verticalGradient(listOf(SkyBlueTop, SkyBlueDark))
                                                else -> Brush.verticalGradient(listOf(Color(0xFF9E9E9E), Color(0xFF616161)))
                                            }
                                        )
                                        .border(
                                            width = if (isCurrent) 4.dp else 3.dp,
                                            color = if (isCurrent) StarGold else Color.White.copy(alpha = 0.85f),
                                            shape = nodeShape
                                        )
                                        .clickable(enabled = unlocked) {
                                            viewModel.sound.playClick()
                                            previewLevel = levelNum
                                        }
                                        .padding(horizontal = if (labelText.length > 3) 14.dp else 20.dp)
                                        .testTag("level_node_$levelNum"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (unlocked) {
                                        Text(
                                            text = labelText,
                                            style = if (labelText.length > 5) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = "Locked",
                                                tint = Color.White.copy(alpha = 0.85f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            if (levelNum >= 100) {
                                                Text(
                                                    text = labelText,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = Color.White.copy(alpha = 0.9f)
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                // 3-star indicator row
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    for (s in 1..3) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = if (unlocked && stars >= s) StarGold else Color.Black.copy(alpha = 0.35f),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Level Preview Launch Dialog
        previewLevel?.let { lvlNum ->
            val cfg = remember(lvlNum) { LevelGenerator.getLevel(lvlNum) }
            val best = progress.levelBestScores[lvlNum] ?: 0
            val stars = progress.levelStars[lvlNum] ?: 0
            Dialog(onDismissRequest = { previewLevel = null }) {
                WoodenCardDialog(title = "${strings.levelShort} ${cfg.levelNumber}") {
                    Text(cfg.title, style = MaterialTheme.typography.titleLarge, color = DarkTextOnCream)
                    Text("${cfg.tier.label} • ${cfg.movesLimit} ${strings.moves}", style = MaterialTheme.typography.bodyMedium, color = SoftTextOnCream)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (s in 1..3) {
                            Icon(
                                Icons.Rounded.Star,
                                null,
                                tint = if (stars >= s) StarGold else Color(0xFFD7C8B5),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val goalLabel = when (cfg.objectiveType) {
                        ObjectiveType.RESCUE_CHICKS -> "🐤 ${strings.rescueChicks}: ${cfg.targetCount}"
                        ObjectiveType.COLLECT_EGGS -> "🥚 ${strings.crackEggs}: ${cfg.targetCount}"
                        ObjectiveType.CLEAR_ALL -> "🫧 ${strings.clearBubbles}: ${cfg.targetCount}"
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CreamSurfaceAlt,
                        modifier = Modifier.border(1.5.dp, CreamBorder, RoundedCornerShape(14.dp))
                    ) {
                        Text(
                            text = if (best > 0) "$goalLabel  •  ${strings.bestScore}: $best" else goalLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = DarkTextOnCream,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    GlossyActionButton(
                        text = strings.play,
                        icon = Icons.Rounded.PlayArrow,
                        topColor = PlayGreenTop,
                        bottomColor = PlayGreenDark,
                        testTag = "launch_preview_level_button",
                        onClick = {
                            previewLevel = null
                            viewModel.startLevel(lvlNum)
                        }
                    )
                }
            }
        }
        // Jump to Level (1..1,000,000) Dialog
        if (showJumpDialog) {
            var input by remember { mutableStateOf(progress.currentLevel.toString()) }
            Dialog(onDismissRequest = { showJumpDialog = false }) {
                WoodenCardDialog(title = "Jump to Level") {
                    Text(
                        text = "Enter a level number from 1 to 1,000,000",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftTextOnCream
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = input,
                        onValueChange = { s -> input = s.filter { it.isDigit() }.take(7) },
                        label = { Text("Level #") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("jump_level_input")
                    )
                    Spacer(Modifier.height(14.dp))
                    GlossyActionButton(
                        text = "Go!",
                        icon = Icons.Rounded.PlayArrow,
                        topColor = PlayGreenTop,
                        bottomColor = PlayGreenDark,
                        testTag = "jump_level_confirm",
                        onClick = {
                            val target = input.toIntOrNull()?.coerceIn(1, LevelGenerator.MAX_LEVEL) ?: 1
                            showJumpDialog = false
                            scope.launch { listState.scrollToItem(target - 1) }
                        }
                    )
                }
            }
        }
    }
}

private fun formatCompactLevel(level: Int): String = when {
    level == 1_000_000 -> "1M"
    level >= 100_000 -> "%,d".format(level)
    level >= 1_000 -> "%,d".format(level)
    else -> level.toString()
}

@Composable
fun ScreenWoodenHeader(
    title: String,
    trailingContent: @Composable (() -> Unit)? = null,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(WoodTopLight, WoodTopMid, WoodTopDark)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .border(1.dp, WoodBorder.copy(alpha = 0.5f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .testTag("screen_back_button")
                .background(WoodPillDark, CircleShape)
                .border(2.dp, WoodBevelHighlight, CircleShape)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = Color.White
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            modifier = Modifier.weight(1f),
            maxLines = 1
        )
        trailingContent?.invoke()
    }
}
