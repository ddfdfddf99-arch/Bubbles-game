package com.example

import com.example.game.AnimationQuality
import com.example.game.BackgroundTheme
import com.example.game.EnvSoundKind
import com.example.game.EnvironmentAnimationManager
import com.example.game.EnvironmentAnimationSettings
import com.example.game.FarmMusicSynth
import com.example.game.GameSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class EnvironmentAnimationManagerTest {

    @Test
    fun allElevenBackgroundsHaveDedicatedProfiles() {
        assertEquals(11, BackgroundTheme.entries.size)
        BackgroundTheme.entries.forEach { theme ->
            val p = EnvironmentAnimationManager.profileFor(theme)
            assertEquals(theme, p.theme)
            assertTrue("Profile ${theme.id} should have particleCount > 0", p.particleCount > 0)
            if (theme != BackgroundTheme.DESERT && theme != BackgroundTheme.SNOW) {
                assertNotNull("Theme ${theme.id} should reference a bundled drawable", p.drawableRes)
            }
        }
        assertTrue(EnvironmentAnimationManager.profileFor(BackgroundTheme.TOY_FARM).hasWindmill)
        assertTrue(EnvironmentAnimationManager.profileFor(BackgroundTheme.FOUNTAIN).hasFountain)
        assertTrue(EnvironmentAnimationManager.profileFor(BackgroundTheme.SAKURA).waterfalls.size >= 3)
        assertNotNull(EnvironmentAnimationManager.profileFor(BackgroundTheme.RIVER).river)
        assertTrue(EnvironmentAnimationManager.profileFor(BackgroundTheme.FOREST).lanternPivots.isNotEmpty())
        assertTrue(EnvironmentAnimationManager.profileFor(BackgroundTheme.DESERT).hasHeatShimmer)
    }

    @Test
    fun allEnvironmentAmbienceClipsAreAudible() {
        val sr = 22050
        EnvSoundKind.entries.forEach { kind ->
            val clip = FarmMusicSynth.buildEnvAmbienceClip(kind, sr)
            val peak = clip.maxOf { abs(it.toInt()) }
            assertTrue("Ambience $kind should be audible, got $peak", peak > 2_000)
        }
    }

    @Test
    fun environmentSettingsDefaultsAndQualityScales() {
        val e = EnvironmentAnimationSettings()
        assertTrue(e.enabled3d)
        assertTrue(e.effectsEnabled)
        assertTrue(e.windEnabled)
        assertTrue(e.waterEnabled)
        assertTrue(e.wildlifeEnabled)
        assertTrue(e.particlesEnabled)
        assertTrue(e.shadowsEnabled)
        assertTrue(e.envSoundEnabled)
        assertTrue(AnimationQuality.LOW.particleScale < AnimationQuality.HIGH.particleScale)
    }

    @Test
    fun autoRotateCyclesAllElevenWorldsAndPalettes() {
        assertTrue(GameSettings().autoRotateTheme)
        val seen = mutableSetOf<BackgroundTheme>()
        val palettes = mutableSetOf<String>()
        var current = BackgroundTheme.entries.first()
        repeat(BackgroundTheme.entries.size) {
            seen.add(current)
            val p = EnvironmentAnimationManager.uiPaletteFor(current)
            palettes.add("${p.accentValue}-${p.progressStart}-${p.pillBackground}")
            current = EnvironmentAnimationManager.nextThemeAfter(current)
        }
        assertEquals(BackgroundTheme.entries.size, seen.size)
        assertEquals(BackgroundTheme.entries.first(), current)
        assertEquals(BackgroundTheme.entries.size, palettes.size)
    }
}
