# Custom Accessory Characters

How to add custom single-character keys to Dudu's terminal accessory bar.

[中文](../zh/custom-keys.md) · [Documentation index](../README.md)

Open **Settings → Terminal → Keys & actions → Accessory keys → Customize**,
enter a character in **Custom character**, choose **Add character**, then choose
**Save**.

For example, add a backtick (`` ` ``) for a custom tmux prefix, or `?` for help
shortcuts.

Each custom key sends one Unicode code point without appending Enter. Whitespace,
control characters, and multi-code-point sequences are not accepted; use the
existing Space and Enter keys when needed.

Custom keys can be toggled in the chooser and reordered by long-pressing and dragging
their preview. Changes are saved only when you choose **Save**.
