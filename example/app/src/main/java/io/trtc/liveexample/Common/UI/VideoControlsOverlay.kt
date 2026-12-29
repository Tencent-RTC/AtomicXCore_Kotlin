package io.trtc.liveexample.Common.UI

import android.app.UiModeManager
import android.os.Build
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import io.trtc.liveexample.R

/** Overlay the audio controls without reducing the opacity of their text or buttons. */
internal object VideoControlsOverlay {
    fun attach(stage: FrameLayout, controls: View, owner: LifecycleOwner) {
        val parent = stage.parent as LinearLayout
        parent.removeView(stage)
        parent.removeView(controls)
        val frame = FrameLayout(parent.context)
        frame.addView(stage, FrameLayout.LayoutParams(-1, -1))
        frame.addView(controls, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        parent.addView(frame, LinearLayout.LayoutParams(-1, 0, 1f))
        controls.setBackgroundResource(R.color.video_panel)
        if (Build.VERSION.SDK_INT < 34) return

        val manager = parent.context.getSystemService(UiModeManager::class.java)
        val listener = UiModeManager.ContrastChangeListener { contrast ->
            controls.setBackgroundResource(if (contrast > 0f) android.R.color.white else R.color.video_panel)
        }
        owner.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                manager.addContrastChangeListener(parent.context.mainExecutor, listener)
                listener.onContrastChanged(manager.contrast)
            }

            override fun onStop(owner: LifecycleOwner) {
                manager.removeContrastChangeListener(listener)
            }
        })
    }
}
