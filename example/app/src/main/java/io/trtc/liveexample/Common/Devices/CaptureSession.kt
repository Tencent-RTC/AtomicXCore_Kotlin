package io.trtc.liveexample.Common.Devices

import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import io.trtc.liveexample.Common.Permissions.Capture
import io.trtc.liveexample.Common.Permissions.CapturePermissions
import io.trtc.liveexample.R
import io.trtc.tuikit.atomicxcore.api.CompletionHandler
import io.trtc.tuikit.atomicxcore.api.device.DeviceStore
import java.lang.ref.WeakReference

/** Track the requested devices across Android background transitions and uncancellable SDK opens. */
internal class CaptureSession(
    private val activity: ComponentActivity,
    private val showMessage: (String?) -> Unit,
    private val onChange: () -> Unit = {},
) : DefaultLifecycleObserver {
    private val permissions = CapturePermissions(activity)
    private val requested = mutableMapOf<Capture, (CompletionHandler) -> Unit>()
    private val opening = mutableMapOf<Capture, OpenRequest>()
    private var requesting = emptySet<Capture>()
    private var foreground = false
    private var interrupted = false

    init {
        activity.lifecycle.addObserver(this)
    }

    fun isRequested(device: Capture) = device in requested

    fun isBusy(device: Capture) = device in requesting || device in opening

    fun requestAccess(vararg devices: Capture, onResult: (Set<Capture>) -> Unit) {
        if (requesting.isNotEmpty()) return
        requesting = devices.toSet()
        onChange()
        permissions.request(requesting) { granted ->
            val denied = requesting - granted
            requesting = emptySet()
            onResult(granted)
            if (denied.isNotEmpty()) showDenial(denied)
            onChange()
        }
    }

    private fun showDenial(denied: Set<Capture>) {
        val device = denied.singleOrNull()
        val message = if (device != null) {
            activity.getString(R.string.capture_permission_denied, activity.getString(device.label))
        } else {
            activity.getString(R.string.capture_permissions_denied)
        }
        showMessage(message)
    }

    fun requestOpen(device: Capture, start: (CompletionHandler) -> Unit) {
        if (device in opening) return
        requested[device] = start
        if (foreground && !interrupted) startCapture(device)
    }

    fun cancelOpen(device: Capture) {
        requested.remove(device)
        opening.remove(device)
    }

    private fun startCapture(device: Capture) {
        val start = requested[device] ?: return
        if (!permissions.granted(device)) {
            cancelOpen(device)
            showDenial(setOf(device))
            onChange()
            return
        }
        val request = OpenRequest(device)
        opening[device] = request
        onChange()
        start(request)
    }

    override fun onStart(owner: LifecycleOwner) {
        foreground = true
        current = WeakReference(this)
        if (!interrupted) requested.keys.toList().forEach(::startCapture)
    }

    override fun onStop(owner: LifecycleOwner) {
        foreground = false
        opening.clear()
        if (current.get() === this) {
            current.clear()
            if (!interrupted) requested.keys.forEach(::closeDevice)
        }
    }

    fun setAudioInterrupted(value: Boolean) {
        if (interrupted == value) return
        interrupted = value
        if (current.get() !== this) return
        if (interrupted) {
            opening.clear()
            requested.keys.forEach(::closeDevice)
        } else {
            requested.keys.toList().forEach(::startCapture)
        }
    }

    fun reset() {
        permissions.cancel()
        interrupted = false
        requesting = emptySet()
        requested.clear()
        opening.clear()
    }

    private fun finishOpen(device: Capture, error: String?) {
        opening.remove(device)
        if (error != null) {
            requested.remove(device)
            // A previous page's late success may have opened the same device meanwhile.
            closeDevice(device)
            showMessage(error)
        }
        onChange()
    }

    private class OpenRequest(private val device: Capture) : CompletionHandler {
        override fun onSuccess() {
            main.post {
                val owner = current.get()
                when {
                    owner?.opening?.get(device) === this -> owner.finishOpen(device, null)
                    owner == null || owner.interrupted || device !in owner.requested -> closeDevice(device)
                }
            }
        }

        override fun onFailure(code: Int, desc: String) {
            main.post {
                val owner = current.get() ?: return@post
                if (owner.opening[device] !== this) return@post
                val label = owner.activity.getString(device.label)
                owner.finishOpen(device, owner.activity.getString(R.string.capture_failed, label, code, desc))
            }
        }
    }

    private companion object {
        val main = Handler(Looper.getMainLooper())
        var current = WeakReference<CaptureSession>(null)

        fun closeDevice(device: Capture) {
            val devices = DeviceStore.shared()
            when (device) {
                Capture.CAMERA -> devices.closeLocalCamera()
                Capture.MIC -> devices.closeLocalMicrophone()
            }
        }
    }
}
