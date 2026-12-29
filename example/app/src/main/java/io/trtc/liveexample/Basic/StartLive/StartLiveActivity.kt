package io.trtc.liveexample.Basic.StartLive

import io.trtc.liveexample.Common.Devices.CaptureSession
import io.trtc.liveexample.Common.ExampleActivity
import io.trtc.liveexample.Common.Lifecycle.childScope
import io.trtc.liveexample.Common.Permissions.Capture.CAMERA
import io.trtc.liveexample.Common.Permissions.Capture.MIC
import io.trtc.liveexample.Common.UI.showButtonState
import io.trtc.liveexample.Common.liveIdError
import io.trtc.liveexample.R
import io.trtc.tuikit.atomicxcore.api.device.DeviceStore
import io.trtc.tuikit.atomicxcore.api.live.*
import io.trtc.tuikit.atomicxcore.api.view.AtomicLiveView
import io.trtc.tuikit.atomicxcore.api.view.AtomicLiveViewType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.UUID

internal open class StartLiveActivity : ExampleActivity() {
    protected val startLiveButton get() = screen.entryButton
    private enum class Phase { IDLE, PREPARING, READY, STARTING, LIVE, FAILED }

    private val pusher by lazy { AtomicPusher.shared() }
    private val devices by lazy { DeviceStore.shared() }
    protected val capture = CaptureSession(this, ::showMessage)
    private var phase = Phase.IDLE
    private lateinit var listener: PusherListener
    private lateinit var pushScope: CoroutineScope
    protected val liveID by lazy {
        val id = "live_$userID"
        if (liveIdError(id) == null) id else "live_${UUID.randomUUID()}"
    }

    override fun setupExample() {
        screen.showReadOnlyLiveID(liveID)
        startLiveButton.setOnClickListener { handleStartLiveButtonClick() }
    }

    override fun onForeground() {
        if (phase == Phase.IDLE) startPreview()
    }

    private fun startPreview() {
        phase = Phase.PREPARING
        startLiveButton.showButtonState(R.string.start_live_preparing, enabled = false)
        showMessage(null)
        val liveView = AtomicLiveView(this, null, 0, AtomicLiveViewType.PUSH_VIEW)
        screen.showStage(liveView, video = true)
        bindPreviewAndRequestPermissions(liveView)
    }

    private fun bindPreviewAndRequestPermissions(liveView: AtomicLiveView) {
        pusher.setView(liveView)
        pushScope = pageScope.childScope()
        observePusher(pushScope)

        capture.requestAccess(CAMERA, MIC) { granted ->
            if (granted.isEmpty()) {
                stopLive()
                return@requestAccess
            }
            if (CAMERA in granted) capture.requestOpen(CAMERA) { devices.openLocalCamera(true, it) }
            if (MIC in granted) capture.requestOpen(MIC, devices::openLocalMicrophone)
            phase = Phase.READY
            didPreparePreview()
        }
    }

    protected fun startLive(allowCancel: Boolean = true) {
        if (phase != Phase.READY) return
        phase = Phase.STARTING
        val label = if (allowCancel) R.string.start_live_cancel else R.string.start_live_connecting
        startLiveButton.showButtonState(label, enabled = allowCancel)
        val config = PusherInfo(liveID = liveID, liveName = getString(R.string.start_live_default_title))
        pusher.startPush(config)
    }

    private fun stopLive(pushEnded: Boolean = false) {
        if (phase == Phase.IDLE || phase == Phase.FAILED) return
        if (phase == Phase.LIVE) willStopLive()
        pushScope.cancel()
        pusher.removeListener(listener)
        capture.reset()
        if (!pushEnded && (phase == Phase.STARTING || phase == Phase.LIVE)) {
            pusher.stopPush()
        }
        devices.closeLocalCamera()
        devices.closeLocalMicrophone()
        pusher.release()
        screen.hideStage()
        dismissConfirmation()
        phase = Phase.FAILED
        startLiveButton.showButtonState(R.string.common_retry)
    }

    private fun observePusher(scope: CoroutineScope) {
        val state = pusher.state
        scope.launch {
            combine(state.networkState, state.pusherInfo) { network, info ->
                network == PusherConnectState.CONNECTED && info.liveID == liveID
            }.collect { connected ->
                if (connected && phase == Phase.STARTING) {
                    phase = Phase.LIVE
                    didStartLive()
                }
            }
        }
        listener = object : PusherListener() {
            override fun pusherError(code: PusherCode, message: String) {
                if (code == PusherCode.OK) return
                scope.launch {
                    val error = getString(R.string.start_live_failed, code.code, message)
                    if (phase == Phase.STARTING && code != PusherCode.ERROR_UPDATE_CONFIG_REQUEST_FAILED) {
                        handlePushEnded(error)
                    } else {
                        showMessage(error)
                    }
                }
            }

            override fun kickedOut(reason: KickedOutReason, message: String) {
                scope.launch { handlePushEnded(message) }
            }

            override fun liveEnded(reason: EndedReason, summary: PusherSummary?) {
                scope.launch { handlePushEnded(getString(R.string.start_live_connection_failed)) }
            }
        }
        pusher.addListener(listener)
    }

    private fun handlePushEnded(reason: String) {
        if (phase != Phase.STARTING && phase != Phase.LIVE) return
        val wasLive = phase == Phase.LIVE
        stopLive(pushEnded = true)
        if (wasLive) finish() else showMessage(reason.ifEmpty { getString(R.string.start_live_connection_failed) })
    }

    protected open fun didPreparePreview() {
        startLiveButton.showButtonState(R.string.start_live_start)
    }

    protected open fun didStartLive() {
        startLiveButton.showButtonState(R.string.start_live_end)
    }

    protected open fun willStopLive() {}

    private fun handleStartLiveButtonClick() {
        when (phase) {
            Phase.READY -> startLive()
            Phase.STARTING, Phase.LIVE -> confirmStopLive()
            Phase.FAILED -> startPreview()
            else -> Unit
        }
    }

    private fun confirmStopLive() {
        val cancel = phase == Phase.STARTING
        val title = if (cancel) R.string.start_live_cancel_title else R.string.start_live_end_title
        val action = if (cancel) R.string.start_live_cancel else R.string.start_live_end
        confirmAction(getString(title), action, ::finish)
    }

    override fun handleBack() {
        if (phase == Phase.STARTING || phase == Phase.LIVE) confirmStopLive() else finish()
    }

    final override fun closeExample() = stopLive()
}
