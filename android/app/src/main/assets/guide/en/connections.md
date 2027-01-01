## Adding and editing hosts
Tap + on the server list to create a host profile. The main fields are name, host, port, username and authentication. The host editor also contains:

- Group name, optional; hosts are grouped on the server list.
- Color tag and Mark as production, which add a colored marker and a PROD warning badge.
- Require biometric auth for this host, combined with the global verify-before-connect option.
- Auto-run on connect, for example `tmux attach -t main`.
- Environment variables, one `KEY=value` per line, exported before the auto-run command and stored encrypted.
- Port forwarding rules, described in the network page.
- Session persistence (multiplexer) choice.
- Add home screen shortcut when supported by your launcher.

## Transport choices
- SSH is the default and supports password or key authentication, jump hosts, SFTP and multiplexers.
- Mosh is useful on unstable mobile networks because it survives roaming and short disconnects. It supports SFTP, but not jump hosts or automatic multiplexer attach.
- Tailscale SSH connects through your tailnet. Sign in from Settings > Network > Tailnet, then use the host's Tailscale IP (100.x.x.x) or MagicDNS name. On the server, `tailscale up --ssh` and your tailnet policy decide which users may connect.
- Local shell runs a shell inside the app sandbox on this device. Enable it in Settings > Terminal > Tabs & sessions. File browsing is not available for local shell sessions.
- Plugin transports can appear when a transport plugin is installed. Their fields depend on the plugin.

## Jump hosts and chained connections
In the host editor, set Connect via to Direct or to a saved jump server. Choose New jump server to create one on the spot. Jump chains can be nested to hop through multiple hosts. Keep the jump host profile up to date; if it is removed, the dependent host shows that the jump host is unavailable.

## Quick connect and recent hosts
Tap the play button at the top of the server list for Quick connect. Enter the address, port, username and credentials, optionally pick a stored key. A new host is saved after connecting. Recent connections appear in a horizontal row near the top of the server list for one-tap access.

## Organizing the server list
- Use the search icon to filter hosts by name or address.
- Long-press a host to enter selection mode. You can then pin or unpin, move to a group, copy, run a command on selected hosts, or delete.
- Drag hosts to reorder them within a section when not in selection mode.
- Pinned hosts appear first; groups can be reordered and their collapsed state is remembered.
- A connected host shows quick actions: tap to focus or open it, use the + action on a connected row to open another independent connection to the same host, or swipe/use the disconnect action to close its sessions.

## Batch commands
Select multiple hosts and choose Run to execute a non-interactive command on them. Batch execution uses saved credentials and requires the host keys to be trusted from an earlier manual connection. Results show pending, done, exit code or failure for each host. Mosh, local shell and plugin transports are not supported for batch commands.

## Importing existing setups
Open Settings > Network > Import:
- OpenSSH config imports Host, HostName, User, Port, ProxyJump and port forwarding entries. Include, Match, IdentityFile and ProxyCommand are not interpreted.
- CSV / PuTTY sessions imports CSV files with name, host, port and user columns (with or without a header) or PuTTY `.reg` exports.

Duplicates are skipped and a summary reports imported and skipped entries.

## Home screen and system entry points
Host profiles can create a launcher shortcut. Dudu also provides a home-screen widget and a Quick Settings tile that open the app, and accepts `ssh://` links, shared text/files and host shortcuts from the system.
