<p align="center">
  <img src="./assets/logo.png" alt="Dudu logo" width="48" height="48" />
</p>

<h1 align="center">Dudu</h1>

<p align="center">
 A Modern, Better, Native Android SSH client powered by libghostty
</p>

<p align="center">
  <a href="https://github.com/whynbnb/dudu/releases/latest">Download Latest</a> ·
  <a href="https://github.com/whynbnb/dudu/releases/">ChangeLog</a> ·
</p>

---

Dudu is a fork of [Chuchu](https://github.com/jossephus/chuchu), a native Android SSH client created by [jossephus](https://github.com/jossephus). The Android application id is `me.whynbnb.dudu`.

<table align="center" cellpadding="10">
  <tr>
    <td><img src="./assets/sample-3.jpg" alt="Dudu sample 3" height="420" /></td>
    <td><img src="./assets/sample-2.jpg" alt="Dudu sample 2" height="420" /></td>
    <td><img src="./assets/sample-1.jpg" alt="Dudu sample 1" height="420" /></td>
    <td><img src="./assets/sample-4.jpg" alt="Dudu sample 4" height="420" /></td>
  </tr>
</table>

Dudu is a native Android SSH client powered by libghostty, a terminal-first Compose UI, and has support for both standard SSH and Tailscale SSH workflows.

### Features
- tailscale, ssh password + key authentication
- image display using libghostty's kitty image protocol support
- more than 400 themes from the official ghostty repository
- configurable accessory keys and custom terminal actions
- per-host post-connect actions that autorun a selected custom action after SSH/Mosh connects or reconnects
- encrypted local import/export backups for SSH keys and server profiles
- beautiful and working terminal renderer with fully working resize, scrollback, focus, modifier keys, mouse actions

### Custom accessory characters

Open **Settings → terminal → accessory keys → customize**, enter a character in
**custom character**, choose **add character**, then **save**. For example, add a
backtick (`` ` ``) for a custom tmux prefix, or `?` for help shortcuts.

Each custom key sends one Unicode code point without appending Enter. Whitespace,
control characters, and multi-code-point sequences are not accepted; use the
existing Space and Enter keys when needed. Custom keys can be toggled in the
chooser and reordered by long-pressing and dragging their preview. Changes are
saved only when you choose **save**.

## Status

Dudu is a fork of Chuchu and is under active development. Report any bugs you find, and contributions are welcome.

### Getting Started

Checkout our [releases](https://github.com/whynbnb/dudu/releases) and download the APK from there.

- **Stable:** the latest non-prerelease build

## Stack

- Kotlin + Jetpack Compose for the Android app
- Zig for native build orchestration and JNI/native bridge code
- Ghostty VT for terminal emulation
- `libssh2` + `openssl` for the current native SSH path
- Room for local data storage

### Development - Prerequisites

Dudu uses [mise](https://mise.jdx.dev/) for its toolchain and development tasks.
You also need an Android SDK and NDK installed (for example through Android Studio);
mise uses `ANDROID_HOME` (falling back to `~/Android/Sdk`) and the newest NDK under
`$ANDROID_HOME/ndk`, or `ANDROID_NDK_HOME` if you set it explicitly.

1. Install the mise-managed tools and verify the environment:
```sh
mise install
mise run check
```
2. Build the native library:
```sh
mise run build
```
3. Build, install, or launch the app:
```sh
mise run apk   # debug APK
mise run app   # build, install, and launch on a connected device
```

Other tasks:
```sh
mise run test      # Android unit tests
mise run docs      # generate the static docs site
mise run docs-dev  # start the docs dev server
mise run fmt       # format Kotlin sources
mise run lint      # lint Kotlin/Gradle sources
```

The debug APK is written to `android/app/build/outputs/apk/debug/app-debug.apk`.
It must include `lib/arm64-v8a/libdudu_jni.so`; run `mise run build` (or use
`mise run apk`, which depends on it) before installing. Without the native library,
native SSH and key generation fail on device.

For manual native builds, set `ANDROID_NDK_HOME` or `ANDROID_NDK_ROOT` and run:
```sh
zig build jni -Dtarget=aarch64-linux-android
```
That copies `libdudu_jni.so` into `app/src/main/jniLibs/arm64-v8a/`.

## Upstream

Dudu is a fork of [Chuchu](https://github.com/jossephus/chuchu) by [jossephus](https://github.com/jossephus). The original project, releases, and history live at [github.com/jossephus/chuchu](https://github.com/jossephus/chuchu). The original inspiration, design, and implementation are credited to the upstream author, and this fork retains the MIT license in [LICENSE](./LICENSE). The encrypted backup container format remains compatible with upstream Chuchu backups.

## Inspiration

The original project was inspired by [vvterm](https://github.com/vivy-company/vvterm), an iOS SSH client. Chuchu came from the desire to have a native SSH client for Android.

## Project Name

The upstream name chuchu is one of the original author's favorite characters from the amharic book [Yesinbit Kelemat](https://www.goodreads.com/book/show/30759971) [translated to colors of adios]. This fork has been renamed to Dudu.

## Demo

<p align="center">
  <img src="./assets/dudu_demo.gif" width="400" alt="Dudu demo" />
</p>
