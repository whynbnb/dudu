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

**Connect to any host, from anywhere—on your Android phone or tablet.** Dudu speaks
SSH, Mosh, and Tailscale SSH, with password, key, OpenSSH certificate (including
detail/expiry inspection), keyboard-interactive auth, encrypted key and PuTTY `.ppk`
import, host-key fingerprint verification, and chained jump hosts—so even complex
remote setups are one tap away on small screens and large tablet layouts alike. It also offers quick connect with stored keys
and recent connections, host multi-select actions plus drag reordering and persistent
group ordering/collapse state, SFTP browsing and editing with
multi-select copy/move, a background transfer queue with resume/retry, recursive
folder upload and conflict handling, streaming/zip downloads, transfer cancel, and
new files,
SOCKS5 dynamic forwarding, 400+ Ghostty themes, custom terminal fonts, tmux/zmx/herdr
session multiplexer auto-attach, terminal
scrollback search, adjustable scrollback and bell feedback, session transcript
recording, an English/Simplified Chinese interface, multi-session tabs with
rename/color/pin, restart restore, tablet terminal/files split and dual-terminal
split view, IPv4/reconnect tuning, and
full local backups with optional master-key protection. Settings are searchable,
command snippets can run in a terminal or in batches across selected hosts,
clipboard auto-clear and delayed app-lock relocking are configurable, PuTTY `.ppk`
keys can be imported, hosts can be pinned as home-screen shortcuts, host key
changes show old/new fingerprint comparison, and notifications expose quick
actions. Saved secrets are encrypted with Android Keystore, and an optional local
diagnostic log can be enabled for troubleshooting. It is a fork of
[Chuchu](https://github.com/jossephus/chuchu) by
[jossephus](https://github.com/jossephus) and retains the MIT license in
[LICENSE](./LICENSE).

## Screenshots

### Phone

<table>
  <tr>
    <td align="center"><a href="./docs/images/server-list.png"><img src="./docs/images/server-list.png" alt="Server list dark" width="260" /></a><br/>Server list (dark)</td>
    <td align="center"><a href="./docs/images/server-list-light.png"><img src="./docs/images/server-list-light.png" alt="Server list light" width="260" /></a><br/>Server list (light)</td>
  </tr>
  <tr>
    <td align="center"><a href="./docs/images/add-server.png"><img src="./docs/images/add-server.png" alt="Add server" width="260" /></a><br/>Add server</td>
    <td align="center"><a href="./docs/images/settings.png"><img src="./docs/images/settings.png" alt="Settings" width="260" /></a><br/>Settings</td>
  </tr>
</table>

### Tablet

<table>
  <tr>
    <td align="center"><a href="./docs/images/server-list-tablet.png"><img src="./docs/images/server-list-tablet.png" alt="Server list dark on tablet" width="360" /></a><br/>Server list (dark)</td>
    <td align="center"><a href="./docs/images/server-list-light-tablet.png"><img src="./docs/images/server-list-light-tablet.png" alt="Server list light on tablet" width="360" /></a><br/>Server list (light)</td>
  </tr>
  <tr>
    <td align="center"><a href="./docs/images/add-server-tablet.png"><img src="./docs/images/add-server-tablet.png" alt="Add server on tablet" width="360" /></a><br/>Add server</td>
    <td align="center"><a href="./docs/images/settings-tablet.png"><img src="./docs/images/settings-tablet.png" alt="Settings on tablet" width="360" /></a><br/>Settings</td>
  </tr>
</table>

## Development

Dudu uses [mise](https://mise.jdx.dev/) for tooling and tasks. You also need an
Android SDK and NDK (Android Studio works); see the
[English development guide](./docs/en/development.md) or
[中文开发指南](./docs/zh/development.md) for full setup details.

```sh
mise install
mise run check
mise run build   # native JNI library
mise run debug   # fast debug APK (no native rebuild)
mise run apk     # full debug APK including native build
```

Other tasks: `mise run app`, `mise run run`, `mise run release`, `mise run test`, `mise run fmt`, `mise run lint`.

The debug APK uses application ID `me.whynbnb.dudu.debug` (Android IDs cannot contain hyphens) and is written to `android/app/build/outputs/apk/debug/app-debug.apk`.

## Documentation

- [Documentation index](./docs/README.md)
- [English](./docs/en/README.md)
- [中文](./docs/zh/README.md)
