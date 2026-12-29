package io.trtc.liveexample.Common.UI

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.BaseAdapter
import android.widget.ListView
import android.widget.TextView
import androidx.core.view.SoftwareKeyboardControllerCompat
import androidx.core.view.isVisible
import io.trtc.liveexample.R
import io.trtc.liveexample.databinding.CommentInputBinding

internal class CommentPanelView(screen: ExampleScreen, onSend: (String) -> Unit) {
    data class Comment(val sender: String, val text: String)

    private val context = screen.root.context
    private val input = CommentInputBinding.inflate(LayoutInflater.from(context), screen.controls, true)
    private val list = ListView(context)
    private val adapter = CommentAdapter()
    private var sending = false

    init {
        list.adapter = adapter
        list.divider = null
        list.transcriptMode = ListView.TRANSCRIPT_MODE_NORMAL
        screen.showStage(list)
        input.send.setOnClickListener {
            if (input.send.isEnabled) onSend(input.draft.text.toString())
        }
        input.draft.setOnEditorActionListener { _, action, _ ->
            action == EditorInfo.IME_ACTION_SEND && input.send.performClick()
        }
    }

    fun showComments(comments: List<Comment>) {
        val atBottom = !list.canScrollVertically(1)
        adapter.comments = comments
        adapter.notifyDataSetChanged()
        if (atBottom && comments.isNotEmpty()) list.setSelection(comments.lastIndex)
    }

    fun setMuted(muted: Boolean) {
        if (muted) dismissKeyboard()
        input.muted.isVisible = muted
        input.draft.isEnabled = !muted
        input.send.isEnabled = !muted && !sending
    }

    fun showSending() {
        sending = true
        input.send.showButtonState(R.string.barrage_sending, enabled = false)
    }

    fun finishSending(sent: String? = null) {
        sending = false
        if (input.draft.text.toString() == sent) input.draft.text.clear()
        input.send.showButtonState(R.string.barrage_send, enabled = !input.muted.isVisible)
    }

    fun clearDraft() {
        dismissKeyboard()
        input.draft.text.clear()
    }

    private fun dismissKeyboard() {
        if (!input.draft.hasFocus()) return
        SoftwareKeyboardControllerCompat(input.draft).hide()
        input.draft.clearFocus()
    }

    private inner class CommentAdapter : BaseAdapter() {
        var comments: List<Comment> = emptyList()

        override fun getCount() = comments.size
        override fun getItem(position: Int) = comments[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun isEnabled(position: Int) = false

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val row = convertView as? TextView ?: TextView(context).apply {
                setPadding(context.dp(16), context.dp(8), context.dp(16), context.dp(8))
                textSize = 16f
                setTextColor(context.getColor(android.R.color.black))
            }
            val comment = getItem(position)
            row.text = context.getString(R.string.barrage_comment, comment.sender, comment.text)
            return row
        }
    }
}
