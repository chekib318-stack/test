package com.examguard.app.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.examguard.app.domain.model.ProximityZone
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Metal-detector style audio + haptic feedback.
 * Beep cadence shortens and pitch rises as distance decreases.
 */
@Singleton
class AudioFeedbackEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var beepJob: Job? = null
    private val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)

    private val vibrator: Vibrator by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    private var currentZone: ProximityZone = ProximityZone.OUT_OF_RANGE
    private var enabled: Boolean = true

    fun setEnabled(on: Boolean) { enabled = on; if (!on) stop() }

    fun updateZone(zone: ProximityZone) {
        if (!enabled) return
        if (zone == currentZone) return
        currentZone = zone
        restartBeepLoop()
    }

    private fun restartBeepLoop() {
        beepJob?.cancel()
        if (currentZone == ProximityZone.OUT_OF_RANGE) return

        val intervalMs = when (currentZone) {
            ProximityZone.FAR      -> 1500L
            ProximityZone.MEDIUM   -> 700L
            ProximityZone.CLOSE    -> 280L
            ProximityZone.CRITICAL -> 100L
            ProximityZone.OUT_OF_RANGE -> return
        }

        val toneType = when (currentZone) {
            ProximityZone.CRITICAL -> ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD
            ProximityZone.CLOSE    -> ToneGenerator.TONE_CDMA_HIGH_L
            ProximityZone.MEDIUM   -> ToneGenerator.TONE_PROP_BEEP
            else                   -> ToneGenerator.TONE_PROP_BEEP2
        }

        val toneDuration = when (currentZone) {
            ProximityZone.CRITICAL -> 90
            ProximityZone.CLOSE    -> 80
            ProximityZone.MEDIUM   -> 100
            else                   -> 120
        }

        beepJob = scope.launch {
            while (isActive) {
                runCatching { toneGen.startTone(toneType, toneDuration) }
                triggerHaptic(currentZone)
                delay(intervalMs)
            }
        }
    }

    private fun triggerHaptic(zone: ProximityZone) {
        if (!vibrator.hasVibrator()) return
        val effect = when (zone) {
            ProximityZone.CRITICAL -> VibrationEffect.createOneShot(150, VibrationEffect.DEFAULT_AMPLITUDE)
            ProximityZone.CLOSE    -> VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE)
            else -> return
        }
        runCatching { vibrator.vibrate(effect) }
    }

    fun stop() {
        beepJob?.cancel(); beepJob = null
        currentZone = ProximityZone.OUT_OF_RANGE
        runCatching { toneGen.stopTone() }
    }

    fun release() { stop(); runCatching { toneGen.release() } }
}
