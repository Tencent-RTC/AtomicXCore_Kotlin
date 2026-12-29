package io.trtc.liveexample.Advanced.BackgroundMusic

import io.trtc.liveexample.Common.Channel.LiveHostActivity
import io.trtc.liveexample.Common.Lifecycle.AudioSessionObserver
import io.trtc.liveexample.Common.Lifecycle.childScope
import io.trtc.liveexample.Common.Lifecycle.completion
import io.trtc.liveexample.Common.Media.musicFilePath
import io.trtc.liveexample.Common.UI.BackgroundMusicControlsView
import io.trtc.liveexample.R
import io.trtc.tuikit.atomicxcore.api.device.AudioMusicParam
import io.trtc.tuikit.atomicxcore.api.device.MusicListener
import io.trtc.tuikit.atomicxcore.api.device.MusicPlayStatus.*
import io.trtc.tuikit.atomicxcore.api.device.MusicStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

internal class BackgroundMusicActivity : LiveHostActivity() {
    override val overlayVideoControls = true
    private val tracks = listOf(
        R.string.music_bright to R.raw.demo_bright,
        R.string.music_afternoon to R.raw.demo_afternoon,
        R.string.music_quiet to R.raw.demo_quiet,
    )
    private lateinit var music: MusicStore
    private val state get() = music.musicState
    private lateinit var panel: BackgroundMusicControlsView
    private lateinit var audio: AudioSessionObserver
    private var selected = 0
    private var trackScope: CoroutineScope? = null
    private var activePath: String? = null
    private val playback
        get() = if (activePath != null && activePath == state.playURL.value) state.playStatus.value else IDLE

    override fun onLiveStarted() {
        music = MusicStore.create(liveID)
        panel = BackgroundMusicControlsView(
            controls, tracks.map { it.first }, ::selectTrack, ::handlePlayButtonClick,
            ::stopPlay, ::seek, music::setMusicVolume,
        )
        music.addMusicListener(listener)
        audio = AudioSessionObserver(this, capture::setAudioInterrupted, ::handleAudioChange)
        audio.startObserving(this)
        liveScope.launch {
            merge(state.playStatus, state.playURL, state.playProgress, state.totalDuration, state.musicVolume)
                .collect { refreshMusicControls() }
        }
    }

    private fun selectTrack(index: Int) {
        stopPlay()
        selected = index
        showMessage(null)
        refreshMusicControls()
    }

    private fun handlePlayButtonClick() {
        if (!audio.available) return
        when (playback) {
            IDLE -> startPlay()
            PLAYING -> music.pausePlay()
            PAUSED -> music.resumePlay()
            LOADING -> Unit
        }
    }

    private fun startPlay() {
        if (trackScope != null) return
        showMessage(null)
        val scope = liveScope.childScope()
        trackScope = scope
        refreshMusicControls()
        scope.launch {
            val path = musicFilePath(tracks[selected].second)
            if (path == null) {
                stopPlay()
                showMessage(getString(R.string.music_missing))
                return@launch
            }
            activePath = path
            music.startPlay(AudioMusicParam(path = path), scope.completion(
                onFailure = { code, desc ->
                    stopPlay()
                    showMessage(getString(R.string.music_failed, code, desc))
                },
                onSuccess = { refreshMusicControls() },
            ))
        }
    }

    private fun stopPlay() {
        trackScope?.cancel()
        trackScope = null
        if (activePath != null) music.stopPlay()
        activePath = null
        refreshMusicControls()
    }

    private fun seek(ms: Int) {
        if (playback != PLAYING && playback != PAUSED) return
        val duration = state.totalDuration.value
        if (duration > 0) music.seek(ms.coerceIn(0, duration))
    }

    private val listener = object : MusicListener() {
        override fun onPlayCompleted(playURL: String) = handleTrackEnded(playURL)
        override fun onPlayError(playURL: String, code: Int) = handleTrackEnded(playURL, code)
    }

    private fun handleTrackEnded(path: String, code: Int? = null) {
        liveScope.launch {
            if (path != activePath || playback == LOADING) return@launch
            // The SDK can deliver the end event before resetting its playback state.
            trackScope?.launch {
                state.playStatus.first { it == IDLE }
                activePath = null
                stopPlay()
                if (code != null) showMessage(getString(R.string.music_playback_failed, code))
            }
        }
    }

    private fun handleAudioChange(headphonesRemoved: Boolean) {
        if (headphonesRemoved || !audio.available) {
            if (playback == PLAYING) music.pausePlay()
            else if (playback != PAUSED && trackScope != null) stopPlay()
        }
        refreshMusicControls()
    }

    private fun refreshMusicControls() {
        val playing = playback == PLAYING
        val paused = playback == PAUSED
        val loading = trackScope != null && !playing && !paused
        panel.showPlayback(selected, audio.available, loading, playing, paused)
        if (playing || paused) panel.showProgress(state.playProgress.value, state.totalDuration.value, enabled = true)
        else panel.showProgress(0, 0, enabled = false)
        panel.volume.show(state.musicVolume.value)
    }

    override fun onLiveStopping() {
        music.removeMusicListener(listener)
        stopPlay()
        panel.dismissMenu()
        audio.stopObserving()
    }
}
