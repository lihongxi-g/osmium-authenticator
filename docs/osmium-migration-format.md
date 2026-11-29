# Osmium encrypted export format v1 (preview)

A `.osmium` file carries OTP account entries exported from Osmium. Its wire version is independent of the Android app version. Osmium only writes this format; it does not read it back (restoring into Osmium uses its own encrypted backup). The intended readers are other authenticator projects.

## File layout

Offsets start at zero. Integers in this section are decimal.

- Bytes 0–5 contain the six ASCII bytes `OSMIUM`.
- Byte 6 is `0x01`, the format version.
- Bytes 7–22 contain a fresh 16-byte random salt.
- Bytes 23–34 contain a fresh 12-byte random AES-GCM nonce.
- Byte 35 onward contains the AES-256-GCM ciphertext followed by the 16-byte authentication tag.

Derive the 32-byte AES key with Argon2id v1.3 using the password as UTF-8 bytes, the file salt, 65,536 KiB of memory, 3 iterations and 4 lanes. Use the password exactly as entered. Supply the original 35 header bytes as AES-GCM associated data. Validate the format and the 16 MiB file size limit before deriving the key. Authenticate the payload before parsing or importing it. Osmium generates a single-use migration password from 18 securely random bytes encoded with unpadded Base64url.

## Authenticated payload

The plaintext is a UTF-8 JSON object with an `accounts` array of 1–5,000 entries. Each entry has:

- `kind` is `totp`, `hotp` or `steam`.
- `issuer` and `label` are strings of at most 1,024 UTF-16 code units each.
- `secret` is canonical uppercase Base32 without padding, at most 256 characters. It encodes the OTP secret bytes.
- `algorithm` is `SHA1`, `SHA256` or `SHA512`.
- `digits` is an integer from 4 to 8. Steam uses 5 characters and the Steam Guard alphabet.
- `period` is an integer from 1 to 86,400 seconds for `totp` and `steam`.
- `counter` is a canonical decimal string from `0` to `9223372036854775807` for `hotp`.
- Optional `icon` is a PNG encoded in standard Base64, with each edge at most 256 pixels and at most 512 KiB of decoded bytes. An importer may skip `icon`; the account stays valid without it.

For the parameter that does not apply to a given entry, omission and JSON `null` are equivalent. Importers can ignore unrecognized extension keys. Importers should reproduce the known OTP parameters faithfully and preview the authenticated entries before adding them.

The project’s [offline reference decoder](../scripts/osmium_transfer.py) requires Python with `cryptography` 44 or newer and an OpenSSL build that supports Argon2id. It reports only the authenticated entry count by default. The `--show-plaintext` option writes sensitive payload data to stdout.

The [test fixture](../app/src/test/resources/migration-v1.osmium) contains synthetic RFC account data. Its password is `测试迁移🔐`. The fixture uses fixed salt and nonce values for reproducibility. Production exporters use fresh random values for both. [Reference tests](../scripts/test_osmium_transfer.py) exercise the fixture format, authentication and version rejection.
