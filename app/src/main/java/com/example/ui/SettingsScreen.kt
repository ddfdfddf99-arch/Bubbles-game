package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Nature
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.AppLanguage
import com.example.game.BackgroundTheme
import com.example.game.GameProgress
import com.example.game.GameViewModel
import com.example.game.GraphicsQuality
import com.example.ui.theme.CreamBorder
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.CreamSurfaceAlt
import com.example.ui.theme.DarkTextOnCream
import com.example.ui.theme.HeartRed
import com.example.ui.theme.PlayGreenMid
import com.example.ui.theme.SkyBlueDark
import com.example.ui.theme.SoftTextOnCream
import com.example.ui.theme.StarGold
import com.example.ui.theme.WoodTopMid

@Composable
fun SettingsScreen(
    progress: GameProgress,
    viewModel: GameViewModel
) {
    BackHandler { viewModel.navigateBack() }
    val s = progress.settings
    val strings = viewModel.strings()
    var showPrivacy by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var musicStatusMessage by remember { mutableStateOf<String?>(null) }

    val customMusicPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importCustomMusic(uri) { result ->
                musicStatusMessage = result.fold(
                    onSuccess = { name -> "Custom farm track set: $name" },
                    onFailure = { err -> err.message ?: "Could not load audio file." }
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedEnvironmentBackground(
            theme = s.backgroundTheme,
            envSettings = s.envAnimation
        )
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.16f)))

        Column(modifier = Modifier.fillMaxSize()) {
            ScreenWoodenHeader(
                title = strings.settings,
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
                // Complete Farm Music, Voices, Birds & SFX card
                item {
                    SettingsSectionCard(title = "Farm Audio & Voices") {
                        SettingSwitchRow(Icons.Rounded.MusicNote, "Farm Music", s.musicEnabled, "switch_music") {
                            viewModel.toggleMusic()
                        }
                        SettingVolumeSlider(
                            label = "Music Volume",
                            value = s.musicVolume,
                            enabled = s.musicEnabled,
                            testTag = "slider_music_volume",
                            onChange = { v -> viewModel.updateSettings(playFeedback = false) { it.copy(musicVolume = v) } }
                        )
                        Spacer(Modifier.height(4.dp))
                        // Custom music upload (MP3, WAV, OGG)
                        val activeCustomName = viewModel.sound.getCustomMusicName(s.customMusicFileName)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(CreamSurfaceAlt)
                                .border(1.5.dp, CreamBorder, RoundedCornerShape(14.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = activeCustomName?.let { "Playing custom: $it" }
                                    ?: "Built-in melody: Flute, Guitar, Piano, Xylophone & Bells",
                                style = MaterialTheme.typography.labelMedium,
                                color = DarkTextOnCream
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(SkyBlueDark)
                                        .clickable {
                                            customMusicPicker.launch(
                                                arrayOf("audio/mpeg", "audio/wav", "audio/x-wav", "audio/ogg", "application/ogg", "audio/*")
                                            )
                                        }
                                        .padding(horizontal = 12.dp, vertical = 14.dp)
                                        .testTag("upload_custom_music_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.UploadFile, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Upload MP3 / WAV / OGG",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                                if (activeCustomName != null) {
                                    Row(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(HeartRed.copy(alpha = 0.14f))
                                            .border(1.dp, HeartRed.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                            .clickable {
                                                viewModel.clearCustomMusic()
                                                musicStatusMessage = "Switched back to built-in farm melody."
                                            }
                                            .testTag("clear_custom_music_button"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Rounded.Close, "Reset music", tint = HeartRed, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                            musicStatusMessage?.let { msg ->
                                Text(msg, style = MaterialTheme.typography.labelSmall, color = PlayGreenMid)
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        SettingSwitchRow(Icons.Rounded.RecordVoiceOver, "Mother Hen Voice", s.henVoiceEnabled, "switch_hen_voice") {
                            viewModel.toggleHenVoice()
                        }
                        SettingVolumeSlider(
                            label = "Hen Voice Volume",
                            value = s.henVoiceVolume,
                            enabled = s.henVoiceEnabled,
                            testTag = "slider_hen_volume",
                            onChange = { v -> viewModel.updateSettings(playFeedback = false) { it.copy(henVoiceVolume = v) } }
                        )

                        SettingSwitchRow(Icons.Rounded.ChildCare, "Baby Chick Voice", s.chickVoiceEnabled, "switch_chick_voice") {
                            viewModel.toggleChickVoice()
                        }
                        SettingVolumeSlider(
                            label = "Chick Voice Volume",
                            value = s.chickVoiceVolume,
                            enabled = s.chickVoiceEnabled,
                            testTag = "slider_chick_volume",
                            onChange = { v -> viewModel.updateSettings(playFeedback = false) { it.copy(chickVoiceVolume = v) } }
                        )

                        SettingSwitchRow(Icons.Rounded.Nature, "Bird Sounds & Ambience", s.birdSoundsEnabled, "switch_bird_sounds") {
                            viewModel.toggleBirdSounds()
                        }
                        SettingVolumeSlider(
                            label = "Bird Sounds Volume",
                            value = s.birdSoundsVolume,
                            enabled = s.birdSoundsEnabled,
                            testTag = "slider_bird_volume",
                            onChange = { v -> viewModel.updateSettings(playFeedback = false) { it.copy(birdSoundsVolume = v) } }
                        )

                        SettingSwitchRow(Icons.Rounded.VolumeUp, strings.soundEffects, s.sfxEnabled, "switch_sfx") {
                            viewModel.toggleSfx()
                        }
                        SettingVolumeSlider(
                            label = "Sound Effects Volume",
                            value = s.sfxVolume,
                            enabled = s.sfxEnabled,
                            testTag = "slider_sfx_volume",
                            onChange = { v -> viewModel.updateSettings(playFeedback = false) { it.copy(sfxVolume = v) } }
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                GlossyActionButton(
                                    text = "Test Hen",
                                    icon = Icons.Rounded.RecordVoiceOver,
                                    topColor = StarGold,
                                    bottomColor = Color(0xFFE65100),
                                    testTag = "test_hen_voice_button",
                                    onClick = {
                                        viewModel.sound.notifyUserInteraction()
                                        viewModel.sound.playChickenCluck(clucks = 3)
                                    }
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                GlossyActionButton(
                                    text = "Test Birds",
                                    icon = Icons.Rounded.Nature,
                                    topColor = PlayGreenMid,
                                    bottomColor = Color(0xFF1F870D),
                                    testTag = "test_bird_sounds_button",
                                    onClick = {
                                        viewModel.sound.playBirdSample()
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        SettingSwitchRow(Icons.Rounded.Vibration, strings.vibration, s.vibrationEnabled, "switch_vibration") {
                            viewModel.updateSettings { it.copy(vibrationEnabled = !it.vibrationEnabled) }
                        }
                        SettingSwitchRow(Icons.Rounded.Lightbulb, strings.tutorial, s.tutorialEnabled, "switch_tutorial") {
                            viewModel.updateSettings { it.copy(tutorialEnabled = !it.tutorialEnabled) }
                        }
                        SettingSwitchRow(Icons.Rounded.PlayArrow, "Auto-Next Level (Golden & Star Waves)", s.autoNextLevel, "switch_auto_next_level") {
                            viewModel.toggleAutoNextLevel()
                        }
                    }
                }

                // All 11 animated 3D background worlds with live preview & customizer
                item {
                    EnvironmentThemePickerCard(
                        selectedTheme = s.backgroundTheme,
                        autoRotateTheme = s.autoRotateTheme,
                        envSettings = s.envAnimation,
                        onToggleAutoRotate = { viewModel.toggleAutoRotateTheme() },
                        onSelectTheme = { bg -> viewModel.selectCustomTheme(bg) }
                    )
                }

                // Complete ENVIRONMENT ANIMATION customization settings
                item {
                    EnvironmentAnimationSettingsCard(
                        env = s.envAnimation,
                        viewModel = viewModel
                    )
                }

                // Graphics Quality & Language
                item {
                    SettingsSectionCard(title = strings.graphicsQuality) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GraphicsQuality.entries.forEach { q ->
                                val selected = s.graphicsQuality == q
                                ChoiceChipPill(
                                    icon = Icons.Rounded.HighQuality,
                                    label = q.displayName,
                                    selected = selected,
                                    modifier = Modifier.weight(1f),
                                    onClick = { viewModel.updateSettings { it.copy(graphicsQuality = q) } }
                                )
                            }
                        }
                    }
                }

                item {
                    SettingsSectionCard(title = strings.language) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(AppLanguage.EN, AppLanguage.ES).forEach { lang ->
                                    ChoiceChipPill(
                                        icon = Icons.Rounded.Language,
                                        label = lang.displayName,
                                        selected = s.language == lang,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.updateSettings { it.copy(language = lang) } }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(AppLanguage.FR, AppLanguage.HI).forEach { lang ->
                                    ChoiceChipPill(
                                        icon = Icons.Rounded.Language,
                                        label = lang.displayName,
                                        selected = s.language == lang,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.updateSettings { it.copy(language = lang) } }
                                    )
                                }
                            }
                        }
                    }
                }

                // Privacy & Reset Progress
                item {
                    SettingsSectionCard(title = "Data & Info") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(CreamSurfaceAlt)
                                .clickable { showPrivacy = true }
                                .padding(14.dp)
                                .testTag("privacy_policy_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PrivacyTip, null, tint = SkyBlueDark)
                            Spacer(Modifier.width(12.dp))
                            Text(strings.privacyPolicy, style = MaterialTheme.typography.titleMedium, color = DarkTextOnCream)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(HeartRed.copy(alpha = 0.12f))
                                .border(1.5.dp, HeartRed.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .clickable { showResetConfirm = true }
                                .padding(14.dp)
                                .testTag("reset_progress_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.DeleteForever, null, tint = HeartRed)
                            Spacer(Modifier.width(12.dp))
                            Text(strings.resetProgress, style = MaterialTheme.typography.titleMedium, color = HeartRed)
                        }
                    }
                }

                // Back to Game / Menu
                item {
                    Spacer(Modifier.height(4.dp))
                    GlossyActionButton(
                        text = strings.mainMenu,
                        icon = null,
                        topColor = PlayGreenMid,
                        bottomColor = Color(0xFF1F870D),
                        modifier = Modifier.widthIn(max = 520.dp),
                        testTag = "settings_done_button",
                        onClick = { viewModel.navigateBack() }
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
        }

        if (showPrivacy) {
            AlertDialog(
                onDismissRequest = { showPrivacy = false },
                title = { Text(strings.privacyPolicy) },
                text = { Text(stringResource(R.string.privacy_policy_body)) },
                confirmButton = {
                    TextButton(onClick = { showPrivacy = false }) {
                        Text("OK")
                    }
                }
            )
        }

        if (showResetConfirm) {
            AlertDialog(
                onDismissRequest = { showResetConfirm = false },
                title = { Text(strings.resetProgress) },
                text = { Text(strings.resetWarning) },
                dismissButton = {
                    TextButton(onClick = { showResetConfirm = false }) {
                        Text(strings.cancel)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        showResetConfirm = false
                        viewModel.resetAllProgress()
                    }) {
                        Text(strings.confirm, color = HeartRed)
                    }
                }
            )
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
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
            Text(title, style = MaterialTheme.typography.titleMedium, color = WoodTopMid)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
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
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (checked) PlayGreenMid else SoftTextOnCream, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = DarkTextOnCream, modifier = Modifier.weight(1f))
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
private fun SettingVolumeSlider(
    label: String,
    value: Float,
    enabled: Boolean,
    testTag: String,
    onChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 36.dp, end = 4.dp, bottom = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = SoftTextOnCream)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = DarkTextOnCream)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            enabled = enabled,
            valueRange = 0f..1f,
            modifier = Modifier.testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = PlayGreenMid,
                activeTrackColor = PlayGreenMid
            )
        )
    }
}

@Composable
private fun ChoiceChipPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) PlayGreenMid else CreamSurfaceAlt)
            .border(1.5.dp, if (selected) Color.White else CreamBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = if (selected) Color.White else SoftTextOnCream, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) Color.White else DarkTextOnCream, maxLines = 1)
    }
}
