package com.example.game

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Advanced Cute Mother Hen & Baby Chick Voice + Music Engine:
 * - Synthesizes warm, expressive cartoon chicken vocals (Pak pak, Kut kut kut, Pok pok,
 *   Cluck cluck, Happy call, Welcome, Sad cluck, Victory crow) and playful Baby Chick chirps
 * - Pre-caches PCM buffers for zero GC churn and low memory footprint
 * - Intelligent randomized voice scheduler for MENU (10-18s), IDLE (8-20s), and GAMEPLAY (12-25s)
 * - Strictly prevents overlapping hen voices and repeated identical clips
 * - Emits live HenVocalState synced to every beak open/close, head nod, wing flap, and chick chirp
 * - Original cheerful farm music theme combining gentle xylophone, light bells, and soft flute
 *   across 3 playful melodic variations
 */
class SoundManager(private val context: Context) {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val voiceMutex = Mutex()
    private val rng = Random(System.currentTimeMillis())

    private val farmPlayer = FarmAudioPlayer(context, scope, sampleRate)

    private var schedulerJob: Job? = null
    private var activeVoiceJob: Job? = null
    private var welcomeJob: Job? = null
    private var chickJob: Job? = null
    private val sfxJobs = ConcurrentHashMap.newKeySet<Job>()
    private val activeTracks = ConcurrentHashMap.newKeySet<AudioTrack>()
    private var lastHenClip: HenClip? = null
    private var hasPlayedWelcome = false
    @Volatile private var hasUserInteracted = false

    @Volatile private var isAppInForeground: Boolean = false
    @Volatile private var currentMode: VoiceSchedulerMode = VoiceSchedulerMode.SUSPENDED
    @Volatile private var lastInteractionEpochMs: Long = System.currentTimeMillis()
    @Volatile var henVoiceEnabled: Boolean = true
    @Volatile var chickVoiceEnabled: Boolean = true
    @Volatile var birdSoundsEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile var sfxEnabled: Boolean = true
    @Volatile var henVoiceVolume: Float = 0.85f
    @Volatile var chickVoiceVolume: Float = 0.80f
    @Volatile var birdSoundsVolume: Float = 0.65f
    @Volatile var musicVolume: Float = 0.55f
    @Volatile var sfxVolume: Float = 0.80f
    @Volatile var vibrationEnabled: Boolean = true

    private val _henVocalState = MutableStateFlow(HenVocalState())
    val henVocalState: StateFlow<HenVocalState> = _henVocalState.asStateFlow()

    enum class HenClip(val caption: String, val isHappy: Boolean = true) {
        WELCOME("Pak-pak! Hello!"),
        PAK_PAK("Pak pak!"),
        PAK_PAK_PAK("Pak pak pak!"),
        KUT_KUT("Kut kut kut!"),
        POK_POK("Pok pok!"),
        CLUCK_DOUBLE("Cluck cluck!"),
        HAPPY_CALL("Pak-a-yay!"),
        VICTORY_CROW("Pukaaak!"),
        SAD_CLUCK("Pok... aw", isHappy = false)
    }

    enum class ChickClip(val caption: String) {
        CHEEP_SHORT("Cheep!"),
        CHEEP_DOUBLE("Cheep cheep!"),
        TWEET_TWEET("Tweet tweet!"),
        CHEEP_HAPPY("Peep peep!")
    }

    // Pre-cached syllable buffers (zero repeated allocations)
    private val henSyllableCache = mutableMapOf<String, ShortArray>()
    private val chickSyllableCache = mutableMapOf<String, ShortArray>()

    fun updateSettings(settings: GameSettings) {
        val henWasOn = henVoiceEnabled
        henVoiceEnabled = settings.henVoiceEnabled
        chickVoiceEnabled = settings.chickVoiceEnabled
        birdSoundsEnabled = settings.birdSoundsEnabled
        sfxEnabled = settings.sfxEnabled
        vibrationEnabled = settings.vibrationEnabled
        henVoiceVolume = settings.henVoiceVolume.coerceIn(0f, 1f)
        chickVoiceVolume = settings.chickVoiceVolume.coerceIn(0f, 1f)
        birdSoundsVolume = settings.birdSoundsVolume.coerceIn(0f, 1f)
        musicVolume = settings.musicVolume.coerceIn(0f, 1f)
        sfxVolume = settings.sfxVolume.coerceIn(0f, 1f)
        musicEnabled = settings.musicEnabled

        val envSoundKind = EnvironmentAnimationManager.profileFor(settings.backgroundTheme).soundKind
        farmPlayer.updateSettings(
            musicEnabled = musicEnabled && hasUserInteracted,
            musicVolume = musicVolume,
            birdSoundsEnabled = birdSoundsEnabled && hasUserInteracted,
            birdSoundsVolume = birdSoundsVolume,
            envSoundEnabled = settings.envAnimation.envSoundEnabled && hasUserInteracted,
            envSoundKind = envSoundKind
        )

        if (!henVoiceEnabled) {
            stopHenVoice()
        } else if (!henWasOn && canPlayVoiceOrMusic() && hasUserInteracted) {
            // Resuming hen voice: restart scheduler and give a cheerful little cluck
            startVoiceScheduler()
            playHenClip(HenClip.PAK_PAK, force = true, allowChickReply = true)
        }
    }

    suspend fun importCustomMusic(uri: Uri): Result<String> = farmPlayer.importCustomMusic(uri)

    fun clearCustomMusic() = farmPlayer.clearCustomMusic()

    fun getCustomMusicName(savedName: String?): String? = farmPlayer.getCustomMusicName(savedName)

    fun playBirdSample() {
        notifyUserInteraction()
        farmPlayer.playBirdSample()
    }

    private fun canPlayVoiceOrMusic(): Boolean =
        isAppInForeground && currentMode != VoiceSchedulerMode.PAUSED && currentMode != VoiceSchedulerMode.SUSPENDED

    private fun canPlaySfx(): Boolean =
        isAppInForeground && currentMode != VoiceSchedulerMode.SUSPENDED && sfxEnabled && sfxVolume > 0.01f

    private fun musicTrackForMode(mode: VoiceSchedulerMode): FarmAudioPlayer.MusicTrackKind = when (mode) {
        VoiceSchedulerMode.MENU -> FarmAudioPlayer.MusicTrackKind.MENU_SOFT
        VoiceSchedulerMode.SETTINGS -> FarmAudioPlayer.MusicTrackKind.SETTINGS_GENTLE
        VoiceSchedulerMode.GAMEPLAY, VoiceSchedulerMode.IDLE -> FarmAudioPlayer.MusicTrackKind.GAMEPLAY_CHEERFUL
        VoiceSchedulerMode.PAUSED, VoiceSchedulerMode.SUSPENDED -> FarmAudioPlayer.MusicTrackKind.NONE
    }

    fun setMode(mode: VoiceSchedulerMode) {
        if (mode == VoiceSchedulerMode.SUSPENDED) {
            pauseAll()
            return
        }
        if (!isAppInForeground) {
            currentMode = VoiceSchedulerMode.SUSPENDED
            return
        }
        val prev = currentMode
        currentMode = mode
        if (mode == VoiceSchedulerMode.PAUSED) {
            welcomeJob?.cancel()
            welcomeJob = null
            stopScheduler()
            stopHenVoice()
            stopMusic()
            return
        }
        if (hasUserInteracted) {
            farmPlayer.updateSettings(
                musicEnabled = musicEnabled,
                musicVolume = musicVolume,
                birdSoundsEnabled = birdSoundsEnabled,
                birdSoundsVolume = birdSoundsVolume
            )
            if (musicEnabled) farmPlayer.switchTo(musicTrackForMode(mode))
            if (birdSoundsEnabled) farmPlayer.startBirdScheduler()
            if (henVoiceEnabled) startVoiceScheduler()

            if (!hasPlayedWelcome && mode == VoiceSchedulerMode.MENU) {
                hasPlayedWelcome = true
                welcomeJob?.cancel()
                welcomeJob = scope.launch {
                    delay(450L)
                    if (isAppInForeground && currentMode == VoiceSchedulerMode.MENU && henVoiceEnabled) {
                        playHenClip(HenClip.WELCOME, force = false, allowChickReply = true)
                    }
                }
            } else if (prev == VoiceSchedulerMode.PAUSED || prev == VoiceSchedulerMode.SUSPENDED) {
                if (henVoiceEnabled && mode == VoiceSchedulerMode.MENU) {
                    startVoiceScheduler()
                }
            }
        }
    }

    fun notifyUserInteraction() {
        lastInteractionEpochMs = System.currentTimeMillis()
        if (!hasUserInteracted) {
            hasUserInteracted = true
            if (isAppInForeground && currentMode != VoiceSchedulerMode.PAUSED && currentMode != VoiceSchedulerMode.SUSPENDED) {
                farmPlayer.updateSettings(
                    musicEnabled = musicEnabled,
                    musicVolume = musicVolume,
                    birdSoundsEnabled = birdSoundsEnabled,
                    birdSoundsVolume = birdSoundsVolume
                )
                if (musicEnabled) farmPlayer.switchTo(musicTrackForMode(currentMode))
                if (birdSoundsEnabled) farmPlayer.startBirdScheduler()
                if (henVoiceEnabled) startVoiceScheduler()
                if (henVoiceEnabled && !hasPlayedWelcome && currentMode == VoiceSchedulerMode.MENU) {
                    hasPlayedWelcome = true
                    welcomeJob?.cancel()
                    welcomeJob = scope.launch {
                        delay(260L)
                        if (isAppInForeground && currentMode == VoiceSchedulerMode.MENU && henVoiceEnabled) {
                            playHenClip(HenClip.WELCOME, force = false, allowChickReply = true)
                        }
                    }
                }
            }
        }
    }

    fun pauseAll() {
        isAppInForeground = false
        currentMode = VoiceSchedulerMode.SUSPENDED
        welcomeJob?.cancel()
        welcomeJob = null
        chickJob?.cancel()
        chickJob = null
        stopScheduler()
        stopHenVoice()
        farmPlayer.setForeground(false)
        stopAllSfx()
        stopAllActiveTracks()
    }

    fun resumeAll(targetMode: VoiceSchedulerMode) {
        isAppInForeground = true
        farmPlayer.setForeground(true)
        setMode(targetMode)
    }

    private fun stopAllSfx() {
        val jobs = sfxJobs.toList()
        sfxJobs.clear()
        jobs.forEach { it.cancel() }
    }

    private fun stopAllActiveTracks() {
        val tracks = activeTracks.toList()
        activeTracks.clear()
        tracks.forEach { track ->
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    private fun launchSfx(block: suspend () -> Unit) {
        if (!canPlaySfx()) return
        val job = scope.launch { block() }
        sfxJobs.add(job)
        job.invokeOnCompletion { sfxJobs.remove(job) }
    }

    // --- Intelligent Automatic Voice Scheduler ---

    private fun startVoiceScheduler() {
        if (schedulerJob?.isActive == true) return
        schedulerJob = scope.launch {
            while (isActive) {
                val mode = currentMode
                if (mode == VoiceSchedulerMode.PAUSED || mode == VoiceSchedulerMode.SUSPENDED || !henVoiceEnabled) {
                    delay(500L)
                    continue
                }

                // Detect true idle mode during gameplay if player hasn't interacted for 8s
                val idleMs = System.currentTimeMillis() - lastInteractionEpochMs
                val effectiveMode = if (mode == VoiceSchedulerMode.GAMEPLAY && idleMs > 8_000L) {
                    VoiceSchedulerMode.IDLE
                } else {
                    mode
                }

                // Exact randomized intervals per specification:
                // - MENU: 10–18s
                // - IDLE: 8–20s
                // - GAMEPLAY: 12–25s
                val waitMs = when (effectiveMode) {
                    VoiceSchedulerMode.MENU -> rng.nextLong(10_000L, 18_001L)
                    VoiceSchedulerMode.IDLE -> rng.nextLong(8_000L, 20_001L)
                    VoiceSchedulerMode.GAMEPLAY -> rng.nextLong(12_000L, 25_001L)
                    else -> 2_000L
                }
                delay(waitMs)

                val nowMode = currentMode
                if (!henVoiceEnabled || nowMode == VoiceSchedulerMode.PAUSED || nowMode == VoiceSchedulerMode.SUSPENDED) {
                    continue
                }

                // Never interrupt if already speaking
                if (!_henVocalState.value.isHenSpeaking) {
                    val pool = when (effectiveMode) {
                        VoiceSchedulerMode.IDLE -> listOf(
                            HenClip.PAK_PAK, HenClip.PAK_PAK_PAK, HenClip.KUT_KUT,
                            HenClip.POK_POK, HenClip.CLUCK_DOUBLE
                        )
                        VoiceSchedulerMode.MENU -> listOf(
                            HenClip.PAK_PAK, HenClip.POK_POK, HenClip.KUT_KUT,
                            HenClip.CLUCK_DOUBLE, HenClip.HAPPY_CALL
                        )
                        else -> listOf(
                            HenClip.PAK_PAK, HenClip.POK_POK, HenClip.CLUCK_DOUBLE, HenClip.KUT_KUT
                        )
                    }
                    val chosen = pickNonRepeatingClip(pool)
                    playHenClip(chosen, force = false, allowChickReply = true)
                }
            }
        }
    }

    private fun stopScheduler() {
        schedulerJob?.cancel()
        schedulerJob = null
    }

    private fun stopHenVoice() {
        activeVoiceJob?.cancel()
        activeVoiceJob = null
        _henVocalState.value = HenVocalState()
    }

    private fun pickNonRepeatingClip(pool: List<HenClip>): HenClip {
        val candidates = pool.filter { it != lastHenClip }
        val chosen = if (candidates.isNotEmpty()) candidates[rng.nextInt(candidates.size)] else pool.first()
        lastHenClip = chosen
        return chosen
    }

    // --- Mother Hen & Baby Chick Vocal Playback + Synced Animation ---

    fun playHenHappyReaction() {
        if (!henVoiceEnabled || _henVocalState.value.isHenSpeaking) return
        val happyPool = listOf(HenClip.PAK_PAK, HenClip.HAPPY_CALL, HenClip.CLUCK_DOUBLE, HenClip.POK_POK)
        playHenClip(pickNonRepeatingClip(happyPool), force = false, allowChickReply = rng.nextFloat() < 0.45f)
    }

    fun playChickenCluck(clucks: Int = 2) {
        if (!henVoiceEnabled) return
        val clip = when {
            clucks >= 3 -> HenClip.PAK_PAK_PAK
            clucks == 1 -> HenClip.POK_POK
            else -> pickNonRepeatingClip(listOf(HenClip.PAK_PAK, HenClip.KUT_KUT, HenClip.CLUCK_DOUBLE))
        }
        playHenClip(clip, force = true, allowChickReply = true)
    }

    fun playChickenVictory() {
        if (!henVoiceEnabled) return
        playHenClip(HenClip.VICTORY_CROW, force = true, allowChickReply = true)
    }

    fun playHenSad() {
        if (!henVoiceEnabled) return
        playHenClip(HenClip.SAD_CLUCK, force = true, allowChickReply = false)
    }

    fun playBabyChickChirp(clip: ChickClip = ChickClip.CHEEP_DOUBLE) {
        if (!canPlayVoiceOrMusic() || !chickVoiceEnabled || chickVoiceVolume <= 0.01f) return
        chickJob?.cancel()
        chickJob = scope.launch {
            playChickSequence(clip)
        }
    }

    private fun playHenClip(clip: HenClip, force: Boolean, allowChickReply: Boolean) {
        if (!canPlayVoiceOrMusic() || !henVoiceEnabled || henVoiceVolume <= 0.01f) return
        if (!force && _henVocalState.value.isHenSpeaking) return
        if (force) {
            activeVoiceJob?.cancel()
        }
        activeVoiceJob = scope.launch {
            voiceMutex.withLock {
                if (!canPlayVoiceOrMusic() || !henVoiceEnabled) {
                    return@withLock
                }
                lastHenClip = clip
                val syllables = buildSyllables(clip)
                val vol = henVoiceVolume

                syllables.forEachIndexed { idx, syl ->
                    if (!isActive || !henVoiceEnabled) return@withLock
                    // Animate beak open, subtle head tilt, wing flap synced with vocal syllable!
                    val tilt = if (clip == HenClip.SAD_CLUCK) -9f else if (idx % 2 == 0) 5.5f else -4.5f
                    val flap = if (clip.isHappy) (if (idx % 2 == 0) 1f else 0.5f) else 0f
                    _henVocalState.value = HenVocalState(
                        isHenSpeaking = true,
                        beakOpen = 1f,
                        headTiltDeg = tilt,
                        wingFlap = flap,
                        happyEyes = clip.isHappy,
                        speechCaption = clip.caption
                    )
                    playToneBuffer(scaleVolume(syl.samples, vol))
                    // Brief close between syllables
                    _henVocalState.value = _henVocalState.value.copy(beakOpen = 0.12f, headTiltDeg = tilt * 0.3f)
                    if (syl.gapMs > 0L) delay(syl.gapMs)
                }

                // Keep happy caption briefly visible as hen relaxes
                _henVocalState.value = _henVocalState.value.copy(
                    isHenSpeaking = false,
                    beakOpen = 0f,
                    headTiltDeg = 0f,
                    wingFlap = 0f
                )

                // Cute baby chick automatic chirp reply!
                if (allowChickReply && chickVoiceEnabled && rng.nextFloat() < 0.60f) {
                    delay(rng.nextLong(240L, 480L))
                    if (isActive && chickVoiceEnabled && canPlayVoiceOrMusic()) {
                        val chickClip = ChickClip.entries[rng.nextInt(ChickClip.entries.size)]
                        playChickSequence(chickClip)
                    }
                } else {
                    delay(320L)
                }

                _henVocalState.value = HenVocalState()
            }
        }
    }

    private suspend fun playChickSequence(clip: ChickClip) {
        val count = when (clip) {
            ChickClip.CHEEP_SHORT -> 1
            ChickClip.CHEEP_DOUBLE -> 2
            ChickClip.TWEET_TWEET -> 2
            ChickClip.CHEEP_HAPPY -> 3
        }
        val vol = (chickVoiceVolume * 0.85f).coerceIn(0f, 1f)
        for (i in 0 until count) {
            if (!chickVoiceEnabled || !canPlayVoiceOrMusic()) break
            _henVocalState.value = _henVocalState.value.copy(
                isChickSpeaking = true,
                chickBeakOpen = 1f,
                chickCaption = clip.caption
            )
            val pitch = if (clip == ChickClip.TWEET_TWEET) 1.18 + i * 0.12 else 1.0 + i * 0.08
            val key = if (clip == ChickClip.TWEET_TWEET) "tweet_$i" else "cheep_$i"
            val buf = cachedChickBuffer(key, pitch)
            playToneBuffer(scaleVolume(buf, vol))
            _henVocalState.value = _henVocalState.value.copy(chickBeakOpen = 0.1f)
            if (i < count - 1) delay(55L)
        }
        delay(240L)
        _henVocalState.value = _henVocalState.value.copy(
            isChickSpeaking = false,
            chickBeakOpen = 0f,
            chickCaption = null
        )
    }

    private data class VocalSyllable(val samples: ShortArray, val gapMs: Long)

    private fun buildSyllables(clip: HenClip): List<VocalSyllable> = when (clip) {
        HenClip.WELCOME -> listOf(
            VocalSyllable(cachedHenPak("w1", 0.96, 0.085), 42L),
            VocalSyllable(cachedHenPak("w2", 1.12, 0.085), 42L),
            VocalSyllable(cachedHenCrow("wc", 0.24), 0L)
        )
        HenClip.PAK_PAK -> listOf(
            VocalSyllable(cachedHenPak("p1", 1.00, 0.092), 52L),
            VocalSyllable(cachedHenPak("p2", 1.14, 0.095), 0L)
        )
        HenClip.PAK_PAK_PAK -> listOf(
            VocalSyllable(cachedHenPak("pp1", 0.96, 0.082), 38L),
            VocalSyllable(cachedHenPak("pp2", 1.09, 0.082), 38L),
            VocalSyllable(cachedHenPak("pp3", 1.24, 0.098), 0L)
        )
        HenClip.KUT_KUT -> listOf(
            VocalSyllable(cachedHenKut("k1", 0.92, 0.070), 34L),
            VocalSyllable(cachedHenKut("k2", 1.02, 0.070), 34L),
            VocalSyllable(cachedHenKut("k3", 0.96, 0.085), 0L)
        )
        HenClip.POK_POK -> listOf(
            VocalSyllable(cachedHenPok("pk1", 0.86, 0.105), 62L),
            VocalSyllable(cachedHenPok("pk2", 0.98, 0.115), 0L)
        )
        HenClip.CLUCK_DOUBLE -> listOf(
            VocalSyllable(cachedHenPok("cl1", 1.04, 0.090), 50L),
            VocalSyllable(cachedHenPak("cl2", 1.16, 0.095), 0L)
        )
        HenClip.HAPPY_CALL -> listOf(
            VocalSyllable(cachedHenPak("h1", 1.05, 0.078), 32L),
            VocalSyllable(cachedHenPak("h2", 1.22, 0.078), 32L),
            VocalSyllable(cachedHenCrow("hc", 0.22), 0L)
        )
        HenClip.VICTORY_CROW -> listOf(
            VocalSyllable(cachedHenPak("v1", 0.96, 0.082), 36L),
            VocalSyllable(cachedHenPak("v2", 1.10, 0.082), 36L),
            VocalSyllable(cachedHenPak("v3", 1.24, 0.082), 38L),
            VocalSyllable(cachedHenCrow("vc", 0.36), 0L)
        )
        HenClip.SAD_CLUCK -> listOf(
            VocalSyllable(cachedHenSad("s1", 0.88, 0.16), 75L),
            VocalSyllable(cachedHenSad("s2", 0.72, 0.20), 0L)
        )
    }

    // --- Seamless Farm Background Music Delegation ---

    fun startMusic() {
        if (!musicEnabled || !isAppInForeground || !hasUserInteracted) return
        farmPlayer.switchTo(musicTrackForMode(currentMode))
    }

    fun stopMusic() {
        farmPlayer.switchTo(FarmAudioPlayer.MusicTrackKind.NONE)
    }

    fun release() {
        pauseAll()
        farmPlayer.release()
        henSyllableCache.clear()
        chickSyllableCache.clear()
        scope.cancel()
    }

    // --- Game Sound Effects (independent SFX volume!) ---

    fun playClick() {
        if (!canPlaySfx()) return
        launchSfx { playToneBuffer(generateChirp(520.0, 740.0, 0.045, 0.22 * sfxVolume)) }
        vibrate(10L)
    }

    fun playShoot() {
        if (!canPlaySfx()) return
        launchSfx { playToneBuffer(generateChirp(260.0, 620.0, 0.09, 0.26 * sfxVolume)) }
        vibrate(14L)
    }

    fun playBounce() {
        if (!canPlaySfx()) return
        launchSfx { playToneBuffer(generateChirp(420.0, 310.0, 0.055, 0.18 * sfxVolume)) }
    }

    fun playPop(combo: Int = 1) {
        if (!canPlaySfx()) return
        val pitchBoost = 1.0 + ((combo - 1).coerceAtMost(8) * 0.09)
        launchSfx { playToneBuffer(generateBubblePop(460.0 * pitchBoost, 0.085, 0.30 * sfxVolume)) }
        vibrate(16L)
    }

    fun playBubbleCrash(combo: Int = 1) {
        if (!canPlaySfx()) return
        val pitchBoost = 1.0 + ((combo - 1).coerceAtMost(6) * 0.08)
        launchSfx { playToneBuffer(generateBubbleCrash(pitchBoost, 0.20, 0.35 * sfxVolume)) }
        vibrate(26L)
    }

    fun playCombo(combo: Int) {
        if (!canPlaySfx()) return
        launchSfx {
            val base = 523.25 * (1.0 + (combo.coerceAtMost(6) * 0.08))
            playToneBuffer(generateChime(doubleArrayOf(base, base * 1.25, base * 1.5), 0.22, 0.25 * sfxVolume))
        }
        vibrate(25L)
    }

    fun playPowerUp() {
        if (!canPlaySfx()) return
        launchSfx {
            playToneBuffer(generateChime(doubleArrayOf(587.33, 783.99, 1046.5), 0.26, 0.28 * sfxVolume))
        }
        vibrate(28L)
    }

    fun playBomb() {
        if (!canPlaySfx()) return
        launchSfx { playToneBuffer(generateExplosion(0.32, 0.36 * sfxVolume)) }
        vibrate(55L)
    }

    fun playRocket() {
        if (!canPlaySfx()) return
        launchSfx { playToneBuffer(generateWhoosh(0.30, 0.30 * sfxVolume)) }
        vibrate(35L)
    }

    fun playCoin() {
        if (!canPlaySfx()) return
        launchSfx {
            playToneBuffer(generateChime(doubleArrayOf(987.77, 1318.51), 0.16, 0.22 * sfxVolume))
        }
    }

    fun playVictory() {
        if (canPlaySfx()) {
            launchSfx {
                val jingle = farmPlayer.getVictoryJingle()
                playToneBuffer(scaleVolume(jingle, (sfxVolume * 0.72f).coerceIn(0f, 1f)))
            }
        }
        playChickenVictory()
    }

    fun playGameOver() {
        playHenSad()
        if (!canPlaySfx()) return
        launchSfx {
            delay(140L)
            val jingle = farmPlayer.getGameOverJingle()
            playToneBuffer(scaleVolume(jingle, (sfxVolume * 0.65f).coerceIn(0f, 1f)))
        }
        vibrate(40L)
    }

    @Suppress("DEPRECATION")
    private fun vibrate(ms: Long) {
        if (!vibrationEnabled || !isAppInForeground) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    vibrator.vibrate(ms)
                }
            }
        }
    }

    private fun scaleVolume(samples: ShortArray, volume: Float): ShortArray {
        val factor = volume.coerceIn(0f, 1f)
        val out = ShortArray(samples.size)
        for (i in samples.indices) {
            out[i] = (samples[i] * factor).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private suspend fun playToneBuffer(samples: ShortArray) {
        if (!isAppInForeground || currentMode == VoiceSchedulerMode.SUSPENDED) return
        var track: AudioTrack? = null
        try {
            val bufferBytes = samples.size * 2
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferBytes.coerceAtLeast(1024))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            if (!isAppInForeground || currentMode == VoiceSchedulerMode.SUSPENDED) {
                runCatching { track.release() }
                track = null
                return
            }
            activeTracks.add(track)
            track.write(samples, 0, samples.size)
            track.play()
            delay(((samples.size * 1000L) / sampleRate) + 35L)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            // Gracefully ignore audio hardware errors on restricted devices
        } finally {
            track?.let { t ->
                activeTracks.remove(t)
                runCatching { t.pause() }
                runCatching { t.flush() }
                runCatching { t.stop() }
                runCatching { t.release() }
            }
        }
    }

    // --- Cached Vocal Synthesizers ---

    private fun cachedHenPak(key: String, pitch: Double, dur: Double): ShortArray =
        henSyllableCache.getOrPut(key) { generateChickenPak(pitch, dur, 0.36) }

    private fun cachedHenKut(key: String, pitch: Double, dur: Double): ShortArray =
        henSyllableCache.getOrPut(key) { generateChickenKut(pitch, dur, 0.35) }

    private fun cachedHenPok(key: String, pitch: Double, dur: Double): ShortArray =
        henSyllableCache.getOrPut(key) { generateChickenPok(pitch, dur, 0.36) }

    private fun cachedHenCrow(key: String, dur: Double): ShortArray =
        henSyllableCache.getOrPut(key) { generateChickenCrow(dur, 0.38) }

    private fun cachedHenSad(key: String, pitch: Double, dur: Double): ShortArray =
        henSyllableCache.getOrPut(key) { generateChickenSad(pitch, dur, 0.32) }

    private fun cachedChickBuffer(key: String, pitch: Double): ShortArray =
        chickSyllableCache.getOrPut(key) { generateBabyChickCheep(pitch, 0.085, 0.30) }

    private fun generateChickenPak(pitchScale: Double, durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val rng = Random(31)
        var phase = 0.0
        for (i in 0 until count) {
            val u = i.toDouble() / count
            val t = i.toDouble() / sampleRate
            val env = (1.0 - exp(-t * 230.0)) * exp(-u * 5.0)
            val bend = if (u < 0.34) 0.78 + (u / 0.34) * 0.74 else 1.52 - ((u - 0.34) / 0.66) * 0.64
            phase += 2.0 * PI * (500.0 * pitchScale * bend) / sampleRate
            val voice = 0.48 * sin(phase) + 0.42 * sin(phase * 2.02) + 0.28 * sin(phase * 3.12) + 0.14 * sin(phase * 4.2)
            val beak = rng.nextDouble(-1.0, 1.0) * exp(-t * 120.0) * 0.52
            out[i] = ((voice * 0.68 + beak) * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun generateChickenKut(pitchScale: Double, durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val rng = Random(44)
        var phase = 0.0
        for (i in 0 until count) {
            val u = i.toDouble() / count
            val t = i.toDouble() / sampleRate
            val env = (1.0 - exp(-t * 260.0)) * exp(-u * 6.0)
            val bend = 0.88 + 0.48 * sin(u * PI)
            phase += 2.0 * PI * (430.0 * pitchScale * bend) / sampleRate
            val voice = 0.52 * sin(phase) + 0.38 * sin(phase * 2.15) + 0.22 * sin(phase * 3.3)
            val grit = rng.nextDouble(-1.0, 1.0) * exp(-t * 140.0) * 0.60
            out[i] = ((voice * 0.65 + grit) * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun generateChickenPok(pitchScale: Double, durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val u = i.toDouble() / count
            val t = i.toDouble() / sampleRate
            val env = (1.0 - exp(-t * 180.0)) * exp(-u * 4.4)
            val bend = 1.25 - u * 0.55
            phase += 2.0 * PI * (420.0 * pitchScale * bend) / sampleRate
            val voice = 0.62 * sin(phase) + 0.30 * sin(phase * 1.98) + 0.16 * sin(phase * 3.0)
            out[i] = (voice * 0.72 * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun generateChickenCrow(durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val u = i.toDouble() / count
            val env = sin(u * PI).coerceAtLeast(0.0) * (0.85 + 0.15 * sin(u * 42.0))
            val vibrato = 1.0 + 0.045 * sin(u * 48.0)
            val pitchCurve = when {
                u < 0.25 -> 0.85 + u * 2.2
                u < 0.65 -> 1.40 - (u - 0.25) * 0.25
                else -> 1.30 - (u - 0.65) * 1.45
            }
            phase += 2.0 * PI * (560.0 * pitchCurve * vibrato) / sampleRate
            val voice = 0.50 * sin(phase) + 0.40 * sin(phase * 2.05) + 0.25 * sin(phase * 3.15)
            out[i] = (voice * 0.62 * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun generateChickenSad(pitchScale: Double, durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val u = i.toDouble() / count
            val env = sin(u * PI).coerceAtLeast(0.0)
            val bend = 1.15 - u * 0.52
            phase += 2.0 * PI * (400.0 * pitchScale * bend) / sampleRate
            val voice = 0.58 * sin(phase) + 0.28 * sin(phase * 2.0) + 0.12 * sin(phase * 3.0)
            out[i] = (voice * 0.68 * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun generateBabyChickCheep(pitchScale: Double, durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val u = i.toDouble() / count
            val env = sin(u * PI).coerceAtLeast(0.0) * exp(-u * 1.4)
            val sweep = 1350.0 * pitchScale * (0.85 + 0.55 * sin(u * PI))
            phase += 2.0 * PI * sweep / sampleRate
            val chirp = 0.72 * sin(phase) + 0.28 * sin(phase * 2.0)
            out[i] = (chirp * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun generateFarmMusicNote(
        xyloHz: Double,
        addBell: Boolean,
        addFlute: Boolean,
        durationSec: Double,
        volume: Double
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            // Gentle xylophone wood strike
            val xyloEnv = (1.0 - exp(-t * 150.0)) * exp(-t * 10.5)
            val xylo = (sin(2.0 * PI * xyloHz * t) + 0.25 * sin(2.0 * PI * xyloHz * 3.0 * t)) * xyloEnv

            // Light twinkling bell accent
            val bell = if (addBell) {
                val bEnv = exp(-t * 6.5)
                0.30 * sin(2.0 * PI * xyloHz * 2.0 * t) * bEnv
            } else 0.0

            // Soft airy flute harmony (a third below / fifth softly breathing)
            val flute = if (addFlute) {
                val fEnv = sin((t / durationSec).coerceIn(0.0, 1.0) * PI)
                0.22 * sin(2.0 * PI * (xyloHz * 0.5) * t) * fEnv
            } else 0.0

            out[i] = ((xylo * 0.65 + bell + flute) * volume * Short.MAX_VALUE)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun generateBubblePop(baseFreq: Double, durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 36.0)
            phase += 2.0 * PI * (baseFreq * (1.0 + t * 14.0)) / sampleRate
            out[i] = (sin(phase) * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun generateChirp(startHz: Double, endHz: Double, durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val u = i.toDouble() / count
            val env = (1.0 - u) * sin(u * PI).coerceAtLeast(0.0)
            phase += 2.0 * PI * (startHz + (endHz - startHz) * u) / sampleRate
            out[i] = (sin(phase) * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun generateChime(freqs: DoubleArray, durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 7.5)
            var sum = 0.0
            for (f in freqs) sum += sin(2.0 * PI * f * t)
            sum /= freqs.size
            out[i] = (sum * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun generateExplosion(durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val rng = Random(7)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 8.5)
            val noise = rng.nextDouble(-1.0, 1.0)
            val bass = sin(2.0 * PI * (120.0 * exp(-t * 6.0)) * t)
            out[i] = ((noise * 0.55 + bass * 0.45) * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun generateWhoosh(durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val rng = Random(9)
        var last = 0.0
        for (i in 0 until count) {
            val u = i.toDouble() / count
            val env = sin(u * PI)
            last = last * 0.72 + rng.nextDouble(-1.0, 1.0) * 0.28
            val sweep = 0.4 * sin(2.0 * PI * (280.0 + u * 880.0) * (i.toDouble() / sampleRate))
            out[i] = ((last * 0.7 + sweep * 0.3) * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun generateBubbleCrash(pitchBoost: Double, durationSec: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val rng = Random(77)
        var phase = 0.0
        var prevNoise = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 16.0)
            phase += 2.0 * PI * ((720.0 * pitchBoost) * exp(-t * 9.0) + 140.0) / sampleRate
            val rawNoise = rng.nextDouble(-1.0, 1.0)
            val crispHigh = rawNoise - prevNoise * 0.62
            prevNoise = rawNoise
            val punch = sin(phase) * exp(-t * 22.0)
            val crackle = crispHigh * exp(-t * 26.0) * 0.72
            out[i] = ((punch * 0.65 + crackle * 0.55) * env * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }
}
