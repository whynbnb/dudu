## Tabs
Each connection opens as a tab. Open another tab from the tab strip + button, from the toolbox New tile, or from the + action on a connected host row. Each connection keeps its own independent session.

Tap a tab to switch. Tap the tab options to rename it, assign a color tag, or pin it to the front. Close tabs with the close button on the tab strip or from the tab manager. The tab manager lists all sessions with status and lets you duplicate, switch or close them.

Tab interface can be set to Tab strip or Palette in Settings > Terminal > Tabs & sessions:
- Tab strip supports Top, Bottom and Sidebar placement. Sidebar places a vertical tab list on the left, which is useful on tablets and in split layouts.
- Palette shows a compact dropdown selector instead.
- Fold tab strip into floating key hides the strip and leaves tab switching in the toolbox.

## Restoring and reconnecting
- Restore tabs after restart reopens previous tabs after the app is restarted; you reconnect manually when ready.
- Auto-reconnect after disconnect retries a dropped connection or exited shell automatically, up to Auto-reconnect attempts.
- SSH keepalive sends periodic keepalive packets so idle mobile connections stay alive. Both reconnect attempts and keepalive are in Settings > Network.
- Reopening an ended session from a host, shortcut, target or tab starts a fresh connection instead of stopping on the Session ended screen.

## Session persistence with tmux, zmx and herdr
Dudu can discover and attach to multiplexer sessions on a host. Enable a multiplexer per host in the host editor under Session persistence, then choose Reuse existing or New session for When opening this host.

If Reuse existing is selected and a session exists, Dudu lists matching sessions and attaches to the chosen one. New session creates a fresh multiplexer session. The session picker style is chosen in Settings > Terminal > Tabs & sessions: Panel opens a compact list, Browser opens a full session browser with grouped windows/panes.

The multiplexer session browser has refresh and new-session actions. A current-session marker shows which session is attached. Legacy herdr tabs are migrated automatically. If a host has no multiplexer available, the connect flow offers retry multiplexer or connect without multiplexer.

For agents and long jobs, running inside tmux, zmx or herdr means the remote process keeps running even if the phone loses its network or the app is closed.

## Split views
On tablets or wide screens, the terminal can show Files beside the terminal, or split two terminals side by side. Drag the divider between panes to adjust their width, use the split control in the terminal and tap a side to switch focus, and close the split view from its header.

## Broadcast and session switching
Broadcast input mirrors input to other tabs on the same host; see the toolbox page. Switch sessions from the tab manager, the multiplexer browser or the command palette. The session status in the tab list shows connected, connecting, reconnecting, disconnected or error.
