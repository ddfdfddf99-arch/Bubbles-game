package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin procedural farm music & ambience composer.
 *
 * Renders lush, continuous, click-free, seamlessly looping 16-bit mono PCM tracks
 * featuring:
 *  - Sweet soft flute (legato vibrato + airy breath)
 *  - Gentle acoustic guitar (plucked string harmonic body with warm woody decay)
 *  - Cute xylophone (sparse bright wooden accents)
 *  - Soft twinkling bells
 *  - Light playful piano (warm soft chords)
 *  - Gentle countryside breeze ambience
 *  - Natural multi-syllable farm songbird chirps & trills
 *
 * Every loop uses an equal-power wrap-around tail so frame N melts directly into
 * frame 0 with zero clicks, zero pops, and zero silence between loops.
 */
object FarmMusicSynth {

    private const val LOOP_WRAP_SEC = 0.45

    private enum class Mood { MENU, GAMEPLAY }

    // Musical pitch helpers (Hz)
    private fun hz(midi: Int): Double = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)

    private data class Note(
        val midi: Int,
        val startBeat: Double,
        val durBeats: Double,
        val vel: Double = 1.0
    )

    /**
     * Soft welcoming pastoral farm melody for the Main Menu & Settings (16 beats @ 92 BPM ≈ 10.4s loop,
     * doubled to 32 beats ≈ 20.9s with gentle melodic variation in the second half).
     */
    fun buildMenuLoop(sampleRate: Int): ShortArray {
        val bpm = 92.0
        val totalBeats = 32.0
        val secPerBeat = 60.0 / bpm
        val loopSec = totalBeats * secPerBeat
        val mainFrames = (loopSec * sampleRate).toInt()
        val wrapFrames = (LOOP_WRAP_SEC * sampleRate).toInt()
        val mix = DoubleArray(mainFrames + wrapFrames)

        // Warm pastoral C-major / F-major / Am / G chord progression (8 bars of 4 beats)
        val chords = listOf(
            intArrayOf(48, 55, 60, 64), // C
            intArrayOf(53, 57, 60, 65), // F
            intArrayOf(45, 52, 57, 60), // Am
            intArrayOf(43, 50, 55, 59), // G
            intArrayOf(48, 55, 60, 64), // C
            intArrayOf(50, 57, 62, 65), // Dm7
            intArrayOf(53, 57, 60, 65), // F
            intArrayOf(43, 50, 55, 59)  // G
        )

        // Gentle acoustic guitar fingerpicking + soft piano pads
        chords.forEachIndexed { bar, chord ->
            val barStart = bar * 4.0
            addPianoChord(mix, chord, barStart * secPerBeat, 3.8 * secPerBeat, 0.085, sampleRate)
            // Rolling fingerpicked acoustic guitar arpeggio
            val pattern = intArrayOf(0, 1, 2, 3, 2, 1, 3, 2)
            pattern.forEachIndexed { step, idx ->
                val note = chord[idx] + if (step == 3 || step == 6) 12 else 0
                addAcousticGuitar(
                    mix,
                    hz(note),
                    (barStart + step * 0.5) * secPerBeat,
                    1.25 * secPerBeat,
                    0.11 * (if (step % 4 == 0) 1.0 else 0.78),
                    sampleRate
                )
            }
            // Soft twinkling bell on bar starts 0, 2, 4, 6
            if (bar % 2 == 0) {
                addSoftBell(mix, hz(chord[2] + 24), barStart * secPerBeat, 2.2, 0.055, sampleRate)
            }
        }

        // Sweet flowing soft flute melody
        val fluteMelody = listOf(
            // Bar 1 (C)
            Note(72, 0.0, 1.5, 0.9), Note(76, 1.5, 0.5, 0.85), Note(79, 2.0, 1.75, 1.0),
            // Bar 2 (F)
            Note(77, 4.0, 1.0, 0.92), Note(76, 5.0, 1.0, 0.85), Note(72, 6.0, 1.75, 0.88),
            // Bar 3 (Am)
            Note(76, 8.0, 1.5, 0.92), Note(74, 9.5, 0.5, 0.8), Note(72, 10.0, 1.5, 0.9), Note(69, 11.5, 0.5, 0.75),
            // Bar 4 (G)
            Note(74, 12.0, 2.5, 0.95), Note(71, 14.5, 1.25, 0.8),
            // Bar 5 (C) - slightly higher joyful variation
            Note(76, 16.0, 1.0, 0.95), Note(79, 17.0, 1.0, 1.0), Note(84, 18.0, 1.75, 0.95),
            // Bar 6 (Dm7)
            Note(81, 20.0, 1.5, 0.95), Note(79, 21.5, 0.5, 0.82), Note(77, 22.0, 1.75, 0.9),
            // Bar 7 (F)
            Note(76, 24.0, 1.0, 0.88), Note(77, 25.0, 1.0, 0.92), Note(79, 26.0, 1.5, 0.96), Note(76, 27.5, 0.5, 0.82),
            // Bar 8 (G -> gentle resolve back to bar 1 C)
            Note(74, 28.0, 2.0, 0.92), Note(71, 30.0, 1.0, 0.82), Note(72, 31.0, 0.9, 0.78)
        )
        fluteMelody.forEach { n ->
            addSoftFlute(mix, hz(n.midi), n.startBeat * secPerBeat, n.durBeats * secPerBeat, 0.14 * n.vel, sampleRate)
        }

        // Delicate occasional xylophone sparkles (never repetitive!)
        val xyloAccents = listOf(
            Note(84, 3.0, 0.5, 0.8), Note(81, 7.0, 0.5, 0.7), Note(79, 15.0, 0.5, 0.75),
            Note(88, 19.0, 0.5, 0.85), Note(84, 27.0, 0.5, 0.78), Note(79, 31.5, 0.45, 0.7)
        )
        xyloAccents.forEach { n ->
            addXylophone(mix, hz(n.midi), n.startBeat * secPerBeat, 0.42, 0.055 * n.vel, sampleRate)
        }

        // Gentle countryside breeze bed
        addMeadowBreeze(mix, 0.022, sampleRate, seed = 101)

        return finalizeSeamlessLoop(mix, mainFrames, wrapFrames, targetPeak = 0.78)
    }

    /**
     * Cheerful, playful cartoon farm melody for active gameplay (32 beats @ 118 BPM ≈ 16.3s loop).
     * Bouncy acoustic guitar, warm light piano, soaring sweet flute, and cheerful xylophone harmony.
     */
    fun buildGameplayLoop(sampleRate: Int): ShortArray {
        val bpm = 118.0
        val totalBeats = 32.0
        val secPerBeat = 60.0 / bpm
        val loopSec = totalBeats * secPerBeat
        val mainFrames = (loopSec * sampleRate).toInt()
        val wrapFrames = (LOOP_WRAP_SEC * sampleRate).toInt()
        val mix = DoubleArray(mainFrames + wrapFrames)

        // Bright bouncy F-major / C-major sunny progression
        val chords = listOf(
            intArrayOf(53, 57, 60, 65), // F
            intArrayOf(48, 55, 60, 64), // C
            intArrayOf(50, 57, 62, 65), // Dm
            intArrayOf(46, 53, 58, 62), // Bb
            intArrayOf(53, 57, 60, 65), // F
            intArrayOf(48, 55, 60, 64), // C
            intArrayOf(46, 53, 58, 62), // Bb
            intArrayOf(48, 55, 60, 64)  // C (smooth turnaround back to F)
        )

        chords.forEachIndexed { bar, chord ->
            val barStart = bar * 4.0
            // Playful piano light bounce on beats 1 and 3
            addPianoChord(mix, chord, barStart * secPerBeat, 1.8 * secPerBeat, 0.075, sampleRate)
            addPianoChord(mix, chord, (barStart + 2.0) * secPerBeat, 1.8 * secPerBeat, 0.068, sampleRate)

            // Upbeat acoustic guitar bass + cheerful strum/arpeggio
            addAcousticGuitar(mix, hz(chord[0] - 12), barStart * secPerBeat, 0.9 * secPerBeat, 0.10, sampleRate)
            addAcousticGuitar(mix, hz(chord[2]), (barStart + 0.5) * secPerBeat, 0.7 * secPerBeat, 0.085, sampleRate)
            addAcousticGuitar(mix, hz(chord[1]), (barStart + 1.0) * secPerBeat, 0.7 * secPerBeat, 0.078, sampleRate)
            addAcousticGuitar(mix, hz(chord[3]), (barStart + 1.5) * secPerBeat, 0.85 * secPerBeat, 0.09, sampleRate)
            addAcousticGuitar(mix, hz(chord[0] - 12), (barStart + 2.0) * secPerBeat, 0.9 * secPerBeat, 0.095, sampleRate)
            addAcousticGuitar(mix, hz(chord[2]), (barStart + 2.5) * secPerBeat, 0.7 * secPerBeat, 0.082, sampleRate)
            addAcousticGuitar(mix, hz(chord[3]), (barStart + 3.0) * secPerBeat, 0.7 * secPerBeat, 0.088, sampleRate)
            addAcousticGuitar(mix, hz(chord[1] + 12), (barStart + 3.5) * secPerBeat, 0.65 * secPerBeat, 0.072, sampleRate)

            // Sparkling bell accents on phrase opens
            if (bar == 0 || bar == 4) {
                addSoftBell(mix, hz(chord[3] + 12), barStart * secPerBeat, 1.9, 0.055, sampleRate)
            }
        }

        // Cheerful sweet flute theme (catchy, varied, lyrical cartoon farm tune)
        val flute = listOf(
            // Bar 1 (F)
            Note(77, 0.0, 0.9, 0.95), Note(81, 1.0, 0.9, 1.0), Note(84, 2.0, 1.35, 1.0), Note(81, 3.5, 0.48, 0.85),
            // Bar 2 (C)
            Note(79, 4.0, 1.4, 0.94), Note(76, 5.5, 0.48, 0.84), Note(79, 6.0, 1.5, 0.92),
            // Bar 3 (Dm)
            Note(81, 8.0, 0.95, 0.94), Note(79, 9.0, 0.48, 0.84), Note(77, 9.5, 0.48, 0.84),
            Note(74, 10.0, 1.4, 0.9), Note(77, 11.5, 0.48, 0.82),
            // Bar 4 (Bb)
            Note(79, 12.0, 1.0, 0.9), Note(77, 13.0, 1.0, 0.88), Note(74, 14.0, 1.6, 0.86),
            // Bar 5 (F) - uplifting repeat
            Note(77, 16.0, 0.9, 0.96), Note(81, 17.0, 0.9, 1.0), Note(84, 18.0, 0.95, 1.0), Note(86, 19.0, 0.95, 1.02),
            // Bar 6 (C)
            Note(84, 20.0, 1.4, 0.96), Note(79, 21.5, 0.48, 0.85), Note(84, 22.0, 1.6, 0.94),
            // Bar 7 (Bb)
            Note(82, 24.0, 0.95, 0.94), Note(81, 25.0, 0.95, 0.9), Note(79, 26.0, 0.95, 0.9), Note(77, 27.0, 0.95, 0.86),
            // Bar 8 (C turnaround -> F)
            Note(76, 28.0, 1.4, 0.88), Note(79, 29.5, 0.48, 0.88), Note(82, 30.0, 0.9, 0.84), Note(81, 31.0, 0.9, 0.82)
        )
        flute.forEach { n ->
            addSoftFlute(mix, hz(n.midi), n.startBeat * secPerBeat, n.durBeats * secPerBeat, 0.145 * n.vel, sampleRate)
        }

        // Playful xylophone harmony answers in the gaps
        val xylo = listOf(
            Note(89, 3.0, 0.4, 0.8), Note(84, 7.0, 0.35, 0.78), Note(86, 7.5, 0.35, 0.74),
            Note(89, 15.0, 0.35, 0.8), Note(86, 15.5, 0.35, 0.75),
            Note(93, 23.0, 0.4, 0.85), Note(89, 27.5, 0.35, 0.78),
            Note(84, 30.5, 0.32, 0.72), Note(88, 31.5, 0.32, 0.76)
        )
        xylo.forEach { n ->
            addXylophone(mix, hz(n.midi), n.startBeat * secPerBeat, 0.38, 0.062 * n.vel, sampleRate)
        }

        addMeadowBreeze(mix, 0.018, sampleRate, seed = 202)
        return finalizeSeamlessLoop(mix, mainFrames, wrapFrames, targetPeak = 0.80)
    }

    /**
     * Joyful celebration farm fanfare for Level Complete (≈ 2.6 seconds).
     */
    fun buildVictoryJingle(sampleRate: Int): ShortArray {
        val durSec = 2.7
        val mix = DoubleArray((durSec * sampleRate).toInt())
        val notes = listOf(
            Note(60, 0.00, 0.14), Note(64, 0.14, 0.14), Note(67, 0.28, 0.14), Note(72, 0.42, 0.38),
            Note(67, 0.78, 0.14), Note(72, 0.94, 0.18), Note(76, 1.12, 0.55), Note(79, 1.38, 0.95)
        )
        notes.forEach { n ->
            addSoftFlute(mix, hz(n.midi), n.startBeat, n.durBeats, 0.18, sampleRate)
            addXylophone(mix, hz(n.midi + 12), n.startBeat, 0.45, 0.09, sampleRate)
        }
        addPianoChord(mix, intArrayOf(48, 55, 60, 64, 67), 0.42, 1.1, 0.14, sampleRate)
        addPianoChord(mix, intArrayOf(48, 55, 60, 64, 72), 1.32, 1.25, 0.16, sampleRate)
        addSoftBell(mix, hz(84), 0.42, 1.4, 0.09, sampleRate)
        addSoftBell(mix, hz(88), 1.32, 1.35, 0.10, sampleRate)
        addAcousticGuitar(mix, hz(60), 0.00, 0.8, 0.12, sampleRate)
        addAcousticGuitar(mix, hz(64), 0.42, 1.1, 0.13, sampleRate)
        addAcousticGuitar(mix, hz(67), 1.32, 1.2, 0.14, sampleRate)
        return toPcm16(mix, 0.85)
    }

    /**
     * Gentle funny cartoon ending for Game Over (≈ 2.1 seconds).
     */
    fun buildGameOverJingle(sampleRate: Int): ShortArray {
        val durSec = 2.2
        val mix = DoubleArray((durSec * sampleRate).toInt())
        val descending = listOf(
            Note(72, 0.00, 0.34, 0.95),
            Note(71, 0.36, 0.34, 0.90),
            Note(70, 0.72, 0.34, 0.88),
            Note(69, 1.08, 0.85, 0.84)
        )
        descending.forEach { n ->
            addSoftFlute(mix, hz(n.midi), n.startBeat, n.durBeats, 0.15, sampleRate, bendDown = (n.midi == 69))
            addAcousticGuitar(mix, hz(n.midi - 12), n.startBeat, n.durBeats + 0.18, 0.10, sampleRate)
        }
        addPianoChord(mix, intArrayOf(45, 52, 57, 60), 1.08, 1.0, 0.09, sampleRate)
        return toPcm16(mix, 0.72)
    }

    /**
     * Natural farm songbird chirps, morning warbles, and soft meadow tweets.
     */
    fun buildBirdSongClip(variant: Int, sampleRate: Int): ShortArray {
        return when (variant % 3) {
            0 -> { // Double morning chirp: "tweet-tweet!"
                val mix = DoubleArray((0.95 * sampleRate).toInt())
                addBirdSyllable(mix, 2650.0, 3950.0, 0.04, 0.11, 0.22, sampleRate)
                addBirdSyllable(mix, 2900.0, 4450.0, 0.21, 0.13, 0.24, sampleRate)
                addBirdSyllable(mix, 3300.0, 4900.0, 0.44, 0.18, 0.19, sampleRate)
                toPcm16(mix, 0.65)
            }
            1 -> { // Cheerful rolling trill
                val mix = DoubleArray((1.15 * sampleRate).toInt())
                for (i in 0 until 5) {
                    val start = 0.05 + i * 0.11
                    val f0 = 3000.0 + i * 160.0
                    addBirdSyllable(mix, f0, f0 + 950.0, start, 0.075, 0.19, sampleRate)
                }
                addBirdSyllable(mix, 4200.0, 3200.0, 0.66, 0.22, 0.18, sampleRate)
                toPcm16(mix, 0.62)
            }
            else -> { // Sweet distant sparrow call
                val mix = DoubleArray((0.80 * sampleRate).toInt())
                addBirdSyllable(mix, 3600.0, 2950.0, 0.05, 0.14, 0.18, sampleRate)
                addBirdSyllable(mix, 3100.0, 4300.0, 0.28, 0.16, 0.21, sampleRate)
                toPcm16(mix, 0.58)
            }
        }
    }

    // --- Instrument Synthesizers ---

    private fun addSoftFlute(
        mix: DoubleArray,
        freq: Double,
        startSec: Double,
        durSec: Double,
        gain: Double,
        sampleRate: Int,
        bendDown: Boolean = false
    ) {
        val start = (startSec * sampleRate).toInt()
        val count = (durSec * sampleRate).toInt().coerceAtLeast(1)
        val rng = Random((freq * 100).toInt())
        var phase = 0.0
        var smoothNoise = 0.0
        for (i in 0 until count) {
            val idx = start + i
            if (idx >= mix.size) break
            val t = i.toDouble() / sampleRate
            val u = i.toDouble() / count
            val attack = (1.0 - exp(-t * 28.0))
            val release = (1.0 - ((u - 0.78) / 0.22).coerceIn(0.0, 1.0))
            val env = attack * release
            val vib = 1.0 + 0.006 * sin(2.0 * PI * 5.2 * t) * (u.coerceAtMost(0.6) / 0.6)
            val bend = if (bendDown) (1.0 - u * 0.07) else 1.0
            phase += 2.0 * PI * freq * vib * bend / sampleRate
            val tone = 0.74 * sin(phase) + 0.18 * sin(phase * 2.0) + 0.05 * sin(phase * 3.0)
            // Soft airy flute breath noise
            smoothNoise = smoothNoise * 0.85 + rng.nextDouble(-1.0, 1.0) * 0.15
            val breath = smoothNoise * 0.09 * exp(-t * 5.0)
            mix[idx] += (tone + breath) * env * gain
        }
    }

    private fun addAcousticGuitar(
        mix: DoubleArray,
        freq: Double,
        startSec: Double,
        durSec: Double,
        gain: Double,
        sampleRate: Int
    ) {
        val start = (startSec * sampleRate).toInt()
        val count = (durSec * sampleRate).toInt().coerceAtLeast(1)
        for (i in 0 until count) {
            val idx = start + i
            if (idx >= mix.size) break
            val t = i.toDouble() / sampleRate
            val attack = 1.0 - exp(-t * 260.0)
            // Higher harmonics decay faster like a real wooden guitar string!
            val h1 = sin(2.0 * PI * freq * t) * exp(-t * 2.4)
            val h2 = 0.42 * sin(2.0 * PI * freq * 2.0 * t) * exp(-t * 4.5)
            val h3 = 0.20 * sin(2.0 * PI * freq * 3.0 * t) * exp(-t * 7.2)
            val h4 = 0.08 * sin(2.0 * PI * freq * 4.0 * t) * exp(-t * 11.0)
            mix[idx] += (h1 + h2 + h3 + h4) * attack * gain
        }
    }

    private fun addPianoChord(
        mix: DoubleArray,
        midiNotes: IntArray,
        startSec: Double,
        durSec: Double,
        gain: Double,
        sampleRate: Int
    ) {
        val perNoteGain = gain / midiNotes.size.coerceAtLeast(1) * 1.65
        midiNotes.forEachIndexed { ni, m ->
            val f = hz(m)
            // Gentle human roll across chord keys
            val start = ((startSec + ni * 0.018) * sampleRate).toInt()
            val count = (durSec * sampleRate).toInt().coerceAtLeast(1)
            for (i in 0 until count) {
                val idx = start + i
                if (idx >= mix.size) break
                val t = i.toDouble() / sampleRate
                val attack = 1.0 - exp(-t * 140.0)
                val body = sin(2.0 * PI * f * t) * exp(-t * 1.65)
                val warmth = 0.22 * sin(2.0 * PI * f * 2.0 * t) * exp(-t * 3.4)
                val hammer = 0.06 * sin(2.0 * PI * f * 3.0 * t) * exp(-t * 9.0)
                mix[idx] += (body + warmth + hammer) * attack * perNoteGain
            }
        }
    }

    private fun addXylophone(
        mix: DoubleArray,
        freq: Double,
        startSec: Double,
        durSec: Double,
        gain: Double,
        sampleRate: Int
    ) {
        val start = (startSec * sampleRate).toInt()
        val count = (durSec * sampleRate).toInt().coerceAtLeast(1)
        for (i in 0 until count) {
            val idx = start + i
            if (idx >= mix.size) break
            val t = i.toDouble() / sampleRate
            val env = (1.0 - exp(-t * 340.0)) * exp(-t * 9.5)
            val tone = sin(2.0 * PI * freq * t) + 0.22 * sin(2.0 * PI * freq * 3.0 * t) * exp(-t * 14.0)
            mix[idx] += tone * env * gain
        }
    }

    private fun addSoftBell(
        mix: DoubleArray,
        freq: Double,
        startSec: Double,
        durSec: Double,
        gain: Double,
        sampleRate: Int
    ) {
        val start = (startSec * sampleRate).toInt()
        val count = (durSec * sampleRate).toInt().coerceAtLeast(1)
        for (i in 0 until count) {
            val idx = start + i
            if (idx >= mix.size) break
            val t = i.toDouble() / sampleRate
            val attack = 1.0 - exp(-t * 220.0)
            val fundamental = sin(2.0 * PI * freq * t) * exp(-t * 2.2)
            val chime = 0.32 * sin(2.0 * PI * freq * 2.0 * t) * exp(-t * 4.0)
            val shimmer = 0.14 * sin(2.0 * PI * freq * 2.756 * t) * exp(-t * 6.0)
            mix[idx] += (fundamental + chime + shimmer) * attack * gain
        }
    }

    private fun addMeadowBreeze(mix: DoubleArray, gain: Double, sampleRate: Int, seed: Int) {
        val rng = Random(seed)
        var lp = 0.0
        for (i in mix.indices) {
            val u = i.toDouble() / mix.size
            val swell = 0.55 + 0.45 * sin(2.0 * PI * u * 2.0)
            lp = lp * 0.992 + rng.nextDouble(-1.0, 1.0) * 0.008
            mix[i] += lp * swell * gain
        }
    }

    private fun addBirdSyllable(
        mix: DoubleArray,
        startHz: Double,
        endHz: Double,
        startSec: Double,
        durSec: Double,
        gain: Double,
        sampleRate: Int
    ) {
        val start = (startSec * sampleRate).toInt()
        val count = (durSec * sampleRate).toInt().coerceAtLeast(1)
        var phase = 0.0
        for (i in 0 until count) {
            val idx = start + i
            if (idx >= mix.size) break
            val u = i.toDouble() / count
            val env = sin(u * PI).coerceAtLeast(0.0) * exp(-u * 0.65)
            val curve = startHz + (endHz - startHz) * sin(u * PI * 0.85)
            phase += 2.0 * PI * curve / sampleRate
            mix[idx] += (0.85 * sin(phase) + 0.15 * sin(phase * 2.0)) * env * gain
        }
    }

    private fun finalizeSeamlessLoop(
        mix: DoubleArray,
        mainFrames: Int,
        wrapFrames: Int,
        targetPeak: Double
    ): ShortArray {
        val loop = DoubleArray(mainFrames)
        for (i in 0 until mainFrames) {
            loop[i] = mix[i]
        }
        // Fold reverb/decay tail smoothly into the start of the loop for zero clicks or silence!
        for (i in 0 until wrapFrames.coerceAtMost(mainFrames)) {
            val fade = 1.0 - (i.toDouble() / wrapFrames)
            loop[i] += mix[mainFrames + i] * fade
        }
        return toPcm16(loop, targetPeak)
    }

    private fun toPcm16(buffer: DoubleArray, targetPeak: Double): ShortArray {
        var peak = 0.0001
        for (v in buffer) {
            val a = abs(v)
            if (a > peak) peak = a
        }
        val scale = (targetPeak / peak).coerceAtMost(1.8)
        val out = ShortArray(buffer.size)
        for (i in buffer.indices) {
            val s = buffer[i] * scale
            // Gentle soft saturation keeps chords warm and never harshly clipped
            val soft = s / (1.0 + 0.15 * abs(s))
            out[i] = (soft * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /**
     * Gentle environment-specific ambience bursts (wind, flowing river, fountain splash,
     * mystic forest chime, desert/snow breeze) matched to the active BackgroundTheme.
     */
    fun buildEnvAmbienceClip(kind: EnvSoundKind, sampleRate: Int): ShortArray {
        val durSec = 2.4
        val mix = DoubleArray((durSec * sampleRate).toInt())
        val rng = Random(kind.ordinal * 313 + 17)
        when (kind) {
            EnvSoundKind.RIVER_FLOW, EnvSoundKind.FOUNTAIN_SPLASH -> {
                var lp = 0.0
                for (i in mix.indices) {
                    val u = i.toDouble() / mix.size
                    val env = sin(u * PI).coerceAtLeast(0.0)
                    lp = lp * 0.86 + rng.nextDouble(-1.0, 1.0) * 0.14
                    val ripple = 0.65 + 0.35 * sin(2.0 * PI * (if (kind == EnvSoundKind.FOUNTAIN_SPLASH) 5.5 else 2.8) * u)
                    mix[i] = lp * env * ripple * 0.42
                }
            }
            EnvSoundKind.MOUNTAIN_WIND, EnvSoundKind.DESERT_WIND, EnvSoundKind.SNOW_BREEZE -> {
                var lp = 0.0
                val coeff = if (kind == EnvSoundKind.DESERT_WIND) 0.94 else 0.97
                for (i in mix.indices) {
                    val u = i.toDouble() / mix.size
                    val env = sin(u * PI).coerceAtLeast(0.0)
                    lp = lp * coeff + rng.nextDouble(-1.0, 1.0) * (1.0 - coeff)
                    val gust = 0.55 + 0.45 * sin(2.0 * PI * 1.3 * u)
                    mix[i] = lp * env * gust * 0.72
                }
            }
            EnvSoundKind.FOREST_MYSTIC -> {
                addSoftBell(mix, hz(76), 0.15, 1.6, 0.12, sampleRate)
                addSoftBell(mix, hz(83), 0.55, 1.5, 0.09, sampleRate)
                addMeadowBreeze(mix, 0.06, sampleRate, seed = 404)
            }
            EnvSoundKind.FARM_BIRDS, EnvSoundKind.GARDEN_BUZZ -> {
                return buildBirdSongClip(rng.nextInt(3), sampleRate)
            }
        }
        return toPcm16(mix, 0.48)
    }
}
