# AtomicXCore for Android

English | [简体中文](README-ZH.md)

Use AtomicXCore to build live streaming features in Kotlin, including playback, co-guest sessions, host battles and audience interactions.

## Add the SDK

Enable `mavenCentral()` in your dependency repositories. Add the dependency below to your app module’s `build.gradle.kts` and sync Gradle. This is the version used by the example.

```kotlin
dependencies {
    implementation("io.trtc.uikit:atomicx-core:5.4.0.108")
}
```

## Live streaming API examples

Open [example/](example/) in Android Studio. The app targets Android 7.0 (API 24) and later. See the [setup guide and 16 examples](example/README.md) for sign-in instructions and links to each Activity.

[TRTC documentation](https://trtc.io/document)
