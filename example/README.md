# AtomicXCore API Examples · Android

English | [简体中文](README-ZH.md)

## Run the app

1. Open the `example/` directory in Android Studio. Use JDK 17, Android SDK 36 and the included Gradle 8.14 wrapper.
2. Create an app and enable live streaming in the [TRTC console](https://console.trtc.io/app).
3. Set `SDKAPPID` and `SECRETKEY` in [GenerateTestUserSig.kt](app/src/main/java/io/trtc/liveexample/Debug/GenerateTestUserSig.kt). The default values disable sign-in.
4. Sync Gradle and run `app` on an ARM device with Android 7.0 (API 24) or later. Enter a user ID and complete your profile if prompted.

> Keep credentials out of version control. Local [UserSig generation](https://trtc.io/document/35166) is for testing only. In production, request a UserSig from your server.

To build from the repository root

```sh
cd example
./gradlew :app:assembleDebug
```

## Try a live stream

Sign in on two devices with different user IDs in the same application. On the first device, open **Go Live**, grant camera and microphone access and start streaming. On the second device, open **Watch Live** and enter the same room ID. To try co-guest requests, use **Host Co-Guest Management** and **Audience Co-Guest** on the two devices.

## Basics

- [Go Live](app/src/main/java/io/trtc/liveexample/Basic/StartLive/StartLiveActivity.kt)
- [Live Stream List](app/src/main/java/io/trtc/liveexample/Basic/LiveList/LiveListActivity.kt)
- [Watch Live](app/src/main/java/io/trtc/liveexample/Basic/WatchLive/WatchLiveActivity.kt)
- [Host Co-Guest Management](app/src/main/java/io/trtc/liveexample/Basic/CoGuest-Host/HostCoGuestManagementActivity.kt)
- [Audience Co-Guest](app/src/main/java/io/trtc/liveexample/Basic/CoGuest-Audience/AudienceCoGuestActivity.kt)

## Advanced

- [Host Connection](app/src/main/java/io/trtc/liveexample/Advanced/CoHost/CoHostActivity.kt)
- [Host PK](app/src/main/java/io/trtc/liveexample/Advanced/PK/BattleActivity.kt)
- [Audio & Video Devices](app/src/main/java/io/trtc/liveexample/Advanced/DeviceControl/DeviceControlActivity.kt)
- [Basic Beauty Effects](app/src/main/java/io/trtc/liveexample/Advanced/BasicBeauty/BasicBeautyActivity.kt)
- [Audio Effects & Monitoring](app/src/main/java/io/trtc/liveexample/Advanced/AudioEffect/AudioEffectActivity.kt)
- [Background Music](app/src/main/java/io/trtc/liveexample/Advanced/BackgroundMusic/BackgroundMusicActivity.kt)
- [Live Comments](app/src/main/java/io/trtc/liveexample/Advanced/Barrage/BarrageActivity.kt)
- [Likes](app/src/main/java/io/trtc/liveexample/Advanced/Like/LikeActivity.kt)
- [Live Gifts](app/src/main/java/io/trtc/liveexample/Advanced/Gift/GiftActivity.kt)
- [Audience Management](app/src/main/java/io/trtc/liveexample/Advanced/AudienceManagement/AudienceManagementActivity.kt)
- [Live Status & Statistics](app/src/main/java/io/trtc/liveexample/Advanced/LiveStatistics/LiveStatisticsActivity.kt)

[ExampleCatalog.kt](app/src/main/java/io/trtc/liveexample/App/ExampleList/ExampleCatalog.kt) maps each entry to its Activity. [Common/](app/src/main/java/io/trtc/liveexample/Common/) contains shared views, permission handling and lifecycle helpers.
