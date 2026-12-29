package io.trtc.liveexample.Common.Preview

import androidx.core.view.isVisible
import io.trtc.liveexample.Common.Devices.CaptureSession
import io.trtc.liveexample.Common.ExampleActivity
import io.trtc.liveexample.Common.Permissions.Capture.CAMERA
import io.trtc.liveexample.Common.UI.showButtonState
import io.trtc.liveexample.R
import io.trtc.tuikit.atomicxcore.api.CompletionHandler
import io.trtc.tuikit.atomicxcore.api.device.DeviceInfo
import io.trtc.tuikit.atomicxcore.api.device.DeviceStatus
import io.trtc.tuikit.atomicxcore.api.device.DeviceStore
import io.trtc.tuikit.atomicxcore.api.live.AtomicPusher
import io.trtc.tuikit.atomicxcore.api.view.AtomicLiveView
import io.trtc.tuikit.atomicxcore.api.view.AtomicLiveViewType
import kotlinx.coroutines.launch

/** Local canvas only. No live room or microphone is needed for the default preview. */
internal abstract class CameraPreviewActivity : ExampleActivity() {
    protected val devices by lazy { DeviceStore.shared() }
    protected val state get() = devices.deviceState
    protected val capture = CaptureSession(this, ::showMessage, ::refreshPreviewControls)
    protected val cameraOn get() = state.cameraStatus.value == DeviceStatus.ON
    private val previewRetryButton get() = screen.entryButton
    private lateinit var initialCamera: DeviceInfo
    private var initiallyFront = true

    final override fun setupExample() {
        initialCamera = state.currentCamera.value
        initiallyFront = state.isFrontCamera.value
        val view = AtomicLiveView(this, null, 0, AtomicLiveViewType.PUSH_VIEW)
        screen.showStage(view, video = true)
        bindCameraPreview(view)
    }

    private fun bindCameraPreview(view: AtomicLiveView) {
        AtomicPusher.shared().setView(view)
        didBindPreview()
    }

    protected open fun didBindPreview() {
        previewRetryButton.showButtonState(R.string.common_retry)
        previewRetryButton.setOnClickListener { requestCameraAccess() }
        pageScope.launch { state.cameraStatus.collect { refreshPreviewControls() } }
        requestCameraAccess()
    }

    protected fun requestCameraAccess() {
        showMessage(null)
        capture.requestAccess(CAMERA) { granted ->
            if (CAMERA in granted) capture.requestOpen(CAMERA, ::openCamera)
        }
    }

    protected open fun openCamera(completion: CompletionHandler) {
        devices.openLocalCamera(isFront = true, completion = completion)
    }

    protected open fun closeCamera() {
        devices.closeLocalCamera()
    }

    protected open fun refreshPreviewControls() {
        previewRetryButton.isVisible = !cameraOn && !capture.isBusy(CAMERA)
    }

    protected fun otherCamera(): DeviceInfo? {
        val current = state.currentCamera.value.deviceId
        if (!cameraOn || current.isEmpty()) return null
        return state.cameraList.value.firstOrNull { it.deviceId.isNotEmpty() && it.deviceId != current }
    }

    protected fun restoreCameraSelection() {
        if (initiallyFront == state.isFrontCamera.value) return
        val camera = initialCamera.takeIf { it.deviceId.isNotEmpty() } ?: otherCamera()
        if (camera != null) devices.setCurrentCamera(camera)
    }

    protected abstract fun willStopPreview()

    final override fun closeExample() {
        capture.reset()
        willStopPreview()
        restoreCameraSelection()
        closeCamera()
        AtomicPusher.shared().release()
        screen.hideStage()
    }
}
