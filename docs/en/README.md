# Dudu

A modern, native Android SSH client powered by libghostty.

[中文文档](../zh/README.md)

## Features

- **Connect to any host, from anywhere—on your Android phone or tablet:** SSH, Mosh, and Tailscale SSH with password, key, OpenSSH certificate (with detail/expiry view), and keyboard-interactive auth; encrypted private-key and unencrypted PuTTY .ppk import; host-key fingerprint verification; and chained jump hosts, with layouts tailored to both phones and tablets
- Host organization with groups, pinned hosts, drag reordering, reorderable groups with remembered collapse state, multi-select batch actions, batch command execution across selected hosts, home-screen host shortcuts, SFTP-style editing, quick connect with stored keys and recent connections, and OpenSSH config import
- tmux, zmx, and herdr session multiplexer discovery and auto-attach, with a per-host choice to reuse an existing session or create a new one and switch sessions from the tab manager/command palette
- Native terminal renderer using libghostty via JNI
- Kitty image protocol for inline images
- 400+ Ghostty themes and custom terminal fonts
- Terminal scrollback search, open-link action for selected URLs, command snippets, session transcript recording/share, adjustable scrollback size and bell sound/vibration, floating controls, and configurable accessory keys
- Material-inspired interface with dark/light/system themes and an English/Simplified Chinese language switch
- Responsive settings: two-pane sidebar on tablets and two-layer category tabs on phones; appearance holds theme and language, while terminal display holds the theme preview, terminal font, font size, and input options
- Multi-session tabs with rename/color/pin, a responsive tab strip/dropdown (including home and settings shortcuts), command palette, terminal exit/disconnect detection with reconnect, tab restore after restart, and side-by-side terminal/files and dual-terminal split views on tablets
- Bounded clipboard history recallable from the clipboard panel
- SFTP file browser with a background transfer queue, queued progress/retry/cancel, resumable upload/download, recursive folder upload, conflict handling (replace/keep both/skip), streaming download, recursive folder ZIP export, rename, new folder/file, text editing, delete, permissions, and multi-select copy/move
- Local and remote port forwarding plus SOCKS5 dynamic forwarding
- Searchable settings, known hosts management and import with old/new host-key fingerprint comparison, OpenSSH config import, IPv4-only and reconnect-attempt tuning, delayed app-lock relocking, clipboard auto-clear, Android Keystore encryption for saved passwords/private keys/passphrases, opt-in diagnostic logging with share from error screens, and notification quick actions
- Full local backup import/export: hosts, port forwards, SSH keys, settings, known hosts and clipboard history, with optional master-key encryption; optional local diagnostic logging with share/clear
- Built-in offline user guide in English and Simplified Chinese with beginner, daily, advanced and troubleshooting topics plus search

## Stack

- Kotlin + Jetpack Compose for the Android app
- Zig for native build orchestration and JNI/native bridge code
- Ghostty VT for terminal emulation
- `libssh2` + `openssl` for the native SSH path
- Room for local data storage

## Screenshots

### Phone

| Server list (dark) | Server list (light) |
| --- | --- |
| ![Server list dark](../images/server-list.png) | ![Server list light](../images/server-list-light.png) |

| Add server | Settings |
| --- | --- |
| ![Add server](../images/add-server.png) | ![Settings](../images/settings.png) |

### Tablet

| Server list (dark) | Server list (light) |
| --- | --- |
| ![Server list dark tablet](../images/server-list-tablet.png) | ![Server list light tablet](../images/server-list-light-tablet.png) |

| Add server | Settings |
| --- | --- |
| ![Add server tablet](../images/add-server-tablet.png) | ![Settings tablet](../images/settings-tablet.png) |

## Documentation

- [Feature status](feature-status.md) — atomic capability checklist and implementation status
- [Development guide](development.md) — toolchain, mise tasks, builds, and environment checks
- [Privacy policy](privacy.md)
- [Custom accessory characters](custom-keys.md) — add custom single-character keys to the accessory bar
- [Zig notes](zig-style.md) — suggested patterns and style notes; reference only

## Upstream and history

Dudu is a fork of [Chuchu](https://github.com/jossephus/chuchu) by [jossephus](https://github.com/jossephus). The original project, releases, and history live at [github.com/jossephus/chuchu](https://github.com/jossephus/chuchu). The original inspiration, design, and implementation are credited to the upstream author, and this fork retains the MIT license in [LICENSE](../../LICENSE). The encrypted backup container format remains compatible with upstream Chuchu backups.

The original project was inspired by [vvterm](https://github.com/vivy-company/vvterm), an iOS SSH client. Chuchu came from the desire to have a native SSH client for Android.

The upstream name chuchu is one of the original author's favorite characters from the Amharic book [Yesinbit Kelemat](https://www.goodreads.com/book/show/30759971) [translated to colors of adios]. This fork has been renamed to Dudu.
