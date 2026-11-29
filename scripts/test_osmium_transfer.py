import json
import unittest

from cryptography.exceptions import InvalidTag
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
from cryptography.hazmat.primitives.kdf.argon2 import Argon2id

from osmium_transfer import decrypt

PASSWORD = '测试迁移🔐'
HEADER = b'OSMIUM\x01' + bytes(range(16)) + bytes(range(16, 28))
ACCOUNTS = {'accounts': [
    {'kind': 'totp', 'issuer': 'Fixture', 'label': '中文', 'secret': 'GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ', 'algorithm': 'SHA1', 'digits': 8, 'period': 30},
    {'kind': 'hotp', 'issuer': 'Counter', 'label': 'fixture', 'secret': 'GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ', 'algorithm': 'SHA1', 'digits': 6, 'counter': '9007199254740993'},
    {'kind': 'steam', 'issuer': 'Steam', 'label': 'fixture', 'secret': 'GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ', 'algorithm': 'SHA1', 'digits': 5, 'period': 30},
]}


def fixture():
    key = Argon2id(salt=HEADER[7:23], length=32, iterations=3, lanes=4, memory_cost=65536).derive(PASSWORD.encode())
    return HEADER + AESGCM(key).encrypt(HEADER[23:35], json.dumps(ACCOUNTS, ensure_ascii=False).encode(), HEADER)


class TransferTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.file = fixture()

    def test_read_utf8_password_and_full_hotp_counter(self):
        self.assertEqual(decrypt(self.file, PASSWORD), ACCOUNTS)

    def test_authenticate_header_and_body(self):
        for index in (7, 23, -1):
            changed = bytearray(self.file)
            changed[index] ^= 1
            with self.subTest(index=index), self.assertRaises(InvalidTag):
                decrypt(bytes(changed), PASSWORD)

    def test_wrong_password(self):
        with self.assertRaises(InvalidTag):
            decrypt(self.file, 'wrong')

    def test_reject_unknown_version_or_truncation(self):
        for invalid in (self.file[:30], self.file[:6] + b'\x02' + self.file[7:]):
            with self.assertRaises(ValueError):
                decrypt(invalid, PASSWORD)


if __name__ == '__main__':
    unittest.main()
