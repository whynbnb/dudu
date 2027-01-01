## Authentication methods
Each host can use:
- Password: stored encrypted on the device after saving.
- SSH key: pick an existing key from Settings > SSH keys. Turn on the passphrase switch if the private key is encrypted.
- None: used for servers that accept no credential, mainly Tailscale SSH with an appropriate policy.

The native SSH client also supports keyboard-interactive prompts and OpenSSH user certificates. Certificate details and expiry appear in the key's certificate editor.

## Creating and importing keys
Open Settings > SSH keys.
- Use + generate key to create an Ed25519 key with an optional passphrase.
- Use import key to paste or choose an OpenSSH private key. Encrypted keys work when you enable the passphrase switch and enter the passphrase.
- PuTTY `.ppk` import supports unencrypted RSA, ECDSA and Ed25519 keys. Encrypted `.ppk` files must be converted or exported as OpenSSH first.

Stored private keys and passphrases are encrypted with the Android Keystore. You can rename or delete keys from the same screen; deleting a key warns you if hosts still reference it.

## Installing a public key on a server
Use Install key on a saved key to append it to `~/.ssh/authorized_keys` on a selected server through an SSH exec channel. The install is idempotent: if the key is already present, Dudu reports that instead of adding a duplicate. This needs saved credentials and a previously trusted host key.

The host editor and key screens also let you copy the public key so you can paste it into a server or a service such as a git forge.

## Key audit and rotation
SSH keys shows an audit banner when keys need attention. The audit flags missing public keys, legacy DSA keys, RSA keys smaller than 2048 bits and old keys. Rotate creates a new Ed25519 key, renames/replaces the old reference on hosts, and leaves the old key data available as needed. After rotating, install the new public key on the affected servers and remove the old one from `authorized_keys` when you are ready.

## OpenSSH certificates
If your infrastructure uses OpenSSH user certificates, paste or import the certificate `.pub` file in the key's Certificate editor. Dudu validates the format and displays the key ID, principals and validity window, including an expired or not-yet-valid warning. Leave the editor empty to remove the certificate.

## Host key verification and known hosts
On first connection Dudu asks you to verify the host key fingerprint. Accepting adds the host to known hosts. If the key changes later, the prompt shows the old and new fingerprints side by side with a warning; only accept when you expected the change.

Manage trusted keys in Settings > Security > Known hosts. You can review and remove entries, or import an existing `known_hosts` file. Removing an entry means the host will be verified again on the next connection. Batch commands refuse hosts whose key is unknown or changed until you connect manually and verify them.

## Security notes
- There is no SSH agent forwarding, on-device system agent, FIDO2/security-key authentication, biometric-bound signing key or post-quantum key exchange in this version.
- Prefer Ed25519 keys and a passphrase for imported keys. Keep backups of public keys; the encrypted local database is the only copy of private keys unless you export a backup.
