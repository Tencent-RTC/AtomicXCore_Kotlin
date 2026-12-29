package io.trtc.liveexample.Common.UI

import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.view.ViewCompat
import io.trtc.liveexample.R

internal class MetricsView(parent: LinearLayout, @StringRes title: Int) {
    private val section = LinearLayout(parent.context).apply { orientation = LinearLayout.VERTICAL }
    private val values = mutableMapOf<Int, TextView>()

    init {
        parent.addView(section, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        val heading = section.addLabel(title)
        heading.setTypeface(null, Typeface.BOLD)
        heading.gravity = Gravity.START
        heading.setTextColor(parent.context.getColor(android.R.color.black))
        ViewCompat.setAccessibilityHeading(heading, true)
    }

    fun show(@StringRes name: Int, value: String?) {
        val field = values.getOrPut(name) { addMetricRow(name) }
        field.text = value ?: section.context.getString(R.string.statistics_unavailable)
    }

    private fun addMetricRow(name: Int): TextView {
        val row = LinearLayout(section.context)
        section.addView(row, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        ViewCompat.setScreenReaderFocusable(row, true)
        val label = row.addLabel(name)
        label.gravity = Gravity.START
        label.layoutParams = LinearLayout.LayoutParams(0, -2, 1.2f)
        return row.addLabel().apply {
            gravity = Gravity.END
            setTextColor(context.getColor(android.R.color.black))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
    }
}
