package com.leetlingo.app.ui.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * Custom synthesized PCM marimba/celesta SFX + rhythmic VibrationEffect haptics engine.
 * Designed to feel crisp, musical, joyful, and dopamine-boosting with zero external audio assets.
 */
object DuoFeedback {
    private const val SAMPLE_RATE = 44100
    private const val PREFS_NAME = "leetlingo_prefs"
    private const val KEY_HAPTICS = "haptics_enabled"
    private const val KEY_SOUND = "sound_enabled"

    private val initialized = AtomicBoolean(false)
    @Volatile
    var hapticsEnabled: Boolean = true
        private set
    @Volatile
    var soundEnabled: Boolean = true
        private set

    private enum class SfxCue {
        TAP,
        TAB_SWITCH,
        OPTION_SELECT,
        TOGGLE_ON,
        TOGGLE_OFF,
        STEP_C5,
        STEP_D5,
        STEP_E5,
        STEP_G5,
        STEP_A5,
        STEP_C6,
        CORRECT,
        WRONG,
        STREAK,
        CELEBRATION
    }

    private data class NoteSpec(
        val startSec: Float,
        val durationSec: Float,
        val startFreq: Float,
        val endFreq: Float = startFreq,
        val decayRate: Float = 14f,
        val amplitude: Float = 0.36f,
        val shimmer: Float = 0.14f
    )

    private val pcmCache = ConcurrentHashMap<SfxCue, ShortArray>()
    private val audioExecutor = Executors.newSingleThreadExecutor()
    private var activeTrack: AudioTrack? = null

    fun ensureLoaded(context: Context) {
        if (initialized.compareAndSet(false, true)) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true)
            soundEnabled = prefs.getBoolean(KEY_SOUND, true)
            // Pre-warm lightweight tap/select buffers on the audio executor so first tap is instant
            audioExecutor.execute {
                getOrSynthesize(SfxCue.TAP)
                getOrSynthesize(SfxCue.OPTION_SELECT)
                getOrSynthesize(SfxCue.CORRECT)
            }
        }
    }

    fun setHapticsEnabled(context: Context, enabled: Boolean) {
        hapticsEnabled = enabled
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_HAPTICS, enabled).apply()
    }

    fun setSoundEnabled(context: Context, enabled: Boolean) {
        soundEnabled = enabled
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_SOUND, enabled).apply()
    }

    fun playTap(context: Context, view: View? = null) {
        ensureLoaded(context)
        vibrateTap(context, view)
        playCue(SfxCue.TAP)
    }

    fun playTabSwitch(context: Context, view: View? = null) {
        ensureLoaded(context)
        vibrateTick(context, view)
        playCue(SfxCue.TAB_SWITCH)
    }

    fun playOptionSelect(context: Context, view: View? = null) {
        ensureLoaded(context)
        vibrateClick(context, view)
        playCue(SfxCue.OPTION_SELECT)
    }

    fun playStepNote(context: Context, stepIndex: Int, view: View? = null) {
        ensureLoaded(context)
        vibrateClick(context, view)
        val scale = listOf(
            SfxCue.STEP_C5,
            SfxCue.STEP_D5,
            SfxCue.STEP_E5,
            SfxCue.STEP_G5,
            SfxCue.STEP_A5,
            SfxCue.STEP_C6
        )
        playCue(scale[stepIndex.mod(scale.size)])
    }

    fun playToggle(context: Context, enabled: Boolean, view: View? = null) {
        ensureLoaded(context)
        vibrateClick(context, view)
        playCue(if (enabled) SfxCue.TOGGLE_ON else SfxCue.TOGGLE_OFF)
    }

    fun playCorrect(context: Context, view: View? = null) {
        ensureLoaded(context)
        vibrateWaveform(
            context,
            view,
            timings = longArrayOf(0, 14, 42, 22),
            amplitudes = intArrayOf(0, 155, 0, 235),
            fallbackConstant = HapticFeedbackConstants.CONFIRM
        )
        playCue(SfxCue.CORRECT)
    }

    fun playWrong(context: Context, view: View? = null) {
        ensureLoaded(context)
        vibrateWaveform(
            context,
            view,
            timings = longArrayOf(0, 18, 60, 16),
            amplitudes = intArrayOf(0, 110, 0, 85),
            fallbackConstant = HapticFeedbackConstants.REJECT
        )
        playCue(SfxCue.WRONG)
    }

    fun playStreakSparkle(context: Context, view: View? = null) {
        ensureLoaded(context)
        vibrateWaveform(
            context,
            view,
            timings = longArrayOf(0, 12, 34, 24),
            amplitudes = intArrayOf(0, 170, 0, 245),
            fallbackConstant = HapticFeedbackConstants.CONFIRM
        )
        playCue(SfxCue.STREAK)
    }

    fun playCelebration(context: Context, view: View? = null) {
        ensureLoaded(context)
        vibrateWaveform(
            context,
            view,
            timings = longArrayOf(0, 16, 48, 22, 54, 38),
            amplitudes = intArrayOf(0, 140, 0, 200, 0, 255),
            fallbackConstant = HapticFeedbackConstants.CONFIRM
        )
        playCue(SfxCue.CELEBRATION)
    }

    // -------------------------------------------------------------------------
    // Haptic Primitives
    // -------------------------------------------------------------------------

    private fun vibrateTap(context: Context, view: View?) {
        if (!hapticsEnabled) return
        if (view != null && view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)) return
        vibrateOneShot(context, 10L, 110)
    }

    private fun vibrateTick(context: Context, view: View?) {
        if (!hapticsEnabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val vib = getVibrator(context)
            if (vib != null && vib.hasVibrator()) {
                try {
                    vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                    return
                } catch (_: Exception) { }
            }
        }
        view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    private fun vibrateClick(context: Context, view: View?) {
        if (!hapticsEnabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val vib = getVibrator(context)
            if (vib != null && vib.hasVibrator()) {
                try {
                    vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
                    return
                } catch (_: Exception) { }
            }
        }
        if (view != null) {
            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        } else {
            vibrateOneShot(context, 14L, 150)
        }
    }

    private fun vibrateOneShot(context: Context, durationMs: Long, amplitude: Int) {
        if (!hapticsEnabled) return
        val vib = getVibrator(context) ?: return
        if (!vib.hasVibrator()) return
        try {
            vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
        } catch (_: Exception) { }
    }

    private fun vibrateWaveform(
        context: Context,
        view: View?,
        timings: LongArray,
        amplitudes: IntArray,
        fallbackConstant: Int
    ) {
        if (!hapticsEnabled) return
        val vib = getVibrator(context)
        if (vib != null && vib.hasVibrator()) {
            try {
                if (vib.hasAmplitudeControl()) {
                    vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    vib.vibrate(VibrationEffect.createWaveform(timings, -1))
                }
                return
            } catch (_: Exception) { }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && view != null) {
            view.performHapticFeedback(fallbackConstant)
        } else {
            view?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    @Suppress("DEPRECATION")
    private fun getVibrator(context: Context): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    // -------------------------------------------------------------------------
    // Synthesized Musical Marimba / Celesta Audio Engine
    // -------------------------------------------------------------------------

    private fun playCue(cue: SfxCue) {
        if (!soundEnabled) return
        audioExecutor.execute {
            if (!soundEnabled) return@execute
            try {
                val pcm = getOrSynthesize(cue)
                if (pcm.isEmpty()) return@execute

                // Cleanly stop previous short track to prevent AudioTrack buildup under rapid taps
                activeTrack?.let { prev ->
                    try {
                        if (prev.playState == AudioTrack.PLAYSTATE_PLAYING) {
                            prev.pause()
                            prev.flush()
                        }
                        prev.release()
                    } catch (_: Exception) { }
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                activeTrack = track
            } catch (_: Exception) { }
        }
    }

    private fun getOrSynthesize(cue: SfxCue): ShortArray {
        return pcmCache.getOrPut(cue) {
            when (cue) {
                SfxCue.TAP -> renderNotes(
                    listOf(
                        NoteSpec(0.0f, 0.048f, startFreq = 587.33f, endFreq = 783.99f, decayRate = 48f, amplitude = 0.28f, shimmer = 0.08f)
                    )
                )
                SfxCue.TAB_SWITCH -> renderNotes(
                    listOf(
                        NoteSpec(0.0f, 0.032f, startFreq = 783.99f, endFreq = 880.0f, decayRate = 68f, amplitude = 0.16f, shimmer = 0.05f)
                    )
                )
                SfxCue.OPTION_SELECT -> renderNotes(
                    listOf(
                        NoteSpec(0.0f, 0.055f, startFreq = 659.25f, endFreq = 659.25f, decayRate = 34f, amplitude = 0.24f, shimmer = 0.12f),
                        NoteSpec(0.024f, 0.068f, startFreq = 783.99f, endFreq = 783.99f, decayRate = 28f, amplitude = 0.26f, shimmer = 0.16f)
                    )
                )
                SfxCue.TOGGLE_ON -> renderNotes(
                    listOf(
                        NoteSpec(0.0f, 0.06f, startFreq = 523.25f, decayRate = 28f, amplitude = 0.25f, shimmer = 0.12f),
                        NoteSpec(0.042f, 0.085f, startFreq = 783.99f, decayRate = 20f, amplitude = 0.28f, shimmer = 0.18f)
                    )
                )
                SfxCue.TOGGLE_OFF -> renderNotes(
                    listOf(
                        NoteSpec(0.0f, 0.055f, startFreq = 659.25f, decayRate = 32f, amplitude = 0.22f, shimmer = 0.06f),
                        NoteSpec(0.038f, 0.075f, startFreq = 440.0f, decayRate = 26f, amplitude = 0.22f, shimmer = 0.04f)
                    )
                )
                SfxCue.STEP_C5 -> singleBell(523.25f)
                SfxCue.STEP_D5 -> singleBell(587.33f)
                SfxCue.STEP_E5 -> singleBell(659.25f)
                SfxCue.STEP_G5 -> singleBell(783.99f)
                SfxCue.STEP_A5 -> singleBell(880.0f)
                SfxCue.STEP_C6 -> singleBell(1046.50f)
                SfxCue.CORRECT -> renderNotes(
                    listOf(
                        // Warm C5 -> E5 -> G5 -> C6 joyful marimba cascade
                        NoteSpec(0.000f, 0.14f, startFreq = 523.25f, decayRate = 18f, amplitude = 0.28f, shimmer = 0.14f),
                        NoteSpec(0.055f, 0.16f, startFreq = 659.25f, decayRate = 16f, amplitude = 0.28f, shimmer = 0.16f),
                        NoteSpec(0.110f, 0.18f, startFreq = 783.99f, decayRate = 14f, amplitude = 0.30f, shimmer = 0.18f),
                        NoteSpec(0.165f, 0.24f, startFreq = 1046.50f, decayRate = 11f, amplitude = 0.34f, shimmer = 0.24f)
                    )
                )
                SfxCue.WRONG -> renderNotes(
                    listOf(
                        // Gentle warm non-punishing wooden nudge (F3 -> D3)
                        NoteSpec(0.00f, 0.10f, startFreq = 196.00f, endFreq = 174.61f, decayRate = 20f, amplitude = 0.28f, shimmer = 0.03f),
                        NoteSpec(0.08f, 0.14f, startFreq = 164.81f, endFreq = 146.83f, decayRate = 16f, amplitude = 0.26f, shimmer = 0.02f)
                    )
                )
                SfxCue.STREAK -> renderNotes(
                    listOf(
                        NoteSpec(0.00f, 0.11f, startFreq = 783.99f, decayRate = 18f, amplitude = 0.25f, shimmer = 0.20f),
                        NoteSpec(0.05f, 0.12f, startFreq = 987.77f, decayRate = 16f, amplitude = 0.25f, shimmer = 0.22f),
                        NoteSpec(0.10f, 0.15f, startFreq = 1174.66f, decayRate = 14f, amplitude = 0.26f, shimmer = 0.24f),
                        NoteSpec(0.15f, 0.26f, startFreq = 1567.98f, decayRate = 10f, amplitude = 0.30f, shimmer = 0.28f)
                    )
                )
                SfxCue.CELEBRATION -> renderNotes(
                    listOf(
                        // Radiant victory fanfare: warm C4 root + pentatonic bloom C5-E5-G5-A5-C6-E6
                        NoteSpec(0.000f, 0.36f, startFreq = 261.63f, decayRate = 6.5f, amplitude = 0.20f, shimmer = 0.06f),
                        NoteSpec(0.000f, 0.15f, startFreq = 523.25f, decayRate = 15f, amplitude = 0.26f, shimmer = 0.14f),
                        NoteSpec(0.065f, 0.16f, startFreq = 659.25f, decayRate = 14f, amplitude = 0.26f, shimmer = 0.16f),
                        NoteSpec(0.130f, 0.18f, startFreq = 783.99f, decayRate = 13f, amplitude = 0.27f, shimmer = 0.18f),
                        NoteSpec(0.195f, 0.20f, startFreq = 880.00f, decayRate = 12f, amplitude = 0.27f, shimmer = 0.20f),
                        NoteSpec(0.265f, 0.34f, startFreq = 1046.50f, decayRate = 8.5f, amplitude = 0.32f, shimmer = 0.24f),
                        NoteSpec(0.320f, 0.30f, startFreq = 1318.51f, decayRate = 9.5f, amplitude = 0.22f, shimmer = 0.26f)
                    )
                )
            }
        }
    }

    private fun singleBell(freq: Float): ShortArray = renderNotes(
        listOf(NoteSpec(0.0f, 0.105f, startFreq = freq, decayRate = 20f, amplitude = 0.28f, shimmer = 0.18f))
    )

    private fun renderNotes(notes: List<NoteSpec>): ShortArray {
        val totalSec = notes.maxOfOrNull { it.startSec + it.durationSec } ?: 0.05f
        val totalSamples = (totalSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val mix = FloatArray(totalSamples)

        for (note in notes) {
            val startIdx = (note.startSec * SAMPLE_RATE).toInt()
            val lenSamples = (note.durationSec * SAMPLE_RATE).toInt()
            val attackSamples = min(lenSamples / 4, (0.0045f * SAMPLE_RATE).toInt()).coerceAtLeast(1)
            var phase = 0.0

            for (i in 0 until lenSamples) {
                val outIdx = startIdx + i
                if (outIdx >= totalSamples) break

                val t = i.toFloat() / SAMPLE_RATE
                val frac = i.toFloat() / lenSamples.toFloat()
                val freq = note.startFreq + (note.endFreq - note.startFreq) * (1f - exp(-22f * t))
                phase += (2.0 * PI * freq) / SAMPLE_RATE

                // Soft cosine attack + smooth exponential marimba/celesta decay
                val attackEnv = if (i < attackSamples) {
                    (0.5 * (1.0 - cos(PI * i / attackSamples))).toFloat()
                } else {
                    1f
                }
                val releaseEnv = exp(-note.decayRate * t) * (1f - frac * frac * 0.35f)
                val env = attackEnv * releaseEnv

                // Warm woody fundamental + 2nd harmonic + gentle shimmer overtone
                val wave = sin(phase) +
                    0.30 * sin(2.0 * phase) +
                    note.shimmer * sin(3.0 * phase) +
                    (note.shimmer * 0.45) * sin(4.0 * phase)

                mix[outIdx] += (wave * env * note.amplitude).toFloat()
            }
        }

        // Soft limiter to guarantee zero clipping
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val v = mix[i]
            val limited = v / (1f + kotlin.math.abs(v) * 0.28f)
            out[i] = (limited.coerceIn(-0.98f, 0.98f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
