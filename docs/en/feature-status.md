# Feature Status

This table tracks Dudu's capabilities as atomic features. It is the single source of truth for what is implemented, partial, missing, or intentionally deferred.

## Status legend

- **Implemented** — available in the app and covered by the normal release build.
- **Partial** — core path exists, but an important part of the capability is missing.
- **Missing** — not implemented yet.
- **Deferred** — intentionally postponed; direct AI/MCP integrations are deferred for now.

## Connection and transport

| ID | Atomic feature | Status | Notes |
| --- | --- | --- | --- |
| CON-01 | SSH transport | Implemented | Native libssh2/OpenSSL path |
| CON-02 | Mosh transport | Implemented | Native bridge with reconnect policy |
| CON-03 | Tailscale SSH | Implemented | Built-in tailnet manager |
| CON-04 | Local shell | Implemented | Native local shell bridge |
| CON-05 | Plugin transport providers | Implemented | Transport.Plugin path |
| CON-06 | Chained jump hosts | Implemented | Multi-hop jump chain |
| CON-07 | IPv4-only mode | Implemented | Global setting |
| CON-08 | Reconnect attempts tuning | Implemented | Configurable retry count |
| CON-09 | SSH keepalive | Implemented | Configurable interval for SSH sessions and jump hosts |
| CON-10 | Outbound HTTP/SOCKS5 proxy | Missing | Inbound forwarding exists, outbound proxy does not |
| CON-11 | Telnet / raw TCP transport | Missing | |
| CON-12 | USB/Bluetooth serial console | Missing | |
| CON-13 | SSH connection sharing / channel reuse | Missing | Each tab owns its own session |
| CON-14 | OpenSSH config import | Partial | Host, HostName, User, Port, ProxyJump and port forwarding; no Include/Match/IdentityFile/ProxyCommand |
| CON-15 | ProxyJump / ProxyCommand / Include import | Partial | ProxyJump chains and direct user@host:port jumps are linked; ProxyCommand/Include are not supported |
| CON-16 | Headscale / custom tailnet control plane | Partial | Tailscale login/status is built in; custom control URL is not exposed |
| CON-17 | Eternal Terminal / server-side session helper | Missing | |
| CON-18 | Local network host discovery | Missing | |

## Authentication and keys

| ID | Atomic feature | Status | Notes |
| --- | --- | --- | --- |
| AUTH-01 | Password authentication | Implemented | |
| AUTH-02 | Public-key authentication | Implemented | |
| AUTH-03 | Keyboard-interactive authentication | Implemented | |
| AUTH-04 | OpenSSH certificate authentication | Implemented | |
| AUTH-05 | Certificate detail and expiry view | Implemented | |
| AUTH-06 | None authentication | Implemented | |
| AUTH-07 | Encrypted private-key import | Implemented | |
| AUTH-08 | PuTTY `.ppk` import | Implemented | |
| AUTH-09 | Ed25519/RSA key generation | Implemented | |
| AUTH-10 | Passphrase-protected stored keys | Implemented | |
| AUTH-11 | Host-key verification and fingerprint prompt | Implemented | |
| AUTH-12 | Known-hosts management and import | Implemented | Includes old/new fingerprint comparison |
| AUTH-13 | SSH agent forwarding | Missing | |
| AUTH-14 | On-device/system SSH agent authentication | Missing | |
| AUTH-15 | FIDO2 / security-key authentication | Missing | USB/NFC security keys |
| AUTH-16 | Keystore biometric-bound signing key | Missing | Keys are encrypted at rest, but signing is not biometric-bound |
| AUTH-17 | Post-quantum hybrid key exchange | Missing | |
| AUTH-18 | ML-DSA key/certificate authentication | Missing | |
| AUTH-19 | Crypto policy / weak-algorithm refusal | Missing | |
| AUTH-20 | One-tap public-key installation | Implemented | Install button appends the key idempotently to `~/.ssh/authorized_keys` over an SSH exec channel |
| AUTH-21 | Key rotation and weak-key audit | Implemented | Flags missing/DSA/small-RSA/old keys, and rotates a key to a new Ed25519 key while updating and re-binding host references |

## Terminal engine and input

| ID | Atomic feature | Status | Notes |
| --- | --- | --- | --- |
| TERM-01 | Native libghostty renderer | Implemented | JNI bridge |
| TERM-02 | 400+ Ghostty themes with picker preview | Implemented | |
| TERM-03 | Custom terminal fonts | Implemented | |
| TERM-04 | Terminal font size setting | Implemented | |
| TERM-05 | Nerd Font glyph rendering | Implemented | |
| TERM-06 | Kitty inline image protocol | Implemented | |
| TERM-07 | iTerm2 inline image protocol | Partial | Renderer support via Ghostty; not explicitly surfaced/tested |
| TERM-08 | Kitty keyboard protocol | Implemented | |
| TERM-09 | Terminal mouse protocol | Implemented | |
| TERM-10 | Bracketed paste | Implemented | |
| TERM-11 | OSC 52 remote clipboard | Implemented | Opt-in remote clipboard write |
| TERM-12 | OSC 7 working-directory tracking | Implemented | Used for terminal path state |
| TERM-13 | OSC 133 semantic prompts | Partial | Prompt marks parsed; UI actions are incomplete |
| TERM-14 | OSC 7501 program status parsing | Implemented | Feeds program badges and notifications |
| TERM-15 | OSC 8 hyperlinks | Partial | Selected-URL action exists; cell hyperlinks are not exposed as tap targets |
| TERM-16 | OSC 9/99/777 desktop notifications | Implemented | Program-requested notifications are drained from Ghostty and posted to an Android notification channel |
| TERM-17 | Scrollback search | Implemented | |
| TERM-18 | Open selected URL | Implemented | |
| TERM-19 | Text selection, copy and paste | Implemented | Multi-line paste opens an editor first with tidy (CRLF/CR to newlines, whitespace cleanup) then insert or send; clipboard-history items support paste or edit |
| TERM-20 | Configurable scrollback size | Implemented | |
| TERM-21 | Bell sound and vibration | Implemented | |
| TERM-22 | Session transcript recording and sharing | Implemented | |
| TERM-23 | Configurable accessory bar and custom keys | Implemented | |
| TERM-24 | One-shot modifier keys | Implemented | |
| TERM-25 | Floating toolbox and custom actions | Implemented | Includes Refresh; panel streamlined into four primary tiles plus a compact expandable tool list with icons (long-press a row to show its description); toolbox can also dock as an icon-only left/right sidebar with a More panel; floating panel and sidebar share customizable button visibility and drag-reorder order (everything except Settings can be hidden) |
| TERM-26 | Command snippets | Implemented | |
| TERM-27 | Command palette | Implemented | |
| TERM-28 | Voice dictation in terminal | Partial | Depends on IME; the opt-in Disable autocorrect password-style input type may suppress it |
| TERM-29 | Autocorrect and word suggestions in terminal | Partial | Keeps standard text input with no-suggestion hints for normal IME composition; opt-in Disable autocorrect switches to a password-style input type for keyboards that ignore the hint; some IME toolbars remain controlled by IME settings |
| TERM-30 | Quick select / smart link hints | Implemented | Floating-toolbox Links scans visible snapshot for URLs, localhost, IPs, paths and hashes; open or copy |
| TERM-31 | Prompt jump, output selection, exit status/duration | Missing | Completion of OSC 133 workflow |
| TERM-32 | Pinch zoom / quick text-size gesture | Implemented | Two-finger pinch on the terminal scales font size within limits and persists the setting |

## Sessions, tabs and multiplexers

| ID | Atomic feature | Status | Notes |
| --- | --- | --- | --- |
| SESS-01 | Multi-session tabs | Implemented | A connected host entry can open another independent SSH connection, with each connection kept as its own tab |
| SESS-02 | Tab rename, color and pin | Implemented | |
| SESS-03 | Responsive tab strip/dropdown modes | Implemented | Responsive wide/compact tab strip and dropdown; tab bar placement can switch between top (default), bottom, or a vertical left sidebar |
| SESS-04 | Restore tabs after restart | Implemented | |
| SESS-05 | Exit/disconnect detection | Implemented | Reopening an ended session from a host, shortcut, target or tab automatically starts a fresh connection instead of stopping on the Session ended screen |
| SESS-06 | Foreground service keeping sessions alive | Implemented | |
| SESS-07 | tmux discovery and auto-attach | Implemented | |
| SESS-08 | zmx discovery and auto-attach | Implemented | |
| SESS-09 | herdr discovery and auto-attach | Implemented | |
| SESS-10 | Per-host multiplexer reuse/new mode | Implemented | |
| SESS-11 | Current-session marker | Implemented | |
| SESS-12 | Legacy herdr tab migration | Implemented | |
| SESS-13 | Session switching from tab manager/palette | Implemented | |
| SESS-14 | Multiplexer session browser | Implemented | |
| SESS-15 | Tablet terminal/files split view | Implemented | Includes a draggable divider to resize terminal/files and dual-terminal panes |
| SESS-16 | Dual-terminal split view | Implemented | |
| SESS-17 | Broadcast input to multiple sessions | Implemented | Toggle mirrors key/text/paste input to other tabs on the same host; local shell tabs are excluded |
| SESS-18 | Background session last-lines preview | Missing | |
| SESS-19 | Remote desktop preview (VNC/RDP) | Missing | |

## Agent and vibe-coding workflow

| ID | Atomic feature | Status | Notes |
| --- | --- | --- | --- |
| AGENT-01 | Program status badges and app icons | Implemented | TUI badges and program icons |
| AGENT-02 | Local program-status notifications | Implemented | Open/dismiss quick actions |
| AGENT-03 | Actionable agent notifications (reply/approve/deny/Esc) | Partial | Notification supports inline reply, Enter/Esc and open tab; explicit parsed approve/deny buttons are not implemented |
| AGENT-04 | Cross-host agent attention inbox | Implemented | Floating-toolbox inbox aggregates needs-you/error/done/working statuses and offers open/Enter/Esc actions |
| AGENT-05 | Agent CLI detection from command line/title | Partial | Icon mapping exists; detection relies on programs reporting OSC 7501 |
| AGENT-06 | Multiline editor with history | Implemented | Floating-toolbox Compose opens a general multiline editor with insert/send, persisted recent history, and tidy action; multi-line paste reuses the same editor |
| AGENT-07 | File attachment via SFTP with path insertion | Implemented | Floating-toolbox Attach picks a file, uploads to the current PWD, and inserts the quoted path |
| AGENT-08 | Image/screenshot paste upload and path insertion | Implemented | Floating-toolbox Image uploads the clipboard image to PWD and inserts the quoted path |
| AGENT-09 | Localhost port preview / in-app browser | Partial | Quick select can open localhost links in an external browser; in-app preview and auto-forward are not wired yet |
| AGENT-10 | Git status and diff review panel | Implemented | Floating toolbox opens a review overlay with branch, porcelain status and unstaged diff for the active SSH host directory |
| AGENT-11 | Agent launcher commands/buttons | Missing | |
| AGENT-12 | Background push through host hook/plugin | Missing | |
| AGENT-13 | QR setup pairing for helper/agent workflow | Missing | |

## Files and SFTP

| ID | Atomic feature | Status | Notes |
| --- | --- | --- | --- |
| FILE-01 | SFTP directory browsing | Implemented | |
| FILE-02 | Remote text editing | Implemented | |
| FILE-03 | New remote file/folder | Implemented | |
| FILE-04 | Rename | Implemented | |
| FILE-05 | Delete | Implemented | |
| FILE-06 | Permissions/chmod | Implemented | |
| FILE-07 | Multi-select copy/move | Implemented | |
| FILE-08 | Upload and download | Implemented | |
| FILE-09 | Background transfer queue with progress | Implemented | |
| FILE-10 | Transfer retry and cancel | Implemented | |
| FILE-11 | Resumable upload/download | Implemented | |
| FILE-12 | Recursive folder upload | Implemented | |
| FILE-13 | Conflict handling (replace/keep both/skip) | Implemented | |
| FILE-14 | Streaming download | Implemented | |
| FILE-15 | Recursive folder ZIP export | Implemented | |
| FILE-16 | Image/log/Markdown file preview | Implemented | In-app preview for images, Markdown (rendered/source toggle), and text/log files, with external open fallback |
| FILE-17 | Syntax highlighting, find/replace, go-to-line | Implemented | Remote editor highlights common languages, supports find/replace-all, and jumps to a line |
| FILE-18 | Share-sheet upload and path insertion | Implemented | System share sheet uploads one or more files to the active session over SFTP and inserts shell-quoted paths |
| FILE-19 | SFTP DocumentsProvider | Missing | |
| FILE-20 | Folder mirror/sync | Missing | |
| FILE-21 | WebDAV/S3/SMB/FTP protocols | Missing | |
| FILE-22 | Host-to-host copy | Missing | |
| FILE-23 | Local SAF file picker | Implemented | |

## Hosts and shortcuts

| ID | Atomic feature | Status | Notes |
| --- | --- | --- | --- |
| HOST-01 | Add/edit/delete host profiles | Implemented | |
| HOST-02 | Host groups | Implemented | |
| HOST-03 | Group reordering and remembered collapse state | Implemented | |
| HOST-04 | Pinned hosts | Implemented | |
| HOST-05 | Drag reordering | Implemented | |
| HOST-06 | Multi-select batch actions | Implemented | |
| HOST-07 | Batch command execution | Implemented | |
| HOST-08 | Runbooks with review and production guard | Missing | |
| HOST-09 | Quick connect | Implemented | |
| HOST-10 | Recent connections | Implemented | |
| HOST-11 | Home-screen host shortcuts | Implemented | |
| HOST-12 | QR code import | Implemented | |
| HOST-13 | Post-connect command | Implemented | |
| HOST-14 | Per-host environment variables | Implemented | Encrypted local `KEY=value` list per host, exported on connect before the auto-run command |
| HOST-15 | Snippet variables and packages | Implemented | `{{name}}` placeholders prompt before running (built-ins: host/user/port/tab/pwd); JSON packs can be exported and imported |
| HOST-16 | Per-host command history and autocomplete | Missing | |
| HOST-17 | Per-host appearance/theme/font | Missing | |
| HOST-18 | Per-host color and production flag | Implemented | Per-host color tag and production flag color host rows and show a PROD badge in lists and the terminal |
| HOST-19 | `ssh://` deep links | Implemented | Opens an existing matching host or prefills the add-host screen |
| HOST-20 | Share target to session | Implemented | Shared text is inserted into the active terminal; shared files upload over SFTP |
| HOST-21 | Home-screen widgets / Quick Settings tile | Implemented | Home-screen quick-launch widget and Quick Settings tile open the app |
| HOST-22 | Per-network host rules | Missing | |
| HOST-23 | CSV/PuTTY/session-file host import | Implemented | Imports CSV host lists (with or without headers) and PuTTY sessions `.reg` exports through the host-import planner |
| HOST-24 | Host search and filtering | Implemented | |

## Networking and forwarding

| ID | Atomic feature | Status | Notes |
| --- | --- | --- | --- |
| NET-01 | Local port forwarding | Implemented | |
| NET-02 | Remote port forwarding | Implemented | |
| NET-03 | SOCKS5 dynamic forwarding | Implemented | |
| NET-04 | Forward keepalive and auto-restore | Implemented | Native port forwarder |
| NET-05 | Custom tunnel/proxy chains | Missing | |
| NET-06 | Server health dashboard | Missing | |
| NET-07 | Docker/Kubernetes/database console | Missing | |
| NET-08 | Port knocking | Missing | |

## Security, privacy and backup

| ID | Atomic feature | Status | Notes |
| --- | --- | --- | --- |
| SEC-01 | Android Keystore encryption for saved secrets | Implemented | Passwords, private keys, passphrases |
| SEC-02 | App lock with delayed relock | Implemented | |
| SEC-03 | Require auth on connect | Implemented | |
| SEC-04 | Bounded clipboard history | Implemented | |
| SEC-05 | Clipboard auto-clear | Implemented | |
| SEC-06 | Remote clipboard write opt-in | Implemented | |
| SEC-07 | Screen content protection | Implemented | FLAG_SECURE |
| SEC-08 | Opt-in local diagnostic logging | Implemented | Bounded, rotated, share/clear |
| SEC-09 | Local backup export/import | Implemented | Hosts, keys, settings, known hosts, clipboard |
| SEC-10 | Backup master-key encryption | Implemented | |
| SEC-11 | Backup binary compatibility | Implemented | Upstream-compatible payload versions |
| SEC-12 | End-to-end encrypted sync (WebDAV/S3/Git/self-hosted) | Missing | |
| SEC-13 | QR device pairing for sync | Missing | |
| SEC-14 | Dependency security patching and SBOM | Missing | Vendored native libraries need a patch/audit process |
| SEC-15 | Team vault, sharing and audit history | Missing | |

## UI, localization and platform

| ID | Atomic feature | Status | Notes |
| --- | --- | --- | --- |
| UI-01 | Material-inspired Compose UI | Implemented | |
| UI-02 | Dark/light/system theme modes | Implemented | |
| UI-03 | English and Simplified Chinese UI | Implemented | |
| UI-04 | Searchable settings | Implemented | Settings are grouped and ordered by task (app appearance stays in Appearance while terminal theme/font live under Terminal); a remembered Advanced toggle reveals collapsed advanced groups with an On/Off state and badges; every configurable option has reset-to-default |
| UI-05 | Tablet two-pane settings | Implemented | |
| UI-06 | Phone two-layer settings categories | Implemented | |
| UI-07 | Notification quick actions | Implemented | |
| UI-08 | Accessibility (large text/screen reader) | Partial | Responsive layouts, larger touch targets, switch/button semantics, and flexible headers/dialogs for large text improved; full accessibility audit pending |
| UI-09 | Predictive back and edge-to-edge polish | Partial | |
| UI-10 | 16 KB page-size native compatibility | Partial | Needs explicit build/runtime verification |
| UI-11 | Android 17 local-network permission readiness | Missing | targetSdk is 36; permission flow not implemented |
| UI-12 | Desktop windowing / DeX / Chromebook layout | Partial | Tablet layouts and centered wide-window content improved; desktop windowing not fully tuned |
| UI-13 | In-app user guide | Implemented | Offline bilingual beginner/advanced guide with topic search; open it from Settings > Help & guide or the server list help button |
| UI-14 | About page | Implemented | Shows app version, GitHub repository/releases/issues links, privacy policy link, and full MIT license text |

## Deferred: direct AI/MCP integration

| ID | Atomic feature | Status | Notes |
| --- | --- | --- | --- |
| AI-01 | AI command generation and error explanation | Deferred | Not part of current scope |
| AI-02 | AI chat assistant | Deferred | Not part of current scope |
| AI-03 | MCP server / client integration | Deferred | Not part of current scope |
| AI-04 | Agent phone-side tool bridge | Deferred | Not part of current scope |
| AI-05 | Structured agent chat adapters | Deferred | ACP/Codex/OpenCode adapters postponed |
| AI-06 | Token/cost/usage analytics | Deferred | Not part of current scope |
| AI-07 | Voice-call style agent coordination | Deferred | Not part of current scope |
