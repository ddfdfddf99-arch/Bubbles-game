package com.example.ui

import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.AppRoute
import com.example.game.BubbleColor
import com.example.game.BubbleKind
import com.example.game.GameProgress
import com.example.game.GameViewModel
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CreamBorder
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.DarkTextOnCream
import com.example.ui.theme.HeartRed
import com.example.ui.theme.PlayGreenDark
import com.example.ui.theme.PlayGreenMid
import com.example.ui.theme.PlayGreenTop
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.SkyBlueDark
import com.example.ui.theme.SkyBlueTop
import com.example.ui.theme.StarGold
import com.example.ui.theme.StarGoldDeep
import com.example.ui.theme.WoodBevelHighlight
import com.example.ui.theme.WoodBorder
import com.example.ui.theme.WoodPillDark
import com.example.ui.theme.WoodTopDark
import com.example.ui.theme.WoodTopLight
import com.example.ui.theme.WoodTopMid
import kotlin.math.sin

private val FARM_AVATARS = listOf("🐔", "🐤", "🐮", "🐰", "🌻")

@Composable
fun MainMenuScreen(
    progress: GameProgress,
    viewModel: GameViewModel
) {
    val strings = viewModel.strings()
    val rewardReady = viewModel.canClaimDailyReward()
    var showProfileDialog by remember { mutableStateOf(false) }

    val inf = rememberInfiniteTransition(label = "menu_anim")
    val vocalState by viewModel.henVocalState.collectAsStateWithLifecycle()
    val floatPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "float"
    )
    val playPulse by inf.animateFloat(
        initialValue = 1f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "play_pulse"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Universal 3D animated environment background
        AnimatedEnvironmentBackground(
            theme = progress.settings.backgroundTheme,
            envSettings = progress.settings.envAnimation
        )

        // Subtle animated drifting glossy background bubbles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val seeds = listOf(
                Triple(0.12f, 0.22f, BubbleColor.RED),
                Triple(0.88f, 0.26f, BubbleColor.YELLOW),
                Triple(0.15f, 0.62f, BubbleColor.BLUE),
                Triple(0.86f, 0.56f, BubbleColor.GREEN),
                Triple(0.50f, 0.14f, BubbleColor.PURPLE),
            )
            seeds.forEachIndexed { i, (bx, by, col) ->
                val dy = sin(floatPhase + i * 1.4f) * 20f
                drawGlossyBubble(
                    center = Offset(bx * w, by * h + dy),
                    radius = 24f + (i % 3) * 8f,
                    color = col,
                    kind = BubbleKind.NORMAL,
                    timeSec = floatPhase,
                    alpha = 0.72f
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // --- TOP PROFILE & CURRENCY BAR ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Editable Player Profile Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(WoodPillDark.copy(alpha = 0.92f))
                        .border(2.dp, WoodBevelHighlight, RoundedCornerShape(24.dp))
                        .clickable { showProfileDialog = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("profile_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = FARM_AVATARS.getOrElse(progress.profile.avatarIndex) { "🐔" },
                        fontSize = 20.sp
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = progress.profile.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1
                    )
                }

                // Coins + Lives
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusChip(
                        icon = Icons.Rounded.MonetizationOn,
                        iconTint = CoinGold,
                        text = "${progress.coins}",
                        onClick = { viewModel.navigateTo(AppRoute.Shop) }
                    )
                    StatusChip(
                        icon = Icons.Rounded.Favorite,
                        iconTint = HeartRed,
                        text = "${progress.lives}/${progress.maxLives}",
                        onClick = { viewModel.navigateTo(AppRoute.Shop) }
                    )
                }
            }

            // Quick Audio Toggles aligned right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Best Score + Total Stars Badge
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(CreamSurface.copy(alpha = 0.92f))
                        .border(2.dp, CreamBorder, RoundedCornerShape(18.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, null, tint = StarGoldDeep, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${strings.bestScore}: ${progress.bestScore}", style = MaterialTheme.typography.labelLarge, color = DarkTextOnCream)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Star, null, tint = StarGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("${progress.totalStars}", style = MaterialTheme.typography.labelLarge, color = DarkTextOnCream)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = { viewModel.toggleHenVoice() },
                        modifier = Modifier
                            .testTag("menu_hen_voice_toggle")
                            .background(WoodPillDark.copy(alpha = 0.9f), CircleShape)
                            .border(2.dp, WoodBevelHighlight, CircleShape)
                    ) {
                        Text(
                            text = if (progress.settings.henVoiceEnabled) "🐔" else "🔇",
                            fontSize = 18.sp
                        )
                    }
                    IconButton(
                        onClick = { viewModel.toggleMusic() },
                        modifier = Modifier
                            .testTag("menu_music_toggle")
                            .background(WoodPillDark.copy(alpha = 0.9f), CircleShape)
                            .border(2.dp, WoodBevelHighlight, CircleShape)
                    ) {
                        Icon(
                            if (progress.settings.musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                            contentDescription = stringResource(R.string.cd_music),
                            tint = if (progress.settings.musicEnabled) StarGold else Color.LightGray,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = { viewModel.toggleSfx() },
                        modifier = Modifier
                            .testTag("menu_sfx_toggle")
                            .background(WoodPillDark.copy(alpha = 0.9f), CircleShape)
                            .border(2.dp, WoodBevelHighlight, CircleShape)
                    ) {
                        Icon(
                            if (progress.settings.sfxEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = stringResource(R.string.cd_sound),
                            tint = if (progress.settings.sfxEnabled) PlayGreenTop else Color.LightGray,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // --- TITLE LOGO ---
            Box(
                modifier = Modifier
                    .shadow(10.dp, RoundedCornerShape(30.dp))
                    .clip(RoundedCornerShape(30.dp))
                    .background(Brush.verticalGradient(listOf(WoodTopLight, WoodTopMid, WoodTopDark)))
                    .border(3.5.dp, StarGold, RoundedCornerShape(30.dp))
                    .padding(horizontal = 28.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "SUNNY POP",
                    style = MaterialTheme.typography.displayMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(14.dp))

            // --- FEATURED ORIGINAL MASCOT ART (Tap to hear Mother Hen cluck!) ---
            val heroScale = if (vocalState.isHenSpeaking) 1f + vocalState.beakOpen * 0.035f else 1f
            Box(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(0.86f)
                    .scale(heroScale)
                    .shadow(14.dp, RoundedCornerShape(30.dp))
                    .clip(RoundedCornerShape(30.dp))
                    .border(4.dp, if (vocalState.isHenSpeaking) StarGold else Color.White.copy(alpha = 0.92f), RoundedCornerShape(30.dp))
                    .clickable {
                        viewModel.sound.notifyUserInteraction()
                        viewModel.sound.playChickenCluck(clucks = 2)
                    }
                    .testTag("menu_mascot_card")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_hen_chick),
                    contentDescription = stringResource(R.string.cd_mascot),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(215.dp),
                    contentScale = ContentScale.Crop
                )
                // Automatic speech bubble showing Mother Hen / Baby Chick clucking!
                val menuCaption = vocalState.speechCaption ?: vocalState.chickCaption
                if (menuCaption != null) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.96f),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .border(2.5.dp, if (vocalState.isHenSpeaking) WoodTopMid else StarGold, RoundedCornerShape(20.dp))
                    ) {
                        Text(
                            text = if (vocalState.isHenSpeaking) "🐔 $menuCaption" else "🐤 $menuCaption",
                            style = MaterialTheme.typography.labelLarge,
                            color = DarkTextOnCream,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // --- HERO PLAY BUTTON ---
            Box(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(0.88f)
                    .scale(playPulse)
                    .height(68.dp)
                    .shadow(12.dp, RoundedCornerShape(34.dp))
                    .clip(RoundedCornerShape(34.dp))
                    .background(Brush.verticalGradient(listOf(PlayGreenTop, PlayGreenMid, PlayGreenDark)))
                    .border(4.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(34.dp))
                    .clickable { viewModel.startLevel(progress.currentLevel) }
                    .testTag("play_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${strings.play} • ${strings.levelShort} ${progress.currentLevel}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // --- 2x2 MENU CARD GRID ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MenuTileButton(
                        title = strings.levels,
                        subtitle = "${"%,d".format(progress.unlockedLevel)} / 1M",
                        icon = Icons.Rounded.Map,
                        topColor = SkyBlueTop,
                        bottomColor = SkyBlueDark,
                        modifier = Modifier.weight(1f),
                        testTag = "levels_button",
                        onClick = { viewModel.navigateTo(AppRoute.LevelMap) }
                    )
                    MenuTileButton(
                        title = strings.dailyRewards,
                        subtitle = if (rewardReady) "Ready!" else "${strings.streak} ${progress.dailyStreak}",
                        icon = Icons.Rounded.CardGiftcard,
                        topColor = Color(0xFFFFCA28),
                        bottomColor = Color(0xFFE65100),
                        badgeDot = rewardReady,
                        modifier = Modifier.weight(1f),
                        testTag = "rewards_button",
                        onClick = { viewModel.navigateTo(AppRoute.DailyRewards) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MenuTileButton(
                        title = strings.shop,
                        subtitle = "${progress.coins} Coins",
                        icon = Icons.Rounded.ShoppingBag,
                        topColor = Color(0xFFBA68C8),
                        bottomColor = PurpleAccent,
                        modifier = Modifier.weight(1f),
                        testTag = "shop_button",
                        onClick = { viewModel.navigateTo(AppRoute.Shop) }
                    )
                    MenuTileButton(
                        title = strings.settings,
                        subtitle = progress.settings.backgroundTheme.displayName.substringBefore(" "),
                        icon = Icons.Rounded.Settings,
                        topColor = WoodTopLight,
                        bottomColor = WoodTopDark,
                        modifier = Modifier.weight(1f),
                        testTag = "settings_button",
                        onClick = { viewModel.navigateTo(AppRoute.Settings) }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }

        if (showProfileDialog) {
            ProfileEditDialog(
                initialName = progress.profile.name,
                initialAvatar = progress.profile.avatarIndex,
                onDismiss = { showProfileDialog = false },
                onSave = { name, av ->
                    viewModel.updateProfile(name, av)
                    showProfileDialog = false
                }
            )
        }
    }
}

@Composable
private fun StatusChip(
    icon: ImageVector,
    iconTint: Color,
    text: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(WoodPillDark.copy(alpha = 0.92f))
            .border(1.5.dp, WoodBevelHighlight, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = iconTint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = Color.White)
    }
}

@Composable
private fun MenuTileButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    topColor: Color,
    bottomColor: Color,
    badgeDot: Boolean = false,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(82.dp)
            .shadow(8.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .border(2.5.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, title, tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.88f), maxLines = 1)
            }
        }
        if (badgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(HeartRed)
                    .border(2.dp, Color.White, CircleShape)
            )
        }
    }
}

@Composable
private fun ProfileEditDialog(
    initialName: String,
    initialAvatar: Int,
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var avatar by remember { mutableIntStateOf(initialAvatar) }

    Dialog(onDismissRequest = onDismiss) {
        WoodenCardDialog(title = "Farmer Profile") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                FARM_AVATARS.forEachIndexed { idx, emoji ->
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (avatar == idx) StarGold else CreamSurface)
                            .border(2.5.dp, if (avatar == idx) WoodBorder else CreamBorder, CircleShape)
                            .clickable { avatar = idx },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 24.sp)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 18) name = it },
                label = { Text("Nickname") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            GlossyActionButton(
                text = "Save",
                icon = null,
                topColor = PlayGreenTop,
                bottomColor = PlayGreenDark,
                testTag = "save_profile_button",
                onClick = { onSave(name, avatar) }
            )
        }
    }
}
