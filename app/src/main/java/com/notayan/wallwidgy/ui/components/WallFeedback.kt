package com.notayan.wallwidgy.ui.components

import android.content.Context
import android.content.SharedPreferences
import android.app.NotificationManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.SystemClock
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
    var soundsEnabled by mutableStateOf(preferences.getBoolean(SOUNDS_KEY, false))
        private set

    private var lastHaptic = -100L
    private var soundEngine: WallTapSounds? = null

    fun setHaptics(enabled: Boolean) {
        hapticsEnabled = enabled
        preferences.edit().putBoolean(HAPTICS_KEY, enabled).apply()
    }

    fun setSounds(enabled: Boolean) {
        soundsEnabled = enabled
        preferences.edit().putBoolean(SOUNDS_KEY, enabled).apply()
        prepareSounds()
    }

    fun prepareSounds() {
        if (soundsEnabled && soundEngine == null) soundEngine = WallTapSounds(view.context.applicationContext)
    }

    fun close() {
        soundEngine?.close()
        soundEngine = null
    }

    fun tap() {
        haptic { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }
        if (soundsEnabled) soundEngine?.play(TapSound.Tap)
    }

    fun select() {
        haptic { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        if (soundsEnabled) soundEngine?.play(TapSound.Select)
    }

    fun adjustmentTick() {
        haptic(intervalMillis = 42) {
            val type = if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_TICK
            else HapticFeedbackConstants.CLOCK_TICK
            view.performHapticFeedback(type)
        }
        if (soundsEnabled) soundEngine?.play(TapSound.Tick)
    }

    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        haptic { platformHaptics.performHapticFeedback(hapticFeedbackType) }
    }

    private inline fun haptic(intervalMillis: Long = 28, play: () -> Unit) {
        if (!hapticsEnabled) return
        val now = SystemClock.uptimeMillis()
        if (now - lastHaptic < intervalMillis) return
        lastHaptic = now
        play()
    }

}

private enum class TapSound(val resource: Int) {
    Tap(R.raw.feedback_tap),
    Select(R.raw.feedback_select),
    Tick(R.raw.feedback_tick)
}

private class WallTapSounds(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val pool = SoundPool.Builder()
        .setMaxStreams(1)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
    private val ready = mutableSetOf<Int>()
    private val ids: Map<TapSound, Int>
    private var lastPlay = -100L

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) ready.add(sampleId)
        }
        ids = TapSound.entries.associateWith { pool.load(context, it.resource, 1) }
    }

    fun play(sound: TapSound) {
        val sample = ids[sound] ?: return
        if (sample !in ready || audio?.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val filter = notifications?.currentInterruptionFilter
        if (filter != null && filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        ) return

        val now = SystemClock.uptimeMillis()
        val interval = if (sound == TapSound.Tick) 52 else 26
        if (now - lastPlay < interval) return
        lastPlay = now
        pool.play(sample, 0.36f, 0.36f, 1, 0, 1f)
    }

    fun close() {
        pool.setOnLoadCompleteListener(null)
        pool.release()
    }
}

internal val LocalWallFeedback = staticCompositionLocalOf<WallFeedback?> { null }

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
