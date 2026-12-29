package io.trtc.liveexample.App.Login

import io.trtc.liveexample.App.MainActivity
import android.view.inputmethod.EditorInfo
import androidx.core.view.*
import androidx.core.widget.doAfterTextChanged
import io.trtc.liveexample.R
import io.trtc.liveexample.databinding.*

internal fun MainActivity.showLogin() {
    val ui = LoginBinding.inflate(layoutInflater, binding.content, false)
    showForm(ui.root, R.string.login_title)
    ui.userId.setText(session.userId)
    ui.userId.doAfterTextChanged { session.rememberUserId(it.toString()) }
    ui.submit.setOnClickListener {
        ui.userId.setText(session.userId)
        session.login()
    }
    ui.userId.setOnEditorActionListener { _, action, _ ->
        action == EditorInfo.IME_ACTION_GO && ui.submit.performClick()
    }
    displayAccountState = { state, error ->
        ui.userId.isEnabled = !state.busy
        ui.submit.isEnabled = !state.busy
        ui.submit.setText(if (state.busy) R.string.login_signing_in else R.string.login_sign_in)
        ui.error.text = error
        ui.error.isVisible = error != null
    }
}
