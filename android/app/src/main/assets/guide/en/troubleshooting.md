## Connection problems
- Check the host address, port and username first. Typical SSH ports are 22; Mosh also needs UDP access to the server.
- If the host key prompt appears, verify the fingerprint rather than accepting blindly. A changed-key warning should never be ignored.
- For Tailscale SSH, confirm you are signed in and connected in Settings > Network > Tailnet, the server has `tailscale up --ssh`, and your tailnet policy permits the user.
- If the connection fails only on IPv6 networks, enable IPv4 only in Settings > Network > Connection tuning.
- On unstable mobile networks, enable SSH keepalive and auto-reconnect, or use Mosh. Check Auto-reconnect attempts if retries give up too soon.
- Local shell missing? Enable it in Settings > Terminal > Tabs & sessions.
- Jump host errors usually mean the jump profile was removed or its credentials changed. Edit the dependent host and reselect a valid jump server.

## Session ends or does not restore
- Auto-reconnect is off by default; turn it on if you want dropped connections to retry.
- Restore tabs after restart reopens tabs but asks you to reconnect manually.
- For long-running work, run inside tmux, zmx or herdr on the server. Dudu can discover and attach those sessions automatically; enable a multiplexer in the host editor.
- If a multiplexer session list looks stale, refresh it or choose connect without multiplexer.
- Reopening an ended tab starts a fresh connection, so it will not stay on the Session ended screen.

## Keyboard and input issues
- By default terminal input uses the standard text input type so IME composition, emoji and voice keys keep working. If Gboard or another keyboard still shows suggestions or a toolbar, enable Disable autocorrect in Settings > Terminal > Display & input; this uses a password-style input type and may disable glide typing or composing.
- Physical-keyboard floating toolbars belong to the keyboard app; check its own settings (for Gboard: Physical keyboard > Show toolbar).
- Use the accessory bar for Esc, Ctrl, Alt, Tab and arrows. If it is hidden, restore it from the terminal toolbox.
- A key seems stuck? One-shot modifiers apply once; long-press to latch or tap again to clear. Check the modifier highlight in the accessory bar.
- Multi-line paste opens an editor first; use Send to insert and press Enter, or Insert to place it without Enter. Tidy normalizes line endings and whitespace.

## Multiplexer and session browser
- Confirm tmux/zmx/herdr is installed on the server and the host uses SSH or Tailscale SSH (Mosh does not host multiplexers).
- If Reuse existing finds nothing, choose New session or check the session name/command on the server.
- Use the session browser refresh button after creating sessions outside Dudu.

## Files and transfers
- Files are unavailable for local shell sessions.
- If an upload conflicts with an existing name, choose Replace, Keep both or Skip; folder conflicts offer merge, keep both or skip folder.
- Failed transfers can be retried or resumed from the Queue. A cancelled transfer can be retried from the start.
- Large or binary files cannot be edited in the built-in editor; download them or use preview if supported.
- SFTP is not exposed to other apps as a system DocumentsProvider, and folders are not mirrored automatically.

## Clipboard and text selection
- Remote clipboard writes from programs are off by default. Enable Allow remote clipboard writes only if you need OSC 52.
- If the selection menu does not show Paste, the system clipboard is empty or clipboard access is restricted by Android.
- Quick select only scans what is currently visible on screen; scroll to the text you need first.

## Screen and rendering
- If the terminal appears frozen or does not repaint after resume, open the toolbox and tap Refresh. This releases the render hold, grabs a fresh snapshot and forces a redraw.
- Pinch to change font size if text is too small; the same setting is in Terminal > Display & input.
- If the screen is protected, screenshots and app-switcher previews are intentionally blocked by Hide screen contents.

## Logs and diagnostics
Enable Diagnostic logging in Settings > Network > Diagnostics, reproduce the problem, then use Share log. Logs are local and off by default. They may include host names, so review before sharing. Clear log deletes the local file.

## Backup and restore
- Wrong master key or invalid file errors leave data unchanged. Confirm the key and file from the right export.
- Hosts and keys are merged with auto-renaming on conflicts; check the import summary before applying.
- Backups contain secrets; keep encrypted backups and store the master key safely.

## Still missing?
Open the Feature Status table in the project documentation to see known limitations, including outbound proxies, agent forwarding, container previews, in-app localhost preview and encrypted sync.
