<p align="center">
  <a href="./README.zh-CN.md">简体中文</a>
</p>

<p align="center">
  <img src="./docs/images/logo.png" alt="Dudu logo" width="48" height="48" />
</p>

<h1 align="center">Dudu</h1>

> Vibe Coding maintained (DeepSeek Flash V4.1 1214 / OpenCode / HITL)

<p align="center">
  A modern, native Android SSH client powered by libghostty.
</p>

<p align="center">
  <a href="https://github.com/whynbnb/dudu/releases/latest">Download</a> ·
  <a href="https://github.com/whynbnb/dudu/releases">Releases</a> ·
  <a href="./docs/en/README.md">English Docs</a> ·
  <a href="./docs/zh/README.md">中文文档</a>
</p>

---

Dudu supports SSH, Mosh, Tailscale SSH, SFTP file browsing, 400+ Ghostty themes,
multi-session tabs, and encrypted local backups. It is a fork of
[Chuchu](https://github.com/jossephus/chuchu) by
[jossephus](https://github.com/jossephus) and retains the MIT license in
[LICENSE](./LICENSE).

## Development

Dudu uses [mise](https://mise.jdx.dev/) for tooling and tasks. You also need an
Android SDK and NDK (Android Studio works); see the
[English development guide](./docs/en/development.md) or
[中文开发指南](./docs/zh/development.md) for full setup details.

```sh
mise install
mise run check
mise run build   # native JNI library
mise run apk     # debug APK
```

Other tasks: `mise run app`, `mise run test`, `mise run fmt`, `mise run lint`.

The debug APK is written to
`android/app/build/outputs/apk/debug/app-debug.apk`.

## Documentation

- [Documentation index](./docs/README.md)
- [English](./docs/en/README.md)
- [中文](./docs/zh/README.md)
