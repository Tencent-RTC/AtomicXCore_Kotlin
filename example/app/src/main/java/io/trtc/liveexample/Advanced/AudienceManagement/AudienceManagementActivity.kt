package io.trtc.liveexample.Advanced.AudienceManagement

import android.widget.Button
import android.widget.TextView
import io.trtc.liveexample.Common.Channel.LiveHostActivity
import io.trtc.liveexample.Common.Lifecycle.completion
import io.trtc.liveexample.Common.UI.LiveMemberListDialog
import io.trtc.liveexample.Common.UI.LiveMemberListDialog.Action
import io.trtc.liveexample.Common.UI.LiveMemberListDialog.Member
import io.trtc.liveexample.Common.UI.addButton
import io.trtc.liveexample.Common.UI.addLabel
import io.trtc.liveexample.R
import io.trtc.tuikit.atomicxcore.api.CompletionHandler
import io.trtc.tuikit.atomicxcore.api.live.LiveAudienceListener
import io.trtc.tuikit.atomicxcore.api.live.LiveAudienceStore
import io.trtc.tuikit.atomicxcore.api.live.LiveUserInfo
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

internal class AudienceManagementActivity : LiveHostActivity() {
    private lateinit var audience: LiveAudienceStore
    private val state get() = audience.liveAudienceState
    private lateinit var audienceButton: Button
    private lateinit var latestEvent: TextView
    private val members by lazy { LiveMemberListDialog(this) }
    private var busy = false

    private val listener = object : LiveAudienceListener() {
        override fun onAudienceJoined(audience: LiveUserInfo) = showAudienceEvent(audience, R.string.audience_joined)
        override fun onAudienceLeft(audience: LiveUserInfo) = showAudienceEvent(audience, R.string.audience_left)
    }

    override fun onLiveStarted() {
        audienceButton = controls.addButton(R.string.audience_list, ::showAudienceList)
        latestEvent = controls.addLabel()
        audience = LiveAudienceStore.create(liveID)
        audience.addLiveAudienceListener(listener)
        // The SDK fetches the initial list. Only a manual refresh makes another request.
        liveScope.launch {
            merge(state.audienceCount, state.audienceList, state.messageBannedUserList).collect {
                audienceButton.text = getString(R.string.audience_count, state.audienceCount.value)
                members.refresh(actionsEnabled = !busy)
            }
        }
    }

    private fun fetchAudienceList() {
        if (busy) return
        audience.fetchAudienceList(beginAudienceAction())
    }

    private fun disableSendMessage(userID: String, isDisable: Boolean) {
        if (!canManage(userID)) return
        val muted = state.messageBannedUserList.value.any { it.userID == userID }
        if (muted != isDisable) {
            audience.disableSendMessage(userID, isDisable, beginAudienceAction())
        }
    }

    private fun showKickConfirmation(userID: String) {
        if (!canManage(userID)) return
        confirmAction(getString(R.string.audience_kick_confirm, userID), R.string.audience_kick) {
            kickUserOutOfRoom(userID)
        }
    }

    private fun kickUserOutOfRoom(userID: String) {
        if (canManage(userID)) audience.kickUserOutOfRoom(userID, beginAudienceAction())
    }

    private fun canManage(userID: String) =
        !busy && userID.isNotBlank() && userID != this.userID && state.audienceList.value.any { it.userID == userID }

    private fun beginAudienceAction(): CompletionHandler {
        setActionInProgress(true)
        return liveScope.completion(
            onFailure = { code, desc ->
                setActionInProgress(false)
                val error = getString(R.string.common_sdk_error, code, desc)
                if (!members.showMessage(error)) showMessage(error)
            },
            onSuccess = { setActionInProgress(false) },
        )
    }

    private fun setActionInProgress(active: Boolean) {
        busy = active
        audienceButton.isEnabled = !active
        members.refresh(actionsEnabled = !active)
        if (active) {
            members.showMessage(null)
            showMessage(null)
        }
    }

    private fun showAudienceEvent(viewer: LiveUserInfo, message: Int) {
        liveScope.launch {
            val name = viewer.userName.ifEmpty { viewer.userID }
            latestEvent.text = getString(message, name)
        }
    }

    private fun showAudienceList() {
        if (busy) return
        val refresh = Action(R.string.common_refresh, onClick = ::fetchAudienceList)
        members.show(R.string.audience_list, refresh) {
            val muted = state.messageBannedUserList.value.mapTo(mutableSetOf()) { it.userID }
            state.audienceList.value.filter { it.userID.isNotBlank() && it.userID != userID }.map { viewer ->
                val id = viewer.userID
                val disable = id !in muted
                val label = if (disable) R.string.audience_mute else R.string.audience_unmute
                val mute = Action(label) { disableSendMessage(id, disable) }
                val kick = Action(R.string.audience_kick) { showKickConfirmation(id) }
                Member(id, viewer.userName, listOf(mute, kick))
            }
        }
    }

    override fun onLiveStopping() {
        audience.removeLiveAudienceListener(listener)
        members.dismiss()
    }
}
