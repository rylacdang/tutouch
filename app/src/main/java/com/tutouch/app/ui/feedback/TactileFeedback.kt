package com.tutouch.app.ui.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.tutouch.app.data.VibrationStrength
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Calibrated physical vibration and optional click-sound feedback for TuTouch controls.
 */
@Stable
interface TactileFeedback {
    fun trigger(strengthOverride: VibrationStrength? = null)
    fun playClickSound()
}

object NoOpTactileFeedback : TactileFeedback {
    override fun trigger(strengthOverride: VibrationStrength?) = Unit
    override fun playClickSound() = Unit
}

val LocalTactileFeedback = staticCompositionLocalOf<TactileFeedback> { NoOpTactileFeedback }

@Stable
class AndroidTactileFeedback(
    context: Context,
) : TactileFeedback {
    private val appContext = context.applicationContext

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private val audioManager: AudioManager? = runCatching {
        appContext.getSystemService(AudioManager::class.java)
    }.getOrNull()

    private val mediaAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val soundPool: SoundPool? = runCatching {
        SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(mediaAudioAttributes)
            .build()
    }.getOrNull()

    @Volatile
    private var clickSoundId: Int = 0

    @Volatile
    private var isClickSoundLoaded: Boolean = false

    @Volatile
    private var isReleased: Boolean = false

    @Volatile
    var strength: VibrationStrength = VibrationStrength.LIGHT

    @Volatile
    var clickSoundEnabled: Boolean = false

    init {
        soundPool?.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0 && sampleId == clickSoundId) {
                isClickSoundLoaded = true
            }
        }
        prepareClickSoundAsync()
    }

    override fun trigger(strengthOverride: VibrationStrength?) {
        val effectiveStrength = strengthOverride ?: strength
        if (effectiveStrength.isEnabled) {
            vibrate(effectiveStrength)
        }
        if (clickSoundEnabled) {
            playClickSound()
        }
    }

    override fun playClickSound() {
        val mediaVol = runCatching {
            audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 1
        }.getOrDefault(1)

        val pool = soundPool
        if (mediaVol > 0 && pool != null && isClickSoundLoaded && clickSoundId != 0 && !isReleased) {
            val streamId = runCatching {
                pool.play(clickSoundId, 0.85f, 0.85f, 1, 0, 1.0f)
            }.getOrDefault(0)
            if (streamId != 0) return
        }

        // Fallback when media volume is muted or SoundPool is still warming up:
        // 2-arg overload bypasses Android's "Touch sounds" toggle and plays via system volume.
        runCatching {
            audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, 1.0f)
        }.onFailure { error ->
            Log.w(TAG, "Failed to play button click sound", error)
        }
    }

    fun release() {
        isReleased = true
        isClickSoundLoaded = false
        runCatching { soundPool?.release() }
    }

    private fun vibrate(targetStrength: VibrationStrength) {
        val motor = vibrator ?: return
        runCatching {
            if (!motor.hasVibrator()) return
            val amplitude = if (motor.hasAmplitudeControl()) {
                targetStrength.amplitude.coerceIn(1, 255)
            } else {
                VibrationEffect.DEFAULT_AMPLITUDE
            }
            val effect = VibrationEffect.createOneShot(
                targetStrength.durationMs.coerceAtLeast(1L),
                amplitude,
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_MEDIA)
                    .build()
                motor.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                motor.vibrate(effect, mediaAudioAttributes)
            }
        }.onFailure { error ->
            Log.w(TAG, "Failed to trigger button vibration", error)
        }
    }

    private fun prepareClickSoundAsync() {
        val pool = soundPool ?: return
        thread(start = true, isDaemon = true, name = "tutouch-click-sound") {
            runCatching {
                val wavFile = File(appContext.cacheDir, CLICK_WAV_FILENAME)
                if (!wavFile.exists() || wavFile.length() < 64L) {
                    writeSynthesizedClickWav(wavFile)
                }
                if (!isReleased) {
                    clickSoundId = pool.load(wavFile.absolutePath, 1)
                }
            }.onFailure { error ->
                Log.w(TAG, "Unable to initialize click sound sample", error)
            }
        }
    }

    companion object {
        private const val TAG = "TactileFeedback"
        private const val CLICK_WAV_FILENAME = "tutouch_tactile_click_v1.wav"
        private const val SAMPLE_RATE_HZ = 44_100
        private const val CLICK_DURATION_MS = 14

        /**
         * Generates a ~14ms damped matte-keycap mechanical click (16-bit mono PCM WAV, ~1.3 KB).
         */
        private fun writeSynthesizedClickWav(outputFile: File) {
            val numSamples = (SAMPLE_RATE_HZ * CLICK_DURATION_MS) / 1000
            val pcmDataBytes = numSamples * 2
            val buffer = ByteBuffer.allocate(44 + pcmDataBytes).order(ByteOrder.LITTLE_ENDIAN)

            // Standard 44-byte RIFF PCM WAV header
            buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
            buffer.putInt(36 + pcmDataBytes)
            buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
            buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
            buffer.putInt(16) // PCM subchunk size
            buffer.putShort(1) // AudioFormat = PCM
            buffer.putShort(1) // Mono
            buffer.putInt(SAMPLE_RATE_HZ)
            buffer.putInt(SAMPLE_RATE_HZ * 2) // ByteRate
            buffer.putShort(2) // BlockAlign
            buffer.putShort(16) // BitsPerSample
            buffer.put("data".toByteArray(Charsets.US_ASCII))
            buffer.putInt(pcmDataBytes)

            for (i in 0 until numSamples) {
                val t = i.toDouble() / SAMPLE_RATE_HZ.toDouble()
                val attack = (i / 14.0).coerceAtMost(1.0)
                val bodyDecay = exp(-t / 0.0024)
                val snapDecay = exp(-t / 0.00055)
                val body = sin(2.0 * PI * 1150.0 * t) * 0.58 +
                    sin(2.0 * PI * 2450.0 * t) * 0.30
                val snap = sin(2.0 * PI * 4200.0 * t) * 0.32 * snapDecay
                val sample = ((body * bodyDecay + snap) * attack * 0.78).coerceIn(-1.0, 1.0)
                buffer.putShort((sample * Short.MAX_VALUE).roundToInt().toShort())
            }

            FileOutputStream(outputFile).use { stream ->
                stream.write(buffer.array())
                stream.flush()
            }
        }
    }
}

@Composable
fun ProvideTactileFeedback(
    strength: VibrationStrength,
    clickSoundEnabled: Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val controller = remember(context) { AndroidTactileFeedback(context) }

    // Mutate volatile backing fields instead of replacing the CompositionLocal value so
    // toggling vibration or sound triggers zero full-tree recompositions.
    SideEffect {
        controller.strength = strength
        controller.clickSoundEnabled = clickSoundEnabled
    }

    DisposableEffect(controller) {
        onDispose {
            controller.release()
        }
    }

    CompositionLocalProvider(LocalTactileFeedback provides controller, content = content)
}
