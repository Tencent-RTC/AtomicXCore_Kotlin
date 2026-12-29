package io.trtc.liveexample.Advanced.Gift

import android.content.Intent
import android.view.View
import io.trtc.liveexample.Common.Channel.LiveChannelActivity
import io.trtc.liveexample.Common.Channel.LiveHostActivity
import io.trtc.liveexample.Common.Lifecycle.completion
import io.trtc.liveexample.Common.UI.GiftPanelView
import io.trtc.liveexample.Common.UI.addLabel
import io.trtc.liveexample.R
import io.trtc.liveexample.databinding.GiftHostEntryBinding
import io.trtc.tuikit.atomicxcore.api.gift.Gift
import io.trtc.tuikit.atomicxcore.api.gift.GiftListener
import io.trtc.tuikit.atomicxcore.api.gift.GiftStore
import io.trtc.tuikit.atomicxcore.api.live.LiveUserInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

internal class GiftActivity : LiveChannelActivity() {
    override val enterRoomTitle = R.string.gift_join
    private lateinit var store: GiftStore
    private lateinit var panel: GiftPanelView
    private var catalog: Job? = null
    private var sending = false

    override fun setupExample() {
        super.setupExample()
        val entry = GiftHostEntryBinding.inflate(layoutInflater, screen.entry, false)
        screen.entry.addView(entry.root, 0)
        entry.host.setOnClickListener {
            startActivity(Intent(this, Host::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP))
        }
    }

    override fun didJoinChannel(liveID: String) {
        store = GiftStore.create(liveID)
        store.setLanguage(getString(R.string.gift_language))
        panel = GiftPanelView(screen, ::sendGift, ::refreshUsableGifts)
        refreshUsableGifts()
    }

    private fun refreshUsableGifts() {
        if (sending) return
        catalog?.cancel()
        panel.showNotice(getString(R.string.gift_loading), canRetry = false)
        store.refreshUsableGifts(channelScope.completion(
            onFailure = { code, desc ->
                panel.showNotice(getString(R.string.gift_catalog_failed, code, desc), isError = true)
            },
            onSuccess = {
                val state = store.giftState
                catalog = channelScope.launch {
                    combine(state.usableGifts, state.isGiftEnabled) { _, _ -> Unit }.collect { refreshGiftMenu() }
                }
            },
        ))
    }

    private fun refreshGiftMenu() {
        val state = store.giftState
        if (!state.isGiftEnabled.value) return panel.showNotice(getString(R.string.gift_disabled), canRetry = false)
        val items = state.usableGifts.value.flatMap { category ->
            category.giftList.filter { it.giftID.isNotEmpty() }.map { gift ->
                val title = getString(R.string.gift_item, gift.name.ifEmpty { gift.giftID }, gift.coins)
                GiftPanelView.Item(gift.giftID, title, category.name)
            }
        }
        panel.showCatalog(items, sending)
    }

    private fun sendGift(giftID: String) {
        if (sending) return
        val state = store.giftState
        if (!state.isGiftEnabled.value) return refreshGiftMenu()
        val gift = state.usableGifts.value.flatMap { it.giftList }.firstOrNull { it.giftID == giftID }
            ?: return refreshGiftMenu()

        showMessage(null)
        sending = true
        panel.setSending(true)
        // The SDK defaults to the host when receiver is omitted.
        store.sendGift(giftID, count = 1, completion = channelScope.completion(
            onFailure = { code, desc -> finishSending(getString(R.string.gift_failed, code, desc), isError = true) },
            onSuccess = { finishSending(getString(R.string.gift_sent, gift.name.ifEmpty { giftID })) },
        ))
    }

    private fun finishSending(message: String, isError: Boolean = false) {
        sending = false
        refreshGiftMenu()
        if (isError || store.giftState.isGiftEnabled.value) screen.showMessage(message, isError)
    }

    override fun willLeaveChannel() {
        panel.dismissMenu()
        catalog = null
        sending = false
    }

    class Host : LiveHostActivity() {
        override val exampleTitle = R.string.gift_host_title
        private lateinit var store: GiftStore
        private lateinit var listener: GiftListener

        override fun onLiveStarted() {
            val received = controls.addLabel(R.string.gift_waiting)
            received.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            store = GiftStore.create(liveID)
            store.setLanguage(getString(R.string.gift_language))
            listener = object : GiftListener() {
                override fun onReceiveGiftWithReceiver(
                    liveID: String,
                    gift: Gift,
                    count: Int,
                    sender: LiveUserInfo,
                    receiver: LiveUserInfo?,
                ) {
                    if (liveID != this@Host.liveID) return
                    val recipient = receiver?.userID.orEmpty()
                    if (recipient.isNotEmpty() && recipient != userID) return
                    liveScope.launch {
                        val name = sender.userName.ifEmpty { sender.userID }
                            .ifEmpty { getString(R.string.gift_unknown) }
                        val giftName = gift.name.ifEmpty { gift.giftID }
                        received.text = getString(R.string.gift_received, name, giftName, count)
                    }
                }
            }
            store.addGiftListener(listener)
        }

        override fun onLiveStopping() {
            store.removeGiftListener(listener)
        }
    }
}
