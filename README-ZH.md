# AtomicXCore for Android

[English](README.md) | 简体中文

使用 AtomicXCore 在 Kotlin 应用中实现推拉流、观众连麦、主播 PK 和观众互动。

## 接入 SDK

在依赖仓库中启用 `mavenCentral()`，将以下依赖添加到应用模块的 `build.gradle.kts` 并同步 Gradle。以下版本与示例工程一致。

```kotlin
dependencies {
    implementation("io.trtc.uikit:atomicx-core:5.4.0.108")
}
```

## 直播 API 示例

在 Android Studio 中打开 [example/](example/)。示例支持 Android 7.0（API 24）及以上版本。查看[运行指南和 16 个示例](example/README-ZH.md)，了解登录配置并直接打开各功能的 Activity。

[TRTC 官方文档](https://trtc.io/document)
