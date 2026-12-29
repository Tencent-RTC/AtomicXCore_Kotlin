package io.trtc.liveexample.Common.UI

import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.trtc.liveexample.R

internal class SelectionButton(
    parent: ViewGroup,
    @param:StringRes private val title: Int,
    labels: List<Int>,
    private val onSelect: (Int) -> Unit,
) {
    private val context = parent.context
    private val options = labels.map { context.getString(it) }.toTypedArray()
    private val button = parent.addOption(title, ::showOptions)
    private var dialog: AlertDialog? = null
    private var selected = -1

    fun showSelection(index: Int, enabled: Boolean = true) {
        selected = index
        button.isEnabled = enabled
        val value = options.getOrNull(index) ?: context.getString(R.string.option_other)
        button.text = context.getString(R.string.option_label, context.getString(title), value)
        if (!enabled) dismiss()
    }

    private fun showOptions() {
        dialog = MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setSingleChoiceItems(options, selected) { menu, index ->
                menu.dismiss()
                if (button.isEnabled && index != selected) onSelect(index)
            }
            .setNegativeButton(R.string.common_cancel, null)
            .show()
    }

    fun dismiss() {
        dialog?.dismiss()
        dialog = null
    }
}
