import re, unittest, pathlib
R = pathlib.Path(__file__).resolve().parent.parent
S = lambda p: (R / p).read_text(encoding='utf8')
SRC = 'app/src/com/abdullah/unlockpic/'

class UiFeatures(unittest.TestCase):
    def test_popup_prefs_used_by_service_and_settings(self):
        w, st = S(SRC + 'WatchService.java'), S(SRC + 'SettingsActivity.java')
        for k in ['popup_w', 'popup_h', 'popup_y', 'popup_x', 'popup_ts', 'popup_op', 'popup_secs']:
            self.assertIn('"%s"' % k, w, k + ' read by service')
            self.assertIn('"%s"' % k, st, k + ' set in settings')
    def test_category_toggles_default_on_and_filter(self):
        s, st = S(SRC + 'Store.java'), S(SRC + 'SettingsActivity.java')
        for k in ['pc_dhikr', 'pc_dua', 'pc_custom']:
            self.assertIn('"%s"' % k, s); self.assertIn('"%s"' % k, st)
        self.assertIn('getBoolean(kind, true)', s)
    def test_qibla_registered_and_linked(self):
        self.assertIn('.QiblaActivity', S('app/AndroidManifest.xml'))
        self.assertIn('QiblaActivity.class', S(SRC + 'MainActivity.java'))
    def test_internet_permission_declared_for_optional_features(self):
        self.assertIn('android.permission.INTERNET', S('app/AndroidManifest.xml'))
    def test_home_countdown_stops_on_pause(self):
        m = S(SRC + 'MainActivity.java')
        self.assertIn('onPause', m); self.assertIn('removeCallbacks(cdTick)', m)
    def test_religious_text_files_unchanged_vs_main(self):
        import subprocess
        for f in ['app/assets/azkar_v2.json', 'app/assets/hadith_v2.json', 'data/azkar_v2.json', 'data/hadith_v2.json']:
            r = subprocess.run(['git', 'diff', '--quiet', 'b1a9789', '--', f], cwd=R)
            self.assertEqual(r.returncode, 0, f + ' must not change in this branch')
    def test_themes_names_match(self):
        s = S(SRC + 'Store.java')
        n = len(re.findall(r'\{0xFF[0-9A-F]{6}, 0xFF[0-9A-F]{6}, 0xFF[0-9A-F]{6}\}', s.split('THEMES')[1].split('THEME_NAMES')[0]))
        names = re.search(r'THEME_NAMES = \{(.*?)\};', s, re.S).group(1).count('"') // 2
        self.assertEqual(n, names)
if __name__ == '__main__':
    unittest.main(verbosity=2)
