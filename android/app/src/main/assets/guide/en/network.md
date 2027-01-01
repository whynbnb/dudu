## Port forwarding
Each host profile can store port forwarding rules. Add them in the host editor under Port forwarding. Forwards start when you open a terminal to that host and stop when its last tab closes. Status is shown on the host row and retries automatically when a forward fails.

Three types are available:
- Local: `localhost:<local port>` on this phone reaches `<destination host>:<destination port>` as seen from the server. This is the usual choice for reaching a remote database, web app or dev server. The local port must be 1024 or higher.
- Remote: `localhost:<remote port>` on the server reaches `<destination host>:<destination port>` as seen from this phone. Use it to expose a local service to the remote side.
- Dynamic: starts a SOCKS5 proxy on `localhost:<local port>`. Apps that support a SOCKS5 proxy can route traffic through the SSH server.

Ports must be between 1 and 65535. Duplicate local listener ports are rejected. Forward keepalive and automatic restore are handled by the native port forwarder.

## Tailscale
Open Settings > Network > Tailnet to sign in, connect, open the login flow, disconnect or sign out. The status line shows signed out, starting, needs login, connected or failed. Tailscale hosts are marked on the server list and can use Tailscale SSH; use a 100.x.x.x address or MagicDNS name. The app uses the standard Tailscale login and status flow; a custom control server URL is not exposed.

## Connection tuning
Settings > Network contains:
- IPv4 only: force SSH connections and jump hosts to use IPv4 addresses. Useful on networks with broken IPv6.
- Auto-reconnect attempts: how many times a reconnect tries before giving up.
- SSH keepalive: interval for keepalive packets on SSH sessions and jump hosts; can be turned off.
- Diagnostics: opt-in diagnostic logging, plus share and clear actions. Logging is off by default and local-only.

## Importing SSH configuration
The Import section handles OpenSSH config files and CSV/PuTTY host lists. OpenSSH import understands Host, HostName, User, Port, ProxyJump and port forwarding. Include, Match, IdentityFile and ProxyCommand are not processed, so check imported hosts for missing keys or jump settings.

## Current network limits
Outbound HTTP/SOCKS5 proxy for Dudu's own connections, Telnet/raw TCP, serial consoles, port knocking, a server health dashboard and direct host-to-host copy are not implemented yet. Local network discovery and custom tailnet control planes are also not available.
