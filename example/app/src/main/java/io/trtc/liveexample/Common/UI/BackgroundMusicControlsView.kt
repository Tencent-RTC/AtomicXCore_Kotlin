package io.trtc.liveexample.Common.UI

import android.view.ViewGroup
import androidx.core.view.isVisible
import io.trtc.liveexample.R
import java.util.Locale

internal class BackgroundMusicControlsView(
    parent: ViewGroup,
    tracks: List<Int>,
    onSelect: (Int) -> Unit,
    onPlay: () -> Unit,
    onStop: () -> Unit,
    onSeek: (Int) -> Unit,
    onVolume: (Int) -> Unit,
) {
    private val context = parent.context
    private val track = SelectionButton(parent, R.string.music_track, tracks, onSelect)
    private val play = parent.addButton(R.string.music_play, onPlay)
    private val stop = parent.addOption(R.string.music_stop, onStop)
    private var duration = 0
    private val progress = LabeledSliderView(
        parent, R.string.music_progress, format = ::progressText, onChange = onSeek,
    )
    val volume = LabeledSliderView(parent, R.string.music_volume, onChange = onVolume)

    fun showPlayback(selected: Int, available: Boolean, loading: Boolean, playing: Boolean, paused: Boolean) {
        track.showSelection(selected)
        val title = when {
            loading -> R.string.music_loading
            playing -> R.string.music_pause
            paused -> R.string.music_resume
            else -> R.string.music_play
        }
        play.showButtonState(title, enabled = available && !loading)
        stop.isVisible = loading || playing || paused
    }

    fun showProgress(position: Int, duration: Int, enabled: Boolean) {
        this.duration = duration
        progress.show(position, enabled && duration > 0, max = duration.coerceAtLeast(1))
    }

    private fun progressText(position: Int) =
        context.getString(R.string.music_position, time(position), time(duration))

    private fun time(ms: Int) = String.format(Locale.ROOT, "%d:%02d", ms / 60_000, ms / 1000 % 60)

    fun dismissMenu() = track.dismiss()
}
