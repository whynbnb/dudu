## Before you start
Dudu connects to your servers with SSH, Mosh, Tailscale SSH or a local shell. You need network access to the server, plus either a password or an SSH key. Saved passwords, keys and passphrases are encrypted locally with the Android Keystore.

## Connect in five steps
1. Open Dudu. The server list is the home screen.
2. Tap the + button to add a server.
3. Enter a name, host address, port (usually 22) and username.
4. Choose Password or SSH key as the authentication method and fill in the matching details.
5. Save the host, then tap its row to connect.

On the first connection Dudu shows the server's host key fingerprint. Compare it with the fingerprint on the server or from a trusted administrator, then accept it. If a later connection reports a changed fingerprint, stop and verify before accepting.

## Know the session screen
- The terminal canvas fills most of the screen. Tap it to focus the keyboard and send input.
- The tab strip (or dropdown, depending on your tab setting) switches between open sessions and has Home and Settings shortcuts.
- The accessory bar above the keyboard provides common keys such as Ctrl, Alt, Esc, Tab and arrows. You can customize it in Settings.
- The floating key is the small draggable button that opens the terminal toolbox. Drag it anywhere; its position is remembered.
- The Files view opens SFTP browsing for the active SSH connection.

## Everyday essentials
- Go back to the server list with the system Back gesture. Sessions keep running in the background while the foreground service is active.
- Long-press the terminal and drag to select text, then use Copy on the floating selection menu. Double-tap a word to select it directly.
- Drag vertically to scroll through history. Pinch with two fingers to change the terminal font size.
- Pasting multiple lines opens an editor first so you can review, tidy, insert or send the text deliberately.
- Open the floating toolbox for tabs, new connections, files, clipboard, search, snippets, links, attachments and more.

## If you only read one page
Read "Terminal gestures & text" next for touch controls, then "Tabs & session persistence" to keep long-running work alive with tmux, zmx or herdr. Advanced users can jump to "Port forwarding & network" and "Agent & notification workflow".
