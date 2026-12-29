package io.trtc.liveexample.Advanced.Like

import android.os.SystemClock
import android.widget.Button
import io.trtc.liveexample.Common.Channel.LiveChannelActivity
import io.trtc.liveexample.Common.Lifecycle.completion
import io.trtc.liveexample.Common.UI.addButton
import io.trtc.liveexample.Common.UI.addLabel
import io.trtc.liveexample.R
import io.trtc.tuikit.atomicxcore.api.live.LikeListener
import io.trtc.tuikit.atomicxcore.api.live.LikeStore
import io.trtc.tuikit.atomicxcore.api.live.LiveUserInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal class LikeActivity : LiveChannelActivity() {
    private lateinit var store: LikeStore
    private lateinit var listener: LikeListener
    private lateinit var likeButton: Button
    private var pendingLikes = 0
    private var batchActive = false

    override fun didJoinChannel(liveID: String) {
        store = LikeStore.create(liveID)
        val total = controls.addLabel().apply { textSize = 26f }
        likeButton = controls.addButton(R.string.like_send, ::handleLikeButtonClick)
        val latest = controls.addLabel()
        val scope = channelScope
        scope.launch {
            store.likeState.totalLikeCount.collect { count ->
                total.text = getString(R.string.like_total, count)
            }
        }
        val roomID = liveID
        listener = object : LikeListener() {
            override fun onReceiveLikesMessage(liveID: String, totalLikesReceived: Long, sender: LiveUserInfo) {
                if (liveID != roomID) return
                scope.launch {
                    val name = sender.userName.ifEmpty { sender.userID }
                    latest.text = if (name.isEmpty()) getString(R.string.like_unknown)
                        else getString(R.string.like_received, name)
                }
            }
        }
        store.addLikeListener(listener)
    }

    private fun handleLikeButtonClick() {
        pendingLikes++
        likeButton.text = getString(R.string.like_pending, pendingLikes)
        sendPendingLikes()
    }

    private fun sendPendingLikes() {
        if (batchActive || pendingLikes == 0) return
        batchActive = true
        channelScope.launch {
            delay(nextSendTime - SystemClock.elapsedRealtime())
            val count = pendingLikes
            pendingLikes = 0
            likeButton.setText(R.string.like_send)
            nextSendTime = SystemClock.elapsedRealtime() + 6_000
            store.sendLike(count, channelScope.completion(
                onFailure = { code, desc -> finishBatch(getString(R.string.like_failed, code, desc)) },
                onSuccess = { finishBatch(null) },
            ))
        }
    }

    private fun finishBatch(error: String?) {
        batchActive = false
        showMessage(error)
        sendPendingLikes()
    }

    override fun willLeaveChannel() {
        store.removeLikeListener(listener)
        pendingLikes = 0
        batchActive = false
    }

    private companion object {
        // The SDK limit applies across rooms. Only the next permitted time is shared.
        var nextSendTime = 0L
    }
}
