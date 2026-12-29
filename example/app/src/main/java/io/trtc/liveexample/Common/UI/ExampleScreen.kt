package io.trtc.liveexample.Common.UI

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.annotation.StringRes
import androidx.lifecycle.LifecycleOwner
import androidx.core.view.ViewCompat
import androidx.core.view.SoftwareKeyboardControllerCompat
import androidx.core.view.isNotEmpty
import androidx.core.view.isVisible
import io.trtc.liveexample.Common.liveIdError
import io.trtc.liveexample.R
import io.trtc.liveexample.databinding.ExampleScreenBinding

internal class ExampleScreen(inflater: LayoutInflater, @StringRes title: Int, onBack: () -> Unit) {
    private val binding = ExampleScreenBinding.inflate(inflater)
    val root = binding.root
    val hasStage get() = binding.stage.isNotEmpty()
    val entry = binding.entry
    val liveID = binding.liveId
    val entryButton = binding.entryButton
    val controls = binding.controls
    val toolbarActions = binding.toolbarActions

    init {
        root.applyScreenInsets()
        binding.title.setText(title)
        ViewCompat.setAccessibilityHeading(binding.title, true)
        binding.back.setOnClickListener { onBack() }
        liveID.setOnEditorActionListener { _, id, _ ->
            id == EditorInfo.IME_ACTION_GO && entryButton.isEnabled && entryButton.performClick()
        }
    }

    fun overlayVideoControls(owner: LifecycleOwner) {
        liveID.isVisible = false
        VideoControlsOverlay.attach(binding.stage, binding.scroll, owner)
    }

    fun showStage(view: View, video: Boolean = false) {
        binding.stage.removeAllViews()
        binding.stage.setBackgroundColor(if (video) Color.BLACK else Color.WHITE)
        binding.stage.addView(view)
        binding.stage.isVisible = true
        binding.scroll.reserveStage = true
        binding.stage.keepScreenOn = video
    }

    fun hideStage() {
        binding.stage.removeAllViews()
        binding.stage.isVisible = false
        binding.stage.keepScreenOn = false
        binding.scroll.reserveStage = false
    }

    fun showReadOnlyLiveID(id: String) {
        liveID.isVisible = true
        liveID.setText(id)
        liveID.setTextIsSelectable(true)
        liveID.keyListener = null
        liveID.contentDescription = root.context.getString(R.string.common_live_id, id)
    }

    fun validatedLiveID(): String? {
        val id = liveID.text.toString().trim()
        val error = liveIdError(id)
        if (error != null) {
            showMessage(root.context.getString(error))
            return null
        }
        SoftwareKeyboardControllerCompat(liveID).hide()
        liveID.setText(id)
        liveID.clearFocus()
        showMessage(null)
        return id
    }

    fun showMessage(text: String?, isError: Boolean = true) {
        val color = if (isError) R.color.error_text else R.color.secondary
        binding.message.setTextColor(root.context.getColor(color))
        binding.message.showText(text)
        if (!text.isNullOrEmpty()) binding.scroll.post { binding.scroll.smoothScrollTo(0, 0) }
    }
}
