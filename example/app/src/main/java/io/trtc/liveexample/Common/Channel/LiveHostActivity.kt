package io.trtc.liveexample.Common.Channel

import androidx.core.view.isVisible
import io.trtc.liveexample.Basic.StartLive.StartLiveActivity
import io.trtc.liveexample.Common.Lifecycle.childScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel

/** Publish on entry. Only a confirmed connection starts the host feature. */
internal abstract class LiveHostActivity : StartLiveActivity() {
    protected lateinit var liveScope: CoroutineScope
        private set

    protected open val overlayVideoControls = false

    final override fun setupExample() {
        super.setupExample()
        if (overlayVideoControls) screen.overlayVideoControls(this)
    }

    final override fun didPreparePreview() {
        startLive(allowCancel = false)
    }

    final override fun didStartLive() {
        startLiveButton.isVisible = false
        liveScope = pageScope.childScope()
        onLiveStarted()
    }

    protected abstract fun onLiveStarted()
    protected open fun onLiveStopping() {}

    final override fun willStopLive() {
        liveScope.cancel()
        onLiveStopping()
        controls.removeAllViews()
    }

    final override fun handleBack() = finish()
}
