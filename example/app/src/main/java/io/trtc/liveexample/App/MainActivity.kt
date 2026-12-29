package io.trtc.liveexample.App

import io.trtc.liveexample.App.Login.showLogin
import io.trtc.liveexample.App.Login.showProfileSetup
import io.trtc.liveexample.App.ExampleList.showExampleList
import io.trtc.liveexample.Common.UI.applyScreenInsets
import android.os.Bundle
import android.widget.ScrollView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.*
import androidx.lifecycle.*
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.trtc.liveexample.R
import io.trtc.liveexample.databinding.*
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity() {
    internal val session by lazy { (application as LiveApplication).account }
    internal lateinit var binding: ActivityMainBinding
    private var page: Page? = null
    private var dialog: AlertDialog? = null
    internal val coordinator = AppCoordinator(this)
    internal var displayAccountState: (AccountState, String?) -> Unit = { _, _ -> }
    internal var clearPage: () -> Unit = {}
    internal fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applyScreenInsets()
        binding.logout.setOnClickListener {
            dialog = MaterialAlertDialogBuilder(this)
                .setMessage(R.string.login_log_out_confirmation)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.login_log_out) { _, _ -> session.logout() }.show()
        }
        binding.logout.addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
            if (view.isVisible) {
                val inset = view.width + dp(6)
                val titleWidth = binding.title.paint.measureText(binding.title.text.toString())
                val canCenter = binding.root.width - inset * 2 >= titleWidth
                binding.title.updatePaddingRelative(start = if (canCenter) inset else dp(12), end = inset)
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                session.state.collect { state ->
                    if (page != state.page) showPage(state.page)
                    binding.logout.isEnabled = !state.busy
                    val error = state.error?.let {
                        if (it.code == null) getString(it.message) else getString(it.message, it.code, it.detail)
                    }
                    displayAccountState(state, error)
                }
            }
        }
    }

    private fun showPage(next: Page) {
        clearPage()
        clearPage = {}
        dialog?.dismiss()
        WindowCompat.getInsetsController(window, binding.root).hide(WindowInsetsCompat.Type.ime())
        binding.content.removeAllViews()
        binding.logout.maxWidth = dp(resources.configuration.screenWidthDp / 3)
        binding.logout.isVisible = next == Page.HOME
        binding.title.setPadding(0, dp(10), 0, dp(10))
        page = next
        when (next) {
            Page.LOGIN -> showLogin()
            Page.PROFILE -> showProfileSetup()
            Page.HOME -> showExampleList()
        }
    }

    internal fun showForm(scroll: ScrollView, title: Int) {
        binding.title.setText(title)
        binding.content.addView(scroll)
        scroll.doOnLayout {
            val horizontal = maxOf(dp(24), (it.width - dp(520)) / 2)
            scroll.getChildAt(0).updatePadding(left = horizontal, right = horizontal)
        }
    }

    override fun onResume() {
        super.onResume()
        coordinator.onHomeResumed()
    }

    override fun onDestroy() {
        clearPage()
        dialog?.dismiss()
        super.onDestroy()
    }
}
