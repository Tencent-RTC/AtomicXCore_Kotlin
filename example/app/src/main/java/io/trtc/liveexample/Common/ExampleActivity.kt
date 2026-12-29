package io.trtc.liveexample.Common

import android.os.Bundle
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.trtc.liveexample.App.ExampleList.ExampleCatalog
import io.trtc.liveexample.App.LiveApplication
import io.trtc.liveexample.App.Page
import io.trtc.liveexample.Common.UI.ExampleScreen
import io.trtc.liveexample.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal abstract class ExampleActivity : AppCompatActivity() {
    private val account by lazy { (application as LiveApplication).account }
    protected val userID get() = account.userId
    protected val pageScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    protected lateinit var screen: ExampleScreen
    protected val controls get() = screen.controls
    protected open val exampleTitle get() = ExampleCatalog.entries.first { it.destination == javaClass }.title
    private var dialog: AlertDialog? = null

    final override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (account.state.value.page != Page.HOME) {
            finish()
            return
        }
        enableEdgeToEdge()
        screen = ExampleScreen(layoutInflater, exampleTitle, ::handleBack)
        setContentView(screen.root)
        onBackPressedDispatcher.addCallback(this) { handleBack() }
        setupExample()
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                if (pageScope.isActive) onForeground()
            }

            override fun onStop(owner: LifecycleOwner) {
                if (pageScope.isActive) onBackground()
            }
        })
        lifecycleScope.launch {
            account.state.collect { if (it.page != Page.HOME) finish() }
        }
    }

    protected open fun onForeground() {}
    protected open fun onBackground() {}
    protected abstract fun setupExample()
    protected abstract fun closeExample()
    protected open fun handleBack() = finish()

    protected fun showMessage(text: String?) = screen.showMessage(text)

    protected fun showError(code: Int, desc: String) {
        showMessage(getString(R.string.common_sdk_error, code, desc))
    }

    protected fun confirmAction(message: String, action: Int, onConfirm: () -> Unit) {
        if (dialog?.isShowing == true || isFinishing) return
        dialog = MaterialAlertDialogBuilder(this)
            .setMessage(message)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(action) { _, _ -> onConfirm() }
            .show()
    }

    protected fun dismissConfirmation() {
        dialog?.dismiss()
        dialog = null
    }

    private fun releaseExample() {
        if (!pageScope.isActive) return
        pageScope.cancel()
        dismissConfirmation()
        if (::screen.isInitialized) closeExample()
    }

    final override fun finish() {
        releaseExample()
        super.finish()
    }

    final override fun onDestroy() {
        releaseExample()
        super.onDestroy()
    }
}
