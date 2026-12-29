package io.trtc.liveexample.Common.UI

import android.view.ViewGroup
import androidx.core.view.isVisible
import io.trtc.liveexample.R

internal class CaptureControlsView(parent: ViewGroup, toggleCamera: () -> Unit, toggleMicrophone: () -> Unit) {
    private val camera = parent.addSwitch(R.string.common_camera) { toggleCamera() }
    private val microphone = parent.addSwitch(R.string.common_microphone) { toggleMicrophone() }

    fun setVisible(visible: Boolean) {
        camera.isVisible = visible
        microphone.isVisible = visible
    }

    fun showCamera(on: Boolean, enabled: Boolean) {
        camera.isChecked = on
        camera.isEnabled = enabled
    }

    fun showMicrophone(on: Boolean, enabled: Boolean) {
        microphone.isChecked = on
        microphone.isEnabled = enabled
    }
}
