package io.trtc.liveexample.Common.Lifecycle

import io.trtc.tuikit.atomicxcore.api.CompletionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** A room may close and reopen while the activity remains on screen. */
internal fun CoroutineScope.childScope() =
    CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))

internal fun CoroutineScope.completion(
    onFailure: (Int, String) -> Unit,
    onSuccess: () -> Unit = {},
) = object : CompletionHandler {
    override fun onSuccess() {
        launch { onSuccess.invoke() }
    }

    override fun onFailure(code: Int, desc: String) {
        launch { onFailure.invoke(code, desc) }
    }
}
