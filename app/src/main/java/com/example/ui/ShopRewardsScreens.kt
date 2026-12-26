package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.DAILY_REWARDS_SCHEDULE
import com.example.game.GameProgress
import com.example.game.GameViewModel
import com.example.game.PowerUpType
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CreamBorder
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.CreamSurfaceAlt
import com.example.ui.theme.CyanProgressStart
import com.example.ui.theme.DarkTextOnCream
import com.example.ui.theme.HeartRed
import com.example.ui.theme.PlayGreenDark
import com.example.ui.theme.PlayGreenMid
import com.example.ui.theme.PlayGreenTop
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.SkyBlueDark
import com.example.ui.theme.SkyBlueMid
import com.example.ui.theme.SoftTextOnCream
import com.example.ui.theme.StarGold
import com.example.ui.theme.WoodBorder
import com.example.ui.theme.WoodPillDark

@Composable
fun DailyRewardsScreen(
    progress: GameProgress,
    viewModel: GameViewModel
) {
    BackHandler { viewModel.navigateBack() }
    val strings = viewModel.strings()
    val canClaim = viewModel.canClaimDailyReward()
    val activeDayIdx = viewModel.nextClaimableDayIndex()

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedEnvironmentBackground(
            theme = progress.settings.backgroundTheme,
            envSettings = progress.settings.envAnimation
        )
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.16f)))

        Column(modifier = Modifier.fillMaxSize()) {
            ScreenWoodenHeader(
                title = strings.dailyRewards,
                trailingContent = {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(WoodPillDark)
                            .border(1.5.dp, WoodBorder, RoundedCornerShape(16.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, null, tint = CoinGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${progress.coins}", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                },
                onBack = { viewModel.navigateBack() }
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentPadding = PaddingValues(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = CreamSurface.copy(alpha = 0.96f),
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                            .border(3.dp, StarGold, RoundedCornerShape(24.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_hero_hen_chick),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(2.dp, CreamBorder, RoundedCornerShape(18.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${strings.streak}: ${progress.dailyStreak} Days",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = DarkTextOnCream
                                )
                                Text(
                                    if (canClaim) "Today's farm gift is ready!" else "Come back tomorrow for your next gift!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SoftTextOnCream
                                )
                            }
                        }
                    }
                }

                items(DAILY_REWARDS_SCHEDULE) { reward ->
                    val dayIdx = reward.day - 1
                    val isClaimed = if (canClaim) dayIdx < activeDayIdx else dayIdx <= activeDayIdx && progress.dailyStreak > 0
                    val isToday = canClaim && dayIdx == activeDayIdx

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isToday) Color(0xFFFFF8DC) else CreamSurface.copy(alpha = 0.94f),
                        shadowElevation = if (isToday) 8.dp else 3.dp,
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                            .border(
                                width = if (isToday) 3.dp else 2.dp,
                                color = if (isToday) PlayGreenMid else if (isClaimed) CreamBorder else WoodBorder.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(20.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isToday -> Brush.verticalGradient(listOf(PlayGreenTop, PlayGreenDark))
                                            isClaimed -> Brush.verticalGradient(listOf(Color(0xFFBDBDBD), Color(0xFF757575)))
                                            else -> Brush.verticalGradient(listOf(StarGold, Color(0xFFE65100)))
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (isClaimed) Icons.Rounded.CheckCircle else Icons.Rounded.CardGiftcard,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Day ${reward.day}", style = MaterialTheme.typography.titleLarge, color = DarkTextOnCream)
                                val bonusText = if (reward.bonusPowerUp != null) {
                                    " + ${reward.bonusCount} ${reward.bonusPowerUp.shortTitle}"
                                } else ""
                                Text(
                                    "${reward.coins} Coins$bonusText",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SoftTextOnCream,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            when {
                                isToday -> {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Brush.verticalGradient(listOf(PlayGreenTop, PlayGreenDark)))
                                            .clickable { viewModel.claimDailyReward() }
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                            .testTag("claim_daily_reward_button")
                                    ) {
                                        Text(strings.claim, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    }
                                }
                                isClaimed -> {
                                    Text(strings.claimed, style = MaterialTheme.typography.labelLarge, color = PlayGreenDark)
                                }
                                else -> {
                                    Text("Locked", style = MaterialTheme.typography.labelMedium, color = SoftTextOnCream)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShopScreen(
    progress: GameProgress,
    viewModel: GameViewModel
) {
    BackHandler { viewModel.navigateBack() }
    val strings = viewModel.strings()
    var feedback by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedEnvironmentBackground(
            theme = progress.settings.backgroundTheme,
            envSettings = progress.settings.envAnimation
        )
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.16f)))

        Column(modifier = Modifier.fillMaxSize()) {
            ScreenWoodenHeader(
                title = strings.shop,
                trailingContent = {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(WoodPillDark)
                            .border(1.5.dp, WoodBorder, RoundedCornerShape(16.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, null, tint = CoinGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${progress.coins}", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                },
                onBack = { viewModel.navigateBack() }
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentPadding = PaddingValues(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CreamSurfaceAlt,
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                            .border(2.dp, CreamBorder, RoundedCornerShape(18.dp))
                    ) {
                        Text(
                            text = feedback ?: "Spend coins earned by winning levels & daily gifts! Zero real-money purchases.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DarkTextOnCream,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Refill Lives card
                item {
                    val isFull = progress.lives >= progress.maxLives
                    ShopItemRow(
                        title = strings.refillLives,
                        description = "Restore all 5 hearts right away (${progress.lives}/${progress.maxLives})",
                        icon = Icons.Rounded.Favorite,
                        iconBg = Brush.radialGradient(listOf(Color(0xFFFF8A80), HeartRed)),
                        price = 100,
                        ownedLabel = if (isFull) strings.fullLives else "${progress.lives}/5",
                        enabled = !isFull && progress.coins >= 100,
                        testTag = "buy_lives_button",
                        onBuy = {
                            val ok = viewModel.refillLives()
                            feedback = if (ok) "Lives refilled to 5/5!" else "Not enough coins or lives full."
                        }
                    )
                }

                items(PowerUpType.entries) { type ->
                    val (icon, brush) = when (type) {
                        PowerUpType.RAINBOW -> Icons.Rounded.AutoAwesome to Brush.radialGradient(listOf(Color(0xFFFF5252), Color(0xFF00BCD4), PurpleAccent))
                        PowerUpType.BOMB -> Icons.Rounded.LocalFireDepartment to Brush.radialGradient(listOf(Color(0xFFFFEA00), Color(0xFFFF6D00), Color(0xFFB71C1C)))
                        PowerUpType.ROCKET -> Icons.Rounded.RocketLaunch to Brush.radialGradient(listOf(CyanProgressStart, SkyBlueMid, SkyBlueDark))
                        PowerUpType.COLOR_CHANGER -> Icons.Rounded.ColorLens to Brush.radialGradient(listOf(Color(0xFFEA80FC), PurpleAccent))
                        PowerUpType.UNDO -> Icons.Rounded.Undo to Brush.radialGradient(listOf(PlayGreenTop, PlayGreenMid, PlayGreenDark))
                    }
                    val owned = progress.powerUps.countOf(type)
                    ShopItemRow(
                        title = type.title,
                        description = type.description,
                        icon = icon,
                        iconBg = brush,
                        price = type.coinPrice,
                        ownedLabel = "x$owned",
                        enabled = progress.coins >= type.coinPrice,
                        testTag = "buy_${type.name.lowercase()}_button",
                        onBuy = {
                            val ok = viewModel.buyPowerUp(type)
                            feedback = if (ok) "Added +1 ${type.title}!" else "Need ${type.coinPrice - progress.coins} more coins."
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ShopItemRow(
    title: String,
    description: String,
    icon: ImageVector,
    iconBg: Brush,
    price: Int,
    ownedLabel: String,
    enabled: Boolean,
    testTag: String,
    onBuy: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = CreamSurface.copy(alpha = 0.96f),
        shadowElevation = 5.dp,
        modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .border(2.5.dp, CreamBorder, RoundedCornerShape(22.dp))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(iconBg)
                    .border(2.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, title, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = DarkTextOnCream)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PurpleAccent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            ownedLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = PurpleAccent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(description, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp), color = SoftTextOnCream)
            }
            Spacer(Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (enabled) Brush.verticalGradient(listOf(PlayGreenTop, PlayGreenDark))
                        else Brush.verticalGradient(listOf(Color(0xFFBDBDBD), Color(0xFF9E9E9E)))
                    )
                    .clickable(enabled = enabled, onClick = onBuy)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.MonetizationOn, null, tint = CoinGold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(3.dp))
                Text("$price", style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
        }
    }
}
