package io.trtc.liveexample.Basic.CoGuestHost

import android.widget.Button
import androidx.core.view.isVisible
import io.trtc.liveexample.Common.Channel.LiveHostActivity
import io.trtc.liveexample.Common.Lifecycle.completion
import io.trtc.liveexample.Common.UI.LiveMemberListDialog
import io.trtc.liveexample.Common.UI.LiveMemberListDialog.Action
import io.trtc.liveexample.Common.UI.LiveMemberListDialog.Member
import io.trtc.liveexample.Common.UI.SelectionButton
import io.trtc.liveexample.Common.UI.addButton
import io.trtc.liveexample.Common.UI.showButtonState
import io.trtc.liveexample.R
import io.trtc.tuikit.atomicxcore.api.live.*
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

internal class HostCoGuestManagementActivity : LiveHostActivity() {
    private val configurationButton get() = screen.entryButton
    private lateinit var guest: CoGuestStore
    private lateinit var seats: LiveSeatStore
    private val currentLive get() = LiveListStore.shared().liveState.currentLive
    private val resolvedApplicants = mutableSetOf<String>()
    private var busy = false
    private lateinit var layout: SelectionButton
    private lateinit var requestsButton: Button
    private lateinit var membersButton: Button
    private val members by lazy { LiveMemberListDialog(this) }

    override fun onLiveStarted() {
        guest = CoGuestStore.create(liveID)
        seats = LiveSeatStore.create(liveID)
        configurationButton.setOnClickListener { setSeatMode() }
        setSeatMode()
    }

    private fun setSeatMode() {
        showMessage(null)
        configurationButton.showButtonState(R.string.management_configuring, enabled = false)
        seats.setSeatMode(SeatMode.APPLY, liveScope.completion(
            onFailure = ::showConfigurationError,
            onSuccess = {
                guest.setLayoutTemplate(CoGuestLayoutTemplate.dynamicLayout, liveScope.completion(
                    onFailure = ::showConfigurationError,
                    onSuccess = ::observeCoGuestState,
                ))
            },
        ))
    }

    private fun showConfigurationError(code: Int, desc: String) {
        showError(code, desc)
        configurationButton.showButtonState(R.string.common_retry)
    }

    private val connectedGuests: List<SeatUserInfo>
        get() = guest.coGuestState.connected.value.filter {
            (it.liveID.isEmpty() || it.liveID == liveID) && it.role != Role.OWNER &&
                it.userID.isNotBlank() && it.userID != userID
        }.distinctBy { it.userID }

    private val applicants: List<LiveUserInfo>
        get() {
            val excluded = connectedGuests.mapTo(mutableSetOf()) { it.userID }
            excluded.add(userID)
            excluded.addAll(resolvedApplicants)
            return guest.coGuestState.applicants.value.filter { it.userID.isNotBlank() && excluded.add(it.userID) }
        }

    private fun replyToApplication(userID: String, accept: Boolean) {
        if (busy || applicants.none { it.userID == userID }) return
        if (accept && isFull) return refreshGuestControls()

        setActionInProgress(true)
        val completion = createSeatActionCallback { resolvedApplicants.add(userID) }
        if (accept) guest.acceptApplication(userID, completion)
        else guest.rejectApplication(userID, completion)
    }

    private fun setRemoteMicrophoneMuted(userID: String, muted: Boolean) {
        if (busy || connectedGuests.firstOrNull { it.userID == userID }?.allowOpenMicrophone != muted) return
        setActionInProgress(true)
        if (muted) {
            seats.closeRemoteMicrophone(userID, createSeatActionCallback())
        } else {
            seats.openRemoteMicrophone(userID, DeviceControlPolicy.UNLOCK_ONLY, createSeatActionCallback())
        }
    }

    private fun confirmDisconnect(userID: String? = null) {
        val ids = if (userID == null) connectedGuests.map { it.userID } else listOf(userID)
        if (ids.isEmpty() || busy) return
        val message = if (userID == null) {
            getString(R.string.management_confirm_all, ids.size)
        } else {
            getString(R.string.management_confirm_remove, userID)
        }
        val action = if (userID == null) R.string.management_disconnect_all else R.string.management_remove
        confirmAction(message, action) {
            if (!busy) {
                setActionInProgress(true)
                kickGuestsOutOfSeat(ids)
            }
        }
    }

    // Limit the operation to the confirmed IDs. A new guest must keep their seat.
    private fun kickGuestsOutOfSeat(ids: List<String>) {
        val connected = connectedGuests.map { it.userID }
        val remaining = ids.dropWhile { it !in connected }
        val userID = remaining.firstOrNull() ?: return setActionInProgress(false)
        seats.kickUserOutOfSeat(userID, liveScope.completion(
            onFailure = ::handleSeatFailure,
            onSuccess = { kickGuestsOutOfSeat(remaining.drop(1)) },
        ))
    }

    private data class Layout(
        val seatTemplate: SeatLayoutTemplate,
        val template: CoGuestLayoutTemplate,
        val capacity: Int,
        val label: Int,
    )

    // Capacity excludes the host. The SDK checks layouts unknown to this example.
    private val layouts = listOf(
        Layout(
            SeatLayoutTemplate.VideoDynamicGrid9Seats, CoGuestLayoutTemplate.dynamicLayout,
            capacity = 8, label = R.string.layout_dynamic,
        ),
        Layout(
            SeatLayoutTemplate.VideoDynamicFloat7Seats, CoGuestLayoutTemplate.floatLayout,
            capacity = 6, label = R.string.layout_float,
        ),
        Layout(
            SeatLayoutTemplate.VideoFixedFloat7Seats, CoGuestLayoutTemplate.columnLayout,
            capacity = 6, label = R.string.layout_column,
        ),
        Layout(
            SeatLayoutTemplate.VideoFixedGrid9Seats, CoGuestLayoutTemplate.gridLayout,
            capacity = 8, label = R.string.layout_grid,
        ),
    )

    private val currentLayout: Layout?
        get() {
            val room = currentLive.value
            return layouts.firstOrNull { room.liveID == liveID && it.seatTemplate == room.seatTemplate }
        }

    private val isFull get() = currentLayout?.let { connectedGuests.size >= it.capacity } ?: false

    private fun setLayoutTemplate(option: Layout) {
        if (busy || currentLayout == option) return
        if (connectedGuests.size > option.capacity) {
            return showMessage(getString(R.string.management_capacity, option.capacity))
        }
        setActionInProgress(true)
        guest.setLayoutTemplate(option.template, createSeatActionCallback())
    }

    private fun observeCoGuestState() {
        configurationButton.isVisible = false
        layout = SelectionButton(controls, R.string.management_layout, layouts.map { it.label }) {
            setLayoutTemplate(layouts[it])
        }
        requestsButton = controls.addButton(R.string.management_requests, ::showRequests)
        membersButton = controls.addButton(R.string.management_members, ::showMembers)
        guest.addHostListener(hostListener)
        val state = guest.coGuestState
        liveScope.launch {
            merge(state.applicants, state.connected, currentLive).collect {
                resolvedApplicants.retainAll(state.applicants.value.map { it.userID }.toSet())
                refreshGuestControls()
            }
        }
        refreshGuestControls()
    }

    // Host events can arrive before the corresponding change in the applicant list.
    private val hostListener = object : HostListener() {
        override fun onGuestApplicationReceived(guestUser: LiveUserInfo) {
            liveScope.launch {
                resolvedApplicants.remove(guestUser.userID)
                refreshGuestControls()
            }
        }

        override fun onGuestApplicationCancelled(guestUser: LiveUserInfo) {
            markApplicationResolved(guestUser.userID)
        }

        override fun onGuestApplicationProcessedByOtherHost(guestUser: LiveUserInfo, hostUser: LiveUserInfo) {
            markApplicationResolved(guestUser.userID)
        }
    }

    private fun markApplicationResolved(userID: String) {
        liveScope.launch {
            resolvedApplicants.add(userID)
            refreshGuestControls()
        }
    }

    private fun createSeatActionCallback(onSuccess: () -> Unit = {}) = liveScope.completion(
        onFailure = ::handleSeatFailure,
        onSuccess = {
            onSuccess()
            setActionInProgress(false)
        },
    )

    private fun handleSeatFailure(code: Int, desc: String) {
        setActionInProgress(false)
        showActionError(getString(R.string.common_sdk_error, code, desc))
    }

    private fun showActionError(message: String) {
        if (!members.showMessage(message)) showMessage(message)
    }

    private fun setActionInProgress(active: Boolean) {
        busy = active
        if (active) {
            showMessage(null)
            members.showMessage(null)
        }
        refreshGuestControls()
    }

    private fun refreshGuestControls() {
        layout.showSelection(layouts.indexOf(currentLayout), enabled = !busy)
        requestsButton.text = getString(R.string.management_request_count, applicants.size)
        membersButton.text = getString(R.string.management_member_count, connectedGuests.size)
        requestsButton.isEnabled = !busy
        membersButton.isEnabled = !busy
        members.refresh(actionsEnabled = !busy)
    }

    private fun showRequests() {
        members.show(R.string.management_requests) {
            val canAccept = !isFull
            members.showHint(if (canAccept) null else R.string.management_full)
            applicants.map { user ->
                val accept = Action(R.string.management_accept, canAccept) { replyToApplication(user.userID, true) }
                val reject = Action(R.string.management_reject) { replyToApplication(user.userID, false) }
                Member(user.userID, user.userName, listOf(accept, reject))
            }
        }
    }

    private fun showMembers() {
        val disconnectAll = Action(R.string.management_disconnect_all) { confirmDisconnect() }
        members.show(R.string.management_members, disconnectAll) {
            connectedGuests.map { user ->
                val id = user.userID
                val mute = user.allowOpenMicrophone
                val label = if (mute) R.string.management_mute else R.string.management_unlock
                val microphone = Action(label) { setRemoteMicrophoneMuted(id, mute) }
                val remove = Action(R.string.management_remove) { confirmDisconnect(id) }
                Member(id, user.userName, listOf(microphone, remove))
            }
        }
    }

    override fun onLiveStopping() {
        if (!::layout.isInitialized) return
        guest.removeHostListener(hostListener)
        layout.dismiss()
        members.dismiss()
    }
}
