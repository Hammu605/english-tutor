package com.hammu605.englishtutor.util

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.PowerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Manages real phone-call audio routing (Earpiece vs Speaker)
 * and Proximity sensor screen-off wake lock when holding the phone to the ear.
 */
class CallAudioManager(context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private var proximityWakeLock: PowerManager.WakeLock? = null

    private val _isEarpieceMode = MutableStateFlow(false)
    val isEarpieceMode: StateFlow<Boolean> = _isEarpieceMode

    private val _isCallAudioActive = MutableStateFlow(false)
    val isCallAudioActive: StateFlow<Boolean> = _isCallAudioActive

    init {
        if (powerManager.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
            proximityWakeLock = powerManager.newWakeLock(
                PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK,
                "EnglishTutor:ProximityCallLock"
            )
        }
    }

    @Suppress("DEPRECATION")
    fun setEarpieceMode(enabled: Boolean) {
        _isEarpieceMode.value = enabled
        _isCallAudioActive.value = true
        try {
            if (enabled) {
                audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val earpiece = audioManager.availableCommunicationDevices
                        .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE }
                    if (earpiece != null) {
                        audioManager.setCommunicationDevice(earpiece)
                    } else {
                        audioManager.isSpeakerphoneOn = false
                    }
                } else {
                    audioManager.isSpeakerphoneOn = false
                }
                acquireProximityLock()
            } else {
                releaseProximityLock()
                audioManager.mode = AudioManager.MODE_NORMAL
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    audioManager.clearCommunicationDevice()
                } else {
                    audioManager.isSpeakerphoneOn = true
                }
            }
        } catch (_: Exception) {
        }
    }

    @Suppress("DEPRECATION")
    fun stopCallAudio() {
        releaseProximityLock()
        _isCallAudioActive.value = false
        _isEarpieceMode.value = false
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.clearCommunicationDevice()
            }
            audioManager.isSpeakerphoneOn = false
            audioManager.mode = AudioManager.MODE_NORMAL
        } catch (_: Exception) {
        }
    }

    private fun acquireProximityLock() {
        try {
            if (proximityWakeLock?.isHeld == false) {
                proximityWakeLock?.acquire(15 * 60 * 1000L) // up to 15 min call
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseProximityLock() {
        try {
            if (proximityWakeLock?.isHeld == true) {
                proximityWakeLock?.release()
            }
        } catch (_: Exception) {
        }
    }

    fun release() {
        stopCallAudio()
    }
}
