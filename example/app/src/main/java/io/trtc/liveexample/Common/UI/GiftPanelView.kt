package io.trtc.liveexample.Common.UI

import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.trtc.liveexample.R

internal class GiftPanelView(
    private val screen: ExampleScreen,
    onSend: (String) -> Unit,
    onRetry: () -> Unit,
) {
    data class Item(val id: String, val title: String, val category: String)

    private val context = screen.root.context
    private val select = screen.controls.addOption(R.string.gift_select, ::showGiftMenu)
    private val send = screen.controls.addButton(R.string.gift_send) { selected?.let { onSend(it.id) } }
    private val retry = screen.controls.addButton(R.string.common_retry, onRetry)
    private var gifts = emptyList<Item>()
    private var selected: Item? = null
    private var menu: AlertDialog? = null

    fun showNotice(message: String, canRetry: Boolean = true, isError: Boolean = false) {
        dismissMenu()
        select.isVisible = false
        send.isVisible = false
        retry.isVisible = canRetry
        screen.showMessage(message, isError)
    }

    fun showCatalog(items: List<Item>, sending: Boolean) {
        if (items.isEmpty()) return showNotice(context.getString(R.string.gift_empty), canRetry = !sending)
        if (items != gifts) dismissMenu()
        if (!select.isVisible) screen.showMessage(null)
        gifts = items
        selectGift(items.firstOrNull { it.id == selected?.id } ?: items.first())
        select.isVisible = true
        send.isVisible = true
        retry.isVisible = false
        setSending(sending)
    }

    fun setSending(sending: Boolean) {
        select.isEnabled = !sending
        send.isEnabled = !sending
        send.setText(if (sending) R.string.gift_sending else R.string.gift_send)
    }

    private fun selectGift(item: Item) {
        selected = item
        select.text = context.getString(R.string.gift_selected, item.title)
    }

    private fun showGiftMenu() {
        val options = gifts.map { item ->
            if (item.category.isBlank()) item.title
            else context.getString(R.string.gift_option, item.category, item.title)
        }
        menu = MaterialAlertDialogBuilder(context)
            .setTitle(R.string.gift_select)
            .setSingleChoiceItems(options.toTypedArray(), gifts.indexOf(selected)) { dialog, index ->
                selectGift(gifts[index])
                screen.showMessage(null)
                dialog.dismiss()
            }
            .setNegativeButton(R.string.common_cancel, null)
            .show()
    }

    fun dismissMenu() {
        menu?.dismiss()
        menu = null
    }
}
