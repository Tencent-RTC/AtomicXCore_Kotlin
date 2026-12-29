package io.trtc.liveexample.Common.UI

import android.content.Context
import android.util.AttributeSet
import android.widget.ScrollView

/** Keep the picture visible even when large text makes the controls scroll. */
class ControlsScrollView(context: Context, attrs: AttributeSet) : ScrollView(context, attrs) {
    var reserveStage = false

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val height = MeasureSpec.getSize(heightMeasureSpec)
        val limit = if (reserveStage && height > 0) {
            MeasureSpec.makeMeasureSpec((height * 0.65).toInt(), MeasureSpec.AT_MOST)
        } else {
            heightMeasureSpec
        }
        super.onMeasure(widthMeasureSpec, limit)
    }
}
