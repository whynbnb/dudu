# Privacy Policy

Last updated: June 5, 2026

[中文](../zh/privacy.md) · [Documentation index](../README.md)

Dudu is a local-first Android SSH client. It is designed to connect you directly to servers that you choose. Dudu does not operate its own backend for terminal sessions, account management, analytics, or advertising.

## 1. Information Dudu Stores

To provide its core features, Dudu stores the following information on your device:

- Server profiles such as host, port, username, transport settings, and saved preferences.
- SSH credentials that you choose to store in the app, including passwords, key metadata, and private keys. Passwords, private keys, and passphrases are encrypted at rest with a key held in Android Keystore.
- Known host fingerprints used to warn you about SSH host key changes.
- App settings such as theme, language, terminal font, accessory key layout, custom terminal actions, and lock preferences.
- Recent clipboard history entries when clipboard history is enabled (stored locally, capped in size, and cleared when the feature is disabled).
- Full backup files only when you explicitly export them or configure scheduled backups; encrypted with a master key unless you choose to export without one.
- Scheduled backup settings: the destination file URI and, if enabled, the master passphrase encrypted with Android Keystore. Scheduled backups write only to the destination you choose through the system file picker (which may be local storage or a cloud provider you select).

## 2. How Dudu Uses Network Access

Dudu uses network access only to connect to servers and services that you explicitly configure or choose to reach, such as SSH, Mosh, SFTP, and Tailscale-connected hosts. Those connections are made directly from your device to the remote host.

Dudu does not send your server list, terminal content, credentials, or backups to a Dudu-operated server because Dudu does not run one for the app itself.

## 3. Permissions

- **Internet**: Required to connect to remote hosts over SSH, Mosh, SFTP, or Tailscale.
- **Network state**: Used to understand connectivity status while managing sessions.
- **Foreground service**: Used to keep active terminal sessions running while the app is in the background.
- **Notifications**: Used to show foreground-service session notifications on supported Android versions.
- **Boot completed**: Used only to reschedule your own configured scheduled backups after the device restarts.
- **Files chosen via the system picker**: Used to import keys/known hosts/configs, export or schedule backups, and select fonts; Dudu only accesses the exact files or destinations you pick.

## 4. What Dudu Does Not Do

- No account creation.
- No advertising SDKs.
- No in-app analytics or profiling.
- No sale of personal data.
- No remote collection of terminal content, server credentials, or SSH keys by the Dudu developer.

## 5. Third-Party Services

Dudu can connect to third-party systems only when you direct it to do so, for example your SSH server, a Mosh server process started on that host, or a Tailscale-connected device. Those systems are controlled by you or by the operator of the remote host and are outside this privacy policy.

## 6. Data Retention and Control

Data stored by Dudu remains on your device unless you export it yourself. You can delete saved hosts, keys, settings, and backup files at any time. Uninstalling the app removes app-local data according to Android's normal app data handling.

## 7. Security

Dudu uses SSH-related trust data such as host fingerprints to help protect against host impersonation. However, no software can guarantee absolute security, and you remain responsible for the security of the remote systems you connect to and any backups you export.

## 8. Children

Dudu is not intended for children. The app is a technical tool for remote system access and is not designed to knowingly collect personal information from children.

## 9. Changes to This Policy

This privacy policy may be updated if Dudu's behavior changes, for example if a future release adds cloud sync, telemetry, or other data handling features. The current version of the policy will remain published at this URL.

## 10. Contact

For questions about this policy or the app, open an issue at <https://github.com/whynbnb/dudu/issues>.
