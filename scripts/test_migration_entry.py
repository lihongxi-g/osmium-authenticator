import re
import unittest
from pathlib import Path

APP = Path(__file__).resolve().parents[1] / 'app/src/main/java/com/safekey/authenticator'


class MigrationEntryTest(unittest.TestCase):
    def test_migration_opens_from_export_and_still_requires_verification(self):
        settings = (APP / 'ui/screens/SettingsScreen.kt').read_text()
        export = (APP / 'ui/screens/ExportToOthersScreen.kt').read_text()
        activity = (APP / 'MainActivity.kt').read_text()
        self.assertNotIn('Screen.MigrationFile', settings)
        self.assertIn('onEncryptedMigration', export)
        self.assertRegex(activity, re.compile(r'fun verified\(\).*?vm\.nav\.push\(Screen\.MigrationFile\)', re.S))

    def test_copy_uses_full_password_and_hides_system_clipboard_preview(self):
        screen = (APP / 'ui/screens/MigrationFileScreen.kt').read_text()
        clipboard = (APP / 'security/ClipboardHelper.kt').read_text()
        self.assertIn('ClipboardHelper.copySensitive(context, password)', screen)
        self.assertIn('android.content.extra.IS_SENSITIVE', clipboard)
        self.assertIn('ClipData.newPlainText', clipboard)
        self.assertIn('SecureFlagPolicy.SecureOn', screen)


if __name__ == '__main__':
    unittest.main()
