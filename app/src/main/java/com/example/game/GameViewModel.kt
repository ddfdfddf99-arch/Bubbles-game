package com.example.game

import android.app.Application
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CyanProgressStart
import com.example.ui.theme.HeartRed
import com.example.ui.theme.PlayGreenTop
import com.example.ui.theme.PurpleAccentLight
import com.example.ui.theme.StarGold
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = GameStorage(application)
    val sound = SoundManager(application)

    private val _progress = MutableStateFlow(storage.loadProgress())
    val progress: StateFlow<GameProgress> = _progress.asStateFlow()

    private val _route = MutableStateFlow<AppRoute>(AppRoute.Menu)
    val route: StateFlow<AppRoute> = _route.asStateFlow()

    private val _gameState = MutableStateFlow<LiveGameState?>(null)
    val gameState: StateFlow<LiveGameState?> = _gameState.asStateFlow()

    private val undoStack = ArrayDeque<UndoSnapshot>()
    private val potBonuses = listOf(50, 100, 250, 100, 50)
    private val rng = Random(System.currentTimeMillis())
    private var holdCustomThemeOnce = false
    private var hasStartedAnySession = false

    val henVocalState: StateFlow<HenVocalState> = sound.henVocalState

    init {
        sound.updateSettings(_progress.value.settings)
        sound.setMode(VoiceSchedulerMode.MENU)
    }

    override fun onCleared() {
        super.onCleared()
        sound.release()
    }

    fun strings(): LocalizedStrings = stringsFor(_progress.value.settings.language)

    fun canClaimDailyReward(): Boolean {
        return _progress.value.lastDailyClaimDay != storage.todayKey()
    }

    fun nextClaimableDayIndex(): Int {
        val streak = _progress.value.dailyStreak
        return if (canClaimDailyReward()) (streak % 7) else ((streak - 1).coerceAtLeast(0) % 7)
    }

    // --- Navigation ---

    fun navigateTo(destination: AppRoute) {
        sound.notifyUserInteraction()
        sound.playClick()
        refreshLives()
        when (destination) {
            is AppRoute.Gameplay -> startLevel(destination.levelNumber)
            AppRoute.Settings -> {
                _route.value = destination
                sound.setMode(VoiceSchedulerMode.SETTINGS)
            }
            else -> {
                _route.value = destination
                sound.setMode(VoiceSchedulerMode.MENU)
            }
        }
    }

    fun navigateBack() {
        sound.notifyUserInteraction()
        sound.playClick()
        val current = _route.value
        _route.value = when (current) {
            is AppRoute.Gameplay -> AppRoute.LevelMap
            AppRoute.LevelMap, AppRoute.DailyRewards, AppRoute.Shop, AppRoute.Settings -> AppRoute.Menu
            AppRoute.Menu -> AppRoute.Menu
        }
        sound.setMode(VoiceSchedulerMode.MENU)
    }

    fun refreshLives() {
        _progress.update { prev ->
            val updated = storage.applyLifeRegeneration(prev)
            if (updated != prev) storage.saveProgress(updated)
            updated
        }
    }

    // --- Gameplay Lifecycle ---

    fun startLevel(levelNumber: Int) {
        val level = LevelGenerator.getLevel(levelNumber.coerceIn(1, LevelGenerator.MAX_LEVEL))
        undoStack.clear()
        val availableColors = remainingColors(level.initialBubbles, level.colors)
        val first = availableColors.randomOrNull(rng) ?: level.colors.first()
        val second = availableColors.randomOrNull(rng) ?: level.colors.first()

        // Tutorial level starts with Yellow loaded to match the central dangling cluster!
        val startFirst = if (level.levelNumber == 1) BubbleColor.YELLOW else first
        val startSecond = if (level.levelNumber == 1) BubbleColor.RED else second

        _gameState.value = LiveGameState(
            level = level,
            phase = GamePhase.PLAYING,
            cells = level.initialBubbles,
            score = 0,
            movesLeft = level.movesLimit,
            currentColor = startFirst,
            currentKind = BubbleKind.NORMAL,
            nextColor = startSecond,
            showTutorialHint = level.isTutorial && _progress.value.settings.tutorialEnabled,
            characterMood = CharacterMood.IDLE
        )
        // Auto-rotate UI palette + animated 3D world after every level / new game.
        // If user just picked a custom theme in Settings, show their pick first, then resume auto-rotation!
        val activeTheme = _progress.value.settings.backgroundTheme
        val nextTheme = if (_progress.value.settings.autoRotateTheme) {
            if (holdCustomThemeOnce) {
                holdCustomThemeOnce = false
                activeTheme
            } else if (hasStartedAnySession) {
                EnvironmentAnimationManager.nextThemeAfter(activeTheme)
            } else {
                activeTheme
            }
        } else {
            activeTheme
        }
        hasStartedAnySession = true

        _route.value = AppRoute.Gameplay(level.levelNumber)
        sound.setMode(VoiceSchedulerMode.GAMEPLAY)
        updateProgress { prev ->
            val nextSettings = prev.settings.copy(backgroundTheme = nextTheme)
            if (nextTheme != prev.settings.backgroundTheme) {
                sound.updateSettings(nextSettings)
            }
            prev.copy(currentLevel = level.levelNumber, settings = nextSettings)
        }
    }

    fun togglePause() {
        val cur = _gameState.value ?: return
        sound.notifyUserInteraction()
        sound.playClick()
        if (cur.phase == GamePhase.PLAYING) {
            _gameState.value = cur.copy(phase = GamePhase.PAUSED)
            sound.setMode(VoiceSchedulerMode.PAUSED)
        } else if (cur.phase == GamePhase.PAUSED) {
            _gameState.value = cur.copy(phase = GamePhase.PLAYING)
            sound.setMode(VoiceSchedulerMode.GAMEPLAY)
        }
    }

    fun restartCurrentLevel() {
        val cur = _gameState.value ?: return
        sound.playClick()
        startLevel(cur.level.levelNumber)
    }

    fun playNextLevel() {
        val cur = _gameState.value ?: return
        val next = (cur.level.levelNumber + 1).coerceAtMost(LevelGenerator.MAX_LEVEL)
        startLevel(next)
    }

    // --- Aiming & Shooting ---

    fun setAimAngle(angleRad: Float, isAiming: Boolean) {
        sound.notifyUserInteraction()
        val cur = _gameState.value ?: return
        if (cur.phase != GamePhase.PLAYING || cur.activeShot != null) return
        val clamped = angleRad.coerceIn((-PI + 0.19).toFloat(), (-0.19).toFloat())
        _gameState.value = cur.copy(aimAngleRad = clamped, isAiming = isAiming)
    }

    fun cancelAim() {
        val cur = _gameState.value ?: return
        _gameState.value = cur.copy(isAiming = false)
    }

    fun swapNextBubble() {
        val cur = _gameState.value ?: return
        if (cur.phase != GamePhase.PLAYING || cur.activeShot != null) return
        if (cur.currentKind != BubbleKind.NORMAL) return // don't discard armed power-up
        sound.playClick()
        _gameState.value = cur.copy(
            currentColor = cur.nextColor,
            nextColor = cur.currentColor
        )
    }

    fun onMascotTapped() {
        sound.notifyUserInteraction()
        val cur = _gameState.value ?: return
        sound.playChickenCluck(clucks = 2)
        _gameState.value = cur.copy(
            characterMood = CharacterMood.EXCITED,
            moodTimer = 1.1f,
            floatingTexts = cur.floatingTexts + FloatingText(
                x = 0.22f,
                y = HexGrid.LAUNCHER_Y - 0.14f,
                text = "PAK! PAK!",
                color = StarGold,
                duration = 0.85f,
                scale = 1.15f
            )
        )
    }

    fun shootBubble(angleRad: Float) {
        sound.notifyUserInteraction()
        val cur = _gameState.value ?: return
        if (cur.phase != GamePhase.PLAYING || cur.activeShot != null || cur.movesLeft <= 0) return

        val clamped = angleRad.coerceIn((-PI + 0.19).toFloat(), (-0.19).toFloat())
        val speed = 2.65f // board widths per second — snappy & juicy!
        val vx = cos(clamped) * speed
        val vy = sin(clamped) * speed

        // Save Undo Snapshot BEFORE firing (only if not using an armed power-up)
        val shotPowerUp = cur.activePowerUp
        if (shotPowerUp == null) {
            undoStack.addLast(
                UndoSnapshot(
                    cells = cur.cells,
                    score = cur.score,
                    movesLeft = cur.movesLeft,
                    currentColor = cur.currentColor,
                    currentKind = cur.currentKind,
                    nextColor = cur.nextColor,
                    objectiveDone = cur.objectiveDone,
                    comboCount = cur.comboCount
                )
            )
            if (undoStack.size > 6) undoStack.removeFirst()
        } else {
            // Consume power-up quantity on actual fire
            updateProgress { p -> p.copy(powerUps = p.powerUps.adjusted(shotPowerUp, -1)) }
        }

        val activeShot = ActiveShot(
            x = HexGrid.LAUNCHER_X,
            y = HexGrid.LAUNCHER_Y,
            vx = vx,
            vy = vy,
            color = cur.currentColor,
            kind = cur.currentKind
        )

        val nextMoves = if (shotPowerUp != null) cur.movesLeft else (cur.movesLeft - 1).coerceAtLeast(0)
        val availColors = remainingColors(cur.cells, cur.level.colors)
        val upcomingColor = availColors.randomOrNull(rng) ?: cur.level.colors.first()

        when (cur.currentKind) {
            BubbleKind.BOMB_POWER -> sound.playBomb()
            BubbleKind.ROCKET_POWER -> sound.playRocket()
            BubbleKind.RAINBOW -> sound.playPowerUp()
            else -> sound.playShoot()
        }

        _gameState.value = cur.copy(
            activeShot = activeShot,
            activePowerUp = null,
            movesLeft = nextMoves,
            currentColor = cur.nextColor,
            currentKind = BubbleKind.NORMAL,
            nextColor = upcomingColor,
            isAiming = false,
            aimAngleRad = clamped,
            showTutorialHint = false,
            canUndo = undoStack.isNotEmpty()
        )
    }

    // --- Power-Ups ---

    fun activatePowerUp(type: PowerUpType) {
        val cur = _gameState.value ?: return
        if (cur.phase != GamePhase.PLAYING || cur.activeShot != null) return

        val count = _progress.value.powerUps.countOf(type)
        if (count <= 0) {
            // Gently cue player they need more from shop
            _gameState.value = cur.copy(
                floatingTexts = cur.floatingTexts + FloatingText(
                    x = 0.5f, y = 0.95f,
                    text = "Get in Shop!",
                    color = HeartRed,
                    duration = 0.85f
                )
            )
            sound.playBounce()
            return
        }

        when (type) {
            PowerUpType.RAINBOW -> {
                if (cur.activePowerUp == PowerUpType.RAINBOW) {
                    _gameState.value = cur.copy(activePowerUp = null, currentKind = BubbleKind.NORMAL)
                } else {
                    sound.playPowerUp()
                    _gameState.value = cur.copy(activePowerUp = PowerUpType.RAINBOW, currentKind = BubbleKind.RAINBOW)
                }
            }
            PowerUpType.BOMB -> {
                if (cur.activePowerUp == PowerUpType.BOMB) {
                    _gameState.value = cur.copy(activePowerUp = null, currentKind = BubbleKind.NORMAL)
                } else {
                    sound.playPowerUp()
                    _gameState.value = cur.copy(activePowerUp = PowerUpType.BOMB, currentKind = BubbleKind.BOMB_POWER)
                }
            }
            PowerUpType.ROCKET -> {
                if (cur.activePowerUp == PowerUpType.ROCKET) {
                    _gameState.value = cur.copy(activePowerUp = null, currentKind = BubbleKind.NORMAL)
                } else {
                    sound.playPowerUp()
                    _gameState.value = cur.copy(activePowerUp = PowerUpType.ROCKET, currentKind = BubbleKind.ROCKET_POWER)
                }
            }
            PowerUpType.COLOR_CHANGER -> {
                val smart = pickBestUsefulColor(cur.cells, cur.currentColor, cur.level.colors)
                if (smart != cur.currentColor || cur.activePowerUp != null) {
                    sound.playPowerUp()
                    updateProgress { p -> p.copy(powerUps = p.powerUps.adjusted(PowerUpType.COLOR_CHANGER, -1)) }
                    _gameState.value = cur.copy(
                        currentColor = smart,
                        currentKind = BubbleKind.NORMAL,
                        activePowerUp = null,
                        particles = cur.particles + burstParticles(HexGrid.LAUNCHER_X, HexGrid.LAUNCHER_Y, smart.light, 14),
                        floatingTexts = cur.floatingTexts + FloatingText(
                            HexGrid.LAUNCHER_X, HexGrid.LAUNCHER_Y - 0.1f, "Color Swap!", smart.light
                        )
                    )
                }
            }
            PowerUpType.UNDO -> {
                val snap = undoStack.removeLastOrNull()
                if (snap == null) {
                    sound.playBounce()
                    return
                }
                sound.playPowerUp()
                updateProgress { p -> p.copy(powerUps = p.powerUps.adjusted(PowerUpType.UNDO, -1)) }
                _gameState.value = cur.copy(
                    cells = snap.cells,
                    score = snap.score,
                    movesLeft = snap.movesLeft,
                    currentColor = snap.currentColor,
                    currentKind = snap.currentKind,
                    nextColor = snap.nextColor,
                    objectiveDone = snap.objectiveDone,
                    comboCount = snap.comboCount,
                    activePowerUp = null,
                    canUndo = undoStack.isNotEmpty(),
                    floatingTexts = cur.floatingTexts + FloatingText(0.5f, 0.9f, "Undone!", CyanProgressStart)
                )
            }
        }
    }

    // --- 60fps Game Simulation Step ---

    fun stepFrame(dtRaw: Float) {
        val cur = _gameState.value ?: return
        if (cur.phase == GamePhase.PAUSED) return
        val dt = dtRaw.coerceIn(0.001f, 0.04f)
        val highFx = _progress.value.settings.graphicsQuality == GraphicsQuality.HIGH

        var cells = cur.cells
        var score = cur.score
        var combo = cur.comboCount
        var activeShot = cur.activeShot
        val falling = cur.fallingBubbles.toMutableList()
        val pops = cur.popEffects.toMutableList()
        val particles = cur.particles.toMutableList()
        val shockwaves = cur.shockwaves.toMutableList()
        val beams = cur.rocketBeams.toMutableList()
        val texts = cur.floatingTexts.toMutableList()
        val potBounce = cur.potBounce.toMutableList()
        var mood = cur.characterMood
        var moodTimer = (cur.moodTimer - dt).coerceAtLeast(0f)
        var screenShake = (cur.screenShake - dt * 3.5f).coerceAtLeast(0f)
        var phase = cur.phase
        var earnedStars = cur.earnedStars
        var earnedCoins = cur.earnedCoins
        var movesLeft = cur.movesLeft
        var waveIndex = cur.waveIndex
        var goldensCollected = cur.goldensCollected
        var starsCollected = cur.starsCollected
        var movesLeft = cur.movesLeft
        var waveIndex = cur.waveIndex
        var goldensCollected = cur.goldensCollected
        var starsCollected = cur.starsCollected

        // Animate active shot movement with sub-stepping for exact collision detection
        if (activeShot != null && phase == GamePhase.PLAYING) {
            val subSteps = 5
            val subDt = dt / subSteps
            var collidedPos: GridPos? = null
            var hitBumper = false
            val occupied = cells.map { GridPos(it.row, it.col) }.toSet()
            val cellCenters = cells.map { it to HexGrid.cellCenter(it.row, it.col) }
            val hitDist = HexGrid.BUBBLE_DIAMETER * 0.87f

            for (s in 0 until subSteps) {
                activeShot.x += activeShot.vx * subDt
                activeShot.y += activeShot.vy * subDt

                // Side wall bounce
                if (activeShot.x < HexGrid.BUBBLE_RADIUS) {
                    activeShot.x = HexGrid.BUBBLE_RADIUS
                    activeShot.vx = abs(activeShot.vx)
                    sound.playBounce()
                } else if (activeShot.x > 1f - HexGrid.BUBBLE_RADIUS) {
                    activeShot.x = 1f - HexGrid.BUBBLE_RADIUS
                    activeShot.vx = -abs(activeShot.vx)
                    sound.playBounce()
                }

                // Wooden bumper deflection
                for (b in cur.level.bumpers) {
                    val refl = HexGrid.reflectOffBumper(
                        activeShot.x, activeShot.y,
                        activeShot.vx, activeShot.vy,
                        b, HexGrid.BUBBLE_RADIUS * 0.84f
                    )
                    if (refl != null) {
                        activeShot.vx = refl.first
                        activeShot.vy = refl.second
                        activeShot.x += activeShot.vx * subDt * 1.4f
                        activeShot.y += activeShot.vy * subDt * 1.4f
                        hitBumper = true
                        particles.addAll(burstParticles(activeShot.x, activeShot.y, StarGold, 6))
                        break
                    }
                }

                // Ceiling collision
                if (activeShot.y <= HexGrid.BUBBLE_RADIUS) {
                    activeShot.y = HexGrid.BUBBLE_RADIUS
                    collidedPos = HexGrid.nearestEmptyCell(activeShot.x, activeShot.y, occupied)
                    break
                }

                // Bubble collision
                var hit = false
                for ((_, center) in cellCenters) {
                    if (hypot(activeShot.x - center.first, activeShot.y - center.second) < hitDist) {
                        hit = true
                        break
                    }
                }
                if (hit) {
                    collidedPos = HexGrid.nearestEmptyCell(activeShot.x, activeShot.y, occupied)
                    break
                }
            }

            if (hitBumper) sound.playBounce()

            // Leave glowing trail dots
            if (highFx) {
                activeShot.trail.add(activeShot.x to activeShot.y)
                if (activeShot.trail.size > 10) activeShot.trail.removeAt(0)
            }

            if (collidedPos != null) {
                val landed = activeShot
                activeShot = null

                val resolution = resolveShotLanding(
                    landed = landed,
                    snapPos = collidedPos,
                    existingCells = cells,
                    previousCombo = combo,
                    highFx = highFx
                )
                cells = resolution.remainingCells
                score += resolution.pointsGained
                combo = resolution.newCombo
                goldensCollected += resolution.goldensGained
                starsCollected += resolution.starsGained
                val liveBonusCoins = resolution.coinsGained
                if (liveBonusCoins > 0) {
                    earnedCoins += liveBonusCoins
                    updateProgress { p -> p.copy(coins = p.coins + liveBonusCoins) }
                }
                pops.addAll(resolution.popEffects)
                particles.addAll(resolution.particles)
                shockwaves.addAll(resolution.shockwaves)
                beams.addAll(resolution.rocketBeams)
                texts.addAll(resolution.floatingTexts)
                falling.addAll(resolution.fallingBubbles)
                if (resolution.shake > 0f) screenShake = resolution.shake

                if (resolution.didPop) {
                    mood = if (combo >= 2 || resolution.poppedCount >= 6) CharacterMood.EXCITED else CharacterMood.HAPPY
                    moodTimer = 1.6f
                } else if (movesLeft <= 4) {
                    mood = CharacterMood.WORRIED
                    moodTimer = 2.0f
                }

                // Automatic fresh Bonus Wave (Golden & Star bubbles!) when the board gets low!
                val playableLeft = cells.count { it.kind != BubbleKind.BOMB_HAZARD && it.kind != BubbleKind.BARREL_HAZARD }
                val objRemainingNow = when (cur.level.objectiveType) {
                    ObjectiveType.CLEAR_ALL -> playableLeft
                    ObjectiveType.RESCUE_CHICKS -> cells.count { it.kind == BubbleKind.CHICK }
                    ObjectiveType.COLLECT_EGGS -> cells.count { it.kind == BubbleKind.EGG }
                }
                val shouldSpawnBonusWave = waveIndex < cur.level.bonusWaves &&
                    ((cur.level.objectiveType == ObjectiveType.CLEAR_ALL && playableLeft <= 6) ||
                        (cur.level.objectiveType != ObjectiveType.CLEAR_ALL && objRemainingNow in 1..2 && playableLeft <= 10))
                if (shouldSpawnBonusWave) {
                    val waveBubbles = buildBonusWaveBubbles(cells, cur.level.colors)
                    if (waveBubbles.isNotEmpty()) {
                        cells = cells + waveBubbles
                        waveIndex++
                        movesLeft += 6
                        particles.addAll(spawnConfetti(28))
                        texts.add(
                            FloatingText(0.5f, 0.28f, "★ BONUS WAVE! +6 MOVES", StarGold, duration = 1.65f, scale = 1.25f)
                        )
                        sound.playPowerUp()
                        sound.playChickenCluck(clucks = 2)
                        mood = CharacterMood.EXCITED
                        moodTimer = 2.0f
                    }
                }

                // Check Victory / Defeat conditions right after landing
                val objDone = when (cur.level.objectiveType) {
                    ObjectiveType.CLEAR_ALL -> cells.none { it.kind != BubbleKind.BOMB_HAZARD && it.kind != BubbleKind.BARREL_HAZARD }
                    ObjectiveType.RESCUE_CHICKS -> cells.none { it.kind == BubbleKind.CHICK }
                    ObjectiveType.COLLECT_EGGS -> cells.none { it.kind == BubbleKind.EGG }
                }

                if (objDone) {
                    // Bonus points for remaining moves!
                    val moveBonus = movesLeft * 45
                    score += moveBonus
                    if (moveBonus > 0) {
                        texts.add(
                            FloatingText(0.5f, 0.55f, "Bonus +$moveBonus!", StarGold, duration = 1.3f, scale = 1.25f)
                        )
                    }
                    // Turn any leftover bubbles into celebratory falling bubbles!
                    cells.forEach { c ->
                        val (cx, cy) = HexGrid.cellCenter(c.row, c.col)
                        falling.add(
                            FallingBubble(
                                cx, cy,
                                vx = rng.nextFloat() * 0.5f - 0.25f,
                                vy = -rng.nextFloat() * 0.35f - 0.1f,
                                color = c.color,
                                kind = c.kind,
                                vRot = (rng.nextFloat() - 0.5f) * 6f
                            )
                        )
                    }
                    cells = emptyList()
                    phase = GamePhase.WIN
                    mood = CharacterMood.WIN
                    moodTimer = 99f
                    earnedStars = computeStars(score, cur.level.starThresholds).coerceAtLeast(1)
                    val levelCoins = cur.level.coinReward + (earnedStars * 15)
                    earnedCoins += levelCoins
                    particles.addAll(spawnConfetti(56))
                    sound.playVictory()
                    recordWin(cur.level.levelNumber, score, earnedStars, levelCoins)
                } else {
                    val reachedDanger = cells.any { it.row >= HexGrid.DANGER_ROW }
                    if (cur.movesLeft <= 0 || reachedDanger) {
                        phase = GamePhase.GAME_OVER
                        mood = CharacterMood.LOSE
                        moodTimer = 99f
                        sound.playGameOver()
                        recordLoss(score)
                    }
                }
            }
        }

        // Update falling bubbles & catch-pot scoring
        val potY = HexGrid.LAUNCHER_Y + 0.08f
        val fallingIter = falling.iterator()
        while (fallingIter.hasNext()) {
            val fb = fallingIter.next()
            fb.vy += 2.35f * dt // gravity
            fb.x += fb.vx * dt
            fb.y += fb.vy * dt
            fb.rotation += fb.vRot * dt

            if (fb.x < HexGrid.BUBBLE_RADIUS) {
                fb.x = HexGrid.BUBBLE_RADIUS
                fb.vx = abs(fb.vx) * 0.7f
            } else if (fb.x > 1f - HexGrid.BUBBLE_RADIUS) {
                fb.x = 1f - HexGrid.BUBBLE_RADIUS
                fb.vx = -abs(fb.vx) * 0.7f
            }

            if (fb.y >= potY) {
                val potIndex = (fb.x * 5f).toInt().coerceIn(0, 4)
                val bonus = potBonuses[potIndex]
                score += bonus
                potBounce[potIndex] = 1f
                if (highFx) {
                    particles.addAll(burstParticles(fb.x, potY - 0.02f, StarGold, 6))
                }
                texts.add(
                    FloatingText(
                        x = (potIndex + 0.5f) / 5f,
                        y = potY - 0.06f,
                        text = "+$bonus",
                        color = if (potIndex == 2) StarGold else Color.White,
                        duration = 0.7f,
                        scale = if (potIndex == 2) 1.15f else 0.9f
                    )
                )
                if (potIndex == 2) {
                    sound.playChickenCluck(clucks = 1)
                } else {
                    sound.playCoin()
                }
                fallingIter.remove()
            }
        }

        // Decay pot bounces
        for (i in potBounce.indices) {
            potBounce[i] = (potBounce[i] - dt * 4.2f).coerceAtLeast(0f)
        }

        // Update pop effects
        val popIter = pops.iterator()
        while (popIter.hasNext()) {
            val p = popIter.next()
            p.age += dt
            if (p.age >= p.duration) popIter.remove()
        }

        // Update particles
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.life -= dt
            if (p.life <= 0f) {
                pIter.remove()
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                if (p.isConfetti) {
                    p.vy += 0.65f * dt
                    p.rotation += p.vRot * dt
                } else {
                    p.vy += 1.45f * dt
                }
            }
        }

        // Update shockwaves
        val sIter = shockwaves.iterator()
        while (sIter.hasNext()) {
            val s = sIter.next()
            s.age += dt
            if (s.age >= s.duration) sIter.remove()
        }

        // Update rocket beams
        val bIter = beams.iterator()
        while (bIter.hasNext()) {
            val b = bIter.next()
            b.age += dt
            if (b.age >= b.duration) bIter.remove()
        }

        // Update floating score texts
        val tIter = texts.iterator()
        while (tIter.hasNext()) {
            val t = tIter.next()
            t.age += dt
            t.y -= 0.14f * dt
            if (t.age >= t.duration) tIter.remove()
        }

        // Reset mood back to idle after reaction window
        if (phase == GamePhase.PLAYING && moodTimer <= 0f && mood != CharacterMood.IDLE) {
            mood = if (cur.movesLeft <= 4) CharacterMood.WORRIED else CharacterMood.IDLE
        }

        // Keep bestScore live!
        if (score > _progress.value.bestScore) {
            _progress.update { it.copy(bestScore = score, currentScore = score) }
        }

        _gameState.value = cur.copy(
            phase = phase,
            cells = cells,
            score = score,
            movesLeft = movesLeft,
            comboCount = combo,
            activeShot = activeShot,
            fallingBubbles = falling,
            popEffects = pops,
            particles = particles,
            shockwaves = shockwaves,
            rocketBeams = beams,
            floatingTexts = texts,
            potBounce = potBounce,
            characterMood = mood,
            moodTimer = moodTimer,
            screenShake = screenShake,
            earnedStars = earnedStars,
            earnedCoins = earnedCoins,
            waveIndex = waveIndex,
            goldensCollected = goldensCollected,
            starsCollected = starsCollected,
            tickVersion = cur.tickVersion + 1L,
            elapsedTime = cur.elapsedTime + dt
        )
    }

    private data class Resolution(
        val remainingCells: List<BubbleCell>,
        val pointsGained: Int,
        val newCombo: Int,
        val didPop: Boolean,
        val poppedCount: Int,
        val shake: Float,
        val popEffects: List<PopEffect>,
        val particles: List<Particle>,
        val shockwaves: List<ShockwaveRing>,
        val rocketBeams: List<RocketBeamEffect>,
        val floatingTexts: List<FloatingText>,
        val fallingBubbles: List<FallingBubble>,
        val goldensGained: Int = 0,
        val starsGained: Int = 0,
        val coinsGained: Int = 0,
    )

    private fun resolveShotLanding(
        landed: ActiveShot,
        snapPos: GridPos,
        existingCells: List<BubbleCell>,
        previousCombo: Int,
        highFx: Boolean
    ): Resolution {
        val placed = BubbleCell(snapPos.row, snapPos.col, landed.color, landed.kind)
        val cellMap = existingCells.associateBy { GridPos(it.row, it.col) }.toMutableMap()
        cellMap[snapPos] = placed

        val toRemove = mutableSetOf<GridPos>()
        val pops = mutableListOf<PopEffect>()
        val particles = mutableListOf<Particle>()
        val shockwaves = mutableListOf<ShockwaveRing>()
        val beams = mutableListOf<RocketBeamEffect>()
        val texts = mutableListOf<FloatingText>()
        val (sx, sy) = HexGrid.cellCenter(snapPos.row, snapPos.col)
        var shake = 0f

        when (landed.kind) {
            BubbleKind.BOMB_POWER -> {
                toRemove.add(snapPos)
                val blastRadius = HexGrid.BUBBLE_DIAMETER * 2.15f
                cellMap.forEach { (p, _) ->
                    val (cx, cy) = HexGrid.cellCenter(p.row, p.col)
                    if (hypot(cx - sx, cy - sy) <= blastRadius) toRemove.add(p)
                }
                shockwaves.add(ShockwaveRing(sx, sy, Color(0xFFFF8F00), maxRadiusFactor = 4.2f))
                particles.addAll(burstParticles(sx, sy, StarGold, if (highFx) 28 else 14))
                particles.addAll(burstParticles(sx, sy, HeartRed, if (highFx) 22 else 10))
                texts.add(FloatingText(sx, sy - 0.05f, "BOOM!", StarGold, scale = 1.3f))
                shake = 1.0f
                sound.playBomb()
            }

            BubbleKind.ROCKET_POWER -> {
                toRemove.add(snapPos)
                cellMap.forEach { (p, _) ->
                    if (p.row == snapPos.row) toRemove.add(p)
                }
                beams.add(RocketBeamEffect(sy))
                shockwaves.add(ShockwaveRing(sx, sy, CyanProgressStart, maxRadiusFactor = 3.0f))
                particles.addAll(burstParticles(sx, sy, CyanProgressStart, if (highFx) 26 else 12))
                texts.add(FloatingText(0.5f, sy - 0.04f, "ROW CLEAR!", CyanProgressStart, scale = 1.25f))
                shake = 0.75f
                sound.playRocket()
            }

            BubbleKind.RAINBOW -> {
                toRemove.add(snapPos)
                // Collect every color adjacent to snapPos and pop their clusters!
                val touchedColors = HexGrid.neighbors(snapPos.row, snapPos.col)
                    .mapNotNull { cellMap[it] }
                    .filter { it.kind != BubbleKind.BOMB_HAZARD && it.kind != BubbleKind.BARREL_HAZARD }
                    .map { it.color }
                    .toSet()
                touchedColors.forEach { c ->
                    HexGrid.neighbors(snapPos.row, snapPos.col)
                        .filter { cellMap[it]?.color == c }
                        .forEach { nb ->
                            toRemove.addAll(HexGrid.findColorCluster(cellMap, nb, c))
                        }
                }
                shockwaves.add(ShockwaveRing(sx, sy, PurpleAccentLight, maxRadiusFactor = 4.0f))
                BubbleColor.ALL.forEach { bc ->
                    particles.addAll(burstParticles(sx, sy, bc.light, if (highFx) 6 else 3))
                }
                texts.add(FloatingText(sx, sy - 0.05f, "RAINBOW!", StarGold, scale = 1.25f))
                shake = 0.6f
                sound.playPowerUp()
            }

            else -> {
                val cluster = HexGrid.findColorCluster(cellMap, snapPos, landed.color)
                if (cluster.size >= 3) {
                    toRemove.addAll(cluster)
                } else {
                    // Check if shot directly touched a hazard bomb or powder barrel
                    HexGrid.neighbors(snapPos.row, snapPos.col).forEach { nb ->
                        val nbCell = cellMap[nb]
                        if (nbCell?.kind == BubbleKind.BOMB_HAZARD || nbCell?.kind == BubbleKind.BARREL_HAZARD) {
                            toRemove.add(nb)
                            toRemove.add(snapPos)
                        }
                    }
                }
            }
        }

        // Chain-react any hazard bombs / powder barrels adjacent to or inside toRemove!
        val hazardQueue = ArrayDeque<GridPos>()
        val triggeredHazards = mutableSetOf<GridPos>()
        val candidateNeighbors = toRemove.flatMap { HexGrid.neighbors(it.row, it.col) } + toRemove
        candidateNeighbors.forEach { pos ->
            val k = cellMap[pos]?.kind
            if ((k == BubbleKind.BOMB_HAZARD || k == BubbleKind.BARREL_HAZARD) && pos !in triggeredHazards) {
                triggeredHazards.add(pos)
                hazardQueue.add(pos)
            }
        }
        while (hazardQueue.isNotEmpty()) {
            val hPos = hazardQueue.removeFirst()
            val hCell = cellMap[hPos] ?: continue
            val (hx, hy) = HexGrid.cellCenter(hPos.row, hPos.col)
            toRemove.add(hPos)
            if (hCell.kind == BubbleKind.BOMB_HAZARD) {
                val blastRadius = HexGrid.BUBBLE_DIAMETER * 2.0f
                cellMap.keys.forEach { p ->
                    val (cx, cy) = HexGrid.cellCenter(p.row, p.col)
                    if (hypot(cx - hx, cy - hy) <= blastRadius) toRemove.add(p)
                }
                shockwaves.add(ShockwaveRing(hx, hy, Color(0xFFFF7043), maxRadiusFactor = 3.8f))
                particles.addAll(burstParticles(hx, hy, StarGold, 16))
                shake = 0.85f
                sound.playBomb()
            } else if (hCell.kind == BubbleKind.BARREL_HAZARD) {
                cellMap.keys.filter { it.row == hPos.row }.forEach { toRemove.add(it) }
                beams.add(RocketBeamEffect(hy))
                shake = 0.7f
                sound.playRocket()
            }
        }

        if (toRemove.isEmpty()) {
            sound.playBounce()
            return Resolution(
                remainingCells = cellMap.values.toList(),
                pointsGained = 0,
                newCombo = 0,
                didPop = false,
                poppedCount = 0,
                shake = 0f,
                popEffects = emptyList(),
                particles = burstParticles(sx, sy, landed.color.light, 4),
                shockwaves = emptyList(),
                rocketBeams = emptyList(),
                floatingTexts = emptyList(),
                fallingBubbles = emptyList()
            )
        }

        // Generous bonus: any GOLDEN or STAR bubble adjacent to popped cluster gets collected too!
        if (toRemove.isNotEmpty()) {
            val bonusAdjacent = toRemove
                .flatMap { HexGrid.neighbors(it.row, it.col) }
                .filter { pos ->
                    val k = cellMap[pos]?.kind
                    k == BubbleKind.GOLDEN || k == BubbleKind.STAR
                }
            toRemove.addAll(bonusAdjacent)
        }

        val newCombo = previousCombo + 1
        var chicksSaved = 0
        var eggsPopped = 0
        var goldensPopped = 0
        var starsPopped = 0

        toRemove.forEach { pos ->
            val removed = cellMap.remove(pos) ?: return@forEach
            val (cx, cy) = HexGrid.cellCenter(pos.row, pos.col)
            pops.add(PopEffect(cx, cy, removed.color, removed.kind))
            particles.addAll(burstParticles(cx, cy, removed.color.light, if (highFx) 9 else 5))
            when (removed.kind) {
                BubbleKind.CHICK -> chicksSaved++
                BubbleKind.EGG -> eggsPopped++
                BubbleKind.GOLDEN -> {
                    goldensPopped++
                    shockwaves.add(ShockwaveRing(cx, cy, CoinGold, maxRadiusFactor = 2.8f))
                    particles.addAll(burstParticles(cx, cy, StarGold, if (highFx) 18 else 10))
                }
                BubbleKind.STAR -> {
                    starsPopped++
                    shockwaves.add(ShockwaveRing(cx, cy, CyanProgressStart, maxRadiusFactor = 3.2f))
                    particles.addAll(burstParticles(cx, cy, StarGold, if (highFx) 20 else 10))
                    particles.addAll(burstParticles(cx, cy, CyanProgressStart, if (highFx) 10 else 5))
                }
                else -> {}
            }
        }

        // Detach floating bubbles not connected to row 0!
        val floatingPositions = HexGrid.findFloatingBubbles(cellMap.values.toList())
        val falling = mutableListOf<FallingBubble>()
        floatingPositions.forEach { pos ->
            val dropped = cellMap.remove(pos) ?: return@forEach
            val (cx, cy) = HexGrid.cellCenter(pos.row, pos.col)
            when (dropped.kind) {
                BubbleKind.CHICK -> chicksSaved++
                BubbleKind.EGG -> eggsPopped++
                BubbleKind.GOLDEN -> goldensPopped++
                BubbleKind.STAR -> starsPopped++
                else -> {}
            }
            falling.add(
                FallingBubble(
                    x = cx,
                    y = cy,
                    vx = (rng.nextFloat() - 0.5f) * 0.42f,
                    vy = -rng.nextFloat() * 0.25f - 0.08f,
                    color = dropped.color,
                    kind = dropped.kind,
                    vRot = (rng.nextFloat() - 0.5f) * 7f
                )
            )
        }

        // Scoring system:
        // 10 pts/bubble + cluster + combo + chick (60) + egg (35) + GOLDEN (150 pts, +10 coins) + STAR (200 pts, +15 coins)!
        val poppedPts = toRemove.size * 10
        val clusterBonus = if (toRemove.size >= 5) (toRemove.size - 4) * 15 else 0
        val comboBonus = if (newCombo >= 2) (newCombo - 1) * 25 else 0
        val specialBonus = chicksSaved * 60 + eggsPopped * 35 + goldensPopped * 150 + starsPopped * 200
        val bonusCoins = goldensPopped * 10 + starsPopped * 15
        val totalPts = poppedPts + clusterBonus + comboBonus + specialBonus

        sound.playPop(newCombo)
        if (toRemove.size >= 4 || newCombo >= 2 || goldensPopped > 0 || starsPopped > 0) {
            sound.playBubbleCrash(newCombo)
            sound.playHenHappyReaction()
        } else if (rng.nextFloat() < 0.22f) {
            sound.playHenHappyReaction()
        }
        if (newCombo >= 2 || toRemove.size >= 5) sound.playCombo(newCombo)

        texts.add(
            FloatingText(sx, sy - 0.03f, "+$totalPts", StarGold, scale = if (toRemove.size >= 5) 1.2f else 1.0f)
        )
        if (newCombo >= 2) {
            texts.add(FloatingText(0.5f, sy - 0.12f, "COMBO x$newCombo!", PlayGreenTop, scale = 1.25f))
        }
        if (goldensPopped > 0) {
            sound.playCoin()
            texts.add(FloatingText(0.5f, 0.26f, "GOLD +${goldensPopped * 150}! +${goldensPopped * 10} COINS", CoinGold, duration = 1.25f, scale = 1.2f))
        }
        if (starsPopped > 0) {
            sound.playPowerUp()
            texts.add(FloatingText(0.5f, 0.20f, "★ STAR +${starsPopped * 200}! +${starsPopped * 15} COINS", StarGold, duration = 1.35f, scale = 1.28f))
        }
        if (chicksSaved > 0) {
            sound.playChickenCluck(clucks = 3)
            texts.add(FloatingText(0.5f, 0.34f, "PAK! CHICK SAVED!", CoinGold, scale = 1.3f))
        }
        if (eggsPopped > 0) {
            texts.add(FloatingText(0.5f, 0.34f, "+$eggsPopped EGG!", StarGold, scale = 1.15f))
        }

        return Resolution(
            remainingCells = cellMap.values.toList(),
            pointsGained = totalPts,
            newCombo = newCombo,
            didPop = true,
            poppedCount = toRemove.size + falling.size,
            shake = shake,
            popEffects = pops,
            particles = particles,
            shockwaves = shockwaves,
            rocketBeams = beams,
            floatingTexts = texts,
            fallingBubbles = falling,
            goldensGained = goldensPopped,
            starsGained = starsPopped,
            coinsGained = bonusCoins
        )
    }

    private fun buildBonusWaveBubbles(existing: List<BubbleCell>, colors: List<BubbleColor>): List<BubbleCell> {
        val occupied = existing.map { GridPos(it.row, it.col) }.toSet()
        val empties = mutableListOf<GridPos>()
        for (r in 0..2) {
            val cols = HexGrid.maxCols(r)
            for (c in 0 until cols) {
                val p = GridPos(r, c)
                if (p !in occupied) empties.add(p)
            }
        }
        if (empties.isEmpty()) return emptyList()
        val picked = empties.shuffled(rng).take(8)
        return picked.mapIndexed { idx, pos ->
            val color = colors[rng.nextInt(colors.size)]
            val kind = when (idx) {
                0, 1 -> BubbleKind.GOLDEN
                2 -> BubbleKind.STAR
                3 -> if (picked.size >= 6) BubbleKind.STAR else BubbleKind.NORMAL
                else -> BubbleKind.NORMAL
            }
            BubbleCell(pos.row, pos.col, color, kind, wobblePhase = idx * 0.5f)
        }
    }

    // --- Rewards, Shop, Settings & Profile ---

    fun claimDailyReward() {
        if (!canClaimDailyReward()) return
        val dayIndex = _progress.value.dailyStreak % 7
        val reward = DAILY_REWARDS_SCHEDULE[dayIndex]
        sound.playVictory()
        updateProgress { prev ->
            val boostedPowerUps = if (reward.bonusPowerUp != null) {
                prev.powerUps.adjusted(reward.bonusPowerUp, reward.bonusCount)
            } else prev.powerUps
            prev.copy(
                coins = prev.coins + reward.coins,
                powerUps = boostedPowerUps,
                dailyStreak = prev.dailyStreak + 1,
                lastDailyClaimDay = storage.todayKey()
            )
        }
    }

    fun buyPowerUp(type: PowerUpType): Boolean {
        val cur = _progress.value
        if (cur.coins < type.coinPrice) {
            sound.playBounce()
            return false
        }
        sound.playCoin()
        updateProgress {
            it.copy(
                coins = it.coins - type.coinPrice,
                powerUps = it.powerUps.adjusted(type, 1)
            )
        }
        return true
    }

    fun refillLives(): Boolean {
        val cur = _progress.value
        val cost = 100
        if (cur.lives >= cur.maxLives || cur.coins < cost) {
            sound.playBounce()
            return false
        }
        sound.playCoin()
        updateProgress {
            it.copy(
                coins = it.coins - cost,
                lives = it.maxLives,
                lastLifeLossEpochMs = 0L
            )
        }
        return true
    }

    fun updateSettings(playFeedback: Boolean = true, transform: (GameSettings) -> GameSettings) {
        if (playFeedback) sound.playClick()
        updateProgress { prev ->
            val nextSettings = transform(prev.settings)
            sound.updateSettings(nextSettings)
            prev.copy(settings = nextSettings)
        }
    }

    fun toggleMusic() {
        sound.notifyUserInteraction()
        updateSettings { it.copy(musicEnabled = !it.musicEnabled) }
    }

    fun toggleSfx() {
        sound.notifyUserInteraction()
        updateSettings { it.copy(sfxEnabled = !it.sfxEnabled) }
    }

    fun toggleHenVoice() {
        sound.notifyUserInteraction()
        updateSettings { it.copy(henVoiceEnabled = !it.henVoiceEnabled) }
    }

    fun toggleChickVoice() {
        sound.notifyUserInteraction()
        updateSettings { it.copy(chickVoiceEnabled = !it.chickVoiceEnabled) }
    }

    fun toggleBirdSounds() {
        sound.notifyUserInteraction()
        updateSettings { it.copy(birdSoundsEnabled = !it.birdSoundsEnabled) }
    }

    fun importCustomMusic(uri: Uri, onResult: (Result<String>) -> Unit) {
        sound.notifyUserInteraction()
        viewModelScope.launch {
            val result = sound.importCustomMusic(uri)
            result.onSuccess { fileName ->
                updateSettings(playFeedback = false) {
                    it.copy(customMusicFileName = fileName, musicEnabled = true)
                }
            }
            onResult(result)
        }
    }

    fun selectCustomTheme(theme: BackgroundTheme) {
        holdCustomThemeOnce = true
        updateSettings { it.copy(backgroundTheme = theme) }
    }

    fun toggleAutoRotateTheme() {
        sound.notifyUserInteraction()
        holdCustomThemeOnce = false
        updateSettings { it.copy(autoRotateTheme = !it.autoRotateTheme) }
    }

    fun toggleAutoNextLevel() {
        sound.notifyUserInteraction()
        updateSettings { it.copy(autoNextLevel = !it.autoNextLevel) }
    }

    fun toggleAutoNextLevel() {
        sound.notifyUserInteraction()
        updateSettings { it.copy(autoNextLevel = !it.autoNextLevel) }
    }

    fun clearCustomMusic() {
        sound.notifyUserInteraction()
        sound.clearCustomMusic()
        updateSettings { it.copy(customMusicFileName = null) }
    }

    fun onAppPause() {
        sound.pauseAll()
    }

    fun onAppResume() {
        refreshLives()
        val target = when {
            _route.value is AppRoute.Gameplay && _gameState.value?.phase == GamePhase.PAUSED -> VoiceSchedulerMode.PAUSED
            _route.value is AppRoute.Gameplay -> VoiceSchedulerMode.GAMEPLAY
            _route.value == AppRoute.Settings -> VoiceSchedulerMode.SETTINGS
            else -> VoiceSchedulerMode.MENU
        }
        sound.resumeAll(target)
    }

    fun updateProfile(name: String, avatarIndex: Int) {
        sound.playClick()
        updateProgress {
            it.copy(profile = PlayerProfile(name.trim().ifBlank { "Farmer" }.take(18), avatarIndex.coerceIn(0, 4)))
        }
    }

    fun resetAllProgress() {
        sound.playClick()
        val fresh = storage.resetProgress(_progress.value.settings)
        _progress.value = fresh
        _gameState.value = null
        _route.value = AppRoute.Menu
        sound.setMode(VoiceSchedulerMode.MENU)
    }

    // --- Helpers ---

    private fun recordWin(levelNumber: Int, score: Int, stars: Int, coinsEarned: Int) {
        updateProgress { prev ->
            val prevStars = prev.levelStars[levelNumber] ?: 0
            val prevBest = prev.levelBestScores[levelNumber] ?: 0
            prev.copy(
                unlockedLevel = maxOf(prev.unlockedLevel, (levelNumber + 1).coerceAtMost(LevelGenerator.MAX_LEVEL)),
                currentLevel = (levelNumber + 1).coerceAtMost(LevelGenerator.MAX_LEVEL),
                bestScore = maxOf(prev.bestScore, score),
                currentScore = score,
                coins = prev.coins + coinsEarned,
                levelStars = prev.levelStars + (levelNumber to maxOf(prevStars, stars)),
                levelBestScores = prev.levelBestScores + (levelNumber to maxOf(prevBest, score))
            )
        }
    }

    private fun recordLoss(score: Int) {
        updateProgress { prev ->
            val newLives = (prev.lives - 1).coerceAtLeast(0)
            val lossStamp = if (prev.lastLifeLossEpochMs == 0L) System.currentTimeMillis() else prev.lastLifeLossEpochMs
            prev.copy(
                lives = newLives,
                lastLifeLossEpochMs = lossStamp,
                bestScore = maxOf(prev.bestScore, score),
                currentScore = score
            )
        }
    }

    private fun updateProgress(transform: (GameProgress) -> GameProgress) {
        _progress.update { prev ->
            val next = transform(prev)
            storage.saveProgress(next)
            next
        }
    }

    private fun computeStars(score: Int, t: Triple<Int, Int, Int>): Int = when {
        score >= t.third -> 3
        score >= t.second -> 2
        score >= t.first -> 1
        else -> 0
    }

    private fun remainingColors(cells: List<BubbleCell>, fallback: List<BubbleColor>): List<BubbleColor> {
        val present = cells
            .filter { it.kind != BubbleKind.BOMB_HAZARD && it.kind != BubbleKind.BARREL_HAZARD }
            .map { it.color }
            .distinct()
        return present.ifEmpty { fallback }
    }

    private fun pickBestUsefulColor(
        cells: List<BubbleCell>,
        current: BubbleColor,
        fallback: List<BubbleColor>
    ): BubbleColor {
        val lower = cells
            .filter { it.kind != BubbleKind.BOMB_HAZARD && it.kind != BubbleKind.BARREL_HAZARD }
            .sortedByDescending { it.row }
            .take(12)
        val counts = lower.groupingBy { it.color }.eachCount()
        val bestAlt = counts.entries
            .filter { it.key != current }
            .maxByOrNull { it.value }
            ?.key
        return bestAlt ?: remainingColors(cells, fallback).firstOrNull { it != current } ?: current
    }

    private fun burstParticles(x: Float, y: Float, color: Color, count: Int): List<Particle> {
        return List(count) {
            val angle = rng.nextFloat() * (2f * PI.toFloat())
            val speed = 0.25f + rng.nextFloat() * 0.65f
            Particle(
                x = x, y = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed - 0.12f,
                size = 0.008f + rng.nextFloat() * 0.012f,
                color = if (rng.nextFloat() < 0.28f) Color.White else color,
                life = 0.35f + rng.nextFloat() * 0.25f,
                maxLife = 0.6f,
                isStar = rng.nextFloat() < 0.35f
            )
        }
    }

    private fun spawnConfetti(count: Int): List<Particle> {
        val palette = listOf(StarGold, HeartRed, PlayGreenTop, CyanProgressStart, PurpleAccentLight, Color.White)
        return List(count) {
            Particle(
                x = rng.nextFloat(),
                y = rng.nextFloat() * 0.25f - 0.08f,
                vx = (rng.nextFloat() - 0.5f) * 0.35f,
                vy = rng.nextFloat() * 0.25f + 0.05f,
                size = 0.014f + rng.nextFloat() * 0.01f,
                color = palette[rng.nextInt(palette.size)],
                life = 2.4f + rng.nextFloat() * 1.4f,
                maxLife = 3.8f,
                isConfetti = true,
                rotation = rng.nextFloat() * 360f,
                vRot = (rng.nextFloat() - 0.5f) * 320f
            )
        }
    }
}
