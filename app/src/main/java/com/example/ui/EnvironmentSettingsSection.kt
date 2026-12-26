package com.example.ui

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FlutterDash
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.AnimationQuality
import com.example.game.BackgroundTheme
import com.example.game.EnvironmentAnimationManager
import com.example.game.EnvironmentAnimationSettings
import com.example.game.GameViewModel
import com.example.ui.theme.CreamBorder
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.CreamSurfaceAlt
import com.example.ui.theme.DarkTextOnCream
import com.example.ui.theme.PlayGreenMid
import com.example.ui.theme.SoftTextOnCream
import com.example.ui.theme.StarGold
import com.example.ui.theme.WoodTopMid

@Composable
fun EnvironmentThemePickerCard(
    selectedTheme: BackgroundTheme,
    autoRotateTheme: Boolean,
    envSettings: EnvironmentAnimationSettings,
    onToggleAutoRotate: () -> Unit,
    onSelectTheme: (BackgroundTheme) -> Unit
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
        Column(modifier = Modifier.padding(16.dp)) {
            val activeProfile = EnvironmentAnimationManager.profileFor(selectedTheme)
            Text("3D Background Worlds & UI Skins (11)", style = MaterialTheme.typography.titleMedium, color = WoodTopMid)
            Text(
                text = "UI & world auto-change every level. Pick one to customize now—auto-change resumes next level!",
                style = MaterialTheme.typography.labelSmall,
                color = SoftTextOnCream
            )
            Spacer(Modifier.height(6.dp))
            EnvSwitchRow(
                icon = Icons.Rounded.AutoAwesome,
                label = "Auto-Change UI & World Every Level",
                checked = autoRotateTheme,
                testTag = "switch_auto_rotate_theme",
                onToggle = onToggleAutoRotate
            )
            Spacer(Modifier.height(8.dp))

            // Live animated mini-preview of the currently active world
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(2.5.dp, PlayGreenMid, RoundedCornerShape(16.dp))
            ) {
                AnimatedEnvironmentBackground(
                    theme = selectedTheme,
                    envSettings = envSettings,
                    modifier = Modifier.fillMaxSize(),
                    paused = false
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column {
                        Text(selectedTheme.displayName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(
                            "${activeProfile.category.label} • ${activeProfile.subtitle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // 2-column grid of all 11 backgrounds (6 user-attached worlds + 3 classics + Desert & Snow)
            val rows = BackgroundTheme.entries.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { bg ->
                            val profile = EnvironmentAnimationManager.profileFor(bg)
                            val selected = selectedTheme == bg
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) StarGold.copy(alpha = 0.25f) else CreamSurfaceAlt)
                                    .border(
                                        width = if (selected) 3.dp else 1.5.dp,
                                        color = if (selected) PlayGreenMid else CreamBorder,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectTheme(bg) }
                                    .padding(6.dp)
                                    .testTag("bg_${bg.id}")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(68.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    ) {
                                        if (profile.drawableRes != null) {
                                            Image(
                                                painter = painterResource(id = profile.drawableRes),
                                                contentDescription = bg.displayName,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                if (bg == BackgroundTheme.DESERT) {
                                                    drawProceduralDesertBase(0.5f, 0.7f, false)
                                                } else {
                                                    drawProceduralSnowBase(0.5f, 0.7f, false)
                                                }
                                            }
                                        }
                                        if (selected) {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = PlayGreenMid,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(20.dp)
                                                    .background(Color.White, RoundedCornerShape(10.dp))
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = bg.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DarkTextOnCream,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = profile.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SoftTextOnCream,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EnvironmentAnimationSettingsCard(
    env: EnvironmentAnimationSettings,
    viewModel: GameViewModel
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
        Column(modifier = Modifier.padding(16.dp)) {
            Text("ENVIRONMENT ANIMATION", style = MaterialTheme.typography.titleMedium, color = WoodTopMid)
            Text(
                text = "Customize every 3D world effect, speed, and wind strength",
                style = MaterialTheme.typography.labelSmall,
                color = SoftTextOnCream
            )
            Spacer(Modifier.height(10.dp))

            EnvSwitchRow(Icons.Rounded.ViewInAr, "3D Animation", env.enabled3d, "switch_env_3d") {
                viewModel.updateSettings { it.copy(envAnimation = it.envAnimation.copy(enabled3d = !it.envAnimation.enabled3d)) }
            }
            EnvSwitchRow(Icons.Rounded.AutoAwesome, "Environment Effects", env.effectsEnabled, "switch_env_effects") {
                viewModel.updateSettings { it.copy(envAnimation = it.envAnimation.copy(effectsEnabled = !it.envAnimation.effectsEnabled)) }
            }
            EnvSwitchRow(Icons.Rounded.Air, "Wind Animation", env.windEnabled, "switch_env_wind") {
                viewModel.updateSettings { it.copy(envAnimation = it.envAnimation.copy(windEnabled = !it.envAnimation.windEnabled)) }
            }
            EnvSwitchRow(Icons.Rounded.Water, "Water Animation", env.waterEnabled, "switch_env_water") {
                viewModel.updateSettings { it.copy(envAnimation = it.envAnimation.copy(waterEnabled = !it.envAnimation.waterEnabled)) }
            }
            EnvSwitchRow(Icons.Rounded.FlutterDash, "Birds and Animals", env.wildlifeEnabled, "switch_env_wildlife") {
                viewModel.updateSettings { it.copy(envAnimation = it.envAnimation.copy(wildlifeEnabled = !it.envAnimation.wildlifeEnabled)) }
            }
            EnvSwitchRow(Icons.Rounded.BlurOn, "Particle Effects", env.particlesEnabled, "switch_env_particles") {
                viewModel.updateSettings { it.copy(envAnimation = it.envAnimation.copy(particlesEnabled = !it.envAnimation.particlesEnabled)) }
            }
            EnvSwitchRow(Icons.Rounded.Layers, "Shadows", env.shadowsEnabled, "switch_env_shadows") {
                viewModel.updateSettings { it.copy(envAnimation = it.envAnimation.copy(shadowsEnabled = !it.envAnimation.shadowsEnabled)) }
            }
            EnvSwitchRow(Icons.Rounded.SurroundSound, "Environmental Sound", env.envSoundEnabled, "switch_env_sound") {
                viewModel.updateSettings { it.copy(envAnimation = it.envAnimation.copy(envSoundEnabled = !it.envAnimation.envSoundEnabled)) }
            }

            Spacer(Modifier.height(8.dp))
            Text("Animation Quality", style = MaterialTheme.typography.labelLarge, color = DarkTextOnCream)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimationQuality.entries.forEach { q ->
                    val selected = env.quality == q
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) PlayGreenMid else CreamSurfaceAlt)
                            .border(1.5.dp, if (selected) Color.White else CreamBorder, RoundedCornerShape(14.dp))
                            .clickable {
                                viewModel.updateSettings { it.copy(envAnimation = it.envAnimation.copy(quality = q)) }
                            }
                            .padding(horizontal = 8.dp, vertical = 12.dp)
                            .testTag("env_quality_${q.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.HighQuality, null, tint = if (selected) Color.White else SoftTextOnCream, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(q.displayName, style = MaterialTheme.typography.labelMedium, color = if (selected) Color.White else DarkTextOnCream, maxLines = 1)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            EnvSliderRow(
                label = "Animation Speed",
                valueText = "${String.format("%.1f", env.speedMultiplier)}x",
                value = env.speedMultiplier,
                range = 0.4f..1.8f,
                enabled = env.enabled3d,
                testTag = "slider_env_speed",
                onChange = { v ->
                    viewModel.updateSettings(playFeedback = false) {
                        it.copy(envAnimation = it.envAnimation.copy(speedMultiplier = v))
                    }
                }
            )
            EnvSliderRow(
                label = "Wind Strength",
                valueText = "${(env.windIntensity * 100).toInt()}%",
                value = env.windIntensity,
                range = 0.2f..1.8f,
                enabled = env.enabled3d && env.windEnabled,
                testTag = "slider_env_wind",
                onChange = { v ->
                    viewModel.updateSettings(playFeedback = false) {
                        it.copy(envAnimation = it.envAnimation.copy(windIntensity = v))
                    }
                }
            )
        }
    }
}

@Composable
private fun EnvSwitchRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    testTag: String,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (checked) PlayGreenMid else SoftTextOnCream, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = DarkTextOnCream, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PlayGreenMid
            )
        )
    }
}

@Composable
private fun EnvSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    testTag: String,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = SoftTextOnCream)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = DarkTextOnCream)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            enabled = enabled,
            valueRange = range,
            modifier = Modifier.testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = PlayGreenMid,
                activeTrackColor = PlayGreenMid
            )
        )
    }
}
