"""Fast source guards for the reference palette and top-bar settings wiring."""
from pathlib import Path
import re
import unittest


APP = Path(__file__).resolve().parents[1] / 'app/src/main/java/com/safekey/authenticator'


def read(path):
    return (APP / path).read_text(encoding='utf-8')


class AppearanceTest(unittest.TestCase):
    def test_built_in_palette_matches_the_light_and_dark_reference_roles(self):
        source = read('ui/theme/Theme.kt')
        roles = {
            'Light': {'primary': '0057C7', 'background': 'FDFBFE', 'surfaceVariant': 'DFE2F3',
                      'primaryContainer': 'D9E2FF'},
            'Dark': {'primary': 'B0C6FF', 'onPrimary': '002B6F', 'background': '10131C',
                     'surfaceVariant': '424554', 'surfaceContainerHighest': '31333F'},
        }
        for mode, expected in roles.items():
            with self.subTest(mode=mode):
                block = re.search(rf'val Fallback{mode} = \w+ColorScheme\((.*?)\n\)', source, re.S)
                if block is None:
                    self.fail(f'Missing the fixed {mode.lower()} palette')
                actual = dict(re.findall(r'(\w+)\s*=\s*Color\(0xFF([0-9A-F]{6})\)', block.group(1)))
                self.assertEqual({name: actual.get(name) for name in expected}, expected)

    def test_blur_menu_opens_a_subpage_instead_of_toggling_inline(self):
        appearance = read('ui/screens/AppearanceScreens.kt')
        row = appearance.split('icon = AppIcons.BlurOn,', 1)[1].split('"predictiveBack"', 1)[0]
        self.assertIn('vm.nav.push(Screen.TopBarBlurSettings)', row)
        self.assertNotIn('Switch(', row)
        self.assertRegex(read('MainActivity.kt'), r'is Screen\.TopBarBlurSettings ->\s*TopBarBlurSettingsScreen\(')

    def test_blur_radius_used_by_the_renderer_comes_from_settings(self):
        repo = read('data/SettingsRepository.kt')
        self.assertRegex(repo, r'intPreferencesKey\("top_bar_blur_radius_dp"\)')
        self.assertRegex(repo, r'topBarBlurRadiusDp = .*prefs\[Keys\.TOP_BAR_BLUR_RADIUS_DP\]')
        self.assertIn('it[Keys.TOP_BAR_BLUR_RADIUS_DP]', repo)
        self.assertIn('topBarBlurRadiusDp = settings.topBarBlurRadiusDp', read('MainActivity.kt'))
        self.assertIn('LocalTopBarBlurRadiusDp provides topBarBlurRadiusDp', read('ui/theme/Theme.kt'))
        scaffold = read('ui/components/TopBarScaffold.kt')
        self.assertIn('radiusDp = LocalTopBarBlurRadiusDp.current', scaffold)
        self.assertIn('radiusDp.dp.toPx()', scaffold)


if __name__ == '__main__':
    unittest.main()
