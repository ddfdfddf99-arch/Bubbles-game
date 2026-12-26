package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BubbleBlueDark
import com.example.ui.theme.BubbleBlueIcon
import com.example.ui.theme.BubbleBlueLight
import com.example.ui.theme.BubbleBlueMid
import com.example.ui.theme.BubbleGreenDark
import com.example.ui.theme.BubbleGreenIcon
import com.example.ui.theme.BubbleGreenLight
import com.example.ui.theme.BubbleGreenMid
import com.example.ui.theme.BubblePurpleDark
import com.example.ui.theme.BubblePurpleIcon
import com.example.ui.theme.BubblePurpleLight
import com.example.ui.theme.BubblePurpleMid
import com.example.ui.theme.BubbleRedDark
import com.example.ui.theme.BubbleRedIcon
import com.example.ui.theme.BubbleRedLight
import com.example.ui.theme.BubbleRedMid
import com.example.ui.theme.BubbleYellowDark
import com.example.ui.theme.BubbleYellowIcon
import com.example.ui.theme.BubbleYellowLight
import com.example.ui.theme.BubbleYellowMid

enum class BubbleColor(
    val light: Color,
    val mid: Color,
    val dark: Color,
    val iconColor: Color,
    val label: String
) {
    BLUE(BubbleBlueLight, BubbleBlueMid, BubbleBlueDark, BubbleBlueIcon, "Blue"),
    GREEN(BubbleGreenLight, BubbleGreenMid, BubbleGreenDark, BubbleGreenIcon, "Green"),
    RED(BubbleRedLight, BubbleRedMid, BubbleRedDark, BubbleRedIcon, "Red"),
    YELLOW(BubbleYellowLight, BubbleYellowMid, BubbleYellowDark, BubbleYellowIcon, "Yellow"),
    PURPLE(BubblePurpleLight, BubblePurpleMid, BubblePurpleDark, BubblePurpleIcon, "Purple");

    companion object {
        val ALL = entries
    }
}

enum class BubbleKind {
    NORMAL,
    EGG,           // Cracked spotted egg objective target
    CHICK,         // Rescue baby chick pod objective target
    BOMB_HAZARD,   // Black blast bomb sitting on grid (explodes neighbors when hit/matched)
    BARREL_HAZARD, // Wooden powder barrel (explodes horizontal line when hit!)
    RAINBOW,       // Fired wildcard rainbow bubble
    BOMB_POWER,    // Fired explosive bomb power-up
    ROCKET_POWER,  // Fired horizontal row-clearing rocket
    GOLDEN,        // Special golden point & coin bonus bubble (+150 pts, +10 coins)
    STAR,          // Special star progress & sparkle bonus bubble (+200 pts, +15 coins, star burst)
}

data class GridPos(val row: Int, val col: Int)

data class BubbleCell(
    val row: Int,
    val col: Int,
    val color: BubbleColor,
    val kind: BubbleKind = BubbleKind.NORMAL,
    val wobblePhase: Float = 0f,
    val hitAnim: Float = 0f
)

data class WoodenBumper(
    val x1: Float, // Normalized board width (0f..1f)
    val y1: Float, // Normalized in board units (rows * rowStep)
    val x2: Float,
    val y2: Float,
    val thicknessNorm: Float = 0.046f
)

enum class ObjectiveType {
    CLEAR_ALL,
    RESCUE_CHICKS,
    COLLECT_EGGS
}

enum class LevelTier(val label: String, val startLevel: Int, val endLevel: Int) {
    TUTORIAL("Tutorial", 1, 1),
    EASY("Easy", 2, 10),
    MEDIUM("Medium", 11, 25),
    CHALLENGING("Challenging", 26, 50),
    HARD("Hard", 51, 75),
    EXPERT("Expert", 76, 100),
    MASTER("Master", 101, 1_000),
    CHAMPION("Champion", 1_001, 100_000),
    LEGEND("Legend", 100_001, 1_000_000);

    companion object {
        fun forLevel(level: Int): LevelTier = when {
            level <= 1 -> TUTORIAL
            level <= 10 -> EASY
            level <= 25 -> MEDIUM
            level <= 50 -> CHALLENGING
            level <= 75 -> HARD
            level <= 100 -> EXPERT
            level <= 1_000 -> MASTER
            level <= 100_000 -> CHAMPION
            else -> LEGEND
        }
    }
}

data class LevelConfig(
    val levelNumber: Int,
    val title: String,
    val tier: LevelTier,
    val colors: List<BubbleColor>,
    val movesLimit: Int,
    val objectiveType: ObjectiveType,
    val targetCount: Int,
    val starThresholds: Triple<Int, Int, Int>,
    val coinReward: Int,
    val initialBubbles: List<BubbleCell>,
    val bumpers: List<WoodenBumper>,
    val colsEven: Int = HexGrid.COLS_EVEN,
    val isTutorial: Boolean = false,
    val bonusWaves: Int = 0
)

enum class PowerUpType(
    val title: String,
    val shortTitle: String,
    val description: String,
    val coinPrice: Int
) {
    RAINBOW("Rainbow Orb", "Rainbow", "Matches any color cluster!", 120),
    BOMB("Blast Bomb", "Bomb", "Explodes surrounding bubbles!", 140),
    ROCKET("Sky Rocket", "Rocket", "Clears an entire row!", 160),
    COLOR_CHANGER("Color Swap", "Color", "Switches to the best color!", 80),
    UNDO("Undo Shot", "Undo", "Reverses your last shot!", 60),
}

enum class BackgroundTheme(val id: String, val displayName: String) {
    TOY_FARM("toy_farm", "3D Toy Farm"),
    MOUNTAIN("mountain", "Alpine Mountain"),
    FOUNTAIN("fountain", "Royal Fountain"),
    RIVER("river", "Emerald River"),
    FOREST("forest", "Mystic Forest"),
    SAKURA("sakura", "Sakura Waterfall"),
    MEADOW("meadow", "Sunny Meadow"),
    TWILIGHT("twilight", "Starlit Dusk"),
    ORCHARD("orchard", "Golden Orchard"),
    DESERT("desert", "Golden Desert"),
    SNOW("snow", "Winter Snow");

    companion object {
        fun fromId(id: String): BackgroundTheme = entries.find { it.id == id } ?: TOY_FARM
    }
}

enum class GraphicsQuality(val id: String, val displayName: String) {
    STANDARD("standard", "Standard"),
    HIGH("high", "High");

    companion object {
        fun fromId(id: String): GraphicsQuality = entries.find { it.id == id } ?: HIGH
    }
}

enum class AppLanguage(val code: String, val displayName: String) {
    EN("en", "English"),
    ES("es", "Español"),
    FR("fr", "Français"),
    HI("hi", "हिन्दी");

    companion object {
        fun fromCode(code: String): AppLanguage = entries.find { it.code == code } ?: EN
    }
}

data class GameSettings(
    val henVoiceEnabled: Boolean = true,
    val chickVoiceEnabled: Boolean = true,
    val birdSoundsEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val henVoiceVolume: Float = 0.85f,
    val chickVoiceVolume: Float = 0.80f,
    val birdSoundsVolume: Float = 0.65f,
    val musicVolume: Float = 0.55f,
    val sfxVolume: Float = 0.80f,
    val customMusicFileName: String? = null,
    val vibrationEnabled: Boolean = true,
    val backgroundTheme: BackgroundTheme = BackgroundTheme.TOY_FARM,
    val autoRotateTheme: Boolean = true,
    val autoNextLevel: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val language: AppLanguage = AppLanguage.EN,
    val tutorialEnabled: Boolean = true,
    val envAnimation: EnvironmentAnimationSettings = EnvironmentAnimationSettings()
)

enum class VoiceSchedulerMode {
    MENU,
    SETTINGS,
    IDLE,
    GAMEPLAY,
    PAUSED,
    SUSPENDED
}

data class HenVocalState(
    val isHenSpeaking: Boolean = false,
    val beakOpen: Float = 0f,
    val headTiltDeg: Float = 0f,
    val wingFlap: Float = 0f,
    val happyEyes: Boolean = false,
    val speechCaption: String? = null,
    val isChickSpeaking: Boolean = false,
    val chickBeakOpen: Float = 0f,
    val chickCaption: String? = null
)

data class PlayerProfile(
    val name: String = "Farmer",
    val avatarIndex: Int = 0
)

data class PowerUpCounts(
    val rainbow: Int = 3,
    val bomb: Int = 3,
    val rocket: Int = 2,
    val colorChanger: Int = 4,
    val undo: Int = 4
) {
    fun countOf(type: PowerUpType): Int = when (type) {
        PowerUpType.RAINBOW -> rainbow
        PowerUpType.BOMB -> bomb
        PowerUpType.ROCKET -> rocket
        PowerUpType.COLOR_CHANGER -> colorChanger
        PowerUpType.UNDO -> undo
    }

    fun adjusted(type: PowerUpType, delta: Int): PowerUpCounts = when (type) {
        PowerUpType.RAINBOW -> copy(rainbow = (rainbow + delta).coerceAtLeast(0))
        PowerUpType.BOMB -> copy(bomb = (bomb + delta).coerceAtLeast(0))
        PowerUpType.ROCKET -> copy(rocket = (rocket + delta).coerceAtLeast(0))
        PowerUpType.COLOR_CHANGER -> copy(colorChanger = (colorChanger + delta).coerceAtLeast(0))
        PowerUpType.UNDO -> copy(undo = (undo + delta).coerceAtLeast(0))
    }
}

data class GameProgress(
    val currentLevel: Int = 1,
    val unlockedLevel: Int = 1,
    val bestScore: Int = 0,
    val currentScore: Int = 0,
    val coins: Int = 350,
    val lives: Int = 5,
    val maxLives: Int = 5,
    val lastLifeLossEpochMs: Long = 0L,
    val levelStars: Map<Int, Int> = emptyMap(),
    val levelBestScores: Map<Int, Int> = emptyMap(),
    val powerUps: PowerUpCounts = PowerUpCounts(),
    val dailyStreak: Int = 0,
    val lastDailyClaimDay: String = "",
    val profile: PlayerProfile = PlayerProfile(),
    val settings: GameSettings = GameSettings()
) {
    val totalStars: Int get() = levelStars.values.sum()
}

data class DailyRewardDay(
    val day: Int,
    val coins: Int,
    val bonusPowerUp: PowerUpType? = null,
    val bonusCount: Int = 0
)

val DAILY_REWARDS_SCHEDULE = listOf(
    DailyRewardDay(1, 75),
    DailyRewardDay(2, 100, PowerUpType.COLOR_CHANGER, 1),
    DailyRewardDay(3, 125, PowerUpType.UNDO, 1),
    DailyRewardDay(4, 160, PowerUpType.RAINBOW, 1),
    DailyRewardDay(5, 200, PowerUpType.BOMB, 1),
    DailyRewardDay(6, 250, PowerUpType.ROCKET, 1),
    DailyRewardDay(7, 450, PowerUpType.RAINBOW, 2),
)

enum class CharacterMood {
    IDLE,
    HAPPY,
    EXCITED,
    WORRIED,
    WIN,
    LOSE
}

enum class GamePhase {
    PLAYING,
    PAUSED,
    WIN,
    GAME_OVER
}

sealed interface AppRoute {
    data object Menu : AppRoute
    data object LevelMap : AppRoute
    data class Gameplay(val levelNumber: Int) : AppRoute
    data object DailyRewards : AppRoute
    data object Shop : AppRoute
    data object Settings : AppRoute
}

// --- Live Canvas Physics Entities ---

data class ActiveShot(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: BubbleColor,
    val kind: BubbleKind,
    val trail: MutableList<Pair<Float, Float>> = mutableListOf()
)

data class FallingBubble(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: BubbleColor,
    val kind: BubbleKind,
    var rotation: Float = 0f,
    var vRot: Float = 0f,
    val scoredPot: Boolean = false
)

data class PopEffect(
    val x: Float,
    val y: Float,
    val color: BubbleColor,
    val kind: BubbleKind,
    var age: Float = 0f,
    val duration: Float = 0.28f
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float,
    val isStar: Boolean = false,
    val isConfetti: Boolean = false,
    var rotation: Float = 0f,
    val vRot: Float = 0f
)

data class ShockwaveRing(
    val x: Float,
    val y: Float,
    val color: Color,
    var age: Float = 0f,
    val duration: Float = 0.36f,
    val maxRadiusFactor: Float = 3.2f
)

data class RocketBeamEffect(
    val y: Float,
    var age: Float = 0f,
    val duration: Float = 0.38f
)

data class FloatingText(
    var x: Float,
    var y: Float,
    val text: String,
    val color: Color,
    var age: Float = 0f,
    val duration: Float = 0.95f,
    val scale: Float = 1f
)

data class UndoSnapshot(
    val cells: List<BubbleCell>,
    val score: Int,
    val movesLeft: Int,
    val currentColor: BubbleColor,
    val currentKind: BubbleKind,
    val nextColor: BubbleColor,
    val objectiveDone: Int,
    val comboCount: Int
)

data class LiveGameState(
    val level: LevelConfig,
    val phase: GamePhase = GamePhase.PLAYING,
    val cells: List<BubbleCell> = level.initialBubbles,
    val score: Int = 0,
    val movesLeft: Int = level.movesLimit,
    val objectiveDone: Int = 0,
    val comboCount: Int = 0,
    val currentColor: BubbleColor = level.colors.first(),
    val currentKind: BubbleKind = BubbleKind.NORMAL,
    val nextColor: BubbleColor = level.colors.getOrElse(1) { level.colors.first() },
    val activePowerUp: PowerUpType? = null,
    val activeShot: ActiveShot? = null,
    val fallingBubbles: List<FallingBubble> = emptyList(),
    val popEffects: List<PopEffect> = emptyList(),
    val particles: List<Particle> = emptyList(),
    val shockwaves: List<ShockwaveRing> = emptyList(),
    val rocketBeams: List<RocketBeamEffect> = emptyList(),
    val floatingTexts: List<FloatingText> = emptyList(),
    val potBounce: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val characterMood: CharacterMood = CharacterMood.IDLE,
    val moodTimer: Float = 0f,
    val screenShake: Float = 0f,
    val aimAngleRad: Float = (-Math.PI / 2.0).toFloat(),
    val isAiming: Boolean = false,
    val canUndo: Boolean = false,
    val earnedStars: Int = 0,
    val earnedCoins: Int = 0,
    val waveIndex: Int = 0,
    val goldensCollected: Int = 0,
    val starsCollected: Int = 0,
    val showTutorialHint: Boolean = level.isTutorial,
    val tickVersion: Long = 0L,
    val elapsedTime: Float = 0f
) {
    val starsAchieved: Int
        get() = when {
            score >= level.starThresholds.third -> 3
            score >= level.starThresholds.second -> 2
            score >= level.starThresholds.first -> 1
            else -> 0
        }

    val objectiveRemaining: Int
        get() = when (level.objectiveType) {
            ObjectiveType.CLEAR_ALL -> cells.count { it.kind != BubbleKind.BOMB_HAZARD && it.kind != BubbleKind.BARREL_HAZARD }
            ObjectiveType.RESCUE_CHICKS -> cells.count { it.kind == BubbleKind.CHICK }
            ObjectiveType.COLLECT_EGGS -> cells.count { it.kind == BubbleKind.EGG }
        }
}
