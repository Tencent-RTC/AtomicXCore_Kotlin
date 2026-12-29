package io.trtc.liveexample.App

import android.content.Intent
import io.trtc.liveexample.App.ExampleList.ExampleCatalog

internal class AppCoordinator(private val activity: MainActivity) {
    private var openingExample = false

    fun openExample(example: ExampleCatalog) {
        val account = activity.session.state.value
        if (openingExample || account.page != Page.HOME || account.busy) return
        openingExample = true
        activity.startActivity(Intent(activity, example.destination))
    }

    fun onHomeResumed() {
        openingExample = false
    }
}
