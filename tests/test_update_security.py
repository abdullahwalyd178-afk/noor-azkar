#!/usr/bin/env python3
"""Static contract tests for updater transport and APK size safeguards."""
import os
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app", "src", "com", "abdullah", "unlockpic")


def read(name):
    with open(os.path.join(SRC, name), encoding="utf-8") as stream:
        return stream.read()


class UpdateSecurityTests(unittest.TestCase):
    def test_release_url_is_checked_before_download(self):
        update = read("Update.java")
        self.assertIn("ReleaseInfo.isAllowedApkUrl(apkUrl)", update)
        self.assertIn("openReleaseAsset(apkUrl)", update)
        self.assertIn("ReleaseInfo.isAllowedRedirectUrl(next.toString())", update)

    def test_redirects_are_manual_bounded_and_https_only(self):
        update = read("Update.java")
        self.assertIn("setInstanceFollowRedirects(false)", update)
        self.assertIn("hop < 6", update)
        self.assertIn("ReleaseInfo.isAllowedRedirectUrl(connection.getURL().toString())", update)

    def test_download_size_and_stream_cleanup_are_enforced(self):
        update = read("Update.java")
        self.assertIn("total > ReleaseInfo.MAX_APK_BYTES", update)
        self.assertIn("done > ReleaseInfo.MAX_APK_BYTES", update)
        self.assertIn("try (InputStream in = connection.getInputStream()", update)
        self.assertIn("finally {\n          if (connection != null) connection.disconnect();", update)

    def test_check_falls_back_to_plain_pages_when_the_api_refuses(self):
        update = read("Update.java")
        self.assertIn("viaApi()", update)
        self.assertIn("viaWeb()", update)
        self.assertIn('RELEASES + "/latest"', update)
        self.assertIn('RELEASES + "/expanded_assets/" + tag', update)
        self.assertIn("ReleaseInfo.tagFromLocation(", update)
        self.assertIn("ReleaseInfo.apkUrlFromAssetsPage(", update)
        # whatever the fallback finds is judged by the same URL rule before it is offered
        self.assertIn("ReleaseInfo.isAllowedApkUrl(f.apk)", update)
        rel = read("ReleaseInfo.java")
        self.assertIn("tagFromLocation", rel)
        self.assertIn("apkUrlFromAssetsPage", rel)


if __name__ == "__main__":
    unittest.main(verbosity=2)
