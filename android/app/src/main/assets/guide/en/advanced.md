## Deep links and system integration
Dudu accepts `ssh://user@host:port` links. If a matching host exists, it opens it; otherwise it opens the Add server screen prefilled. Share text to insert it into the active terminal, or share files to upload them over SFTP and insert their quoted paths. Home-screen widgets and the Quick Settings tile open the app; host profiles can add launcher shortcuts.

## Snippet variables and packs
Snippet commands can include `{{name}}` placeholders. Before a snippet runs, Dudu prompts for values. Built-ins are filled automatically:
- `{{host}}`: host address
- `{{user}}`: SSH username
- `{{port}}`: SSH port
- `{{tab}}`: current tab label
- `{{pwd}}`: current remote working directory

Export a JSON snippet pack to copy commands to another device, and import it from the snippets editor. Packs are also usable with the batch Run action on selected hosts.

## Per-host environment and auto-run
The host editor stores a `KEY=value` list encrypted on device. On connect Dudu exports these variables before running Auto-run on connect. Use it for tool paths, environment flags or default session commands such as `tmux attach -t main`. Because the auto-run command runs after auth, keep it non-interactive or intended for the shell you expect.

## Custom actions and modifier payloads
The terminal custom actions editor groups quick actions by key label. An action has a label, a value and an optional single-key shortcut. Values can carry Ctrl, Alt, Shift, Cmd and Enter modifiers; modifiers are stored with the action and sent before the payload. Built-in dudu commands (tabs, new tab, actions, settings, close) take precedence over custom action shortcuts if keys collide.

## Terminal protocols and integrations
Dudu's libghostty renderer supports:
- Kitty inline images and Kitty keyboard protocol
- Terminal mouse reporting
- Bracketed paste and OSC 52 clipboard writes (opt-in)
- OSC 7 working-directory tracking, used for current path state
- OSC 8 hyperlinks in selected text
- OSC 9/99/777 program notifications and OSC 7501 program status reports

OSC 133 semantic prompt parsing is partial: prompt marks are parsed, but full prompt jump/output selection/exit status UI is not complete. iTerm2 inline image support comes from the renderer but is not explicitly surfaced or tested in the app.

## Performance and reliability tips
- Keep long-lived work inside tmux, zmx or herdr so it survives network loss.
- Enable SSH keepalive for mobile networks and tune auto-reconnect attempts to your needs.
- Use Mosh when roaming between Wi-Fi and cellular.
- For large file transfers, prefer the background Queue and resume failed items instead of retrying blindly.
- If the terminal canvas stalls, use Refresh in the toolbox before reconnecting.

## Current limitations
The following capabilities are not available in this build:
- Outbound HTTP/SOCKS5 proxy for SSH connections, Telnet/raw TCP, serial consoles
- SSH agent forwarding, standard-agent auth, FIDO2/security keys, post-quantum key exchange, crypto policy controls
- Per-host command history/autocomplete, per-host theme/font, per-network host rules, runbooks with production guard
- Background last-lines preview, port knocking, health dashboard, Docker/Kubernetes/database consoles
- SFTP DocumentsProvider, folder mirror/sync, host-to-host copy, WebDAV/S3/SMB/FTP
- E2EE sync, QR device pairing, team vault and audit history
- Android 17 local-network permission flow; desktop/DeX windowing is not fully tuned

See docs/en/feature-status.md in the repository for the authoritative, up-to-date list.
