# 开发指南

Dudu 的工具链、mise 任务、编译流程与环境检查。

[English](../en/development.md) · [文档首页](../README.md)

Dudu 使用 [mise](https://mise.jdx.dev/) 管理工具版本和开发任务。项目配置位于 [`mise.toml`](../../mise.toml)，所有构建命令都在本地执行。

## 1. 工具链

`mise install` 管理以下工具：

- **Android/JVM**：Gradle 与 Android 构建使用的 Java 21
- **原生开发**：Zig 0.17.0，以及带 Android 目标的 Rust stable
- **Kotlin 工具**：ktfmt 与 ktlint

Android SDK/NDK 需要在本机安装：可以使用 Android Studio 或 Android 命令行工具，然后确保 `ANDROID_HOME` 指向 SDK 目录（默认：`~/Android/Sdk`）。任务会使用 `$ANDROID_HOME/ndk` 下最新的 NDK；如果设置了 `ANDROID_NDK_HOME`，则优先使用它。

## 2. 初始化

```sh
mise install
mise run check
```

`mise run check` 会检查 Java、Zig、Rust、Android SDK 和 Android NDK。

## 3. 编译与运行

- `mise run build` — 编译原生 JNI 库到 `android/app/src/main/jniLibs/arm64-v8a/libdudu_jni.so`（以及其他已配置 ABI）。
- `mise run apk` — 构建 debug APK（依赖 `build`）。
- `mise run debug` — 快速构建 debug APK，不重新编译原生 JNI 库；日常修改 Kotlin/界面时用这个。
- `mise run app` — 构建、安装并在已连接设备上启动 Dudu。
- `mise run run` — 快速安装并启动 debug APK，不重新编译原生代码。
- `mise run release` — 构建 arm64-v8a release APK；仅发布时运行（R8 压缩、资源裁剪和签名会明显更慢）。
- `mise run test` — 运行 Android 单元测试。
- `mise run fmt` / `mise run lint` — 格式化或检查 Kotlin 源码。

Debug APK 输出在 `android/app/build/outputs/apk/debug/app-debug.apk`。Debug 应用使用独立包名 `me.whynbnb.dudu.debug`，名称显示为 **Dudu Debug**，可与正式版（`me.whynbnb.dudu`）同时安装。Android 包名不允许连字符，所以使用 `.debug` 而不是 `-debug`。APK 必须包含 `libdudu_jni.so`；缺少原生库时，设备上的 SSH 与密钥生成功能会失败。

## 4. 手动构建原生库

```sh
export ANDROID_NDK_HOME=/path/to/android-ndk
cd zig-src
zig build jni -Dtarget=aarch64-linux-android
```

然后构建 Android 应用：

```sh
cd android
./gradlew assembleDebug
```

## 5. 环境检查

```sh
mise run check
mise current
```

运行构建前，所有必需工具和 Android 路径都应能正常解析。

Zig 编码模式与风格建议见 [Zig 说明](zig-style.md)。这些内容仅为参考建议，不是强制要求。
