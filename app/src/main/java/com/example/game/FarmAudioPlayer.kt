package com.example.game

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.random.Random

/**
 * Manages seamless looping Farm Background Music (built-in pastoral flute/guitar/piano/bells
 * loops via AudioTrack.setLoopPoints, or user-uploaded MP3/WAV/OGG via MediaPlayer) and
 * natural meadow bird chirping ambience, with smooth crossfade transitions and strict
 * foreground-only playback.
 */
class FarmAudioPlayer(
    private val context: Context,
    private val scope: CoroutineScope,
    private val sampleRate: Int
) {
    enum class MusicTrackKind { NONE, MENU_SOFT, SETTINGS_GENTLE, GAMEPLAY_CHEERFUL }

    private val musicMutex = Mutex()
    private val rng = Random(System.currentTimeMillis() + 7L)

    @Volatile private var isForeground = false
    @Volatile private var musicEnabled = true
    @Volatile private var birdSoundsEnabled = true
    @Volatile private var envSoundEnabled = true
    @Volatile private var activeEnvSoundKind: EnvSoundKind = EnvSoundKind.FARM_BIRDS
    @Volatile private var musicVolume = 0.55f
    @Volatile private var birdSoundsVolume = 0.65f
    @Volatile private var activeKind: MusicTrackKind = MusicTrackKind.NONE
    @Volatile private var activeLoopTrack: AudioTrack? = null
    @Volatile private var activeMediaPlayer: MediaPlayer? = null
    @Volatile private var activeBirdTrack: AudioTrack? = null
    @Volatile private var currentMusicGain = 0f

    private var fadeJob: Job? = null
    private var switchJob: Job? = null
    private var birdSchedulerJob: Job? = null
    private var birdPlayJob: Job? = null

    // Lazy-cached seamless loops (mono 16-bit @ 22.05kHz ≈ ~700KB-900KB each)
    @Volatile private var menuLoopCache: ShortArray? = null
    @Volatile private var gameplayLoopCache: ShortArray? = null
    @Volatile private var victoryJingleCache: ShortArray? = null
    @Volatile private var gameOverJingleCache: ShortArray? = null
    private val birdClipsCache = arrayOfNulls<ShortArray>(3)

    private val customMusicDir: File get() = File(context.filesDir, "custom_music").apply { mkdirs() }

    private fun existingCustomMusicFile(): File? {
        return customMusicDir.listFiles()
            ?.firstOrNull { it.isFile && it.length() > 0L }
    }

    fun getCustomMusicName(fallback: String?): String? {
        return if (existingCustomMusicFile() != null) fallback ?: "Custom Track" else null
    }

    suspend fun importCustomMusic(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var displayName = "custom_music.mp3"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = c.getString(idx)?.take(80) ?: displayName
                }
            }
            val lower = displayName.lowercase()
            val ext = when {
                lower.endsWith(".wav") -> "wav"
                lower.endsWith(".ogg") -> "ogg"
                lower.endsWith(".m4a") -> "m4a"
                else -> "mp3"
            }

            // Clear old uploaded track before saving the new one
            customMusicDir.listFiles()?.forEach { it.delete() }
            val dest = File(customMusicDir, "farm_custom.$ext")

            resolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var total = 0L
                    val maxBytes = 25L * 1024L * 1024L // 25 MB safety cap
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > maxBytes) {
                            dest.delete()
                            error("Audio file is too large (max 25 MB).")
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: error("Could not read selected audio file.")

            // Reload active player if music is currently playing
            if (isForeground && musicEnabled && activeKind != MusicTrackKind.NONE) {
                val target = activeKind
                stopMusicImmediate()
                switchTo(target)
            }
            displayName
        }
    }

    fun clearCustomMusic() {
        val wasPlayingCustom = activeMediaPlayer != null
        val prevKind = activeKind
        runCatching { customMusicDir.listFiles()?.forEach { it.delete() } }
        if (wasPlayingCustom) {
            stopMusicImmediate()
            if (isForeground && musicEnabled && prevKind != MusicTrackKind.NONE) {
                switchTo(prevKind)
            }
        }
    }

    fun updateSettings(
        musicEnabled: Boolean,
        musicVolume: Float,
        birdSoundsEnabled: Boolean,
        birdSoundsVolume: Float,
        envSoundEnabled: Boolean = this.envSoundEnabled,
        envSoundKind: EnvSoundKind = this.activeEnvSoundKind
    ) {
        val musicChanged = this.musicEnabled != musicEnabled
        this.musicEnabled = musicEnabled
        this.musicVolume = musicVolume.coerceIn(0f, 1f)
        this.birdSoundsEnabled = birdSoundsEnabled
        this.birdSoundsVolume = birdSoundsVolume.coerceIn(0f, 1f)
        this.envSoundEnabled = envSoundEnabled
        this.activeEnvSoundKind = envSoundKind

        if (!musicEnabled || this.musicVolume <= 0.005f) {
            if (musicChanged) {
                fadeOutAndStopMusic()
            } else {
                applyMusicVolume(0f)
            }
        } else if (isForeground && activeKind != MusicTrackKind.NONE) {
            if (activeLoopTrack != null || activeMediaPlayer != null) {
                fadeMusicTo(targetVolumeFor(activeKind), durationMs = 180L)
            } else {
                switchTo(activeKind)
            }
        }

        if (!birdSoundsEnabled && !envSoundEnabled) {
            stopBirds()
        } else if (isForeground) {
            startBirdScheduler()
        }
    }

    fun setForeground(foreground: Boolean) {
        isForeground = foreground
        if (!foreground) {
            stopAllImmediate()
        }
    }

    fun switchTo(kind: MusicTrackKind) {
        val prev = activeKind
        activeKind = kind
        if (!isForeground || !musicEnabled || kind == MusicTrackKind.NONE) {
            fadeOutAndStopMusic()
            return
        }
        val usingCustom = existingCustomMusicFile() != null
        // Smooth volume ducking/crossfade if already playing the same underlying loop buffer!
        val sameBuiltInLoop = !usingCustom && (
            (isMenuTrack(prev) && isMenuTrack(kind)) || (prev == kind)
        )
        if (sameBuiltInLoop && activeLoopTrack != null) {
            fadeMusicTo(targetVolumeFor(kind), durationMs = 380L)
            return
        }
        if (usingCustom && activeMediaPlayer != null) {
            fadeMusicTo(targetVolumeFor(kind), durationMs = 380L)
            return
        }

        switchJob?.cancel()
        switchJob = scope.launch {
            musicMutex.withLock {
                if (!isForeground || !musicEnabled || activeKind != kind) return@withLock
                // Smooth fade out of any previous track (prevents overlapping tracks!)
                if (activeLoopTrack != null || activeMediaPlayer != null) {
                    fadeMusicBlocking(0f, durationMs = 260L)
                    releaseMusicPlayers()
                }
                if (!isForeground || !musicEnabled || activeKind != kind) return@withLock

                val custom = existingCustomMusicFile()
                if (custom != null) {
                    val started = startCustomMediaPlayer(custom)
                    if (started) {
                        fadeMusicTo(targetVolumeFor(kind), durationMs = 480L)
                        return@withLock
                    }
                }

                // Built-in rich seamless instrumental loop
                val samples = if (isMenuTrack(kind)) {
                    menuLoopCache ?: FarmMusicSynth.buildMenuLoop(sampleRate).also { menuLoopCache = it }
                } else {
                    gameplayLoopCache ?: FarmMusicSynth.buildGameplayLoop(sampleRate).also { gameplayLoopCache = it }
                }
                if (!isForeground || !musicEnabled || activeKind != kind) return@withLock
                startLoopingAudioTrack(samples)
                fadeMusicTo(targetVolumeFor(kind), durationMs = 520L)
            }
        }
    }

    fun startBirdScheduler() {
        if (!isForeground || (!birdSoundsEnabled && !envSoundEnabled) || birdSchedulerJob?.isActive == true) return
        birdSchedulerJob = scope.launch {
            delay(rng.nextLong(2_500L, 5_500L))
            while (isActive && isForeground && (birdSoundsEnabled || envSoundEnabled)) {
                val playAmbience = envSoundEnabled &&
                    activeEnvSoundKind != EnvSoundKind.FARM_BIRDS &&
                    activeEnvSoundKind != EnvSoundKind.GARDEN_BUZZ &&
                    (rng.nextFloat() < 0.65f || !birdSoundsEnabled)
                if (playAmbience) {
                    playEnvAmbienceOnce(activeEnvSoundKind)
                } else if (birdSoundsEnabled) {
                    playBirdClip(rng.nextInt(3))
                }
                delay(rng.nextLong(6_500L, 14_500L))
            }
        }
    }

    private fun playEnvAmbienceOnce(kind: EnvSoundKind) {
        if (!isForeground || !envSoundEnabled || birdSoundsVolume <= 0.01f) return
        birdPlayJob?.cancel()
        birdPlayJob = scope.launch {
            var track: AudioTrack? = null
            try {
                val clip = FarmMusicSynth.buildEnvAmbienceClip(kind, sampleRate)
                if (!isForeground || !envSoundEnabled) return@launch
                track = buildStaticTrack(clip, loop = false)
                val vol = (birdSoundsVolume * 0.34f).coerceIn(0f, 1f)
                track.setVolume(vol)
                activeBirdTrack = track
                track.play()
                delay(((clip.size * 1000L) / sampleRate) + 40L)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            } finally {
                track?.let { t ->
                    if (activeBirdTrack === t) activeBirdTrack = null
                    runCatching { t.stop() }
                    runCatching { t.release() }
                }
            }
        }
    }

    fun playBirdSample() {
        if (!isForeground) return
        playBirdClip(rng.nextInt(3))
    }

    private fun playBirdClip(variant: Int) {
        if (!isForeground || !birdSoundsEnabled || birdSoundsVolume <= 0.01f) return
        birdPlayJob?.cancel()
        birdPlayJob = scope.launch {
            var track: AudioTrack? = null
            try {
                val clip = birdClipsCache[variant % 3]
                    ?: FarmMusicSynth.buildBirdSongClip(variant, sampleRate).also {
                        birdClipsCache[variant % 3] = it
                    }
                if (!isForeground || !birdSoundsEnabled) return@launch
                track = buildStaticTrack(clip, loop = false)
                val vol = (birdSoundsVolume * 0.42f).coerceIn(0f, 1f)
                track.setVolume(vol)
                activeBirdTrack = track
                track.play()
                delay(((clip.size * 1000L) / sampleRate) + 40L)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            } finally {
                track?.let { t ->
                    if (activeBirdTrack === t) activeBirdTrack = null
                    runCatching { t.stop() }
                    runCatching { t.release() }
                }
            }
        }
    }

    fun getVictoryJingle(): ShortArray =
        victoryJingleCache ?: FarmMusicSynth.buildVictoryJingle(sampleRate).also { victoryJingleCache = it }

    fun getGameOverJingle(): ShortArray =
        gameOverJingleCache ?: FarmMusicSynth.buildGameOverJingle(sampleRate).also { gameOverJingleCache = it }

    fun stopAllImmediate() {
        switchJob?.cancel()
        switchJob = null
        fadeJob?.cancel()
        fadeJob = null
        stopBirds()
        stopMusicImmediate()
    }

    fun release() {
        stopAllImmediate()
        menuLoopCache = null
        gameplayLoopCache = null
        victoryJingleCache = null
        gameOverJingleCache = null
        for (i in birdClipsCache.indices) birdClipsCache[i] = null
    }

    private fun stopBirds() {
        birdSchedulerJob?.cancel()
        birdSchedulerJob = null
        birdPlayJob?.cancel()
        birdPlayJob = null
        activeBirdTrack?.let { t ->
            activeBirdTrack = null
            runCatching { t.pause() }
            runCatching { t.flush() }
            runCatching { t.stop() }
            runCatching { t.release() }
        }
    }

    private fun stopMusicImmediate() {
        fadeJob?.cancel()
        fadeJob = null
        currentMusicGain = 0f
        releaseMusicPlayers()
    }

    private fun fadeOutAndStopMusic() {
        fadeJob?.cancel()
        fadeJob = scope.launch {
            fadeMusicBlocking(0f, durationMs = 240L)
            releaseMusicPlayers()
        }
    }

    private fun fadeMusicTo(target: Float, durationMs: Long) {
        fadeJob?.cancel()
        fadeJob = scope.launch {
            fadeMusicBlocking(target, durationMs)
        }
    }

    private suspend fun fadeMusicBlocking(target: Float, durationMs: Long) {
        val clamped = target.coerceIn(0f, 1f)
        val start = currentMusicGain
        val steps = (durationMs / 25L).toInt().coerceAtLeast(1)
        for (i in 1..steps) {
            if (!isForeground && clamped > 0f) return
            val frac = i.toFloat() / steps
            val v = start + (clamped - start) * frac
            applyMusicVolume(v)
            delay(25L)
        }
        applyMusicVolume(clamped)
    }

    private fun applyMusicVolume(vol: Float) {
        val v = vol.coerceIn(0f, 1f)
        currentMusicGain = v
        activeLoopTrack?.let { runCatching { it.setVolume(v) } }
        activeMediaPlayer?.let { runCatching { it.setVolume(v, v) } }
    }

    private fun targetVolumeFor(kind: MusicTrackKind): Float {
        val scale = when (kind) {
            MusicTrackKind.MENU_SOFT -> 0.56f
            MusicTrackKind.SETTINGS_GENTLE -> 0.36f
            MusicTrackKind.GAMEPLAY_CHEERFUL -> 0.48f
            MusicTrackKind.NONE -> 0f
        }
        return (musicVolume * scale).coerceIn(0f, 1f)
    }

    private fun isMenuTrack(kind: MusicTrackKind): Boolean =
        kind == MusicTrackKind.MENU_SOFT || kind == MusicTrackKind.SETTINGS_GENTLE

    private fun startLoopingAudioTrack(samples: ShortArray) {
        runCatching {
            val track = buildStaticTrack(samples, loop = true)
            track.setVolume(0f)
            currentMusicGain = 0f
            activeLoopTrack = track
            track.play()
        }
    }

    private fun startCustomMediaPlayer(file: File): Boolean {
        return runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(file.absolutePath)
                isLooping = true
                setVolume(0f, 0f)
                prepare()
                start()
            }
            currentMusicGain = 0f
            activeMediaPlayer = mp
            true
        }.getOrElse {
            false
        }
    }

    private fun releaseMusicPlayers() {
        activeLoopTrack?.let { t ->
            activeLoopTrack = null
            runCatching { t.pause() }
            runCatching { t.flush() }
            runCatching { t.stop() }
            runCatching { t.release() }
        }
        activeMediaPlayer?.let { mp ->
            activeMediaPlayer = null
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
    }

    private fun buildStaticTrack(samples: ShortArray, loop: Boolean): AudioTrack {
        val bufferBytes = samples.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(if (loop) AudioAttributes.CONTENT_TYPE_MUSIC else AudioAttributes.CONTENT_TYPE_SONIFICATION)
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
        track.write(samples, 0, samples.size)
        if (loop) {
            track.setLoopPoints(0, samples.size, -1)
        }
        return track
    }
}
