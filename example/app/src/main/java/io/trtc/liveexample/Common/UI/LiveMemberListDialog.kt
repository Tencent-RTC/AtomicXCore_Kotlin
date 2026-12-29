package io.trtc.liveexample.Common.UI

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.LinearLayout
import android.widget.ListView
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.trtc.liveexample.R

internal class LiveMemberListDialog(private val context: Context) {
    data class Action(val label: Int, val enabled: Boolean = true, val onClick: () -> Unit)
    data class Member(val userID: String, val name: String, val actions: List<Action>)

    private var dialog: AlertDialog? = null
    private var members: (() -> List<Member>)? = null
    private var footer: Action? = null
    private val rows = MemberAdapter()
    private val list = ListView(context).apply { adapter = rows }
    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(context.dp(16), 0, context.dp(16), 0)
    }
    private val message = content.addLabel().apply {
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }
    private val hint = content.addLabel()
    private val empty = content.addLabel(R.string.members_empty)

    init {
        content.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
    }

    fun show(title: Int, footer: Action? = null, members: () -> List<Member>) {
        if (dialog != null) return
        this.members = members
        this.footer = footer
        (content.parent as? ViewGroup)?.removeView(content)
        message.showText(null)
        showHint(null)
        val builder = MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setView(content)
            .setPositiveButton(R.string.common_done, null)
            .setOnDismissListener {
                this.members = null
                this.footer = null
                rows.items = emptyList()
                dialog = null
            }
        if (footer != null) builder.setNeutralButton(footer.label, null)
        dialog = builder.show()
        dialog?.getButton(AlertDialog.BUTTON_NEUTRAL)?.setOnClickListener { footer?.onClick?.invoke() }
        refresh(actionsEnabled = true)
    }

    fun refresh(actionsEnabled: Boolean) {
        val items = members?.invoke() ?: return
        empty.isVisible = items.isEmpty()
        list.isVisible = items.isNotEmpty()
        rows.items = items
        rows.actionsEnabled = actionsEnabled
        rows.notifyDataSetChanged()
        dialog?.getButton(AlertDialog.BUTTON_NEUTRAL)?.isEnabled =
            actionsEnabled && (items.isNotEmpty() || footer?.label == R.string.common_refresh)
    }

    fun showHint(label: Int?) {
        hint.showText(label?.let(context::getString))
    }

    fun showMessage(text: String?): Boolean {
        if (dialog == null) return false
        message.showText(text)
        return true
    }

    fun dismiss() {
        dialog?.dismiss()
    }

    private inner class MemberAdapter : BaseAdapter() {
        var items: List<Member> = emptyList()
        var actionsEnabled = true

        override fun getCount() = items.size
        override fun getItem(position: Int) = items[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val member = getItem(position)
            val row = (convertView as? LinearLayout) ?: LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, context.dp(6), 0, context.dp(12))
            }
            row.removeAllViews()
            val name = member.name.ifBlank { member.userID }
            val label = row.addLabel()
            label.text = if (name == member.userID) name
                else context.getString(R.string.member_name, name, member.userID)
            for (action in member.actions) {
                val button = row.addOption(action.label, action.onClick)
                button.isEnabled = actionsEnabled && action.enabled
                button.contentDescription = context.getString(R.string.member_action, label.text, button.text)
            }
            return row
        }
    }
}
