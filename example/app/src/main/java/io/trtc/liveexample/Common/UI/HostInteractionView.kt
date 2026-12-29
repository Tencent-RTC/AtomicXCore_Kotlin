package io.trtc.liveexample.Common.UI

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import androidx.annotation.StringRes
import androidx.core.view.SoftwareKeyboardControllerCompat
import androidx.core.view.isVisible
import io.trtc.liveexample.R
import io.trtc.liveexample.databinding.HostInteractionBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Room input, invitation replies and timed actions shared by the two host examples. */
internal class HostInteractionView(parent: ViewGroup) {
    private val context = parent.context
    private val ui = HostInteractionBinding.inflate(LayoutInflater.from(context), parent, true)
    private val action = ui.hostActions.addButton(R.string.co_host_invite) {}
    private val alternative = ui.hostActions.addOption(R.string.co_host_reject) {}
    private var countdown: Job? = null
    val targetRoom get() = ui.targetRoom.text.toString().trim()

    init {
        ui.targetRoom.setOnEditorActionListener { _, id, _ ->
            id == EditorInfo.IME_ACTION_GO && action.performClick()
        }
        val config = context.resources.configuration
        if (config.fontScale > 1.25f || config.screenWidthDp < 360) {
            ui.hostActions.orientation = LinearLayout.VERTICAL
        } else {
            for (button in listOf(action, alternative)) {
                val params = button.layoutParams as LinearLayout.LayoutParams
                params.width = 0
                params.weight = 1f
                params.topMargin = context.dp(10)
                if (button === alternative) params.marginStart = context.dp(8)
            }
        }
    }

    fun show(
        text: String?,
        @StringRes actionTitle: Int = 0,
        @StringRes alternativeTitle: Int = 0,
        onClick: (Boolean) -> Unit = {},
    ) {
        countdown?.cancel()
        if (ui.targetRoom.hasFocus() && text != null) {
            SoftwareKeyboardControllerCompat(ui.targetRoom).hide()
            ui.targetRoom.clearFocus()
        }
        ui.targetRoom.isVisible = text == null
        ui.hostStatus.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        ui.hostStatus.showText(text)
        action.isVisible = actionTitle != 0
        alternative.isVisible = alternativeTitle != 0
        if (actionTitle != 0) action.setText(actionTitle)
        if (alternativeTitle != 0) alternative.setText(alternativeTitle)
        action.setOnClickListener { onClick(true) }
        alternative.setOnClickListener { onClick(false) }
    }

    fun showCountdown(scope: CoroutineScope, endSeconds: Long, onEnd: () -> Unit) {
        show(null, R.string.battle_end) { onEnd() }
        ui.targetRoom.isVisible = false
        ui.hostStatus.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_NONE
        countdown = scope.launch {
            while (true) {
                val left = (endSeconds - System.currentTimeMillis() / 1000).coerceAtLeast(0)
                ui.hostStatus.showText(context.getString(R.string.battle_countdown, left / 60, left % 60))
                if (left == 0L) break
                delay(1000)
            }
        }
    }
}
