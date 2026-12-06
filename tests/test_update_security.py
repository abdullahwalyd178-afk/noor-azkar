#!/usr/bin/env python3
"""Static contract tests for the update check.

The agreed behaviour is: look at the newest public release at most once a day, and if it is newer
show a card that opens the release page in the browser. The app itself never downloads or installs
an APK, so there is no download path, no redirect walk and no installer permission to guard.
"""
import os
import unittest
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app", "src", "com", "abdullah", "unlockpic")
MANIFEST = os.path.join(ROOT, "app", "AndroidManifest.xml")
ANDROID = "{http://schemas.android.com/apk/res/android}"


def read(name):
    with open(os.path.join(SRC, name), encoding="utf-8") as stream:
        return stream.read()


class UpdateSecurityTests(unittest.TestCase):
    def test_no_download_or_install_path(self):
        update = read("Update.java")
        for banned in ("openReleaseAsset", "download(", "install(", "package-archive",
                       "ACTION_MANAGE_UNKNOWN_APP_SOURCES", "canInstall", "MAX_APK_BYTES"):
            self.assertNotIn(banned, update, "Update.java must not contain " + banned)

    def test_no_install_permission_or_file_provider(self):
        root = ET.parse(MANIFEST).getroot()
        perms = [e.get(ANDROID + "name") for e in root.iter("uses-permission")]
        self.assertNotIn("android.permission.REQUEST_INSTALL_PACKAGES", perms)
        self.assertEqual({p.get("{http://schemas.android.com/apk/res/android}name") for p in root.iter("provider")}, {".CrashReportProvider"})
        self.assertFalse(os.path.exists(os.path.join(SRC, "ApkProvider.java")))

    def test_check_reads_the_public_release_and_falls_back_to_the_plain_page(self):
        update = read("Update.java")
        self.assertIn("api.github.com/repos/abdullahwalyd178-afk/noor-azkar/releases/latest", update)
        self.assertIn("viaApi()", update)
        self.assertIn("viaWeb()", update)
        self.assertIn('RELEASES + "/latest"', update)
        self.assertIn("ReleaseInfo.tagFromLocation(", update)
        self.assertIn("ReleaseInfo.versionFromTag(", update)
        self.assertIn("ReleaseInfo.isNewer(", update)
        # no token, no credentials in the app
        for banned in ("Authorization", "Bearer ", "access_token"):
            self.assertNotIn(banned, update, "the check must stay unauthenticated")

    def test_the_card_opens_the_release_page_in_the_browser(self):
        update = read("Update.java")
        self.assertIn("Intent.ACTION_VIEW", update)
        self.assertIn('RELEASES + "/latest"', update)
        home = read("MainActivity.java")
        self.assertIn("addUpdateCard", home)
        self.assertIn("Update.openReleasePage(this)", home)
        # once a day, and a failure must not start a retry loop
        self.assertIn("UPDATE_INTERVAL_MS", home)
        self.assertIn("if (err != null || !newer) return;", home)


if __name__ == "__main__":
    unittest.main(verbosity=2)
