package io.trtc.liveexample.Basic.LiveList

import io.trtc.liveexample.Common.ExampleActivity
import io.trtc.liveexample.Common.UI.LiveListView
import io.trtc.liveexample.R
import io.trtc.tuikit.atomicxcore.api.CompletionHandler
import io.trtc.tuikit.atomicxcore.api.live.LiveListStore
import kotlinx.coroutines.launch

internal class LiveListActivity : ExampleActivity() {
    private val store by lazy { LiveListStore.shared() }
    private lateinit var list: LiveListView
    private var nextCursor = ""
    private var request: CompletionHandler? = null

    override fun setupExample() {
        list = LiveListView(screen, onRefresh = { fetchLiveList("") }, onLoadMore = { fetchLiveList(nextCursor) })
        fetchLiveList("")
    }

    private fun fetchLiveList(cursor: String) {
        if (request != null) return
        list.showLoading()
        val completion = object : CompletionHandler {
            override fun onSuccess() {
                val state = store.liveState
                val rooms = state.liveList.value.map { live ->
                    val owner = live.liveOwner.userName.ifEmpty { live.liveOwner.userID }
                    LiveListView.Row(live.liveID, live.liveName, owner)
                }
                val next = state.liveListCursor.value
                val completed = this
                pageScope.launch {
                    if (request !== completed) return@launch
                    request = null
                    nextCursor = next
                    list.showRooms(rooms, hasMore = next.isNotEmpty() && next != cursor, refresh = cursor.isEmpty())
                }
            }

            override fun onFailure(code: Int, desc: String) {
                val completed = this
                pageScope.launch {
                    if (request !== completed) return@launch
                    request = null
                    list.showFailure(getString(R.string.live_list_failed, code, desc)) { fetchLiveList(cursor) }
                }
            }
        }
        request = completion
        store.fetchLiveList(cursor, 20, completion)
    }

    override fun closeExample() {
        request = null
    }
}
