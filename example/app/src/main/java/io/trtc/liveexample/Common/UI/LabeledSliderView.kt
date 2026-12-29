package io.trtc.liveexample.Common.UI

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.annotation.StringRes
import androidx.core.view.ViewCompat
import io.trtc.liveexample.databinding.LabeledSliderBinding

internal class LabeledSliderView(
    parent: ViewGroup,
    @StringRes title: Int,
    max: Int = 100,
    private val format: (Int) -> String = Int::toString,
    onChange: (Int) -> Unit,
) {
    private val binding = LabeledSliderBinding.inflate(LayoutInflater.from(parent.context), parent, true)
    private val slider = binding.slider
    private var dragging = false

    init {
        binding.label.setText(title)
        slider.contentDescription = binding.label.text
        slider.max = max
        slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onStartTrackingTouch(seekBar: SeekBar) {
                dragging = true
            }

            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                showValue(progress)
                onChange(progress)
            }

            override fun onStopTrackingTouch(seekBar: SeekBar) {
                dragging = false
            }
        })
    }

    fun show(value: Int, enabled: Boolean = true, max: Int = slider.max) {
        slider.isEnabled = enabled
        if (dragging && enabled) return
        slider.max = max
        slider.progress = value
        showValue(slider.progress)
    }

    private fun showValue(progress: Int) {
        val text = format(progress)
        binding.value.text = text
        ViewCompat.setStateDescription(slider, text)
    }
}
