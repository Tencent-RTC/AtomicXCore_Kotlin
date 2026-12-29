package io.trtc.liveexample.App.ExampleList

import android.view.View
import android.widget.LinearLayout
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.view.isNotEmpty
import io.trtc.liveexample.App.MainActivity
import io.trtc.liveexample.R
import io.trtc.liveexample.databinding.ExampleRowBinding
import io.trtc.liveexample.databinding.HomeBinding

internal fun MainActivity.showExampleList() {
    binding.title.setText(R.string.home_title)
    val home = HomeBinding.inflate(layoutInflater, binding.content, true)
    home.account.text = getString(R.string.home_current_account, session.userId)
    addExampleRows(home.basic, ExampleCatalog.basic)
    addExampleRows(home.advanced, ExampleCatalog.advanced)

    displayAccountState = { state, error ->
        home.error.text = error
        home.error.isVisible = error != null
        if (error != null) home.root.smoothScrollTo(0, 0)
        for (group in listOf(home.basic, home.advanced)) {
            group.children.forEach { it.isEnabled = !state.busy }
        }
    }
}

private fun MainActivity.addExampleRows(section: LinearLayout, examples: List<ExampleCatalog>) {
    section.clipToOutline = true
    for (example in examples) {
        if (section.isNotEmpty()) {
            val divider = View(this).apply { setBackgroundResource(R.color.separator) }
            section.addView(divider, LinearLayout.LayoutParams(-1, dp(1)).apply {
                marginStart = dp(58)
                marginEnd = dp(14)
            })
        }
        val row = ExampleRowBinding.inflate(layoutInflater, section, true)
        row.icon.setImageResource(example.icon)
        row.name.setText(example.title)
        row.description.setText(example.description)
        row.root.tag = example.id
        row.root.contentDescription = getString(R.string.home_row_accessibility, row.name.text, row.description.text)
        row.root.setOnClickListener { coordinator.openExample(example) }
    }
}
