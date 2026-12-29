package io.trtc.liveexample.Common.Channel

import androidx.core.view.descendants
import androidx.core.view.isVisible
import io.trtc.liveexample.Common.ExampleActivity
import io.trtc.liveexample.Common.Lifecycle.childScope
import io.trtc.liveexample.Common.Lifecycle.completion
import io.trtc.liveexample.Common.UI.showButtonState
import io.trtc.liveexample.R
import io.trtc.tuikit.atomicxcore.api.live.AtomicPlayer
import io.trtc.tuikit.atomicxcore.api.live.PlayerCode
import io.trtc.tuikit.atomicxcore.api.live.PlayerListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Join for interaction only. The channel owns its subscriptions until leaveChannel. */
internal abstract class LiveChannelActivity : ExampleActivity() {
    private val joinButton get() = screen.entryButton
    protected var liveID = ""
        private set
    protected var player: AtomicPlayer? = null
        private set
    protected lateinit var channelScope: CoroutineScope
        private set
    protected open val enterRoomTitle = R.string.channel_enter
    private lateinit var listener: PlayerListener

    override fun setupExample() {
        screen.liveID.isVisible = true
        joinButton.setOnClickListener { joinChannel() }
        showRoomEntry(joining = false)
    }

    private fun joinChannel() {
        if (player != null) return
        val liveID = screen.validatedLiveID() ?: return
        showRoomEntry(joining = true)
        val current = AtomicPlayer()
        player = current
        channelScope = pageScope.childScope()
        observeRoomEvents(current, channelScope)
        current.joinChannel(liveID, channelScope.completion(
            onFailure = { code, desc -> leaveChannel(getString(R.string.channel_join_failed, code, desc)) },
            onSuccess = {
                this.liveID = liveID
                screen.entry.isVisible = false
                controls.isVisible = true
                didJoinChannel(liveID)
            },
        ))
    }

    protected abstract fun didJoinChannel(liveID: String)
    protected open fun willLeaveChannel() {}

    private fun observeRoomEvents(current: AtomicPlayer, scope: CoroutineScope) {
        listener = object : PlayerListener() {
            override fun liveEnded(reason: EndedReason) {
                val byHost = reason == EndedReason.ENDED_BY_HOST
                val message = if (byHost) R.string.live_ended_by_host else R.string.live_ended_by_server
                scope.launch { leaveChannel(getString(message)) }
            }

            override fun kickedOut(reason: KickedOutReason, message: String) {
                scope.launch { leaveChannel(message.ifEmpty { getString(R.string.channel_left) }) }
            }

            override fun playerError(code: PlayerCode, message: String) {
                scope.launch { leaveChannel(getString(R.string.channel_error, code.code, message)) }
            }
        }
        current.addListener(listener)
    }

    private fun leaveChannel(reason: String? = null) {
        val current = player ?: return
        channelScope.cancel()
        current.removeListener(listener)
        if (liveID.isNotEmpty()) willLeaveChannel()
        liveID = ""
        current.leaveChannel()
        player = null
        screen.hideStage()
        controls.removeAllViews()
        showRoomEntry(joining = false)
        showMessage(reason)
    }

    private fun showRoomEntry(joining: Boolean) {
        controls.isVisible = false
        screen.entry.isVisible = true
        screen.entry.descendants.forEach { it.isEnabled = !joining }
        joinButton.showButtonState(if (joining) R.string.channel_joining else enterRoomTitle, enabled = !joining)
    }

    final override fun closeExample() = leaveChannel()
}
