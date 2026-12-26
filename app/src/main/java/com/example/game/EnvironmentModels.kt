package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.R

enum class EnvironmentCategory(val label: String) {
    FARM("Farm"),
    MOUNTAIN("Mountain"),
    RIVER("River & Lake"),
    FOUNTAIN("Fountain"),
    FOREST("Forest"),
    GARDEN("Garden"),
    DESERT("Desert"),
    SNOW("Snow")
}

enum class AnimationQuality(val id: String, val displayName: String, val particleScale: Float, val frameMs: Long) {
    LOW("low", "Low", 0.42f, 45L),
    MEDIUM("medium", "Medium", 0.72f, 28L),
    HIGH("high", "High", 1.0f, 16L);

    companion object {
        fun fromId(id: String): AnimationQuality = entries.find { it.id == id } ?: HIGH
    }
}

enum class EnvParticleKind {
    LEAVES,
    PETALS,
    BLOSSOMS,
    FIREFLIES,
    SPORES,
    SNOWFLAKES,
    SAND,
    MIST
}

enum class EnvCritterKind {
    BIRDS,
    BUTTERFLIES,
    BEES,
    FISH,
    FOREST_ANIMALS
}

enum class EnvSoundKind {
    FARM_BIRDS,
    MOUNTAIN_WIND,
    RIVER_FLOW,
    FOUNTAIN_SPLASH,
    FOREST_MYSTIC,
    GARDEN_BUZZ,
    DESERT_WIND,
    SNOW_BREEZE
}

data class WaterfallSpec(
    val topCenter: Offset,     // normalized (0..1)
    val bottomCenter: Offset,  // normalized (0..1)
    val widthNorm: Float
)

data class RiverSpec(
    val topY: Float,
    val bottomY: Float,
    val leftTopX: Float,
    val rightTopX: Float,
    val leftBottomX: Float,
    val rightBottomX: Float,
    val hasFish: Boolean = true,
    val waveColor: Color = Color(0x66E1F5FE),
    val shimmerColor: Color = Color(0x99FFFFFF)
)

data class EnvironmentAnimationSettings(
    val enabled3d: Boolean = true,
    val effectsEnabled: Boolean = true,
    val windEnabled: Boolean = true,
    val waterEnabled: Boolean = true,
    val wildlifeEnabled: Boolean = true,
    val particlesEnabled: Boolean = true,
    val shadowsEnabled: Boolean = true,
    val quality: AnimationQuality = AnimationQuality.HIGH,
    val envSoundEnabled: Boolean = true,
    val speedMultiplier: Float = 1.0f,
    val windIntensity: Float = 1.0f
)

data class UiHudPalette(
    val barTop: Color,
    val barMid: Color,
    val barBottom: Color,
    val pillBackground: Color,
    val borderGlow: Color,
    val labelMuted: Color,
    val accentValue: Color,
    val progressStart: Color,
    val progressEnd: Color
)

data class EnvironmentProfile(
    val theme: BackgroundTheme,
    val category: EnvironmentCategory,
    val drawableRes: Int?, // null for procedural 3D-shaded worlds (Desert & Snow)
    val subtitle: String,
    val accentColor: Color,
    val skyTint: Color = Color.Transparent,
    val shadowAlpha: Float = 0.22f,
    val windStrength: Float = 0.7f,
    val waterSpeed: Float = 1.0f,
    val animationSpeed: Float = 1.0f,
    val hasClouds: Boolean = false,
    val hasFog: Boolean = false,
    val hasSunRays: Boolean = false,
    val hasHeatShimmer: Boolean = false,
    val hasWindmill: Boolean = false,
    val windmillPivot: Offset = Offset(0.47f, 0.19f),
    val windmillRadiusNorm: Float = 0.15f,
    val hasFountain: Boolean = false,
    val fountainPivot: Offset = Offset(0.57f, 0.45f),
    val waterfalls: List<WaterfallSpec> = emptyList(),
    val river: RiverSpec? = null,
    val lanternPivots: List<Offset> = emptyList(),
    val torchPivots: List<Offset> = emptyList(),
    val hasSwayingFlora: Boolean = false,
    val hasGlowMushrooms: Boolean = false,
    val particleKind: EnvParticleKind = EnvParticleKind.LEAVES,
    val particleColor: Color = Color(0xFF9CCC65),
    val particleCount: Int = 18,
    val critters: Set<EnvCritterKind> = emptySet(),
    val soundKind: EnvSoundKind = EnvSoundKind.FARM_BIRDS
)

/**
 * Central reusable Environment Animation Manager.
 * Automatically resolves any existing (or future registered) BackgroundTheme
 * into its dedicated 3D environment animation profile.
 */
object EnvironmentAnimationManager {

    private val customProfiles = mutableMapOf<BackgroundTheme, EnvironmentProfile>()

    fun registerProfile(profile: EnvironmentProfile) {
        customProfiles[profile.theme] = profile
    }

    fun profileFor(theme: BackgroundTheme): EnvironmentProfile {
        customProfiles[theme]?.let { return it }
        return builtInProfiles[theme] ?: builtInProfiles.getValue(BackgroundTheme.TOY_FARM)
    }

    fun drawableFor(theme: BackgroundTheme): Int =
        profileFor(theme).drawableRes ?: R.drawable.img_env_toy_farm

    fun nextThemeAfter(theme: BackgroundTheme): BackgroundTheme {
        val list = BackgroundTheme.entries
        val idx = list.indexOf(theme)
        return list[(idx + 1) % list.size]
    }

    fun uiPaletteFor(theme: BackgroundTheme): UiHudPalette = when (theme) {
        BackgroundTheme.TOY_FARM -> UiHudPalette(
            Color(0xD85C3310), Color(0xD83E210A), Color(0xE0281405),
            Color(0xB8211104), Color(0xAAFFCC80), Color(0xCCFFE0B2), Color(0xFFFFD54F),
            Color(0xFFFFB74D), Color(0xFFFFEE58)
        )
        BackgroundTheme.MOUNTAIN -> UiHudPalette(
            Color(0xD41B3A4B), Color(0xD4122634), Color(0xDC0B1A24),
            Color(0xB808141C), Color(0xAA80DEEA), Color(0xCCCFD8DC), Color(0xFF4FC3F7),
            Color(0xFF29B6F6), Color(0xFF80DEEA)
        )
        BackgroundTheme.FOUNTAIN -> UiHudPalette(
            Color(0xD40E4D57), Color(0xD409363E), Color(0xDC05242A),
            Color(0xB8041C21), Color(0xAA84FFFF), Color(0xCCB2EBF2), Color(0xFFFFE082),
            Color(0xFF26C6DA), Color(0xFFA7FFEB)
        )
        BackgroundTheme.RIVER -> UiHudPalette(
            Color(0xD40D47A1), Color(0xD40A2E6E), Color(0xDC071E47),
            Color(0xB8061738), Color(0xAA81D4FA), Color(0xCCBBDEFB), Color(0xFF80DEEA),
            Color(0xFF00B0FF), Color(0xFF69F0AE)
        )
        BackgroundTheme.FOREST -> UiHudPalette(
            Color(0xD82B1E4E), Color(0xD81D1336), Color(0xE0120B24),
            Color(0xB80F0920), Color(0xAAB39DDB), Color(0xCCE1BEE7), Color(0xFFFFEE58),
            Color(0xFF7E57C2), Color(0xFF4DD0E1)
        )
        BackgroundTheme.SAKURA -> UiHudPalette(
            Color(0xD45B2340), Color(0xD43F172C), Color(0xDC2A0E1D),
            Color(0xB8210A16), Color(0xAAF48FB1), Color(0xCCFCE4EC), Color(0xFFFFD54F),
            Color(0xFFEC407A), Color(0xFFF8BBD0)
        )
        BackgroundTheme.MEADOW -> UiHudPalette(
            Color(0xD42E5C1E), Color(0xD41F4014), Color(0xDC13290C),
            Color(0xB80E2009), Color(0xAAA5D6A7), Color(0xCCDCEDC8), Color(0xFFFFEE58),
            Color(0xFF66BB6A), Color(0xFFD4E157)
        )
        BackgroundTheme.TWILIGHT -> UiHudPalette(
            Color(0xD81A2346), Color(0xD8121933), Color(0xE00B0F22),
            Color(0xB8080B1A), Color(0xAA9FA8DA), Color(0xCCC5CAE9), Color(0xFFFFE082),
            Color(0xFF5C6BC0), Color(0xFF4FC3F7)
        )
        BackgroundTheme.ORCHARD -> UiHudPalette(
            Color(0xD46E3C0C), Color(0xD44C2807), Color(0xDC321A04),
            Color(0xB8261302), Color(0xAAFFD54F), Color(0xCCFFECB3), Color(0xFFFFCA28),
            Color(0xFFFFA726), Color(0xFFFFEE58)
        )
        BackgroundTheme.DESERT -> UiHudPalette(
            Color(0xD47A4014), Color(0xD4572B0C), Color(0xDC3B1C06),
            Color(0xB82B1404), Color(0xAAFFCC80), Color(0xCCFFE0B2), Color(0xFFFFE082),
            Color(0xFFFF9800), Color(0xFFFFEB3B)
        )
        BackgroundTheme.SNOW -> UiHudPalette(
            Color(0xD423476A), Color(0xD418314A), Color(0xDC0F2031),
            Color(0xB80B1825), Color(0xAAB3E5FC), Color(0xCCE1F5FE), Color(0xFF81D4FA),
            Color(0xFF4FC3F7), Color(0xFFFFFFFF)
        )
    }

    private val builtInProfiles: Map<BackgroundTheme, EnvironmentProfile> = mapOf(
        // 1. User-attached 3D Toy Farm Village (rotating windmill, chickens, corn/leaves, butterflies)
        BackgroundTheme.TOY_FARM to EnvironmentProfile(
            theme = BackgroundTheme.TOY_FARM,
            category = EnvironmentCategory.FARM,
            drawableRes = R.drawable.img_env_toy_farm,
            subtitle = "Windmill • Butterflies • Farm",
            accentColor = Color(0xFFFF9800),
            shadowAlpha = 0.24f,
            windStrength = 0.72f,
            animationSpeed = 1.0f,
            hasClouds = true,
            hasSunRays = true,
            hasWindmill = true,
            windmillPivot = Offset(0.475f, 0.195f),
            windmillRadiusNorm = 0.145f,
            hasSwayingFlora = true,
            particleKind = EnvParticleKind.LEAVES,
            particleColor = Color(0xFFAED581),
            particleCount = 16,
            critters = setOf(EnvCritterKind.BIRDS, EnvCritterKind.BUTTERFLIES),
            soundKind = EnvSoundKind.FARM_BIRDS
        ),

        // 2. User-attached Alpine Mountain & Stream
        BackgroundTheme.MOUNTAIN to EnvironmentProfile(
            theme = BackgroundTheme.MOUNTAIN,
            category = EnvironmentCategory.MOUNTAIN,
            drawableRes = R.drawable.img_env_mountain,
            subtitle = "Peaks • Fog • Stream",
            accentColor = Color(0xFF29B6F6),
            shadowAlpha = 0.20f,
            windStrength = 0.92f,
            waterSpeed = 1.15f,
            hasClouds = true,
            hasFog = true,
            hasSunRays = true,
            waterfalls = listOf(
                WaterfallSpec(Offset(0.66f, 0.62f), Offset(0.66f, 0.72f), 0.11f)
            ),
            river = RiverSpec(
                topY = 0.62f, bottomY = 1.0f,
                leftTopX = 0.56f, rightTopX = 0.78f,
                leftBottomX = 0.48f, rightBottomX = 0.96f,
                hasFish = true
            ),
            hasSwayingFlora = true,
            particleKind = EnvParticleKind.MIST,
            particleColor = Color(0xCCFFFFFF),
            particleCount = 20,
            critters = setOf(EnvCritterKind.BIRDS),
            soundKind = EnvSoundKind.MOUNTAIN_WIND
        ),

        // 3. User-attached Royal Fountain Garden
        BackgroundTheme.FOUNTAIN to EnvironmentProfile(
            theme = BackgroundTheme.FOUNTAIN,
            category = EnvironmentCategory.FOUNTAIN,
            drawableRes = R.drawable.img_env_fountain,
            subtitle = "3D Fountain • Bees • Petals",
            accentColor = Color(0xFF00ACC1),
            shadowAlpha = 0.20f,
            windStrength = 0.52f,
            waterSpeed = 1.25f,
            hasClouds = true,
            hasSunRays = true,
            hasFountain = true,
            fountainPivot = Offset(0.585f, 0.355f),
            river = RiverSpec(
                topY = 0.47f, bottomY = 0.58f,
                leftTopX = 0.35f, rightTopX = 0.80f,
                leftBottomX = 0.33f, rightBottomX = 0.82f,
                hasFish = false,
                waveColor = Color(0x70B3E5FC)
            ),
            hasSwayingFlora = true,
            particleKind = EnvParticleKind.BLOSSOMS,
            particleColor = Color(0xFFFFF59D),
            particleCount = 20,
            critters = setOf(EnvCritterKind.BUTTERFLIES, EnvCritterKind.BEES, EnvCritterKind.BIRDS),
            soundKind = EnvSoundKind.FOUNTAIN_SPLASH
        ),

        // 4. User-attached Emerald River Valley
        BackgroundTheme.RIVER to EnvironmentProfile(
            theme = BackgroundTheme.RIVER,
            category = EnvironmentCategory.RIVER,
            drawableRes = R.drawable.img_env_river,
            subtitle = "Waves • Fish • Ripples",
            accentColor = Color(0xFF0288D1),
            shadowAlpha = 0.18f,
            windStrength = 0.65f,
            waterSpeed = 1.15f,
            hasClouds = true,
            hasSunRays = true,
            river = RiverSpec(
                topY = 0.44f, bottomY = 1.0f,
                leftTopX = 0.40f, rightTopX = 0.58f,
                leftBottomX = 0.14f, rightBottomX = 0.96f,
                hasFish = true
            ),
            hasSwayingFlora = true,
            particleKind = EnvParticleKind.LEAVES,
            particleColor = Color(0xFF81C784),
            particleCount = 16,
            critters = setOf(EnvCritterKind.FISH, EnvCritterKind.BIRDS, EnvCritterKind.BUTTERFLIES),
            soundKind = EnvSoundKind.RIVER_FLOW
        ),

        // 5. User-attached Mystic Glowing Mushroom Forest
        BackgroundTheme.FOREST to EnvironmentProfile(
            theme = BackgroundTheme.FOREST,
            category = EnvironmentCategory.FOREST,
            drawableRes = R.drawable.img_env_forest,
            subtitle = "Fireflies • Lanterns • Glow",
            accentColor = Color(0xFF7E57C2),
            skyTint = Color(0x1E0D1B2A),
            shadowAlpha = 0.28f,
            windStrength = 0.45f,
            hasFog = true,
            hasSunRays = true,
            hasGlowMushrooms = true,
            lanternPivots = listOf(
                Offset(0.13f, 0.25f),
                Offset(0.51f, 0.30f),
                Offset(0.84f, 0.21f)
            ),
            hasSwayingFlora = true,
            particleKind = EnvParticleKind.FIREFLIES,
            particleColor = Color(0xFFFFEE58),
            particleCount = 26,
            critters = setOf(EnvCritterKind.BUTTERFLIES, EnvCritterKind.FOREST_ANIMALS),
            soundKind = EnvSoundKind.FOREST_MYSTIC
        ),

        // 6. User-attached Sakura Waterfall Sanctuary
        BackgroundTheme.SAKURA to EnvironmentProfile(
            theme = BackgroundTheme.SAKURA,
            category = EnvironmentCategory.FOUNTAIN,
            drawableRes = R.drawable.img_env_sakura,
            subtitle = "Waterfalls • Petals • Mist",
            accentColor = Color(0xFFEC407A),
            shadowAlpha = 0.20f,
            windStrength = 0.68f,
            waterSpeed = 1.25f,
            hasClouds = true,
            hasFog = true,
            hasSunRays = true,
            waterfalls = listOf(
                WaterfallSpec(Offset(0.50f, 0.41f), Offset(0.50f, 0.72f), 0.10f),
                WaterfallSpec(Offset(0.28f, 0.63f), Offset(0.36f, 0.78f), 0.08f),
                WaterfallSpec(Offset(0.68f, 0.64f), Offset(0.67f, 0.82f), 0.09f)
            ),
            river = RiverSpec(
                topY = 0.72f, bottomY = 1.0f,
                leftTopX = 0.22f, rightTopX = 0.78f,
                leftBottomX = 0.10f, rightBottomX = 0.90f,
                hasFish = true
            ),
            torchPivots = listOf(Offset(0.43f, 0.89f), Offset(0.62f, 0.83f)),
            hasSwayingFlora = true,
            particleKind = EnvParticleKind.PETALS,
            particleColor = Color(0xFFF48FB1),
            particleCount = 28,
            critters = setOf(EnvCritterKind.BIRDS, EnvCritterKind.BUTTERFLIES),
            soundKind = EnvSoundKind.FOUNTAIN_SPLASH
        ),

        // 7. Existing Sunny Meadow Farm
        BackgroundTheme.MEADOW to EnvironmentProfile(
            theme = BackgroundTheme.MEADOW,
            category = EnvironmentCategory.FARM,
            drawableRes = R.drawable.img_bg_meadow,
            subtitle = "Classic Meadow • Windmill",
            accentColor = Color(0xFF66BB6A),
            shadowAlpha = 0.20f,
            windStrength = 0.75f,
            hasClouds = true,
            hasSunRays = true,
            hasWindmill = true,
            windmillPivot = Offset(0.18f, 0.36f),
            windmillRadiusNorm = 0.10f,
            hasSwayingFlora = true,
            particleKind = EnvParticleKind.LEAVES,
            particleColor = Color(0xFFA5D6A7),
            particleCount = 16,
            critters = setOf(EnvCritterKind.BIRDS, EnvCritterKind.BUTTERFLIES),
            soundKind = EnvSoundKind.FARM_BIRDS
        ),

        // 8. Existing Starlit Dusk
        BackgroundTheme.TWILIGHT to EnvironmentProfile(
            theme = BackgroundTheme.TWILIGHT,
            category = EnvironmentCategory.FOREST,
            drawableRes = R.drawable.img_bg_twilight,
            subtitle = "Fireflies • Stars • Mist",
            accentColor = Color(0xFF5C6BC0),
            skyTint = Color(0x20091224),
            shadowAlpha = 0.26f,
            windStrength = 0.42f,
            hasFog = true,
            hasSwayingFlora = true,
            particleKind = EnvParticleKind.FIREFLIES,
            particleColor = Color(0xFFFFF176),
            particleCount = 24,
            critters = setOf(EnvCritterKind.BIRDS, EnvCritterKind.FOREST_ANIMALS),
            soundKind = EnvSoundKind.FOREST_MYSTIC
        ),

        // 9. Existing Golden Orchard Garden
        BackgroundTheme.ORCHARD to EnvironmentProfile(
            theme = BackgroundTheme.ORCHARD,
            category = EnvironmentCategory.GARDEN,
            drawableRes = R.drawable.img_bg_orchard,
            subtitle = "Bees • Blossoms • Breeze",
            accentColor = Color(0xFFFFB300),
            shadowAlpha = 0.20f,
            windStrength = 0.62f,
            hasClouds = true,
            hasSunRays = true,
            hasSwayingFlora = true,
            particleKind = EnvParticleKind.PETALS,
            particleColor = Color(0xFFFFE082),
            particleCount = 22,
            critters = setOf(EnvCritterKind.BUTTERFLIES, EnvCritterKind.BEES, EnvCritterKind.BIRDS),
            soundKind = EnvSoundKind.GARDEN_BUZZ
        ),

        // 10. Procedural 3D-shaded Golden Desert Dunes & Oasis
        BackgroundTheme.DESERT to EnvironmentProfile(
            theme = BackgroundTheme.DESERT,
            category = EnvironmentCategory.DESERT,
            drawableRes = null,
            subtitle = "Dunes • Sandstorm • Heat",
            accentColor = Color(0xFFFFA726),
            shadowAlpha = 0.26f,
            windStrength = 1.25f,
            animationSpeed = 1.15f,
            hasClouds = true,
            hasSunRays = true,
            hasHeatShimmer = true,
            hasSwayingFlora = true,
            particleKind = EnvParticleKind.SAND,
            particleColor = Color(0xFFFFCC80),
            particleCount = 34,
            critters = setOf(EnvCritterKind.BIRDS),
            soundKind = EnvSoundKind.DESERT_WIND
        ),

        // 11. Procedural 3D-shaded Winter Snow Peaks & Frozen Waterfall
        BackgroundTheme.SNOW to EnvironmentProfile(
            theme = BackgroundTheme.SNOW,
            category = EnvironmentCategory.SNOW,
            drawableRes = null,
            subtitle = "Snowfall • Ice Fall • Wind",
            accentColor = Color(0xFF4FC3F7),
            shadowAlpha = 0.22f,
            windStrength = 0.90f,
            waterSpeed = 0.65f,
            hasClouds = true,
            hasFog = true,
            waterfalls = listOf(
                WaterfallSpec(Offset(0.72f, 0.48f), Offset(0.72f, 0.80f), 0.11f)
            ),
            hasSwayingFlora = true,
            particleKind = EnvParticleKind.SNOWFLAKES,
            particleColor = Color(0xFFFFFFFF),
            particleCount = 38,
            critters = setOf(EnvCritterKind.BIRDS),
            soundKind = EnvSoundKind.SNOW_BREEZE
        )
    )
}
