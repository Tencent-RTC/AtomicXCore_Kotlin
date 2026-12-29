package io.trtc.liveexample.Advanced.CoHost

import io.trtc.liveexample.Common.Channel.LiveHostActivity
import io.trtc.liveexample.Common.Lifecycle.completion
import io.trtc.liveexample.Common.UI.HostInteractionView
import io.trtc.liveexample.Common.liveIdError
import io.trtc.liveexample.R
import io.trtc.tuikit.atomicxcore.api.live.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

/** A successful invitation still needs a matching remote seat. */
internal open class CoHostActivity : LiveHostActivity() {
    private enum class Phase { IDLE, INVITING, INCOMING, JOINING, CONNECTED }

    protected lateinit var panel: HostInteractionView
        private set
    private lateinit var coHost: CoHostStore
    private lateinit var listener: CoHostListener
    private var phase = Phase.IDLE
    private var targetRoom = ""
    private var operation: Any? = null

    protected val remoteHost: SeatUserInfo?
        get() = coHost.coHostState.connected.value.firstOrNull {
            it.liveID.isNotEmpty() && it.liveID != liveID && it.userID.isNotEmpty() &&
                (targetRoom.isEmpty() || it.liveID == targetRoom)
        }

    override fun onLiveStarted() {
        panel = HostInteractionView(controls)
        coHost = CoHostStore.create(liveID)
        listener = connectionListener(liveScope)
        coHost.addCoHostListener(listener)
        showConnection(Phase.IDLE)
        val state = coHost.coHostState
        liveScope.launch {
            merge(state.connected, state.applicant).collect {
                val applicant = state.applicant.value
                val host = remoteHost
                if (host != null && phase != Phase.CONNECTED) {
                    targetRoom = host.liveID
                    showConnection(Phase.CONNECTED)
                } else if (host == null && phase == Phase.CONNECTED) {
                    onHostDisconnected()
                    showConnection(Phase.IDLE)
                } else if (phase == Phase.IDLE && operation == null && !applicant?.liveID.isNullOrEmpty()) {
                    targetRoom = applicant.liveID
                    showConnection(Phase.INCOMING)
                }
            }
        }
    }

    private fun requestHostConnection() {
        val room = panel.targetRoom
        liveIdError(room)?.let { return showMessage(getString(it)) }
        if (room == liveID) return showMessage(getString(R.string.co_host_self))
        if (phase != Phase.IDLE || coHost.coHostState.applicant.value != null || remoteHost != null) return
        targetRoom = room
        phase = Phase.INVITING
        coHost.requestHostConnection(
            room, CoHostLayoutTemplate.HOST_VIDEO_LANDSCAPE_FIXED_2_SEATS,
            timeout = 15, extraInfo = null, completion = connectionResult(Phase.INVITING),
        )
    }

    private fun respondToConnection(accept: Boolean) {
        if (coHost.coHostState.applicant.value?.liveID != targetRoom || remoteHost != null) return
        if (accept) coHost.acceptHostConnection(targetRoom, connectionResult(Phase.JOINING))
        else coHost.rejectHostConnection(targetRoom, connectionResult(Phase.IDLE))
    }

    private fun cancelHostConnection() {
        if (remoteHost != null) return
        phase = Phase.IDLE
        coHost.cancelHostConnection(targetRoom, connectionResult(Phase.IDLE))
    }

    protected fun exitHostConnection() {
        if (remoteHost != null && operation == null) coHost.exitHostConnection(connectionResult(null))
    }

    private fun connectionResult(next: Phase?) = liveScope.run {
        val request = Any()
        operation = request
        panel.show(getString(R.string.host_working))
        showMessage(null)
        completion(
            onFailure = { code, desc ->
                if (operation === request) {
                    showConnection(if (remoteHost == null) Phase.IDLE else Phase.CONNECTED)
                    showError(code, desc)
                }
            },
            onSuccess = { if (operation === request && next != null) showConnection(next) },
        )
    }

    private fun connectionListener(scope: CoroutineScope) = object : CoHostListener() {
        override fun onCoHostRequestAccepted(invitee: SeatUserInfo) {
            scope.launch {
                if (phase == Phase.INVITING && targetRoom == invitee.liveID) showConnection(Phase.JOINING)
            }
        }

        override fun onCoHostRequestRejected(invitee: SeatUserInfo) {
            scope.launch {
                if (phase == Phase.INVITING && targetRoom == invitee.liveID) {
                    showConnection(Phase.IDLE, R.string.host_declined)
                }
            }
        }

        override fun onCoHostRequestCancelled(inviter: SeatUserInfo, invitee: SeatUserInfo?) {
            scope.launch {
                if (phase == Phase.INCOMING && targetRoom == inviter.liveID) {
                    showConnection(Phase.IDLE, R.string.host_cancelled)
                }
            }
        }

        override fun onCoHostRequestTimeout(inviter: SeatUserInfo, invitee: SeatUserInfo) {
            scope.launch {
                if (phase == Phase.INVITING && targetRoom == invitee.liveID ||
                    phase == Phase.INCOMING && targetRoom == inviter.liveID
                ) showConnection(Phase.IDLE, R.string.host_timeout)
            }
        }
    }

    override fun onLiveStopping() {
        coHost.removeCoHostListener(listener)
        when {
            remoteHost != null && operation == null -> coHost.exitHostConnection(null)
            phase == Phase.INVITING -> coHost.cancelHostConnection(targetRoom, null)
            phase == Phase.INCOMING && operation == null -> coHost.rejectHostConnection(targetRoom, null)
        }
        operation = null
        targetRoom = ""
        phase = Phase.IDLE
    }

    protected open fun onHostDisconnected() {}

    protected open fun refreshConnectedControls() {
        panel.show(getString(R.string.co_host_connected, targetRoom), R.string.co_host_disconnect) {
            exitHostConnection()
        }
    }

    private fun showConnection(next: Phase, notice: Int? = null) {
        operation = null
        phase = next
        screen.showMessage(notice?.let { getString(it) }, isError = false)
        when (next) {
            Phase.IDLE -> {
                targetRoom = ""
                panel.show(null, R.string.co_host_invite) { requestHostConnection() }
            }
            Phase.INVITING -> panel.show(getString(R.string.host_waiting, targetRoom), R.string.co_host_cancel) {
                cancelHostConnection()
            }
            Phase.INCOMING -> panel.show(
                getString(R.string.co_host_invited, targetRoom),
                R.string.co_host_accept, R.string.co_host_reject, ::respondToConnection,
            )
            Phase.JOINING -> panel.show(getString(R.string.start_live_connecting))
            Phase.CONNECTED -> refreshConnectedControls()
        }
    }
}
