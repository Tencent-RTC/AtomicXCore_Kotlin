package io.trtc.liveexample.Common.UI

import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import io.trtc.liveexample.R
import kotlin.math.roundToInt

internal fun Context.dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()

internal fun View.applyScreenInsets() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val safe = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or
                WindowInsetsCompat.Type.ime(),
        )
        view.setPadding(safe.left, safe.top, safe.right, safe.bottom)
        insets
    }
}

internal fun ViewGroup.addButton(@StringRes title: Int, onClick: () -> Unit) =
    addActionButton(R.layout.action_button, title, onClick)

internal fun ViewGroup.addOption(@StringRes title: Int, onClick: () -> Unit) =
    addActionButton(R.layout.option_button, title, onClick)

private fun ViewGroup.addActionButton(layout: Int, title: Int, onClick: () -> Unit): Button {
    val button = LayoutInflater.from(context).inflate(layout, this, false) as Button
    button.setText(title)
    button.setOnClickListener { onClick() }
    addView(button)
    return button
}

internal fun ViewGroup.addLabel(@StringRes title: Int? = null): TextView {
    val label = TextView(context).apply {
        gravity = Gravity.CENTER
        textSize = 16f
        setTextColor(context.getColor(R.color.secondary))
        setPadding(0, context.dp(8), 0, context.dp(8))
        title?.let { setText(it) }
    }
    addView(label, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    return label
}

internal fun TextView.showText(value: CharSequence?) {
    text = value
    isVisible = !value.isNullOrBlank()
}

internal fun Button.showButtonState(@StringRes title: Int, enabled: Boolean = true) {
    setText(title)
    isVisible = true
    isEnabled = enabled
}

internal fun ViewGroup.addSwitch(@StringRes title: Int, onChange: (Boolean) -> Unit): SwitchCompat {
    val toggle = LayoutInflater.from(context).inflate(R.layout.setting_switch, this, false) as SwitchCompat
    toggle.setText(title)
    toggle.setOnClickListener { onChange(toggle.isChecked) }
    addView(toggle)
    return toggle
}
