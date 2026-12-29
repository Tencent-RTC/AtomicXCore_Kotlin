package io.trtc.liveexample.Advanced.BasicBeauty

import android.widget.Button
import androidx.core.view.isVisible
import io.trtc.liveexample.Common.Preview.CameraPreviewActivity
import io.trtc.liveexample.Common.UI.LabeledSliderView
import io.trtc.liveexample.Common.UI.addButton
import io.trtc.liveexample.R
import io.trtc.tuikit.atomicxcore.api.device.BaseBeautyStore
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal class BasicBeautyActivity : CameraPreviewActivity() {
    private val beauty by lazy { BaseBeautyStore.shared() }
    private val levels get() = beauty.baseBeautyState
    private lateinit var smooth: LabeledSliderView
    private lateinit var whiteness: LabeledSliderView
    private lateinit var ruddy: LabeledSliderView
    private lateinit var resetButton: Button
    private lateinit var restoreBeauty: () -> Unit

    override fun didBindPreview() {
        val initialSmooth = levels.smoothLevel.value
        val initialWhiteness = levels.whitenessLevel.value
        val initialRuddy = levels.ruddyLevel.value
        restoreBeauty = {
            beauty.setSmoothLevel(initialSmooth)
            beauty.setWhitenessLevel(initialWhiteness)
            beauty.setRuddyLevel(initialRuddy)
        }

        smooth = addBeautySlider(R.string.beauty_smooth, beauty::setSmoothLevel)
        whiteness = addBeautySlider(R.string.beauty_whiteness, beauty::setWhitenessLevel)
        ruddy = addBeautySlider(R.string.beauty_ruddy, beauty::setRuddyLevel)
        resetButton = controls.addButton(R.string.beauty_reset, beauty::reset)
        pageScope.launch {
            merge(levels.smoothLevel, levels.whitenessLevel, levels.ruddyLevel).collect {
                refreshPreviewControls()
            }
        }
        super.didBindPreview()
    }

    private fun addBeautySlider(title: Int, setLevel: (Float) -> Unit) =
        LabeledSliderView(controls, title, max = 90, format = { (it / 10f).toString() }) { setLevel(it / 10f) }

    override fun refreshPreviewControls() {
        super.refreshPreviewControls()
        smooth.show((levels.smoothLevel.value * 10).roundToInt(), cameraOn)
        whiteness.show((levels.whitenessLevel.value * 10).roundToInt(), cameraOn)
        ruddy.show((levels.ruddyLevel.value * 10).roundToInt(), cameraOn)
        resetButton.isVisible = cameraOn
    }

    override fun willStopPreview() {
        restoreBeauty()
    }
}
