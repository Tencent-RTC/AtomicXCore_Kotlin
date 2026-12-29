package io.trtc.liveexample.Advanced.AudioEffect

import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.isVisible
import io.trtc.liveexample.Common.Channel.LiveHostActivity
import io.trtc.liveexample.Common.Lifecycle.AudioSessionObserver
import io.trtc.liveexample.Common.UI.LabeledSliderView
import io.trtc.liveexample.Common.UI.SelectionButton
import io.trtc.liveexample.Common.UI.addLabel
import io.trtc.liveexample.Common.UI.addSwitch
import io.trtc.liveexample.R
import io.trtc.tuikit.atomicxcore.api.device.*
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

internal class AudioEffectActivity : LiveHostActivity() {
    override val overlayVideoControls = true
    private val effects by lazy { AudioEffectStore.shared() }
    private val state get() = effects.audioEffectState
    private val mic get() = DeviceStore.shared().deviceState.microphoneStatus
    private lateinit var audio: AudioSessionObserver
    private lateinit var voice: SelectionButton
    private lateinit var reverb: SelectionButton
    private lateinit var monitor: SwitchCompat
    private lateinit var volume: LabeledSliderView
    private lateinit var headphonesHint: TextView
    private lateinit var restoreEffects: () -> Unit
    private var monitoringRequested = false
    private val canMonitor get() = audio.available && audio.hasHeadphones && mic.value == DeviceStatus.ON

    override fun onLiveStarted() {
        val initialVoice = state.audioChangerType.value
        val initialReverb = state.audioReverbType.value
        val initialVolume = state.earMonitorVolume.value
        val initiallyOn = state.isEarMonitorOpened.value
        restoreEffects = {
            effects.setAudioChangerType(initialVoice)
            effects.setAudioReverbType(initialReverb)
            effects.setVoiceEarMonitorVolume(initialVolume)
            effects.setVoiceEarMonitorEnable(initiallyOn && canMonitor)
        }

        setupVoiceMenus()
        monitor = controls.addSwitch(R.string.audio_monitor, ::setVoiceEarMonitorEnable)
        headphonesHint = controls.addLabel(R.string.audio_headphones)
        volume = LabeledSliderView(controls, R.string.audio_volume, onChange = effects::setVoiceEarMonitorVolume)
        audio = AudioSessionObserver(this, capture::setAudioInterrupted, ::refreshEarMonitoring)
        audio.startObserving(this)
        liveScope.launch {
            merge(state.isEarMonitorOpened, state.earMonitorVolume, mic).collect { refreshEarMonitoring() }
        }
    }

    private fun setVoiceEarMonitorEnable(enable: Boolean) {
        monitoringRequested = enable && canMonitor
        effects.setVoiceEarMonitorEnable(monitoringRequested)
        refreshEarMonitoring()
    }

    private fun refreshEarMonitoring(headphonesRemoved: Boolean = false) {
        val opened = state.isEarMonitorOpened.value
        val lostDevice = monitoringRequested && (!canMonitor || headphonesRemoved)
        if (lostDevice || (opened && !monitoringRequested)) {
            monitoringRequested = false
            effects.setVoiceEarMonitorEnable(false)
        }
        monitor.isEnabled = canMonitor
        monitor.isChecked = monitoringRequested && opened
        volume.show(state.earMonitorVolume.value, enabled = canMonitor && monitor.isChecked)
        headphonesHint.isVisible = !audio.hasHeadphones
    }

    private fun setupVoiceMenus() {
        val voices = listOf(
            AudioChangerType.NONE to R.string.audio_original,
            AudioChangerType.CHILD to R.string.audio_child,
            AudioChangerType.LITTLE_GIRL to R.string.audio_girl,
            AudioChangerType.MAN to R.string.audio_man,
            AudioChangerType.ETHEREAL to R.string.audio_ethereal,
        )
        val reverbs = listOf(
            AudioReverbType.NONE to R.string.audio_none,
            AudioReverbType.KTV to R.string.audio_ktv,
            AudioReverbType.METALLIC to R.string.audio_metallic,
            AudioReverbType.DEEP to R.string.audio_deep,
            AudioReverbType.LOUD to R.string.audio_loud,
        )
        voice = SelectionButton(controls, R.string.audio_voice, voices.map { it.second }) {
            effects.setAudioChangerType(voices[it].first)
        }
        reverb = SelectionButton(controls, R.string.audio_reverb, reverbs.map { it.second }) {
            effects.setAudioReverbType(reverbs[it].first)
        }
        liveScope.launch {
            state.audioChangerType.collect { type -> voice.showSelection(voices.indexOfFirst { it.first == type }) }
        }
        liveScope.launch {
            state.audioReverbType.collect { type -> reverb.showSelection(reverbs.indexOfFirst { it.first == type }) }
        }
    }

    override fun onLiveStopping() {
        voice.dismiss()
        reverb.dismiss()
        restoreEffects()
        audio.stopObserving()
    }
}
