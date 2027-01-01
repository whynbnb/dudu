## Floating key and terminal controls
The terminal toolbox can be a draggable floating key or a docked icon-only sidebar. Choose Floating, Left or Right under Settings > Terminal > Floating controls > Toolbox style. In sidebar mode the rail reserves screen space, docks to the chosen edge, and shows icons only; tap an icon to run its action, or tap the More icon at the bottom to open the full labelled panel with custom actions. The Overlay layout toggle controls whether the tab strip and accessory bar overlay the terminal, independently of the toolbox style.

In Floating mode the key is the small draggable button over the terminal. Tap it to open Terminal controls. Drag it to another corner if it blocks output; its position is kept.

The first four visible buttons appear as primary tiles, followed by More tools for the rest. By default these are:
- Tabs: open the tab manager.
- New: open another connection to the current host.
- Files / Terminal: switch between SFTP files and the terminal.
- Clipboard: open clipboard history and paste actions.

Customize which buttons appear and their order under Settings > Terminal > Floating controls > Toolbox buttons. Every button except Settings can be hidden, and long-pressing its grip lets you drag it into a new position. The floating panel and docked sidebar share the same ordered list. Long-press a tool row to show its description without keeping every row tall. The list adapts when you hide the accessory bar or tab strip: the corresponding toggles remain available here.

## Accessory bar
Configure the keys in Settings > Terminal > Keys & actions:
- Accessory keys: choose which keys appear. Long-press a key in the preview and drag to reorder.
- Custom character: add a single visible character key that sends that character without Enter.
- Single-row accessory bar switches between the default two rows and one horizontal scrolling row.
- Show only with keyboard hides the bar when the IME is closed.
- Hide accessory bar removes it; bring it back from the toolbox.
- One-shot modifiers make Ctrl/Alt/etc. apply to the next key only; long-press keeps a modifier latched.

## Custom actions and dudu commands
Custom actions live in Settings > Terminal > Keys & actions > Custom actions. Each group has a key label and one or more actions with a label, value and optional shortcut. Values can combine text with modifiers (Ctrl, Alt, Shift, Cmd, Enter). Enable Show custom actions in floating key to list the groups inside the toolbox.

Dudu commands are built-in app actions you can bind to a single shortcut key: tabs, new tab, actions, settings and close. Bindings are edited under Shortcut bindings; an empty key hides the command. When a dudu key is pressed the terminal expects a small key sequence; the bound shortcut runs the command instead of sending the character to the remote shell.

## Command snippets
Add reusable commands in Settings > Terminal > Keys & actions > Saved commands. Each snippet has a name and command. In the terminal toolbox choose Snippets to run one.

Snippets support variables:
- Use `{{name}}` to prompt for values before running.
- Built-ins fill automatically: `{{host}}`, `{{user}}`, `{{port}}`, `{{tab}}` and `{{pwd}}`.

Snippet packs can be exported and imported as JSON from the snippets editor, which is handy for sharing a team command set. Selected hosts can also run snippets from the server list batch action.

## Command palette and built-in shortcuts
Use the command palette to switch tabs, run common actions or open settings quickly without leaving the terminal. The floating key panel also exposes tabs, new connection, search, snippets, files and settings.

## Quick select
Links in the toolbox opens Quick select. It scans the visible snapshot for:
- http/https URLs
- localhost ports
- IP addresses
- file paths
- commit hashes and similar tokens

Tap Open to launch a URL in the external browser, or Copy to put the text on the clipboard. This is the fastest way to open a dev server URL printed by a remote command.

## Multiline editor, attachments and images
- Multiline editor opens the full composer with recent history, Tidy and Insert/Send.
- Attach file picks a local file through the system file picker, uploads it over SFTP to the current working directory and inserts the shell-quoted path.
- Paste image takes an image from the clipboard, uploads it to the current directory and inserts the quoted path.
- These paths work on saved SSH hosts where SFTP is available.

## Broadcast input
Broadcast input mirrors typed text, keys and pastes to other tabs connected to the same host. A Broadcast badge and warning make it clear when it is active. Local shell tabs are excluded. Use it to run the same command on several panes or sessions of one server.
