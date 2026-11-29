import re
import unittest
from pathlib import Path

APP = Path(__file__).resolve().parents[1] / 'app/src/main/java/com/safekey/authenticator'


class MigrationEntryTest(unittest.TestCase):
    def test_migration_reuses_successful_export_identity_check(self):
        settings = (APP / 'ui/screens/SettingsScreen.kt').read_text()
        export = (APP / 'ui/screens/ExportToOthersScreen.kt').read_text()
        activity = (APP / 'MainActivity.kt').read_text()
        self.assertNotIn('Screen.MigrationFile', settings)
        self.assertIn('onEncryptedMigration', export)
        self.assertRegex(settings, re.compile(r'askVerify\(strict = canVerify\)\s*\{\s*vm\.nav\.push\(Screen\.ExportToOthers\(identityVerified = canVerify\)\)', re.S))
        self.assertIn('vm.nav.push(Screen.ExportToOthers())', settings)
        self.assertIn('if (screen.identityVerified) verified() else showMethods = true', activity)
        self.assertRegex(activity, re.compile(r'fun verified\(\).*?!vm\.rootRestricted\.value.*?vm\.nav\.push\(Screen\.MigrationFile\)', re.S))

    def test_migration_card_matches_other_actions_at_bottom(self):
        export = (APP / 'ui/screens/ExportToOthersScreen.kt').read_text()
        order = [export.index(token) for token in (
            'ExportFormat.values().forEach', 'icon = AppIcons.QrCodeScanner',
            'icon = AppIcons.Security', 'R.string.export_other_button',
        )]
        self.assertEqual(order, sorted(order))
        self.assertNotIn('SettingRow(', export)
        self.assertRegex(export, r'TransferActionCard\(\s*icon = AppIcons\.QrCodeScanner')
        self.assertRegex(export, r'TransferActionCard\(\s*icon = AppIcons\.Security')

    def test_copy_uses_full_password_and_hides_system_clipboard_preview(self):
        screen = (APP / 'ui/screens/MigrationFileScreen.kt').read_text()
        clipboard = (APP / 'security/ClipboardHelper.kt').read_text()
        self.assertIn('ClipboardHelper.copySensitive(context, password)', screen)
        self.assertIn('android.content.extra.IS_SENSITIVE', clipboard)
        self.assertIn('ClipData.newPlainText', clipboard)
        self.assertIn('SecureFlagPolicy.SecureOn', screen)

    def test_encrypted_export_has_no_import_path(self):
        screen = (APP / 'ui/screens/MigrationFileScreen.kt').read_text()
        self.assertNotIn('secure_migration_import', screen)
        self.assertNotIn('ActivityResultContracts.OpenDocument', screen)
        self.assertNotIn('MigrationFile.decrypt', screen)
        self.assertIn('secure_migration_export', screen)

    def test_migration_save_picker_does_not_supply_binary_mime_extension(self):
        screen = (APP / 'ui/screens/MigrationFileScreen.kt').read_text()
        self.assertIn('CreateDocument("*/*")', screen)
        self.assertNotIn('CreateDocument("application/octet-stream")', screen)
        self.assertIn('saveFile.launch("osmium-migration.osmium")', screen)


if __name__ == '__main__':
    unittest.main()
