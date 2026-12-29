# AtomicXCore API Examples · Android

[English](README.md) | 简体中文

## 运行示例

1. 在 Android Studio 中打开 `example/` 目录，使用 JDK 17、Android SDK 36 和工程自带的 Gradle 8.14 Wrapper。
2. 在 [TRTC 控制台](https://console.trtc.io/app) 创建应用并开通直播服务。
3. 在 [GenerateTestUserSig.kt](app/src/main/java/io/trtc/liveexample/Debug/GenerateTestUserSig.kt) 中填写 `SDKAPPID` 和 `SECRETKEY`。默认空配置无法登录。
4. 同步 Gradle，在 Android 7.0（API 24）及以上的 ARM 设备上运行 `app`，输入用户 ID 登录，并按提示补全资料。

> 不要提交填入的凭证。本地生成 [UserSig](https://trtc.io/document/35166) 仅用于测试，正式业务请从服务端获取 UserSig。

也可以在仓库根目录执行以下命令构建调试包

```sh
cd example
./gradlew :app:assembleDebug
```

## 体验直播

在两台设备上用同一应用下的不同用户 ID 登录。第一台打开「主播开播」，允许使用摄像头和麦克风后开播。第二台打开「观看直播」，输入相同的房间 ID。体验连麦时，两端分别进入「主播连麦管理」和「观众连麦」。

## 基础示例

- [主播开播](app/src/main/java/io/trtc/liveexample/Basic/StartLive/StartLiveActivity.kt)
- [获取直播列表](app/src/main/java/io/trtc/liveexample/Basic/LiveList/LiveListActivity.kt)
- [观看直播](app/src/main/java/io/trtc/liveexample/Basic/WatchLive/WatchLiveActivity.kt)
- [主播连麦管理](app/src/main/java/io/trtc/liveexample/Basic/CoGuest-Host/HostCoGuestManagementActivity.kt)
- [观众连麦](app/src/main/java/io/trtc/liveexample/Basic/CoGuest-Audience/AudienceCoGuestActivity.kt)

## 进阶示例

- [主播连线](app/src/main/java/io/trtc/liveexample/Advanced/CoHost/CoHostActivity.kt)
- [主播 PK](app/src/main/java/io/trtc/liveexample/Advanced/PK/BattleActivity.kt)
- [音视频设备控制](app/src/main/java/io/trtc/liveexample/Advanced/DeviceControl/DeviceControlActivity.kt)
- [基础美颜](app/src/main/java/io/trtc/liveexample/Advanced/BasicBeauty/BasicBeautyActivity.kt)
- [音效与耳返](app/src/main/java/io/trtc/liveexample/Advanced/AudioEffect/AudioEffectActivity.kt)
- [背景音乐](app/src/main/java/io/trtc/liveexample/Advanced/BackgroundMusic/BackgroundMusicActivity.kt)
- [评论收发](app/src/main/java/io/trtc/liveexample/Advanced/Barrage/BarrageActivity.kt)
- [点赞](app/src/main/java/io/trtc/liveexample/Advanced/Like/LikeActivity.kt)
- [礼物收发](app/src/main/java/io/trtc/liveexample/Advanced/Gift/GiftActivity.kt)
- [观众管理](app/src/main/java/io/trtc/liveexample/Advanced/AudienceManagement/AudienceManagementActivity.kt)
- [直播状态与统计](app/src/main/java/io/trtc/liveexample/Advanced/LiveStatistics/LiveStatisticsActivity.kt)

[ExampleCatalog.kt](app/src/main/java/io/trtc/liveexample/App/ExampleList/ExampleCatalog.kt) 登记各示例入口及其目标 Activity。 [Common/](app/src/main/java/io/trtc/liveexample/Common/) 包含公共控件、权限处理和生命周期辅助代码。
