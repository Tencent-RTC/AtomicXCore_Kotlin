package io.trtc.liveexample.App.Login

import io.trtc.liveexample.App.MainActivity
import io.trtc.liveexample.App.AccountSession
import android.graphics.drawable.GradientDrawable
import android.view.inputmethod.EditorInfo
import android.widget.*
import androidx.core.view.*
import androidx.core.widget.doAfterTextChanged
import coil.dispose
import coil.load
import coil.transform.CircleCropTransformation
import io.trtc.liveexample.R
import io.trtc.liveexample.databinding.*

private fun ImageView.loadAvatar(url: String) {
    load(url) {
        placeholder(android.R.drawable.ic_menu_myplaces)
        error(android.R.drawable.ic_menu_myplaces)
        transformations(CircleCropTransformation())
    }
}

private fun MainActivity.avatarRing(width: Int) = GradientDrawable().apply {
    shape = GradientDrawable.OVAL
    setStroke(dp(width), getColor(R.color.blue))
}

internal fun MainActivity.showProfileSetup() {
    val ui = ProfileBinding.inflate(layoutInflater, binding.content, false)
    showForm(ui.root, R.string.profile_title)
    ui.avatar.background = avatarRing(3)
    fun selectAvatar(url: String) {
        session.avatar = url
        ui.avatar.loadAvatar(url)
        ui.options.children.forEachIndexed { index, option ->
            option.isSelected = url == AccountSession.avatars[index]
            option.background = if (option.isSelected) avatarRing(2) else null
        }
    }
    AccountSession.avatars.forEachIndexed { index, url ->
        val option = ImageView(this).apply {
            setPadding(dp(3))
            isFocusable = true
            contentDescription = getString(R.string.profile_avatar_option, index + 1)
            loadAvatar(url)
            setOnClickListener { selectAvatar(url) }
        }
        ui.options.addView(option, LinearLayout.LayoutParams(dp(54), dp(54)).apply {
            if (index > 0) marginStart = dp(14)
        })
    }
    selectAvatar(session.avatar)
    ui.nickname.setText(session.nickname)
    ui.nickname.doAfterTextChanged { session.nickname = it.toString() }
    ui.random.setOnClickListener { ui.nickname.setText(session.randomNickname()) }
    ui.submit.setOnClickListener {
        ui.nickname.setText(session.nickname.trim())
        session.setSelfInfo()
    }
    ui.nickname.setOnEditorActionListener { _, action, _ ->
        action == EditorInfo.IME_ACTION_DONE && ui.submit.performClick()
    }
    displayAccountState = { state, error ->
        ui.options.children.forEach { it.isEnabled = !state.busy }
        ui.nickname.isEnabled = !state.busy
        ui.random.isEnabled = !state.busy
        ui.submit.isEnabled = !state.busy
        ui.submit.setText(if (state.busy) R.string.profile_saving else R.string.profile_complete)
        ui.error.text = error
        ui.error.isVisible = error != null
    }
    clearPage = {
        ui.avatar.dispose()
        ui.options.children.forEach { (it as ImageView).dispose() }
    }
}
