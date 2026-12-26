package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.game.BackgroundTheme
import com.example.game.EnvCritterKind
import com.example.game.EnvironmentAnimationManager
import com.example.game.EnvironmentAnimationSettings
import com.example.game.EnvironmentCategory
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Reusable universal 3D-feel animated environment background.
 * Automatically resolves the active BackgroundTheme via EnvironmentAnimationManager,
 * activates ONLY that theme's layers/objects, pauses cleanly when invisible/paused,
 * and disposes previous particle state when switching themes.
 */
@Composable
fun AnimatedEnvironmentBackground(
    theme: BackgroundTheme,
    envSettings: EnvironmentAnimationSettings,
    modifier: Modifier = Modifier,
    paused: Boolean = false
) {
    val profile = remember(theme) { EnvironmentAnimationManager.profileFor(theme) }
    val activeParticleCount = remember(profile, envSettings.quality, envSettings.particlesEnabled) {
        if (!envSettings.particlesEnabled || !envSettings.effectsEnabled) 0
        else (profile.particleCount * envSettings.quality.particleScale).toInt().coerceAtLeast(4)
    }

    // Re-seeded cleanly per theme & quality (disposes old theme seeds automatically)
    val particleSeeds = remember(theme, activeParticleCount) {
        val rng = Random(theme.ordinal * 997 + 13)
        List(activeParticleCount) {
            EnvParticleSeed(
                x0 = rng.nextFloat(),
                y0 = rng.nextFloat(),
                speedX = 0.55f + rng.nextFloat() * 0.9f,
                speedY = 0.45f + rng.nextFloat() * 0.95f,
                sizeNorm = 0.006f + rng.nextFloat() * 0.009f,
                phase = rng.nextFloat() * 6.28f,
                hueShift = rng.nextFloat()
            )
        }
    }

    var timeSec by remember(theme) { mutableFloatStateOf(0f) }

    val animActive = envSettings.enabled3d && !paused
    LaunchedEffect(theme, animActive, envSettings.quality, envSettings.speedMultiplier, profile.animationSpeed) {
        if (!animActive) return@LaunchedEffect
        var lastNanos = 0L
        val frameMs = envSettings.quality.frameMs
        val rate = (profile.animationSpeed * envSettings.speedMultiplier).coerceIn(0.35f, 2.2f)
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    timeSec += dt * rate
                }
                lastNanos = now
            }
            if (frameMs > 18L) delay(frameMs)
        }
    }

    val windScale = if (envSettings.windEnabled) {
        (profile.windStrength * envSettings.windIntensity).coerceIn(0f, 2.2f)
    } else 0f

    // Subtle real-3D camera breathing sway (gives every background living depth without motion sickness!)
    val swayX = if (animActive && envSettings.effectsEnabled) sin(timeSec * 0.35f) * 1.15f else 0f
    val swayY = if (animActive && envSettings.effectsEnabled) cos(timeSec * 0.28f) * 0.85f else 0f
    val driftPx = if (animActive && envSettings.effectsEnabled) sin(timeSec * 0.26f) * 10f else 0f

    Box(modifier = modifier.fillMaxSize()) {
        // Base background artwork (or procedural 3D-shaded Desert / Snow scene!)
        if (profile.drawableRes != null) {
            Image(
                painter = painterResource(id = profile.drawableRes),
                contentDescription = profile.theme.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (envSettings.enabled3d && envSettings.effectsEnabled) {
                            scaleX = 1.06f
                            scaleY = 1.06f
                            translationX = driftPx
                            rotationX = swayY
                            rotationY = swayX
                            cameraDistance = 16f * density
                        }
                    }
            )
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (envSettings.enabled3d && envSettings.effectsEnabled) {
                            scaleX = 1.03f
                            scaleY = 1.03f
                            rotationY = swayX * 0.6f
                            cameraDistance = 16f * density
                        }
                    }
            ) {
                when (profile.theme) {
                    BackgroundTheme.DESERT -> drawProceduralDesertBase(timeSec, windScale.coerceAtLeast(0.1f), envSettings.shadowsEnabled)
                    BackgroundTheme.SNOW -> drawProceduralSnowBase(timeSec, windScale.coerceAtLeast(0.1f), envSettings.shadowsEnabled)
                    else -> Unit
                }
            }
        }

        if (profile.skyTint != Color.Transparent) {
            Box(modifier = Modifier.fillMaxSize().background(profile.skyTint))
        }

        // Dynamic real-time 3D environment overlay layer
        if (envSettings.enabled3d) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val speed = (profile.animationSpeed * envSettings.speedMultiplier).coerceIn(0.35f, 2.2f)
                val waterSpeed = (profile.waterSpeed * envSettings.speedMultiplier).coerceIn(0.3f, 2.2f)

                if (envSettings.effectsEnabled) {
                    if (profile.hasSunRays) {
                        drawSunlightRays(timeSec, profile.accentColor)
                    }
                    if (profile.hasClouds && envSettings.windEnabled) {
                        drawDriftingClouds(timeSec, windScale.coerceAtLeast(0.25f) * speed)
                    }
                    if (profile.hasFog) {
                        drawDriftingFog(timeSec, windScale.coerceAtLeast(0.2f) * speed)
                    }
                    if (profile.hasHeatShimmer) {
                        drawHeatShimmer(timeSec)
                    }
                    if (profile.hasGlowMushrooms) {
                        drawGlowMushroomsPulse(timeSec)
                    }
                }

                // Water systems: rivers, waves, reflections, fish, waterfalls, 3D fountains
                if (envSettings.waterEnabled && envSettings.effectsEnabled) {
                    profile.river?.let { river ->
                        drawFlowingRiver(
                            spec = river,
                            timeSec = timeSec,
                            speed = waterSpeed,
                            showFish = envSettings.wildlifeEnabled && (EnvCritterKind.FISH in profile.critters)
                        )
                    }
                    profile.waterfalls.forEach { wf ->
                        drawWaterfall(
                            spec = wf,
                            timeSec = timeSec,
                            speed = waterSpeed,
                            isFrozen = profile.category == EnvironmentCategory.SNOW
                        )
                    }
                    if (profile.hasFountain) {
                        drawAnimatedFountain(profile.fountainPivot, timeSec, waterSpeed)
                    }
                }

                // Rotating 3D Windmill blades (Farm & Toy Farm!)
                if (profile.hasWindmill && envSettings.effectsEnabled) {
                    val bladeSpeed = if (envSettings.windEnabled) {
                        (speed * (0.65f + windScale * 0.55f))
                    } else 0.18f
                    drawRotating3dWindmill(
                        pivotNorm = profile.windmillPivot,
                        radiusNorm = profile.windmillRadiusNorm,
                        timeSec = timeSec,
                        speed = bladeSpeed,
                        showShadow = envSettings.shadowsEnabled
                    )
                }

                // Hanging swaying lanterns (Forest) & flickering torches (Sakura)
                if (envSettings.effectsEnabled) {
                    if (profile.lanternPivots.isNotEmpty()) {
                        drawSwingingLanterns(profile.lanternPivots, timeSec, windScale.coerceAtLeast(0.2f))
                    }
                    if (profile.torchPivots.isNotEmpty()) {
                        drawFlickeringTorches(profile.torchPivots, timeSec)
                    }
                }

                // Swaying foreground flora driven by wind strength
                if (profile.hasSwayingFlora && envSettings.windEnabled && envSettings.effectsEnabled) {
                    drawSwayingForegroundFlora(timeSec, windScale.coerceAtLeast(0.2f), profile.accentColor)
                }

                // Living wildlife: birds, butterflies, bees, forest creatures
                if (envSettings.wildlifeEnabled && envSettings.effectsEnabled) {
                    if (EnvCritterKind.BIRDS in profile.critters) {
                        drawFlyingBirds(timeSec, speed, if (envSettings.quality.particleScale < 0.5f) 2 else 4)
                    }
                    if (EnvCritterKind.BUTTERFLIES in profile.critters || EnvCritterKind.BEES in profile.critters) {
                        drawButterfliesAndBees(timeSec, speed, hasBees = EnvCritterKind.BEES in profile.critters)
                    }
                    if (EnvCritterKind.FOREST_ANIMALS in profile.critters) {
                        drawForestBunny(timeSec)
                    }
                }

                // Environmental particles (leaves, petals, blossoms, fireflies, snow, sand, mist)
                if (envSettings.particlesEnabled && envSettings.effectsEnabled && particleSeeds.isNotEmpty()) {
                    drawEnvParticles(profile, particleSeeds, timeSec, speed, windScale.coerceAtLeast(0.2f))
                }
            }
        }
    }
}
