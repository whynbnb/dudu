## What a backup includes
Dudu's local backup contains hosts, port forwarding rules, SSH keys, settings, known hosts and clipboard history. It is a single backup file saved wherever you choose through Android's system file picker.

## Exporting a backup
Open Settings > Security > Full data backup and choose Export. You will:
1. Review what is included. The screen warns that backups contain private keys, passwords, passphrases, settings and clipboard history.
2. Decide whether to protect the backup with a master key. If enabled, enter and confirm a master key of the required length; otherwise the backup is unencrypted and anyone with the file can read it.
3. Choose a save location and verify your identity when prompted.

Store encrypted backups somewhere safe and remember the master key. Dudu cannot recover a lost master key.

## Importing a backup
Choose Import, enter the master key if the backup was protected, then pick the file and verify your identity. Dudu shows a summary before importing:
- Existing hosts and keys are merged without overwriting entries.
- Conflicting names are auto-renamed and listed in the summary.
- Reused keys are reported; new keys are added.
- Settings, known hosts and clipboard history are restored from the backup.

Review the summary and confirm to apply. If the file is invalid, the master key is wrong or reading fails, nothing is changed and Dudu reports the error.

## Compatibility and safety
The encrypted backup container and payload versions are kept compatible with upstream Chuchu backups where possible. Backups may not restore settings added in newer versions onto older builds.

Keep backups local and store them only where you trust the storage. Because they contain secrets, avoid sharing them through unencrypted channels. After restoring on another device, verify host keys and review saved credentials.
