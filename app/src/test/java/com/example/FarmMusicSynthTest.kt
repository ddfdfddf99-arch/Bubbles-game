package com.example

import com.example.game.FarmMusicSynth
import com.example.game.GameSettings
import com.example.game.VoiceSchedulerMode
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class FarmMusicSynthTest {

    @Test
    fun menuAndGameplayLoopsAreNonSilentAndSeamlessLength() {
        val sr = 22050
        val menu = FarmMusicSynth.buildMenuLoop(sr)
        val gameplay = FarmMusicSynth.buildGameplayLoop(sr)

        assertTrue("Menu loop should be > 15s", menu.size > sr * 15)
        assertTrue("Gameplay loop should be > 12s", gameplay.size > sr * 12)

        val menuMax = menu.maxOf { abs(it.toInt()) }
        val gameMax = gameplay.maxOf { abs(it.toInt()) }
        assertTrue("Menu loop should have healthy amplitude, got $menuMax", menuMax in 8_000..32_767)
        assertTrue("Gameplay loop should have healthy amplitude, got $gameMax", gameMax in 8_000..32_767)
    }

    @Test
    fun jinglesAndBirdClipsGenerateValidPcm() {
        val sr = 22050
        val victory = FarmMusicSynth.buildVictoryJingle(sr)
        val gameOver = FarmMusicSynth.buildGameOverJingle(sr)
        assertTrue(victory.size > sr * 2)
        assertTrue(gameOver.size > sr * 2)
        assertTrue(victory.maxOf { abs(it.toInt()) } > 8_000)
        assertTrue(gameOver.maxOf { abs(it.toInt()) } > 8_000)

        for (v in 0..2) {
            val bird = FarmMusicSynth.buildBirdSongClip(v, sr)
            assertTrue("Bird clip $v should be audible", bird.maxOf { abs(it.toInt()) } > 4_000)
        }
    }

    @Test
    fun settingsDefaultsExposeAllFarmAudioControls() {
        val s = GameSettings()
        assertTrue(s.musicEnabled)
        assertTrue(s.henVoiceEnabled)
        assertTrue(s.chickVoiceEnabled)
        assertTrue(s.birdSoundsEnabled)
        assertTrue(s.sfxEnabled)
        assertTrue(s.chickVoiceVolume in 0f..1f)
        assertTrue(s.birdSoundsVolume in 0f..1f)
        assertTrue(VoiceSchedulerMode.SETTINGS in VoiceSchedulerMode.entries)
    }
}
