package io.trtc.liveexample.Advanced.LiveStatistics

import io.trtc.liveexample.Common.Channel.LiveHostActivity
import io.trtc.liveexample.Common.UI.MetricsView
import io.trtc.liveexample.R
import io.trtc.tuikit.atomicxcore.api.device.DeviceStatus
import io.trtc.tuikit.atomicxcore.api.device.DeviceStore
import io.trtc.tuikit.atomicxcore.api.live.AtomicPusher
import io.trtc.tuikit.atomicxcore.api.live.LiveSummaryData
import io.trtc.tuikit.atomicxcore.api.live.LiveSummaryStore
import io.trtc.tuikit.atomicxcore.api.live.PusherConnectState
import io.trtc.tuikit.atomicxcore.api.live.PusherStatistics
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import java.text.NumberFormat

internal class LiveStatisticsActivity : LiveHostActivity() {
    private lateinit var quality: MetricsView
    private lateinit var summary: MetricsView

    override fun onLiveStarted() {
        quality = MetricsView(controls, R.string.statistics_quality)
        summary = MetricsView(controls, R.string.statistics_summary)
        val push = AtomicPusher.shared().state
        val devices = DeviceStore.shared().deviceState
        val data = LiveSummaryStore.create(liveID).liveSummaryState.summaryData
        liveScope.launch {
            merge(
                push.pusherInfo, push.networkState, push.statistics, push.totalViewerCount,
                devices.cameraStatus, devices.microphoneStatus, data,
            ).collect {
                if (push.pusherInfo.value.liveID != liveID) return@collect
                showPushStatistics(push.networkState.value, push.statistics.value)
                showLiveSummary(data.value, push.totalViewerCount.value)
            }
        }
    }

    private fun showPushStatistics(network: PusherConnectState, stats: PusherStatistics) {
        val connection = when (network) {
            PusherConnectState.CONNECTED -> R.string.statistics_connected
            PusherConnectState.CONNECTING -> R.string.statistics_reconnecting
            PusherConnectState.DISCONNECTED -> R.string.statistics_disconnected
        }
        val devices = DeviceStore.shared().deviceState
        // The first SDK sample is all zero. A later zero value (e.g. no loss) is valid.
        val sampled = stats.videoWidth > 0 || stats.audioBitrate > 0 || stats.rtt > 0 || stats.packetLossRate > 0
        val connected = network == PusherConnectState.CONNECTED && sampled
        val video = connected && devices.cameraStatus.value == DeviceStatus.ON &&
            stats.videoWidth > 0 && stats.videoHeight > 0
        val audio = connected && devices.microphoneStatus.value == DeviceStatus.ON

        val resolution = if (video) {
            getString(R.string.statistics_pixels, stats.videoWidth, stats.videoHeight)
        } else null
        fun formatMetric(available: Boolean, format: Int, value: Int) =
            if (available) getString(format, value) else null

        quality.show(R.string.statistics_connection, getString(connection))
        quality.show(R.string.statistics_resolution, resolution)
        quality.show(R.string.statistics_fps, formatMetric(video, R.string.statistics_frames, stats.videoFps))
        quality.show(R.string.statistics_video, formatMetric(video, R.string.statistics_rate, stats.videoBitrate))
        quality.show(R.string.statistics_audio, formatMetric(audio, R.string.statistics_rate, stats.audioBitrate))
        quality.show(R.string.statistics_rtt, formatMetric(connected, R.string.statistics_ms, stats.rtt))
        val loss = formatMetric(connected, R.string.statistics_percent, stats.packetLossRate)
        quality.show(R.string.statistics_loss, loss)
    }

    private fun showLiveSummary(data: LiveSummaryData, totalViewerCount: Int) {
        val number = NumberFormat.getIntegerInstance()
        // In 5.4.0 the summary counts viewers online. The pusher counts all visits.
        summary.show(R.string.statistics_online, number.format(data.totalViewers))
        summary.show(R.string.statistics_viewers, number.format(totalViewerCount))
        summary.show(R.string.statistics_likes, number.format(data.totalLikesReceived))
        summary.show(R.string.statistics_gifts, number.format(data.totalGiftsSent))
        summary.show(R.string.statistics_messages, number.format(data.totalMessageSent))
    }
}
