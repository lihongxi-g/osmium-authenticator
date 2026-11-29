#!/usr/bin/env python3
"""Offline decoder for the experimental Osmium encrypted export format."""

import argparse
import getpass
import json
from pathlib import Path

from cryptography.exceptions import InvalidTag
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
from cryptography.hazmat.primitives.kdf.argon2 import Argon2id

MAGIC = b'OSMIUM\x01'
HEADER_BYTES = 35
MAX_FILE_BYTES = 16 * 1024 * 1024


def decrypt(data: bytes, password: str) -> dict:
    if not HEADER_BYTES + 16 < len(data) <= MAX_FILE_BYTES:
        raise ValueError('Invalid file length')
    if not data.startswith(MAGIC):
        raise ValueError('Unsupported Osmium migration format or version')
    header = data[:HEADER_BYTES]
    key = Argon2id(salt=header[7:23], length=32, iterations=3, lanes=4, memory_cost=65536).derive(password.encode('utf-8'))
    plaintext = AESGCM(key).decrypt(header[23:35], data[HEADER_BYTES:], header)
    result = json.loads(plaintext.decode('utf-8'))
    if not isinstance(result, dict) or not isinstance(result.get('accounts'), list):
        raise ValueError('Invalid account payload')
    return result


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('file', type=Path)
    parser.add_argument('--show-plaintext', action='store_true', help='Explicitly print account secrets to stdout')
    args = parser.parse_args()
    try:
        with args.file.open('rb') as f:
            data = f.read(MAX_FILE_BYTES + 1)
        if len(data) > MAX_FILE_BYTES:
            raise ValueError('Invalid file length')
        result = decrypt(data, getpass.getpass('Export password: '))
    except (OSError, InvalidTag, ValueError, RecursionError):
        parser.exit(1, 'Unable to authenticate or decode the migration file.\n')
    if args.show_plaintext:
        print(json.dumps(result, ensure_ascii=False))
    else:
        print(f'Authenticated {len(result["accounts"])} account entries.')


if __name__ == '__main__':
    main()
