<p align="center">
  <a href="./README.zh-CN.md">简体中文</a>
</p>

<p align="center">
  <img src="./docs/images/logo.png" alt="Dudu logo" width="48" height="48" />
</p>

<h1 align="center">Dudu</h1>

> Vibe Coding maintained (DeepSeek Flash V4.1 1214 / OpenCode / HITL)

<p align="center">
  A native Android SSH client powered by libghostty—built for phones, tablets, and real remote work.
</p>

<p align="center">
  <a href="https://github.com/whynbnb/dudu/releases/latest">Download</a> ·
  <a href="https://github.com/whynbnb/dudu/releases">Releases</a> ·
  <a href="./docs/en/README.md">English Docs</a> ·
  <a href="./docs/zh/README.md">中文文档</a>
</p>

<p align="center">
  <strong>Forked from <a href="https://github.com/jossephus/chuchu">Chuchu</a> by <a href="https://github.com/jossephus">jossephus</a></strong> · <a href="./LICENSE">MIT licensed</a>
</p>

---

**SSH that feels native on Android.** Dudu is a real terminal, not a WebView: libghostty renders every session through JNI, so typing, scrolling, colors, and inline images stay crisp and responsive on both phones and tablets.

### Highlights

- **Connect your way** — SSH, Mosh, and Tailscale SSH with password, key, OpenSSH certificate (detail/expiry view), and keyboard-interactive auth; encrypted key and PuTTY `.ppk` import; chained jump hosts; host-key fingerprint verification; stored-key quick connect, recent connections, and OpenSSH config import.
- **Sessions that follow you** — tmux/zmx/herdr discovery and auto-attach, per-host reuse-or-new session mode, session switching from the tab manager/command palette, multi-session tabs with rename/color/pin, terminal exit/disconnect detection with reconnect, restart restore, and resizable tablet terminal/files plus dual-terminal split views.
- **A terminal built for touch** — 400+ Ghostty themes, custom fonts, scrollback search, Kitty inline images, session transcript recording, adjustable scrollback, bell sound/vibration, floating controls, and configurable accessory keys.
- **SFTP without leaving the shell** — browse, edit, rename, chmod, create files/folders, and multi-select copy/move; background transfer queue with progress, resume, retry, and cancel; recursive folder upload, conflict handling (replace/keep both/skip), streaming downloads, and recursive folder ZIP export.
- **Hosts and shortcuts** — groups with remembered collapse state, pinned hosts, drag reordering, multi-select batch actions, batch commands across hosts, command snippets, and home-screen host shortcuts.
- **Network tooling** — local/remote port forwarding and SOCKS5 dynamic forwarding.
- **Security by default** — Android Keystore encryption for saved passwords/private keys/passphrases, app-lock with delayed relocking, bounded clipboard history with auto-clear, known-hosts management with old/new fingerprint comparison, and opt-in, local-only diagnostic logging with share from error screens.
- **Backup and restore** — full local backup of hosts, port forwards, SSH keys, settings, known hosts, and clipboard history, with optional master-key encryption.
- **Phone and tablet, both first-class** — responsive layouts with readable centered columns on large screens, generous touch targets, tablet two-pane settings, and terminal/files or dual-terminal splits, plus searchable settings with a remembered Advanced toggle and per-option reset, an About page with GitHub links and MIT license, notification quick actions, IPv4/reconnect tuning, dark/light/system themes, and an English/Simplified Chinese UI.
- **Flexible terminal toolbox** — use the draggable floating key or dock an icon-only sidebar to the left or right edge, and switch freely in Settings > Terminal > Toolbox & floating.
- **Built-in user guide** — complete offline English/Simplified Chinese documentation covering beginner quick start, daily terminal workflows, advanced networking, agent usage and troubleshooting, with topic search from the help button or Settings.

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
- [Feature status](./docs/en/feature-status.md)
- [English](./docs/en/README.md)
- [中文](./docs/zh/README.md)
