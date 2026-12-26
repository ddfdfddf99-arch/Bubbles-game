package com.example.game

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GameStorage(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadProgress(): GameProgress {
        val raw = prefs.getString(KEY_STATE, null) ?: return GameProgress()
        return runCatching {
            val json = JSONObject(raw)
            val starsJson = json.optJSONObject("levelStars") ?: JSONObject()
            val starsMap = mutableMapOf<Int, Int>()
            starsJson.keys().forEach { k ->
                k.toIntOrNull()?.let { lvl -> starsMap[lvl] = starsJson.optInt(k, 0) }
            }

            val scoresJson = json.optJSONObject("levelBestScores") ?: JSONObject()
            val scoresMap = mutableMapOf<Int, Int>()
            scoresJson.keys().forEach { k ->
                k.toIntOrNull()?.let { lvl -> scoresMap[lvl] = scoresJson.optInt(k, 0) }
            }

            val pJson = json.optJSONObject("powerUps") ?: JSONObject()
            val powerUps = PowerUpCounts(
                rainbow = pJson.optInt("rainbow", 3),
                bomb = pJson.optInt("bomb", 3),
                rocket = pJson.optInt("rocket", 2),
                colorChanger = pJson.optInt("colorChanger", 4),
                undo = pJson.optInt("undo", 4),
            )

            val sJson = json.optJSONObject("settings") ?: JSONObject()
            val migratedFarmMusicV3 = prefs.getBoolean(KEY_MIGRATED_FARM_MUSIC_V3, false)
            val savedMusicEnabled = sJson.optBoolean("musicEnabled", true)
            val effectiveMusicEnabled = if (!migratedFarmMusicV3) {
                prefs.edit().putBoolean(KEY_MIGRATED_FARM_MUSIC_V3, true).apply()
                true
            } else {
                savedMusicEnabled
            }
            val rawCustomName = sJson.optString("customMusicFileName", "")
            val eJson = sJson.optJSONObject("envAnimation") ?: JSONObject()
            val envAnimation = EnvironmentAnimationSettings(
                enabled3d = eJson.optBoolean("enabled3d", true),
                effectsEnabled = eJson.optBoolean("effectsEnabled", true),
                windEnabled = eJson.optBoolean("windEnabled", true),
                waterEnabled = eJson.optBoolean("waterEnabled", true),
                wildlifeEnabled = eJson.optBoolean("wildlifeEnabled", true),
                particlesEnabled = eJson.optBoolean("particlesEnabled", true),
                shadowsEnabled = eJson.optBoolean("shadowsEnabled", true),
                quality = AnimationQuality.fromId(eJson.optString("quality", "high")),
                envSoundEnabled = eJson.optBoolean("envSoundEnabled", true),
                speedMultiplier = eJson.optDouble("speedMultiplier", 1.0).toFloat().coerceIn(0.4f, 1.8f),
                windIntensity = eJson.optDouble("windIntensity", 1.0).toFloat().coerceIn(0.2f, 1.8f)
            )
            val settings = GameSettings(
                henVoiceEnabled = sJson.optBoolean("henVoiceEnabled", true),
                chickVoiceEnabled = sJson.optBoolean("chickVoiceEnabled", true),
                birdSoundsEnabled = sJson.optBoolean("birdSoundsEnabled", true),
                musicEnabled = effectiveMusicEnabled,
                sfxEnabled = sJson.optBoolean("sfxEnabled", true),
                henVoiceVolume = sJson.optDouble("henVoiceVolume", 0.85).toFloat().coerceIn(0f, 1f),
                chickVoiceVolume = sJson.optDouble("chickVoiceVolume", 0.80).toFloat().coerceIn(0f, 1f),
                birdSoundsVolume = sJson.optDouble("birdSoundsVolume", 0.65).toFloat().coerceIn(0f, 1f),
                musicVolume = sJson.optDouble("musicVolume", 0.55).toFloat().coerceIn(0f, 1f),
                sfxVolume = sJson.optDouble("sfxVolume", 0.80).toFloat().coerceIn(0f, 1f),
                customMusicFileName = rawCustomName.ifBlank { null },
                vibrationEnabled = sJson.optBoolean("vibrationEnabled", true),
                backgroundTheme = BackgroundTheme.fromId(sJson.optString("backgroundTheme", "toy_farm")),
                autoRotateTheme = sJson.optBoolean("autoRotateTheme", true),
                autoNextLevel = sJson.optBoolean("autoNextLevel", true),
                graphicsQuality = GraphicsQuality.fromId(sJson.optString("graphicsQuality", "high")),
                language = AppLanguage.fromCode(sJson.optString("language", "en")),
                tutorialEnabled = sJson.optBoolean("tutorialEnabled", true),
                envAnimation = envAnimation
            )

            val prJson = json.optJSONObject("profile") ?: JSONObject()
            val profile = PlayerProfile(
                name = prJson.optString("name", "Farmer").ifBlank { "Farmer" },
                avatarIndex = prJson.optInt("avatarIndex", 0)
            )

            val loaded = GameProgress(
                currentLevel = json.optInt("currentLevel", 1).coerceIn(1, LevelGenerator.MAX_LEVEL),
                unlockedLevel = json.optInt("unlockedLevel", 1).coerceIn(1, LevelGenerator.MAX_LEVEL),
                bestScore = json.optInt("bestScore", 0),
                currentScore = json.optInt("currentScore", 0),
                coins = json.optInt("coins", 350).coerceAtLeast(0),
                lives = json.optInt("lives", 5).coerceIn(0, 5),
                maxLives = 5,
                lastLifeLossEpochMs = json.optLong("lastLifeLossEpochMs", 0L),
                levelStars = starsMap,
                levelBestScores = scoresMap,
                powerUps = powerUps,
                dailyStreak = json.optInt("dailyStreak", 0),
                lastDailyClaimDay = json.optString("lastDailyClaimDay", ""),
                profile = profile,
                settings = settings
            )
            applyLifeRegeneration(loaded)
        }.getOrElse {
            GameProgress()
        }
    }

    fun saveProgress(progress: GameProgress) {
        val json = JSONObject().apply {
            put("currentLevel", progress.currentLevel)
            put("unlockedLevel", progress.unlockedLevel)
            put("bestScore", progress.bestScore)
            put("currentScore", progress.currentScore)
            put("coins", progress.coins)
            put("lives", progress.lives)
            put("lastLifeLossEpochMs", progress.lastLifeLossEpochMs)
            put("dailyStreak", progress.dailyStreak)
            put("lastDailyClaimDay", progress.lastDailyClaimDay)

            val starsObj = JSONObject()
            progress.levelStars.forEach { (k, v) -> starsObj.put(k.toString(), v) }
            put("levelStars", starsObj)

            val scoresObj = JSONObject()
            progress.levelBestScores.forEach { (k, v) -> scoresObj.put(k.toString(), v) }
            put("levelBestScores", scoresObj)

            put("powerUps", JSONObject().apply {
                put("rainbow", progress.powerUps.rainbow)
                put("bomb", progress.powerUps.bomb)
                put("rocket", progress.powerUps.rocket)
                put("colorChanger", progress.powerUps.colorChanger)
                put("undo", progress.powerUps.undo)
            })

            put("settings", JSONObject().apply {
                put("henVoiceEnabled", progress.settings.henVoiceEnabled)
                put("chickVoiceEnabled", progress.settings.chickVoiceEnabled)
                put("birdSoundsEnabled", progress.settings.birdSoundsEnabled)
                put("musicEnabled", progress.settings.musicEnabled)
                put("sfxEnabled", progress.settings.sfxEnabled)
                put("henVoiceVolume", progress.settings.henVoiceVolume.toDouble())
                put("chickVoiceVolume", progress.settings.chickVoiceVolume.toDouble())
                put("birdSoundsVolume", progress.settings.birdSoundsVolume.toDouble())
                put("musicVolume", progress.settings.musicVolume.toDouble())
                put("sfxVolume", progress.settings.sfxVolume.toDouble())
                put("customMusicFileName", progress.settings.customMusicFileName ?: "")
                put("vibrationEnabled", progress.settings.vibrationEnabled)
                put("backgroundTheme", progress.settings.backgroundTheme.id)
                put("autoRotateTheme", progress.settings.autoRotateTheme)
                put("autoNextLevel", progress.settings.autoNextLevel)
                put("graphicsQuality", progress.settings.graphicsQuality.id)
                put("language", progress.settings.language.code)
                put("tutorialEnabled", progress.settings.tutorialEnabled)
                put("envAnimation", JSONObject().apply {
                    val e = progress.settings.envAnimation
                    put("enabled3d", e.enabled3d)
                    put("effectsEnabled", e.effectsEnabled)
                    put("windEnabled", e.windEnabled)
                    put("waterEnabled", e.waterEnabled)
                    put("wildlifeEnabled", e.wildlifeEnabled)
                    put("particlesEnabled", e.particlesEnabled)
                    put("shadowsEnabled", e.shadowsEnabled)
                    put("quality", e.quality.id)
                    put("envSoundEnabled", e.envSoundEnabled)
                    put("speedMultiplier", e.speedMultiplier.toDouble())
                    put("windIntensity", e.windIntensity.toDouble())
                })
            })

            put("profile", JSONObject().apply {
                put("name", progress.profile.name)
                put("avatarIndex", progress.profile.avatarIndex)
            })
        }
        prefs.edit()
            .putString(KEY_STATE, json.toString())
            .putBoolean(KEY_MIGRATED_FARM_MUSIC_V3, true)
            .apply()
    }

    fun resetProgress(keepSettings: GameSettings): GameProgress {
        val fresh = GameProgress(settings = keepSettings)
        saveProgress(fresh)
        return fresh
    }

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun applyLifeRegeneration(progress: GameProgress): GameProgress {
        if (progress.lives >= progress.maxLives || progress.lastLifeLossEpochMs <= 0L) return progress
        val elapsed = System.currentTimeMillis() - progress.lastLifeLossEpochMs
        if (elapsed <= 0L) return progress
        val gained = (elapsed / LIFE_REGEN_MS).toInt()
        if (gained <= 0) return progress
        val newLives = (progress.lives + gained).coerceAtMost(progress.maxLives)
        val newTimestamp = if (newLives >= progress.maxLives) {
            0L
        } else {
            progress.lastLifeLossEpochMs + gained * LIFE_REGEN_MS
        }
        return progress.copy(lives = newLives, lastLifeLossEpochMs = newTimestamp)
    }

    companion object {
        private const val PREFS_NAME = "sunny_pop_save_v1"
        private const val KEY_STATE = "game_progress_json"
        private const val KEY_MIGRATED_FARM_MUSIC_V3 = "migrated_farm_music_v3"
        const val LIFE_REGEN_MS = 10 * 60 * 1000L // 1 life every 10 minutes
    }
}
