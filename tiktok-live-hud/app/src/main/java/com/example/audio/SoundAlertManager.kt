package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class SoundType(val id: String, val title: String, val description: String) {
    ROSE_MAGIC("rose_magic", "Магічний дзвін (Роза)", "Ніжний та святковий передзвін чарівних дзвіночків"),
    ROSE_FANFARE("rose_fanfare", "Тріумфальна фанфара", "Яскравий енергійний сигнал для особливих подарунків"),
    ROSE_HARP("rose_harp", "Арфа троянди", "Швидке висхідне ніжне арпеджіо"),
    LIKE_POP("like_pop", "Бульбашка-лайк", "М'який приємний звук лопання бульбашки"),
    LIKE_COIN("like_coin", "Золота монетка", "Кришталевий дзвінкий клік монети"),
    LIKE_MILESTONE("like_milestone", "Свято цілі лайків", "Святковий акорд досягнення мети"),
    SIREN_ALARM("siren_alarm", "Сирена тривоги", "Гучна пульсуюча сирена попередження перед детонацією"),
    SONIC_BOOM("sonic_boom", "Звуковий бар'єр", "Потужний надзвуковий вибуховий удар і шокова хвиля")
}

class SoundAlertManager(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.Default)

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    /**
     * Plays either a custom recorded/imported sound file or the fallback built-in sound.
     */
    fun playAlertSound(customPath: String?, defaultType: SoundType, volume: Float = 0.9f, vibrate: Boolean = true) {
        if (!customPath.isNullOrBlank() && java.io.File(customPath).exists()) {
            playCustomAudioFile(customPath, volume, vibrate)
        } else {
            playSound(defaultType, volume, vibrate)
        }
    }

    /**
     * Plays a custom recorded or imported audio file via MediaPlayer.
     */
    fun playCustomAudioFile(filePath: String, volume: Float = 0.9f, vibrate: Boolean = true) {
        if (volume <= 0.01f) return

        scope.launch(Dispatchers.IO) {
            var mediaPlayer: android.media.MediaPlayer? = null
            try {
                val file = java.io.File(filePath)
                if (!file.exists()) return@launch

                mediaPlayer = android.media.MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(file.absolutePath)
                    val safeVol = volume.coerceIn(0f, 1f)
                    setVolume(safeVol, safeVol)
                    setOnCompletionListener { mp ->
                        try { mp.release() } catch (_: Exception) {}
                    }
                    setOnErrorListener { mp, _, _ ->
                        try { mp.release() } catch (_: Exception) {}
                        true
                    }
                    prepare()
                    start()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                try { mediaPlayer?.release() } catch (_: Exception) {}
            }
        }

        if (vibrate) {
            triggerVibration(SoundType.ROSE_MAGIC)
        }
    }

    /**
     * Plays the selected sound with volume and optional vibration.
     * @param soundType Type of sound to play
     * @param volume Volume level from 0.0f to 1.0f
     * @param vibrate Whether to trigger haptic feedback
     */
    fun playSound(soundType: SoundType, volume: Float = 0.9f, vibrate: Boolean = true) {
        if (volume <= 0.01f) return

        scope.launch {
            try {
                val sampleRate = 44100
                val pcmData = generateSoundPcm(soundType, sampleRate, volume.coerceIn(0f, 1f))
                playPcm(pcmData, sampleRate)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        if (vibrate) {
            triggerVibration(soundType)
        }
    }

    private fun triggerVibration(soundType: SoundType) {
        try {
            vibrator?.let { vib ->
                if (!vib.hasVibrator()) return
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    when (soundType) {
                        SoundType.ROSE_MAGIC, SoundType.ROSE_FANFARE, SoundType.ROSE_HARP -> {
                            val timings = longArrayOf(0, 70, 50, 120)
                            val amplitudes = intArrayOf(0, 180, 0, 255)
                            vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                        }
                        SoundType.LIKE_POP, SoundType.LIKE_COIN -> {
                            vib.vibrate(VibrationEffect.createOneShot(35, 120))
                        }
                        SoundType.LIKE_MILESTONE -> {
                            val timings = longArrayOf(0, 90, 70, 90, 70, 160)
                            val amplitudes = intArrayOf(0, 160, 0, 200, 0, 255)
                            vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                        }
                        SoundType.SIREN_ALARM -> {
                            // Pulsing heavy siren vibration
                            val timings = longArrayOf(0, 400, 200, 400, 200, 400, 200, 400, 200, 500)
                            val amplitudes = intArrayOf(0, 220, 0, 240, 0, 255, 0, 255, 0, 255)
                            vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                        }
                        SoundType.SONIC_BOOM -> {
                            // Massive broken sound barrier shockwave vibration
                            val timings = longArrayOf(0, 250, 50, 400, 50, 600)
                            val amplitudes = intArrayOf(0, 255, 0, 255, 0, 180)
                            vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(60)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun generateSoundPcm(soundType: SoundType, sampleRate: Int, volume: Float): ShortArray {
        return when (soundType) {
            SoundType.ROSE_MAGIC -> generateRoseMagicPcm(sampleRate, volume)
            SoundType.ROSE_FANFARE -> generateRoseFanfarePcm(sampleRate, volume)
            SoundType.ROSE_HARP -> generateRoseHarpPcm(sampleRate, volume)
            SoundType.LIKE_POP -> generateLikePopPcm(sampleRate, volume)
            SoundType.LIKE_COIN -> generateLikeCoinPcm(sampleRate, volume)
            SoundType.LIKE_MILESTONE -> generateLikeMilestonePcm(sampleRate, volume)
            SoundType.SIREN_ALARM -> generateSirenAlarmPcm(sampleRate, volume)
            SoundType.SONIC_BOOM -> generateSonicBoomPcm(sampleRate, volume)
        }
    }

    private fun playPcm(pcmData: ShortArray, sampleRate: Int) {
        val minBufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val bufferSize = maxOf(minBufferSize, pcmData.size * 2)

        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        audioTrack.write(pcmData, 0, pcmData.size)
        audioTrack.play()

        // Release after playback finishes
        val durationMs = (pcmData.size * 1000L) / sampleRate + 150
        scope.launch {
            kotlinx.coroutines.delay(durationMs)
            try {
                audioTrack.stop()
                audioTrack.release()
            } catch (_: Exception) {}
        }
    }

    // --- Sound Synthesis Algorithms ---

    private fun generateRoseMagicPcm(sampleRate: Int, volume: Float): ShortArray {
        // Fast 4-note ascending bell chime: C6 (1046.5Hz), E6 (1318.5Hz), G6 (1567.9Hz), C7 (2093.0Hz)
        val noteFrequencies = doubleArrayOf(1046.5, 1318.5, 1567.9, 2093.0)
        val noteDuration = 0.14 // seconds
        val totalDuration = noteDuration * noteFrequencies.size + 0.35
        val totalSamples = (sampleRate * totalDuration).toInt()
        val buffer = ShortArray(totalSamples)

        for (n in noteFrequencies.indices) {
            val freq = noteFrequencies[n]
            val startSample = (n * noteDuration * sampleRate).toInt()
            val noteSamples = ((noteDuration + 0.35) * sampleRate).toInt()

            for (i in 0 until noteSamples) {
                val index = startSample + i
                if (index >= totalSamples) break

                val t = i.toDouble() / sampleRate
                val envelope = exp(-7.0 * t) // sharp decay bell
                val wave = sin(2 * PI * freq * t) + 0.35 * sin(2 * PI * freq * 2.0 * t) // fundamental + overtone
                val sampleVal = (wave * envelope * volume * 0.45 * Short.MAX_VALUE).toInt()
                val current = buffer[index]
                buffer[index] = (current + sampleVal).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return buffer
    }

    private fun generateRoseFanfarePcm(sampleRate: Int, volume: Float): ShortArray {
        // Triumphant brass-like triad: G5 (784Hz), C6 (1046.5Hz), E6 (1318.5Hz), G6 (1568Hz)
        val notes = doubleArrayOf(784.0, 1046.5, 1318.5, 1568.0)
        val durations = doubleArrayOf(0.10, 0.10, 0.12, 0.35)
        var totalDur = 0.0
        durations.forEach { totalDur += it }
        val totalSamples = (sampleRate * (totalDur + 0.15)).toInt()
        val buffer = ShortArray(totalSamples)

        var startOffset = 0
        for (i in notes.indices) {
            val freq = notes[i]
            val dur = durations[i]
            val noteSamples = (sampleRate * (dur + 0.1)).toInt()

            for (s in 0 until noteSamples) {
                val targetIndex = startOffset + s
                if (targetIndex >= totalSamples) break

                val t = s.toDouble() / sampleRate
                val envelope = if (t < 0.02) t / 0.02 else exp(-3.0 * (t - 0.02))
                val wave = sin(2 * PI * freq * t) + 0.5 * sin(2 * PI * freq * 1.5 * t) + 0.2 * sin(2 * PI * freq * 3.0 * t)
                val sampleVal = (wave * envelope * volume * 0.35 * Short.MAX_VALUE).toInt()
                val current = buffer[targetIndex]
                buffer[targetIndex] = (current + sampleVal).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            startOffset += (sampleRate * dur).toInt()
        }
        return buffer
    }

    private fun generateRoseHarpPcm(sampleRate: Int, volume: Float): ShortArray {
        // Rapid 6-note sparkling harp strum
        val notes = doubleArrayOf(880.0, 1108.7, 1318.5, 1760.0, 2217.4, 2637.0)
        val noteGap = 0.05
        val totalDuration = noteGap * notes.size + 0.4
        val totalSamples = (sampleRate * totalDuration).toInt()
        val buffer = ShortArray(totalSamples)

        for (n in notes.indices) {
            val freq = notes[n]
            val startSample = (n * noteGap * sampleRate).toInt()
            val noteSamples = (sampleRate * 0.35).toInt()

            for (i in 0 until noteSamples) {
                val index = startSample + i
                if (index >= totalSamples) break

                val t = i.toDouble() / sampleRate
                val envelope = exp(-10.0 * t)
                val wave = sin(2 * PI * freq * t) + 0.25 * sin(2 * PI * freq * 2.0 * t)
                val sampleVal = (wave * envelope * volume * 0.35 * Short.MAX_VALUE).toInt()
                val current = buffer[index]
                buffer[index] = (current + sampleVal).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return buffer
    }

    private fun generateLikePopPcm(sampleRate: Int, volume: Float): ShortArray {
        // Smooth bubble pop: pitch glides from 850Hz to 400Hz quickly with rounded decay
        val duration = 0.10
        val totalSamples = (sampleRate * duration).toInt()
        val buffer = ShortArray(totalSamples)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val progress = t / duration
            val freq = 850.0 - (450.0 * progress)
            val envelope = sin(PI * progress) * exp(-4.0 * progress)
            val wave = sin(2 * PI * freq * t)
            buffer[i] = (wave * envelope * volume * 0.7 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    private fun generateLikeCoinPcm(sampleRate: Int, volume: Float): ShortArray {
        // Crisp dual-tone arcade coin ping: 987.77Hz (B5) followed by 1318.51Hz (E6)
        val durationNote1 = 0.08
        val durationNote2 = 0.28
        val totalDuration = durationNote1 + durationNote2
        val totalSamples = (sampleRate * totalDuration).toInt()
        val buffer = ShortArray(totalSamples)

        val splitSample = (sampleRate * durationNote1).toInt()

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val sampleVal = if (i < splitSample) {
                val env = exp(-5.0 * t)
                val wave = sin(2 * PI * 987.77 * t)
                (wave * env * volume * 0.5 * Short.MAX_VALUE).toInt()
            } else {
                val t2 = (i - splitSample).toDouble() / sampleRate
                val env = exp(-8.0 * t2)
                val wave = sin(2 * PI * 1318.51 * t2) + 0.3 * sin(2 * PI * 2637.0 * t2)
                (wave * env * volume * 0.5 * Short.MAX_VALUE).toInt()
            }
            buffer[i] = sampleVal.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    private fun generateLikeMilestonePcm(sampleRate: Int, volume: Float): ShortArray {
        // Grand celebration chord with sparkling shimmer
        val chordFreqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.5) // C-E-G-C major chord
        val duration = 0.65
        val totalSamples = (sampleRate * duration).toInt()
        val buffer = ShortArray(totalSamples)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val env = exp(-3.5 * t)
            var waveSum = 0.0
            for (f in chordFreqs) {
                waveSum += sin(2 * PI * f * t)
            }
            // Add high sparkle vibrato
            val sparkle = sin(2 * PI * 2093.0 * t) * sin(2 * PI * 12.0 * t)
            waveSum += 0.4 * sparkle

            val sampleVal = (waveSum * 0.22 * env * volume * Short.MAX_VALUE).toInt()
            buffer[i] = sampleVal.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    private fun generateSirenAlarmPcm(sampleRate: Int, volume: Float): ShortArray {
        // High-urgency warning siren oscillating between 650Hz and 950Hz over 5 seconds
        val duration = 5.0
        val totalSamples = (sampleRate * duration).toInt()
        val buffer = ShortArray(totalSamples)

        var phase = 0.0
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            // Oscillate frequency: 1.6 cycles per second
            val freq = 780.0 + 170.0 * sin(2 * PI * 1.6 * t)
            phase += 2 * PI * freq / sampleRate

            val wave = sin(phase) + 0.3 * sin(2 * phase) + 0.15 * sin(3 * phase)
            // Fade in gently at start, fade out at end
            val envelope = when {
                t < 0.15 -> (t / 0.15)
                t > duration - 0.2 -> (duration - t) / 0.2
                else -> 1.0
            }
            val sampleVal = (wave * envelope * volume * 0.42 * Short.MAX_VALUE).toInt()
            buffer[i] = sampleVal.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    private fun generateSonicBoomPcm(sampleRate: Int, volume: Float): ShortArray {
        // Thunderous sonic boom breaking sound barrier:
        // 1. Initial sharp explosive pressure crack (0 to 0.08s)
        // 2. Heavy sub-bass shockwave sweep descending from 160Hz to 35Hz
        // 3. Resonant high ringing sound barrier frequency (3800Hz) with decay
        val duration = 3.2
        val totalSamples = (sampleRate * duration).toInt()
        val buffer = ShortArray(totalSamples)

        var bassPhase = 0.0
        val random = java.util.Random(12345)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            var sampleSum = 0.0

            if (t < 0.12) {
                // Initial shockwave crack + blast noise
                val crackEnv = exp(-35.0 * t)
                val noise = (random.nextDouble() * 2.0 - 1.0)
                sampleSum += noise * crackEnv * 0.9
            }

            // Sub-bass shockwave sweep
            val bassFreq = 160.0 * exp(-1.8 * t) + 35.0
            bassPhase += 2 * PI * bassFreq / sampleRate
            val bassEnv = if (t < 0.04) t / 0.04 else exp(-2.2 * (t - 0.04))
            val bassWave = sin(bassPhase) + 0.5 * sin(2.0 * bassPhase)
            sampleSum += bassWave * bassEnv * 0.85

            // High ringing aftermath (broken sound barrier resonance)
            if (t > 0.03) {
                val ringEnv = exp(-1.2 * (t - 0.03))
                val ringWave = sin(2 * PI * 3800.0 * t)
                sampleSum += ringWave * ringEnv * 0.35
            }

            val sampleVal = (sampleSum * volume * 0.5 * Short.MAX_VALUE).toInt()
            buffer[i] = sampleVal.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }
}
