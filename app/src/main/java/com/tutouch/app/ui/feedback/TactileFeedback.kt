package com.tutouch.app.ui.feedback

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.SoundEffectConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.tutouch.app.data.VibrationStrength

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

    @Volatile
    var strength: VibrationStrength = VibrationStrength.LIGHT

    @Volatile
    var clickSoundEnabled: Boolean = false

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
        runCatching {
            audioManager?.playSoundEffect(SoundEffectConstants.CLICK)
        }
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
            motor.vibrate(effect)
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

    CompositionLocalProvider(LocalTactileFeedback provides controller, content = content)
}
