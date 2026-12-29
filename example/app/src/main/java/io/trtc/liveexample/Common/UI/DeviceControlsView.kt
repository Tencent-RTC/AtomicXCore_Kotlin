package io.trtc.liveexample.Common.UI

import android.view.ViewGroup
import io.trtc.liveexample.R

internal class DeviceControlsView(
    parent: ViewGroup,
    toggleCamera: () -> Unit,
    toggleMicrophone: () -> Unit,
    switchCamera: () -> Unit,
    switchMirror: (Boolean) -> Unit,
    setMicrophoneVolume: (Int) -> Unit,
    setSpeakerVolume: (Int) -> Unit,
) {
    val capture = CaptureControlsView(parent, toggleCamera, toggleMicrophone)
    private val mirror = parent.addSwitch(R.string.device_mirror, switchMirror)
    private val camera = parent.addOption(R.string.device_switch_camera, switchCamera)
    val microphone = LabeledSliderView(parent, R.string.device_microphone_volume, onChange = setMicrophoneVolume)
    val speaker = LabeledSliderView(parent, R.string.device_speaker_volume, onChange = setSpeakerVolume)

    fun showCameraOptions(on: Boolean, front: Boolean, mirrored: Boolean, canSwitch: Boolean) {
        mirror.isEnabled = on
        mirror.isChecked = mirrored
        camera.isEnabled = on && canSwitch
        camera.setText(if (front) R.string.device_use_rear else R.string.device_use_front)
    }
}
