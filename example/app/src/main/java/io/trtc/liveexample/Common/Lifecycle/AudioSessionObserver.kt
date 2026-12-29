package io.trtc.liveexample.Common.Lifecycle

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

/** Android audio focus and output device changes. Each feature decides how to react. */
internal class AudioSessionObserver(
    context: Context,
    private val onInterruption: (Boolean) -> Unit,
    private val onChange: (headphonesRemoved: Boolean) -> Unit,
) : DefaultLifecycleObserver {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var owner: LifecycleOwner? = null
    private var foreground = false

    var available = false
        private set
    var hasHeadphones = false
        private set

    private val devices = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            refreshOutputs(removed = false)
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            refreshOutputs(removed = removedDevices.any(::isHeadset))
        }
    }

    private val focus = AudioManager.OnAudioFocusChangeListener { change ->
        if (foreground) {
            available = change > 0
            onInterruption(!available)
            onChange(false)
        }
    }

    private val focusRequest = if (Build.VERSION.SDK_INT >= 26) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            .setOnAudioFocusChangeListener(focus, main)
            .build()
    } else null

    fun startObserving(owner: LifecycleOwner) {
        this.owner = owner
        audio.registerAudioDeviceCallback(devices, main)
        owner.lifecycle.addObserver(this)
    }

    @Suppress("DEPRECATION")
    override fun onStart(owner: LifecycleOwner) {
        foreground = true
        val result = if (Build.VERSION.SDK_INT >= 26) {
            audio.requestAudioFocus(requireNotNull(focusRequest))
        } else {
            audio.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        }
        available = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        onInterruption(!available)
        refreshOutputs(removed = false)
    }

    override fun onStop(owner: LifecycleOwner) {
        abandonFocus()
        onChange(false)
    }

    fun stopObserving() {
        owner?.lifecycle?.removeObserver(this)
        owner = null
        audio.unregisterAudioDeviceCallback(devices)
        abandonFocus()
    }

    @Suppress("DEPRECATION")
    private fun abandonFocus() {
        foreground = false
        available = false
        if (Build.VERSION.SDK_INT >= 26) {
            audio.abandonAudioFocusRequest(requireNotNull(focusRequest))
        } else {
            audio.abandonAudioFocus(focus)
        }
    }

    private fun refreshOutputs(removed: Boolean) {
        if (owner == null) return
        hasHeadphones = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any(::isHeadset)
        onChange(removed)
    }

    private fun isHeadset(device: AudioDeviceInfo) = device.isSink && when (device.type) {
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
        AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_BLE_HEADSET -> true
        else -> false
    }
}
