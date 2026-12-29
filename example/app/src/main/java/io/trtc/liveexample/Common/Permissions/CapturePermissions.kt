package io.trtc.liveexample.Common.Permissions

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.trtc.liveexample.R

internal enum class Capture(val permission: String, val label: Int) {
    CAMERA(Manifest.permission.CAMERA, R.string.common_camera),
    MIC(Manifest.permission.RECORD_AUDIO, R.string.common_microphone),
}

internal class CapturePermissions(private val activity: ComponentActivity) {
    private var rationale: AlertDialog? = null
    private var onResult: (() -> Unit)? = null
    private val launcher = activity.registerForActivityResult(RequestMultiplePermissions()) {
        resolvePermissions()
    }

    fun granted(device: Capture) =
        activity.checkSelfPermission(device.permission) == PackageManager.PERMISSION_GRANTED

    fun request(devices: Set<Capture>, onResolved: (Set<Capture>) -> Unit) {
        if (onResult != null) return
        val missing = devices.filterNot(::granted)
        if (missing.isEmpty()) return onResolved(devices)

        onResult = { onResolved(devices.filterTo(mutableSetOf(), ::granted)) }
        val permissions = missing.map { it.permission }.toTypedArray()
        if (permissions.none(activity::shouldShowRequestPermissionRationale)) {
            launcher.launch(permissions)
            return
        }

        val label = missing.singleOrNull()?.label ?: R.string.capture_permission_both
        rationale = MaterialAlertDialogBuilder(activity)
            .setMessage(activity.getString(R.string.capture_permission_reason, activity.getString(label)))
            .setNegativeButton(R.string.common_cancel) { _, _ -> resolvePermissions() }
            .setPositiveButton(R.string.capture_continue) { _, _ -> launcher.launch(permissions) }
            .setOnCancelListener { resolvePermissions() }
            .show()
    }

    private fun resolvePermissions() {
        val result = onResult
        onResult = null
        result?.invoke()
    }

    fun cancel() {
        rationale?.dismiss()
        rationale = null
        onResult = null
    }
}
