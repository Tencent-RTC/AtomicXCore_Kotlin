package io.trtc.liveexample.Advanced.DeviceControl

import io.trtc.liveexample.Common.Permissions.Capture.CAMERA
import io.trtc.liveexample.Common.Permissions.Capture.MIC
import io.trtc.liveexample.Common.Preview.CameraPreviewActivity
import io.trtc.liveexample.Common.UI.DeviceControlsView
import io.trtc.tuikit.atomicxcore.api.CompletionHandler
import io.trtc.tuikit.atomicxcore.api.device.DeviceStatus
import io.trtc.tuikit.atomicxcore.api.device.MirrorType
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

internal class DeviceControlActivity : CameraPreviewActivity() {
    private lateinit var panel: DeviceControlsView
    private lateinit var restoreSettings: () -> Unit
    private val microphoneOn get() = state.microphoneStatus.value == DeviceStatus.ON

    override fun didBindPreview() {
        val mirror = state.localMirrorType.value
        val microphone = state.microphoneVolume.value
        val speaker = state.speakerVolume.value
        restoreSettings = {
            devices.switchMirror(mirror)
            devices.setMicrophoneVolume(microphone)
            devices.setSpeakerVolume(speaker)
        }

        panel = DeviceControlsView(
            controls, ::toggleCamera, ::toggleMicrophone, ::switchCamera, ::switchMirror,
            devices::setMicrophoneVolume, devices::setSpeakerVolume,
        )
        observeDeviceState()
        capture.requestAccess(CAMERA, MIC) { granted ->
            if (CAMERA in granted) capture.requestOpen(CAMERA, ::openCamera)
            if (MIC in granted) capture.requestOpen(MIC, devices::openLocalMicrophone)
        }
    }

    override fun openCamera(completion: CompletionHandler) {
        devices.openLocalCamera(state.isFrontCamera.value, completion)
    }

    override fun closeCamera() {
        devices.closeLocalCamera()
    }

    private fun toggleCamera() {
        if (cameraOn) {
            capture.cancelOpen(CAMERA)
            closeCamera()
        } else {
            requestCameraAccess()
        }
    }

    private fun toggleMicrophone() {
        if (microphoneOn) {
            capture.cancelOpen(MIC)
            devices.closeLocalMicrophone()
        } else {
            showMessage(null)
            capture.requestAccess(MIC) { granted ->
                if (MIC in granted) capture.requestOpen(MIC, devices::openLocalMicrophone)
            }
        }
    }

    private fun switchCamera() {
        val camera = otherCamera() ?: return
        devices.setCurrentCamera(camera)
    }

    private fun switchMirror(enabled: Boolean) {
        devices.switchMirror(if (enabled) MirrorType.ENABLE else MirrorType.DISABLE)
    }

    private fun observeDeviceState() {
        pageScope.launch {
            merge(
                state.cameraStatus, state.microphoneStatus, state.isFrontCamera, state.localMirrorType,
                state.cameraList, state.currentCamera, state.microphoneVolume, state.speakerVolume,
            ).collect { refreshPreviewControls() }
        }
    }

    override fun refreshPreviewControls() {
        val front = state.isFrontCamera.value
        val mirror = state.localMirrorType.value
        val mirrored = mirror == MirrorType.ENABLE || (mirror == MirrorType.AUTO && front)
        panel.capture.showCamera(cameraOn, enabled = !capture.isBusy(CAMERA))
        panel.capture.showMicrophone(microphoneOn, enabled = !capture.isBusy(MIC))
        panel.showCameraOptions(cameraOn, front, mirrored, canSwitch = otherCamera() != null)
        panel.microphone.show(state.microphoneVolume.value, enabled = microphoneOn)
        panel.speaker.show(state.speakerVolume.value)
    }

    override fun willStopPreview() {
        devices.closeLocalMicrophone()
        restoreSettings()
    }
}
