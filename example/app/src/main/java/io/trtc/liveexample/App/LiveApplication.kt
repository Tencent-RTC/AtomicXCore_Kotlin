package io.trtc.liveexample.App

import android.app.Application

class LiveApplication : Application() {
    // The SDK session and in-flight operations survive activity recreation.
    val account by lazy { AccountSession(this) }
}
