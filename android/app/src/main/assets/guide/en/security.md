## Secrets at rest
Saved host passwords, private keys and key passphrases are encrypted using the Android Keystore. The app does not store secrets in plain text preferences. Use a device screen lock so Keystore-protected data is meaningful.

## App lock and verification
In Settings > Security:
- Lock app on open requires authentication (biometrics or device PIN/pattern) when opening Dudu.
- Relock delay chooses whether the app locks immediately on leaving, or after 15 seconds, 30 seconds, 1 minute or 5 minutes in the background.
- Verify before server connect asks for authentication before opening a server session.
- Host profiles can also enable Require biometric auth individually.

## Screen content protection
Hide screen contents blocks screenshots and hides the app preview in the recent-apps switcher. Enable it for sensitive production hosts. Status bar and navigation bar hiding are separate terminal display options in Settings > Terminal > Display & input.

## Clipboard privacy
Settings > Terminal > Clipboard controls:
- Allow remote clipboard writes (OSC 52): lets a remote host set this device's clipboard. Off by default; when on, only the visible tab can write.
- Clipboard history: remember recent copied text. Bounded in size and can be turned off; turning it off clears stored history.
- Auto-clear clipboard: clear copied text after a delay while it is still the active clipboard.

Copying from the terminal, Quick select and snippet prompts all use the same privacy settings.

## Trusted host keys
Settings > Security > Known hosts lists every server fingerprint you accepted. Remove an entry if a server is rebuilt or decommissioned; the next connection will ask you to verify again. Known hosts can also be imported from a file. Always investigate changed fingerprints before accepting.

## Diagnostic logging
Diagnostic logging is off by default. When enabled in Settings > Network > Diagnostics, Dudu writes bounded, rotated app and native connection logs to a local file. Logs stay on the device unless you explicitly share them; they may contain host names and connection details. You can share the log from the Diagnostics section or from a connection error screen, and clear it at any time.

## Backup encryption
Backups can include private keys, passwords, settings, known hosts and clipboard history. Protect backups with a master key whenever possible; see the Backup page.

## Current security limits
There is no end-to-end encrypted cloud sync, QR device pairing for sync, team vault or audit history. SSH agent forwarding, security-key/FIDO2 authentication, biometric-bound signing keys and post-quantum key exchange are not implemented. Review the Feature Status table in the repository for the latest list.
