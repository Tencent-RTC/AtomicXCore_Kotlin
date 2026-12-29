package io.trtc.liveexample.Common.UI

import android.view.LayoutInflater
import android.widget.Button
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import io.trtc.liveexample.R
import io.trtc.liveexample.databinding.LiveListCellBinding

internal class LiveListView(
    private val screen: ExampleScreen,
    onRefresh: () -> Unit,
    private val onLoadMore: () -> Unit,
) {
    data class Row(val liveID: String, val title: String, val owner: String)

    private val context = screen.root.context
    private val swipe = SwipeRefreshLayout(context)
    private val rooms = RecyclerView(context)
    private val adapter = RoomAdapter()
    private val more = screen.controls.addOption(R.string.live_list_more, onLoadMore)
    private val refresh = LayoutInflater.from(context)
        .inflate(R.layout.refresh_button, screen.toolbarActions, false) as Button
    private var canLoadMore = false

    init {
        screen.toolbarActions.addView(refresh)
        refresh.setOnClickListener { onRefresh() }
        rooms.layoutManager = LinearLayoutManager(context)
        rooms.adapter = adapter
        rooms.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (canLoadMore && dy > 0 && !rooms.canScrollVertically(1)) onLoadMore()
            }
        })
        swipe.addView(rooms)
        swipe.setOnRefreshListener(onRefresh)
        screen.showStage(swipe)
    }

    fun showLoading() {
        canLoadMore = false
        refresh.isEnabled = false
        more.isVisible = false
        swipe.isRefreshing = true
        screen.showMessage(null)
    }

    fun showRooms(rows: List<Row>, hasMore: Boolean, refresh: Boolean) {
        swipe.isRefreshing = false
        this.refresh.isEnabled = true
        adapter.submitList(rows) { if (refresh) rooms.scrollToPosition(0) }
        canLoadMore = hasMore
        more.showButtonState(R.string.live_list_more)
        more.isVisible = hasMore
        more.setOnClickListener { onLoadMore() }
        val empty = if (rows.isEmpty()) context.getString(R.string.live_list_empty) else null
        screen.showMessage(empty, isError = false)
    }

    fun showFailure(message: String, retry: () -> Unit) {
        swipe.isRefreshing = false
        refresh.isEnabled = true
        screen.showMessage(message)
        more.showButtonState(R.string.common_retry)
        more.setOnClickListener { retry() }
    }

    private class RoomHolder(val cell: LiveListCellBinding) : RecyclerView.ViewHolder(cell.root)

    private class RoomAdapter : ListAdapter<Row, RoomHolder>(object : DiffUtil.ItemCallback<Row>() {
        override fun areItemsTheSame(oldItem: Row, newItem: Row) = oldItem.liveID == newItem.liveID
        override fun areContentsTheSame(oldItem: Row, newItem: Row) = oldItem == newItem
    }) {
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RoomHolder {
            val inflater = LayoutInflater.from(parent.context)
            return RoomHolder(LiveListCellBinding.inflate(inflater, parent, false))
        }

        override fun onBindViewHolder(holder: RoomHolder, position: Int) {
            val row = getItem(position)
            val cell = holder.cell
            val context = cell.root.context
            cell.root.tag = "liveList.room.${row.liveID}"
            cell.name.text = row.title.ifBlank { row.liveID }
            val owner = row.owner.takeIf { it.isNotBlank() }
            cell.owner.showText(owner?.let { context.getString(R.string.live_list_owner, it) })
            cell.liveId.text = context.getString(R.string.common_live_id, row.liveID)
        }
    }
}
