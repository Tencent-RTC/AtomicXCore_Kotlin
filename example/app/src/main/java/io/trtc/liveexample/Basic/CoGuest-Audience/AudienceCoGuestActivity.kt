package io.trtc.liveexample.Basic.CoGuestAudience

import android.widget.Button
import io.trtc.liveexample.Common.Channel.LiveChannelActivity
import io.trtc.liveexample.Common.Devices.CaptureSession
import io.trtc.liveexample.Common.Lifecycle.completion
import io.trtc.liveexample.Common.Permissions.Capture
import io.trtc.liveexample.Common.Permissions.Capture.CAMERA
import io.trtc.liveexample.Common.Permissions.Capture.MIC
import io.trtc.liveexample.Common.UI.CaptureControlsView
import io.trtc.liveexample.Common.UI.addButton
import io.trtc.liveexample.Common.UI.showButtonState
import io.trtc.liveexample.R
import io.trtc.tuikit.atomicxcore.api.device.DeviceStatus
import io.trtc.tuikit.atomicxcore.api.device.DeviceStore
import io.trtc.tuikit.atomicxcore.api.live.*
import io.trtc.tuikit.atomicxcore.api.view.AtomicLiveView
import io.trtc.tuikit.atomicxcore.api.view.AtomicLiveViewType
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

internal class AudienceCoGuestActivity : LiveChannelActivity() {
    private enum class Phase(val title: Int, val enabled: Boolean = false) {
        READY(R.string.guest_apply, true),
        SENDING(R.string.guest_sending),
        WAITING(R.string.guest_cancel, true),
        CANCELLING(R.string.guest_cancelling),
        ACCEPTED(R.string.guest_connecting),
        CONNECTED(R.string.guest_leave, true),
        LEAVING(R.string.guest_leaving),
    }

    private var phase = Phase.READY
    private val awaitingReply
        get() = phase == Phase.SENDING || phase == Phase.WAITING || phase == Phase.CANCELLING
    private lateinit var guest: CoGuestStore
    private lateinit var seats: LiveSeatStore
    private lateinit var guestListener: GuestListener
    private lateinit var seatListener: LiveSeatListener
    private val devices by lazy { DeviceStore.shared() }
    private val capture = CaptureSession(this, ::showMessage, ::refreshDeviceControls)
    private lateinit var deviceControls: CaptureControlsView
    private lateinit var coGuestButton: Button
    private val localSeat: SeatUserInfo?
        get() = guest.coGuestState.connected.value.firstOrNull {
            it.userID == userID && (it.liveID.isEmpty() || it.liveID == liveID)
        }

    override fun didJoinChannel(liveID: String) {
        guest = CoGuestStore.create(liveID)
        seats = LiveSeatStore.create(liveID)
        deviceControls = CaptureControlsView(controls, ::toggleCamera, ::toggleMicrophone)
        coGuestButton = controls.addButton(R.string.guest_apply, ::handleCoGuestButtonClick)
        showPhase(Phase.READY)
        observeSeatEvents()
    }

    private fun handleCoGuestButtonClick() {
        when (phase) {
            Phase.READY -> applyForSeat()
            Phase.WAITING -> cancelApplication()
            Phase.CONNECTED -> disconnect()
            else -> Unit
        }
    }

    private fun applyForSeat() {
        showPhase(Phase.SENDING)
        guest.applyForSeat(
            seatIndex = -1,
            timeout = 60,
            extraInfo = null,
            completion = channelScope.completion(
                onFailure = { code, desc ->
                    if (phase == Phase.SENDING) {
                        showPhase(Phase.READY, getString(R.string.common_sdk_error, code, desc))
                    }
                },
                onSuccess = { if (phase == Phase.SENDING) showPhase(Phase.WAITING) },
            ),
        )
    }

    private fun cancelApplication() {
        showPhase(Phase.CANCELLING)
        guest.cancelApplication(channelScope.completion(
            onFailure = { code, desc ->
                if (phase == Phase.CANCELLING) {
                    showPhase(Phase.WAITING, getString(R.string.common_sdk_error, code, desc))
                }
            },
            onSuccess = { if (phase == Phase.CANCELLING) showPhase(Phase.READY) },
        ))
    }

    private fun disconnect() {
        showPhase(Phase.LEAVING)
        // A successful request is not a seat change. Wait until connected no longer contains us.
        guest.disconnect(channelScope.completion(onFailure = { code, desc ->
            if (phase == Phase.LEAVING && localSeat != null) {
                bindSeatVideoIfNeeded()
                showPhase(Phase.CONNECTED, getString(R.string.common_sdk_error, code, desc))
            }
        }))
    }

    private fun observeSeatEvents() {
        val scope = channelScope
        guestListener = object : GuestListener() {
            override fun onGuestApplicationResponded(isAccept: Boolean, hostUser: LiveUserInfo) {
                scope.launch {
                    if (!awaitingReply) return@launch
                    if (!isAccept) showPhase(Phase.READY, getString(R.string.guest_rejected))
                    else if (phase != Phase.CANCELLING) showPhase(Phase.ACCEPTED)
                }
            }

            override fun onGuestApplicationNoResponse(reason: NoResponseReason) {
                scope.launch {
                    if (!awaitingReply) return@launch
                    val timeout = reason == NoResponseReason.TIMEOUT
                    showPhase(Phase.READY, getString(if (timeout) R.string.guest_timeout else R.string.guest_already))
                }
            }
        }
        seatListener = object : LiveSeatListener() {
            override fun onLocalCameraClosedByAdmin() {
                scope.launch { closeDevice(CAMERA) }
            }

            override fun onLocalMicrophoneClosedByAdmin() {
                scope.launch { closeDevice(MIC) }
            }
        }
        guest.addGuestListener(guestListener)
        seats.addLiveSeatEventListener(seatListener)
        scope.launch { guest.coGuestState.connected.collect { handleLocalSeatChange() } }
        scope.launch {
            val state = devices.deviceState
            merge(state.cameraStatus, state.microphoneStatus).collect { refreshDeviceControls() }
        }
    }

    private fun handleLocalSeatChange() {
        val seat = localSeat
        if (seat == null) {
            if (phase != Phase.CONNECTED && phase != Phase.LEAVING) return
            stopSeatMedia()
            showPhase(Phase.READY, if (phase == Phase.CONNECTED) getString(R.string.guest_removed) else null)
            return
        }
        when (phase) {
            Phase.SENDING, Phase.WAITING, Phase.ACCEPTED -> {
                bindSeatVideoIfNeeded()
                showPhase(Phase.CONNECTED)
                val allowed = listOf(CAMERA, MIC).filter(::canOpen)
                if (allowed.isNotEmpty()) capture.requestAccess(*allowed.toTypedArray()) { granted ->
                    if (CAMERA in granted) openLocalCamera()
                    if (MIC in granted) openLocalMicrophone()
                }
            }
            Phase.READY, Phase.CANCELLING -> disconnect()
            Phase.CONNECTED, Phase.LEAVING -> {
                if (!seat.allowOpenCamera) closeDevice(CAMERA)
                if (!seat.allowOpenMicrophone) closeDevice(MIC)
                refreshDeviceControls()
            }
        }
    }

    private fun bindSeatVideoIfNeeded() {
        if (screen.hasStage) return
        val view = AtomicLiveView(this, null, 0, AtomicLiveViewType.PLAY_VIEW)
        screen.showStage(view, video = true)
        player?.setView(view)
    }

    private fun canOpen(device: Capture) = when (device) {
        CAMERA -> localSeat?.allowOpenCamera == true
        MIC -> localSeat?.allowOpenMicrophone == true
    }

    private fun toggleCamera() {
        if (phase != Phase.CONNECTED || capture.isBusy(CAMERA)) return
        if (capture.isRequested(CAMERA)) closeDevice(CAMERA)
        else if (canOpen(CAMERA)) capture.requestAccess(CAMERA) { if (CAMERA in it) openLocalCamera() }
    }

    private fun toggleMicrophone() {
        if (phase != Phase.CONNECTED || capture.isBusy(MIC)) return
        if (capture.isRequested(MIC)) closeDevice(MIC)
        else if (canOpen(MIC)) capture.requestAccess(MIC) { if (MIC in it) openLocalMicrophone() }
    }

    private fun openLocalCamera() {
        if (phase != Phase.CONNECTED || !canOpen(CAMERA)) return
        capture.requestOpen(CAMERA) { devices.openLocalCamera(true, it) }
    }

    private fun openLocalMicrophone() {
        if (phase != Phase.CONNECTED || !canOpen(MIC)) return
        capture.requestOpen(MIC, devices::openLocalMicrophone)
    }

    private fun closeDevice(device: Capture) {
        if (!capture.isRequested(device)) return
        capture.cancelOpen(device)
        if (device == CAMERA) devices.closeLocalCamera() else devices.closeLocalMicrophone()
    }

    private fun refreshDeviceControls() {
        deviceControls.setVisible(phase == Phase.CONNECTED)
        val state = devices.deviceState
        val cameraOn = state.cameraStatus.value == DeviceStatus.ON
        val micOn = state.microphoneStatus.value == DeviceStatus.ON
        deviceControls.showCamera(cameraOn, canOpen(CAMERA) && !capture.isBusy(CAMERA))
        deviceControls.showMicrophone(micOn, canOpen(MIC) && !capture.isBusy(MIC))
    }

    private fun showPhase(next: Phase, error: String? = null) {
        phase = next
        coGuestButton.showButtonState(next.title, enabled = next.enabled)
        val hint = if (next == Phase.WAITING) getString(R.string.guest_waiting) else null
        screen.showMessage(error ?: hint, isError = error != null)
        refreshDeviceControls()
    }

    private fun stopSeatMedia() {
        capture.reset()
        devices.closeLocalCamera()
        devices.closeLocalMicrophone()
        screen.hideStage()
    }

    override fun onBackground() { player?.setVolume(0) }
    override fun onForeground() { player?.setVolume(100) }

    override fun willLeaveChannel() {
        guest.removeGuestListener(guestListener)
        seats.removeLiveSeatEventListener(seatListener)
        if (phase == Phase.SENDING || phase == Phase.WAITING) guest.cancelApplication(null)
        if (phase == Phase.CONNECTED || phase == Phase.ACCEPTED) guest.disconnect(null)
        if (phase == Phase.CONNECTED || phase == Phase.LEAVING) stopSeatMedia()
    }
}
