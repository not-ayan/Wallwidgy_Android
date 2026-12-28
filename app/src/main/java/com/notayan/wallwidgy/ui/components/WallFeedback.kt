package com.notayan.wallwidgy.ui.components

import android.content.Context
import android.content.SharedPreferences
import android.app.NotificationManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import com.notayan.wallwidgy.R

private const val HAPTICS_KEY = "haptics"
private const val SOUNDS_KEY = "tap_sounds"

internal class WallFeedback(
    private val view: View,
    private val preferences: SharedPreferences,
    private val platformHaptics: HapticFeedback
) : HapticFeedback {
    var hapticsEnabled by mutableStateOf(preferences.getBoolean(HAPTICS_KEY, true))
        private set
    var soundsEnabled by mutableStateOf(preferences.getBoolean(SOUNDS_KEY, true))
        private set

    private var lastHaptic = -100L
    private var soundEngine: WallTapSounds? = null
    @Suppress("DEPRECATION")
    private val vibrator = if (Build.VERSION.SDK_INT >= 31) {
        view.context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        view.context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun setHaptics(enabled: Boolean) {
        hapticsEnabled = enabled
        preferences.edit().putBoolean(HAPTICS_KEY, enabled).apply()
        if (enabled) pulse(20, 205)
    }

    fun setSounds(enabled: Boolean) {
        soundsEnabled = enabled
        preferences.edit().putBoolean(SOUNDS_KEY, enabled).apply()
        if (enabled) {
            prepareSounds()
            soundEngine?.preview()
        } else {
            close()
        }
    }

    fun prepareSounds() {
        if (soundsEnabled && soundEngine == null) soundEngine = WallTapSounds(view.context.applicationContext)
    }

    fun close() {
        soundEngine?.close()
        soundEngine = null
    }

    fun tap() {
        pulse(17, 184)
        if (soundsEnabled) soundEngine?.play(TapSound.Tap)
    }

    fun select() {
        pulse(22, 214)
        if (soundsEnabled) soundEngine?.play(TapSound.Select)
    }

    fun adjustmentTick() {
        pulse(12, 142, intervalMillis = 48)
        if (soundsEnabled) soundEngine?.play(TapSound.Tick)
    }

    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        when (hapticFeedbackType) {
            HapticFeedbackType.TextHandleMove -> pulse(14, 163)
            HapticFeedbackType.LongPress -> pulse(25, 220)
            else -> haptic { platformHaptics.performHapticFeedback(hapticFeedbackType) }
        }
    }

    @Suppress("DEPRECATION")
    private fun pulse(duration: Long, amplitude: Int, intervalMillis: Long = 28) {
        haptic(intervalMillis) {
            if (Settings.System.getInt(view.context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 0) {
                return@haptic
            }
            val motor = vibrator
            if (motor != null && motor.hasVibrator() && Build.VERSION.SDK_INT >= 26) {
                val effect = VibrationEffect.createOneShot(duration, amplitude)
                if (Build.VERSION.SDK_INT >= 33) {
                    motor.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
                } else {
                    motor.vibrate(effect)
                }
            } else {
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            }
        }
    }

    private inline fun haptic(intervalMillis: Long = 28, play: () -> Unit) {
        if (!hapticsEnabled) return
        val now = SystemClock.uptimeMillis()
        if (now - lastHaptic < intervalMillis) return
        lastHaptic = now
        play()
    }

}

private enum class TapSound(val resource: Int, val volume: Float) {
    Tap(R.raw.feedback_tap, 0.82f),
    Select(R.raw.feedback_select, 0.85f),
    Tick(R.raw.feedback_tick, 0.66f)
}

private class WallTapSounds(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val pool = SoundPool.Builder()
        .setMaxStreams(1)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
    private val ready = mutableSetOf<Int>()
    private var ids = emptyMap<TapSound, Int>()
    private var lastPlay = -100L
    private var previewPending = false

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                ready.add(sampleId)
                if (previewPending && sampleId == ids[TapSound.Select]) preview()
            }
        }
        ids = TapSound.entries.associateWith { pool.load(context, it.resource, 1) }
    }

    fun play(sound: TapSound) {
        val sample = ids[sound] ?: return
        val ringerMode = audio?.ringerMode
        if (sample !in ready || ringerMode == AudioManager.RINGER_MODE_SILENT ||
            ringerMode == AudioManager.RINGER_MODE_VIBRATE
        ) return
        val filter = notifications?.currentInterruptionFilter
        if (filter != null && filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        ) return

        val now = SystemClock.uptimeMillis()
        val interval = if (sound == TapSound.Tick) 52 else 26
        if (now - lastPlay < interval) return
        lastPlay = now
        pool.play(sample, sound.volume, sound.volume, 1, 0, 1f)
    }

    fun preview() {
        previewPending = ids[TapSound.Select] !in ready
        if (!previewPending) play(TapSound.Select)
    }

    fun close() {
        pool.setOnLoadCompleteListener(null)
        pool.release()
    }
}

internal val LocalWallFeedback = staticCompositionLocalOf<WallFeedback?> { null }

@Composable
internal fun feedbackClick(action: () -> Unit): () -> Unit {
    val feedback = LocalWallFeedback.current
    return {
        feedback?.tap()
        action()
    }
}

@Composable
internal fun ProvideWallFeedback(content: @Composable () -> Unit) {
    val view = LocalView.current
    val platformHaptics = LocalHapticFeedback.current
    val feedback = remember(view, platformHaptics) {
        val preferences = view.context.getSharedPreferences("wallwidgy_feedback", Context.MODE_PRIVATE)
        WallFeedback(view, preferences, platformHaptics)
    }
    DisposableEffect(feedback) {
        feedback.prepareSounds()
        onDispose { feedback.close() }
    }
    CompositionLocalProvider(
        LocalWallFeedback provides feedback,
        LocalHapticFeedback provides feedback,
        content = content
    )
}
