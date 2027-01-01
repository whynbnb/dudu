## Touch controls
- Tap the terminal to focus input and show the keyboard.
- Drag up or down to scroll through the scrollback buffer. Flinging continues scrolling; there are no scrollbars to hit.
- Pinch with two fingers to scale the terminal font up or down. The chosen size is saved.
- Long-press to start a text selection, then drag to extend it. Double-tap a word to select that word.
- Selection handles let you adjust the start and end of a selection precisely. The floating selection menu offers Open link when the selection is an http/https URL, Copy, and Paste when the clipboard has text.

## Copy, paste and multi-line input
Select text and tap Copy. Copied terminal text is added to clipboard history when history is enabled. The clipboard button in the toolbox and the Paste action on the selection menu open the clipboard panel when needed.

When you paste multiple lines, Dudu opens the Edit before paste editor instead of sending everything immediately. Review the content, use Insert to place it on the input line or Send to insert it and press Enter. The editor's Tidy action normalizes CRLF/CR line endings to LF, trims trailing whitespace and collapses repeated blank lines while preserving indentation.

The Multiline editor in the toolbox is the same general composer. It keeps recent history, shows line/character counts, supports Tidy, and can Insert or Send. Use it for prompts, code blocks and long commands.

Clipboard history can be turned off or limited to a bounded size in Settings > Terminal > Clipboard, and an auto-clear timer removes copied text after a chosen delay while it is still the active clipboard. Remote hosts can set the device clipboard through OSC 52 only when Allow remote clipboard writes is enabled; only the visible tab can write.

## Search, links and quick select
Open Find from the toolbox to search terminal scrollback. Matches are highlighted and you can jump between them.

Select a URL and tap Open link to launch the browser. For links that are not easy to select, run Links in the toolbox: Quick select scans the visible screen for URLs, localhost addresses, IP addresses, file paths and hashes. You can open a detected web/localhost address in the external browser or copy any item.

## Terminal tools in the toolbox
Tap the floating key to open Terminal controls. The first screen has four primary tiles: tabs, new connection, files/terminal switch and clipboard. Expand More tools for grouped actions:
- Input and content: multiline editor, snippets, attach file, paste image, broadcast input.
- Tools: quick select, Git review, agent inbox, search, refresh.
- Display: session log, tab bar, key bar, floating layout, settings.

Refresh forces a fresh native snapshot and repaint, which is useful if the canvas appears stuck after resume or rotation. Session log records output; stop it to share or discard the transcript.

## Inline images and notifications
The libghostty renderer supports Kitty inline images and OSC 8 hyperlinks in selected text, plus OSC 7 working-directory tracking. Programs can send desktop notifications through OSC 9/99/777; Dudu posts them to the Terminal notifications channel.

## Keyboard behavior
The terminal keeps the standard text input type so IME composition, Chinese/Japanese input, emoji and voice keys work normally while standard suggestion hints are suppressed. The accessory bar supplies terminal keys without switching keyboard layouts. One-shot modifiers apply to the next key and can be long-pressed to stay on. If your keyboard still shows suggestions or a toolbar, open Settings > Terminal > Display & input and try Disable autocorrect; this switches to a password-style input type and may disable glide typing or composing. Some keyboards, especially physical-keyboard toolbars, are controlled by the keyboard app's own settings.

## Recording and searching
Use Session log in the toolbox to start or stop recording session output. When stopped you can share the transcript. Scrollback size is configurable in Settings > Terminal > Display & input and applies to new connections.
