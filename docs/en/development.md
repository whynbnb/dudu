# Development

Toolchain, mise tasks, builds, and environment checks for Dudu.

[中文](../zh/development.md) · [Documentation index](../README.md)

Dudu uses [mise](https://mise.jdx.dev/) for tool versions and development tasks. Project settings live in [`mise.toml`](../../mise.toml); all build commands run locally.

## 1. Toolchain

`mise install` manages these tools:

- **Android/JVM**: Java 17 for Gradle and Android builds
- **Native**: Zig 0.17.0 and Rust stable with Android targets
- **Kotlin tooling**: ktfmt and ktlint

Android SDK/NDK are machine-level installs: install them with Android Studio or Android command-line tools, then make sure `ANDROID_HOME` points to the SDK (default: `~/Android/Sdk`). Tasks use the newest NDK under `$ANDROID_HOME/ndk`, or `ANDROID_NDK_HOME` if set.

## 2. Setup

```sh
mise install
mise run check
```

`mise run check` verifies Java, Zig, Rust, the Android SDK, and the Android NDK.

## 3. Build and run

- `mise run build` — compile the native JNI library into `android/app/src/main/jniLibs/arm64-v8a/libdudu_jni.so` (and the other configured ABIs).
- `mise run apk` — build the debug APK (depends on `build`).
- `mise run debug` — fast debug APK build without rebuilding the native JNI library; use this for normal UI/Kotlin iteration.
- `mise run app` — build, install, and launch Dudu on a connected device.
- `mise run run` — fast install and launch of the debug APK without rebuilding native code.
- `mise run release` — build the arm64-v8a release APK; run it only when preparing a release (R8, resource shrinking and signing make it much slower).
- `mise run test` — run Android unit tests.
- `mise run fmt` / `mise run lint` — format or lint Kotlin sources.

The debug APK is written to `android/app/build/outputs/apk/debug/app-debug.apk`. It uses application ID `me.whynbnb.dudu.debug` with app name **Dudu Debug**, so it can be installed alongside the release app (`me.whynbnb.dudu`). Android application IDs cannot contain hyphens, so `.debug` is used instead of `-debug`. It must include `libdudu_jni.so`; without the native library, SSH and key generation fail on device.

## 4. Manual native build

```sh
export ANDROID_NDK_HOME=/path/to/android-ndk
cd zig-src
zig build jni -Dtarget=aarch64-linux-android
```

Then build the Android app with:

```sh
cd android
./gradlew assembleDebug
```

## 5. Environment sanity check

```sh
mise run check
mise current
```

All required tools and Android paths should resolve before running a build.

For suggested Zig patterns and style notes, see [Zig notes](zig-style.md). They are reference guidance only, not mandatory rules.
