package io.trtc.liveexample.Basic.WatchLive

import androidx.core.view.isVisible
import io.trtc.liveexample.Common.ExampleActivity
import io.trtc.liveexample.Common.UI.showButtonState
import io.trtc.liveexample.R
import io.trtc.tuikit.atomicxcore.api.live.AtomicPlayer
import io.trtc.tuikit.atomicxcore.api.live.PlayerCode
import io.trtc.tuikit.atomicxcore.api.live.PlayerListener
import io.trtc.tuikit.atomicxcore.api.live.PlayerPlaybackStatus
import io.trtc.tuikit.atomicxcore.api.view.AtomicLiveView
import io.trtc.tuikit.atomicxcore.api.view.AtomicLiveViewType
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class WatchLiveActivity : ExampleActivity() {
    private val playButton get() = screen.entryButton
    private var player: AtomicPlayer? = null
    private var playback: Job? = null
    private lateinit var listener: PlayerListener

    override fun setupExample() {
        screen.liveID.isVisible = true
        playButton.showButtonState(R.string.play_start)
        playButton.setOnClickListener { handlePlayButtonClick() }
    }

    private fun handlePlayButtonClick() {
        if (player != null) {
            stopPlay()
        } else {
            val liveID = screen.validatedLiveID() ?: return
            val liveView = AtomicLiveView(this, null, 0, AtomicLiveViewType.PLAY_VIEW)
            screen.showStage(liveView, video = true)
            screen.liveID.isEnabled = false
            playButton.showButtonState(R.string.play_stop)
            startPlay(liveID, liveView)
        }
    }

    private fun startPlay(liveID: String, liveView: AtomicLiveView) {
        val current = AtomicPlayer()
        player = current
        current.setView(liveView)
        observePlayer(current)
        current.startPlay("livekit://liveid=$liveID")
    }

    private fun stopPlay(reason: String? = null) {
        val current = player ?: return
        player = null
        playback?.cancel()
        current.removeListener(listener)
        current.stopPlay()
        resetPlaybackUI(reason)
    }

    private fun resetPlaybackUI(reason: String?) {
        screen.hideStage()
        screen.liveID.isEnabled = true
        playButton.showButtonState(R.string.play_start)
        showMessage(reason)
    }

    private fun observePlayer(current: AtomicPlayer) {
        playback = pageScope.launch {
            current.state.playbackStatus.collect { status ->
                val loading = if (status == PlayerPlaybackStatus.PLAYING) null else getString(R.string.play_loading)
                screen.showMessage(loading, isError = false)
            }
        }
        listener = object : PlayerListener() {
            override fun playerError(code: PlayerCode, message: String) {
                stopCurrentPlayer(getString(R.string.play_failed, code.code, message))
            }

            override fun liveEnded(reason: EndedReason) {
                val byHost = reason == EndedReason.ENDED_BY_HOST
                stopCurrentPlayer(getString(if (byHost) R.string.live_ended_by_host else R.string.live_ended_by_server))
            }

            override fun kickedOut(reason: KickedOutReason, message: String) {
                stopCurrentPlayer(message.ifEmpty { getString(R.string.channel_left) })
            }

            private fun stopCurrentPlayer(reason: String) {
                pageScope.launch { if (player === current) stopPlay(reason) }
            }
        }
        current.addListener(listener)
    }

    override fun onBackground() { player?.setVolume(0) }
    override fun onForeground() { player?.setVolume(100) }
    override fun closeExample() = stopPlay()
}
