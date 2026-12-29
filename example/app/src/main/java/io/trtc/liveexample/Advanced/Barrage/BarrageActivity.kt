package io.trtc.liveexample.Advanced.Barrage

import android.icu.text.BreakIterator
import io.trtc.liveexample.Common.Channel.LiveChannelActivity
import io.trtc.liveexample.Common.Lifecycle.completion
import io.trtc.liveexample.Common.UI.CommentPanelView
import io.trtc.liveexample.R
import io.trtc.tuikit.atomicxcore.api.barrage.BarrageStore
import io.trtc.tuikit.atomicxcore.api.barrage.BarrageType
import io.trtc.tuikit.atomicxcore.api.live.LiveAudienceStore
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

internal class BarrageActivity : LiveChannelActivity() {
    private lateinit var barrage: BarrageStore
    private lateinit var audience: LiveAudienceStore
    private lateinit var panel: CommentPanelView

    private val isMuted: Boolean
        get() = barrage.barrageState.isMessageDisable.value ||
            audience.liveAudienceState.messageBannedUserList.value.any { it.userID == userID }

    override fun didJoinChannel(liveID: String) {
        barrage = BarrageStore.create(liveID)
        audience = LiveAudienceStore.create(liveID)
        panel = CommentPanelView(screen, ::sendTextMessage)

        val state = barrage.barrageState
        channelScope.launch {
            state.messageList.collect { messages ->
                val comments = messages.filter {
                    it.messageType == BarrageType.TEXT && (it.liveID.isEmpty() || it.liveID == liveID)
                }.takeLast(100).map {
                    val name = it.sender.userName.ifEmpty { it.sender.userID }
                    CommentPanelView.Comment(name, it.textContent)
                }
                panel.showComments(comments)
            }
        }
        channelScope.launch {
            val banned = audience.liveAudienceState.messageBannedUserList
            combine(state.isMessageDisable, banned) { _, _ -> isMuted }.collect(panel::setMuted)
        }
    }

    private fun sendTextMessage(draft: String) {
        if (isMuted) return panel.setMuted(true)
        val text = draft.trim()
        val characters = BreakIterator.getCharacterInstance().apply { setText(text) }
        if (text.isEmpty() || characters.next(201) != BreakIterator.DONE) {
            return showMessage(getString(R.string.barrage_invalid_text))
        }

        showMessage(null)
        panel.showSending()
        barrage.sendTextMessage(text, null, channelScope.completion(
            onFailure = { code, desc ->
                panel.finishSending()
                showMessage(getString(R.string.barrage_failed, code, desc))
            },
            onSuccess = { panel.finishSending(draft) },
        ))
    }

    override fun willLeaveChannel() {
        panel.clearDraft()
    }
}
